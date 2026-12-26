package notes;

import static notes.Sidebar.*;

import java.io.IOException;
import java.util.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.sound.SoundEvents;
import static notes.Dialogs.Mode.*;
import net.minecraft.util.Formatting;
import static notes.Page.*;
import static org.lwjgl.glfw.GLFW.*;

public class Editor implements ClientModInitializer {
    public void onInitializeClient(){
        NoteModels.register();
        ClientPlayNetworking.registerGlobalReceiver(Notes.Edit.ID,(edit,ctx)->{
            try {ctx.client().setScreen(new Book(edit));}
            catch(IOException e){ctx.player().sendMessage(Text.literal("Cannot read this note."),false);}
        });
    }

    static class Book extends Screen {
        static final int DARK=0xff241e32,MID=0xff4b425c,GOLD=0xffffca59,WHITE=0xfffff6dc;
        static final String[] TOOLS={"Text","Pencil","Brush","Eraser","Line","Shapes","Fill"};
        static final String[] FONTS={"Regular","Bold","Italic","Uniform"};
        static final int[][] ICONS={
            {127,73,8,8,8,8,28},{3,7,14,28,56,112,96},{3,6,12,24,112,112,96},
            {12,30,63,126,60,24,127},{1,2,4,8,16,32,64},{127,65,65,65,65,65,127},
            {16,40,68,126,61,25,11}};
        final Notes.Edit edit;
        final byte[] initial;
        final boolean pro;
        Page[] pages;
        Page p;
        int left,top,index,row,cursor,tool,paint=3,sx,sy;
        int[] sizes={1,1,5,7,1,1,1};
        boolean fonts,sliding,paperMode;
        String hex;
        static final int GAP=30;
        static int center(int i){return H/2+(i-3)*GAP;}
        boolean dragging,solid,global;
        byte[] base;

        float[] scale=new float[7];
        Book(Notes.Edit edit) throws IOException {
            super(Text.literal(edit.advanced()?"Advanced Noteblock":"Noteblock"));
            this.edit=edit;
            pro=edit.advanced();
            pages=Page.decode(edit.data(),pro);
            if(edit.limit()<1 || edit.limit()>MAX)throw new IOException("Invalid page limit");
            if(edit.data().length==0 && pages.length>edit.limit())pages=Arrays.copyOf(pages,edit.limit());
            initial=Page.encode(pages);
            p=pages[0];
        }
        protected void init(){left=(width-W)/2;top=(height-H)/2+4;}
        public boolean shouldPause(){return false;}
        public void close(){
            try {
                byte[] data=Page.encode(pages);
                if(!Arrays.equals(data,initial)){
                    for(int i=0;i<data.length;i+=Transfer.PART){
                        byte[] chunk=Arrays.copyOfRange(data,i,Math.min(data.length,i+Transfer.PART));
                        ClientPlayNetworking.send(new Notes.Save(edit.token(),i,data.length,chunk));
                    }
                }
            } catch(IOException e){throw new IllegalStateException(e);}
            super.close();
        }
        final History history=new History();
        final Dialogs dialogs=new Dialogs(this);
        Shapes shape=Shapes.Box;
        boolean picking;
        static boolean sounds=true;
        long lastType;
        void sound(net.minecraft.sound.SoundEvent event,float pitch,float volume){
            if(sounds && client!=null)client.getSoundManager().play(
                net.minecraft.client.sound.PositionedSoundInstance.master(event,pitch,volume));
        }
        void click(){sound(SoundEvents.UI_BUTTON_CLICK.value(),1.35f,.2f);}
        void go(int page){
            index=page;p=pages[index];select(0);
            sound(SoundEvents.ITEM_BOOK_PAGE_TURN,1f,.45f);
        }
        History.State snapshot(){return History.snapshot(pages,index,row,cursor);}
        void remember(){history.record(snapshot());}
        void restore(boolean redo){
            if(!history.available(redo) || dragging)return;
            var state=history.step(redo,snapshot());
            try{pages=Page.decode(state.content(),pro);}
            catch(IOException invalid){throw new IllegalStateException(invalid);}
            index=state.index();p=pages[index];row=state.row();cursor=state.cursor();anchor=position();
            picking=false;selecting=false;click();
        }
        float textScale(int r){return switch(p.size[r]){case 1->.8f;case 2->1.35f;default->1f;};}
        int origin(int r){
            if(p.alignment[r]==0)return 13;
            int extra=W-15-Math.round(stretch(r)*measure(r,p.lines[r].length()));
            return 13+extra*p.alignment[r]/2;
        }
        int visibleInk(int slot){
            int rgb=p.palette[slot];
            return p.template==Template.Blueprint && slot==1 && rgb==0xff29243b?0xfff3fbff:rgb;
        }
        int background(){return p.template==Template.Blueprint?0xff234575:p.palette[p.paper];}

        void pattern(DrawContext g,int contrast){
            int color=(contrast&0xffffff)|0x38000000;
            if(p.template==Template.Grid || p.template==Template.Blueprint){
                for(int x=0;x<W;x+=8)g.fill(x,0,x+1,H,color);
                for(int y=0;y<H;y+=8)g.fill(0,y,W,y+1,color);
            }else if(p.template==Template.Dotted){
                for(int y=6;y<H;y+=8)for(int x=4;x<W;x+=8)g.fill(x,y,x+1,y+1,color);
            }else if(p.template==Template.Shopping){
                g.fill(11,0,12,H,0x88bf5353);
                g.fill(0,0,10,H,0x149a6448);
            }
        }
        void sample(int x,int y){
            int r=y/16,slot=0;
            if(!p.landscape || (y>=38 && y<137)){
                int pixel=p.pixels[artY(y)*artWidth()+artX(x)];
                if(pixel!=0)slot=pixel;
            }
            float local=(x-origin(r))/stretch(r);
            if(Math.abs(y%16-8)<=5 && local>=0 && local<measure(r,p.lines[r].length())){
                for(int i=0;i<p.lines[r].length();i++)if(local<measure(r,i+1)){
                    if(p.lines[r].charAt(i)!=' ')slot=p.styles[r][i]&15;
                    break;
                }
            }
            if(slot==0 && p.template==Template.Blueprint)applyColor(background());
            else choose(slot==0?p.paper:slot);
            picking=false;click();
        }
        void choose(int c){
            if(paperMode){
                remember();p.paper=c;
                if(p.template==Template.Blueprint)p.template=Template.Grid;
            }else if(tool==0){remember();format(c,-1);}
            else paint=c;
        }
        int anchor;
        boolean selecting;
        int position(){return row*100+cursor;}
        boolean selected(){return position()!=anchor;}
        int start(int r){return Math.clamp(Math.min(anchor,position())-100*r,0,p.lines[r].length());}
        int end(int r){return Math.clamp(Math.max(anchor,position())-100*r,0,p.lines[r].length());}
        void format(int color,int font){
            if(color>=0)p.ink=color;
            if(font>=0)p.font=font;
            for(int r=0;r<ROWS;r++)p.format(r,start(r),end(r),color,font);
        }
        void eraseSelection(){
            int first=Math.min(anchor,position());
            for(int r=0;r<ROWS;r++)if(start(r)<end(r))p.replace(r,start(r),end(r),"");
            row=first/100;cursor=first%100;anchor=first;
        }
        Text styled(int r,int length){
            var result=Text.empty();
            for(int i=0;i<length;){
                int style=p.styles[r][i],j=i+1;
                while(j<length && p.styles[r][j]==style)j++;
                var run=Text.literal(p.lines[r].substring(i,j)).withColor(visibleInk(style&15)&0xffffff);
                if((style&64)!=0)run.formatted(Formatting.UNDERLINE);
                int font=(style>>4)&3;
                if(font==3)run.styled(s->s.withFont(net.minecraft.util.Identifier.of("minecraft","uniform")));
                else if(font!=0)run.formatted(font==1?Formatting.BOLD:Formatting.ITALIC);
                result.append(run);
                i=j;
            }
            return result;
        }
        int measure(int r,int length){return textRenderer.getWidth(styled(r,length));}
        float stretch(int r){return Math.min(textScale(r),(W-15f)/Math.max(1,measure(r,p.lines[r].length())));}
        void point(int x,int y){
            row=Math.clamp(y/16,0,ROWS-1);
            float target=(x-origin(row))/stretch(row);
            cursor=0;
            int last=0;
            while(cursor<p.lines[row].length()){
                int next=measure(row,cursor+1);
                if(target<(last+next)/2f)break;
                last=next;cursor++;
            }
        }
        void strike(DrawContext g,int r){
            // Mix each ink with 25% white, preserving the selected text colors.
            g.getMatrices().translate(0,0,1);
            int x=0;
            for(int i=0;i<p.lines[r].length();){
                int slot=p.styles[r][i]&15;
                do {i++;} while(i<p.lines[r].length() && (p.styles[r][i]&15)==slot);
                int next=measure(r,i);
                int ink=visibleInk(slot);
                int lighter=ink+(((~ink)&0x00fcfcfc)>>>2);
                g.fill(x,4,next,5,lighter);
                x=next;
            }
        }
        void renderText(DrawContext g,int contrast){
            for(int r=0;r<ROWS;r++){
                int y=r*16+4;
                int ox=origin(r);
                float scale=stretch(r);
                if(tool==0 && start(r)<end(r)){
                    int a=Math.round(measure(r,start(r))*scale),b=Math.round(measure(r,end(r))*scale);
                    g.fill(ox+a,y-2,ox+b,y+10,0x885893eb);
                }
                g.getMatrices().push();
                g.getMatrices().translate(ox,y+4-4*textScale(r),0);
                g.getMatrices().scale(scale,textScale(r),1);
                g.drawText(textRenderer,styled(r,p.lines[r].length()),0,0,WHITE,false);
                if(p.isChecked(r))strike(g,r);
                g.getMatrices().pop();
                if(tool==0 && r==row && !selected() && System.currentTimeMillis()%1000<600){
                    int cx=ox+Math.round(measure(row,cursor)*scale);
                    g.fill(cx,y-1,cx+1,y+9,contrast);
                }
            }
        }
        boolean expanded;
        int scroll,grab=-1;
        double wheelOffset;
        void deletePage(){
            if(pages.length==1)return;
            remember();
            pages=Page.remove(pages,index);
            go(Math.min(index,pages.length-1));
        }
        void addPage(){
            if(pages.length>=edit.limit())return;
            remember();
            pages=Page.insert(pages,index+1);
            go(index+1);
        }
        @Override public boolean mouseScrolled(double mx,double my,double horizontal,double vertical){
            if(!expanded || progress<1 || dialogs.open() || sliding || grabbing() || picking ||
                mx<left+X || mx>=left+X+WIDTH || my<top+Y || my>=top+Y+HEIGHT)return false;
            fonts=false;
            wheelOffset-=vertical*24;
            int units=(int)wheelOffset;
            wheelOffset-=units;
            scroll=Math.clamp(scroll+units,0,MAX_SCROLL);
            return true;
        }
        boolean grabbing(){return grab>=0;}
        float progress;
        long lastFrame=System.nanoTime();
        float slide(){return progress*progress*(3-2*progress);}
        int arrow(){return W+16+Math.round(34*slide());}
        void menus(DrawContext g,int x,int y){
            long now=System.nanoTime();
            float step=(now-lastFrame)/220000000f;
            lastFrame=now;
            progress=Math.clamp(progress+(expanded?step:-step),0f,1f);
            if(progress>0){
                float hidden=1-slide();
                g.enableScissor(0,0,left-13,height);
                g.getMatrices().push();
                g.getMatrices().translate(left+X+(-X-12)*hidden,top+Y,0);
                settingsHeader(g);
                g.getMatrices().pop();
                g.enableScissor(0,top+Y+HEADER,left-13,top+Y+HEIGHT);
                g.getMatrices().push();
                g.getMatrices().translate(left+X+(-X-12)*hidden,top+Y-scroll,0);
                settingsPanel(g,y-Y<HEADER?-1:x-X,y-Y+scroll);
                g.disableScissor();
                g.getMatrices().pop();
                g.disableScissor();
                g.enableScissor(left+W+13,0,width,height);
                g.getMatrices().push();
                g.getMatrices().translate(left-34*hidden,top,0);
                dock(g,x,y);
                g.getMatrices().pop();
                g.disableScissor();
            }
            g.getMatrices().push();
            g.getMatrices().translate(left,top,0);
            int a=arrow(),cy=H/2;
            boolean hot=x>=a && x<a+14 && Math.abs(y-cy)<=12;
            panel(g,a,cy-12,14,24,hot?GOLD:MID);
            for(int i=-4;i<=4;i++){
                int offset=expanded?4+Math.abs(i):8-Math.abs(i);
                g.fill(a+offset,cy+i,a+offset+2,cy+i+1,hot?DARK:WHITE);
            }
            g.getMatrices().pop();
        }
        void label(DrawContext g,String s,int x,int y,int c){g.drawText(textRenderer,s,x,y,c,false);}
        void panel(DrawContext g,int x,int y,int w,int h,int color){
            g.fill(x-1,y-1,x+w+1,y+h+2,DARK);
            g.fill(x,y,x+w,y+h,color);
            g.fill(x,y,x+w,y+1,0x44ffffff);
        }
        public void render(DrawContext g,int mx,int my,float delta){
            int x=mx-left,y=my-top;
            g.fill(0,0,width,height,0x880e0920);
            if(pro)menus(g,x,y);
            g.getMatrices().push();
            g.getMatrices().translate(left,top,0);
            clipboard(g);
            int bg=background();
            int contrast=(bg&255)+(bg>>8&255)*2+(bg>>16&255)>540?DARK:WHITE;
            pattern(g,contrast);
            for(int i=0;i<ROWS;i++){
                int yy=i*16+2;
                if(p.ruled)g.fill(0,yy+11,W,yy+12,(contrast&0xffffff)|0x30000000);
                if(p.hasBox(i) && (tool==0 || p.isChecked(i))){
                    int border=p.matchInk?visibleInk(p.boxInk(i)):contrast;
                    int tick=p.matchInk?border:0xff289c53;
                    g.drawBorder(1,yy+2,8,8,border);
                    if(p.isChecked(i)){
                        for(int k=0;k<3;k++)g.fill(2+k,yy+5+k,4+k,yy+7+k,tick);
                        for(int k=0;k<6;k++)g.fill(4+k,yy+7-k,6+k,yy+9-k,tick);
                    }
                }
            }
            g.getMatrices().push();
            if(p.landscape){
                g.getMatrices().translate(0,38,0);
                g.getMatrices().scale(.75f,.75f,1);
            }
            int stride=artWidth();
            for(int i=0;i<p.pixels.length;){
                int a=i++,color=p.pixels[a];
                if(color==0)continue;
                while(i%stride!=0 && p.pixels[i]==color)i++;
                g.fill(a%stride,a/stride,a%stride+i-a,a/stride+1,p.palette[color]);
            }
            g.getMatrices().pop();
            renderText(g,contrast);
            if(picking){
                panel(g,0,-22,W,15,DARK);
                fit(g,"Pick color  /  Esc to stop",4,-19,W-8,GOLD);
                if(x>=0 && x<W && y>=0 && y<H)g.drawBorder(x-3,y-3,7,7,contrast);
            }
            dialogs.render(g,x,y);
            g.getMatrices().pop();
        }

        void clipboard(DrawContext g){
            panel(g,-12,-25,W+24,H+51,0xff542f18);
            panel(g,-10,-23,W+20,H+46,0xff895525);
            g.fill(-8,-22,W+8,-20,0xffbc8646);
            for(int y=-15;y<H;y+=26){
                g.fill(-9,y,-8,y+13,0xff71411c);
                g.fill(W+8,y+10,W+9,y+19,0xffa57136);
            }
            panel(g,-6,-16,W+12,H+24,0xffc7a576);
            g.fill(-5,-16,W+6,H+6,0xffecd4ab);
            g.fill(-5,-17,W+5,H+4,background());
            for(int k=0;k<8;k++)g.fill(W+4-k,H-4+k,W+5,H-3+k,0xffd5ba8e);
            // Raised metal jaw and loop.
            int metal=pro?0xffdb9f43:0xffa9afb9;
            int shine=pro?0xffffe296:0xffeef3ff;
            g.getMatrices().push();
            g.getMatrices().translate(-22,0,0);
            panel(g,41,-21,94,12,metal);
            g.fill(42,-12,134,-10,shine);
            panel(g,78,-35,20,16,metal);
            g.fill(80,-34,96,-32,shine);
            g.fill(83,-31,93,-24,DARK);
            g.fill(84,-30,92,-25,0xff68411f);
            g.fill(79,-21,97,-17,metal);
            g.getMatrices().pop();
            label(g,"<",-5,H+12,WHITE);
            fit(g,(index+1)+"/"+pages.length,6,H+12,29,WHITE);
            label(g,">",38,H+12,WHITE);
            if(!pro){
                pageIcon(g,H/2-15,true,pages.length<edit.limit());
                pageIcon(g,H/2+3,false,pages.length>1);
            }
            fit(g,"Undo",50,H+12,24,history.available(false)?WHITE:0xffcbac82);
            fit(g,"Redo",79,H+12,24,history.available(true)?WHITE:0xffcbac82);
            fit(g,"Done",110,H+12,25,GOLD);
        }
        void pageIcon(DrawContext g,int y,boolean plus,boolean enabled){
            int x=W+17;
            int color=enabled?(plus?GOLD:0xffffb598):0xffaf8a65;
            panel(g,x-1,y-1,14,14,0xff56361f);
            if(plus){
                g.fill(x+5,y+2,x+7,y+10,color);
                g.fill(x+2,y+5,x+10,y+7,color);
            }else{
                g.fill(x+5,y+1,x+7,y+2,color);
                g.fill(x+2,y+3,x+10,y+4,color);
                g.drawBorder(x+3,y+5,6,6,color);
                g.fill(x+5,y+6,x+7,y+9,color);
            }
        }

        int slot(){return paperMode?p.paper:tool==0?p.ink:paint;}
        boolean hasSize(){return tool>=1 && tool<=5;}
        void fit(DrawContext g,String text,int x,int y,int space,int color){
            g.getMatrices().push();
            g.getMatrices().translate(x,y,0);
            g.getMatrices().scale(Math.min(1f,space/(float)Math.max(1,textRenderer.getWidth(text))),1,1);
            label(g,text,0,0,color);
            g.getMatrices().pop();
        }
        void field(DrawContext g,int x,int y,int at,String text,boolean active,int space){
            boolean hover=Sidebar.row(x,y,at);
            panel(g,5,at,64,15,active?0xff65492c:hover?0xff615574:MID);
            if(active)g.drawBorder(5,at,64,15,GOLD);
            fit(g,text,9,at+4,space,active?GOLD:WHITE);
        }
        void toggle(DrawContext g,int x,int y,int at,String text,boolean on){
            field(g,x,y,at,text,false,39);
            switchKnob(g,at,on);
        }
        void switchKnob(DrawContext g,int at,boolean on){
            g.fill(50,at+4,65,at+12,on?0xff438c76:DARK);
            int k=on?58:51;
            g.fill(k,at+5,k+6,at+11,on?0xffbcffdc:0xffb7aabc);
        }
        void colorRow(DrawContext g,int x,int y,int at,String text,int color,boolean selected){
            field(g,x,y,at,text,selected,43);
            g.fill(54,at+2,66,at+13,DARK);
            g.fill(55,at+3,65,at+12,color);
        }
        void settingsHeader(DrawContext g){
            panel(g,0,0,WIDTH,HEIGHT,0xff322c40);
            panel(g,0,0,WIDTH,19,GOLD);
            for(int j=0;j<7;j++)for(int k=0;k<7;k++)
                if((ICONS[tool][j]&(64>>k))!=0)g.fill(6+k,6+j,7+k,7+j,DARK);
            label(g,TOOLS[tool],18,6,DARK);
            g.fill(WIDTH-1,HEADER+2,WIDTH,HEADER+2+TRACK,DARK);
            int thumb=thumbTop(scroll);
            g.fill(WIDTH-1,thumb,WIDTH,thumb+THUMB,grabbing()?WHITE:GOLD);
        }
        void settingsPanel(DrawContext g,int x,int y){

            if(tool==0){
                label(g,"Font",6,24,WHITE);
                field(g,x,y,PRIMARY,FONTS[p.font],fonts,46);
                for(int i=0;i<4;i++)g.fill(56+i,PRIMARY+6+i,63-i,PRIMARY+7+i,WHITE);
                field(g,x,y,SECONDARY,"Style...",false,55);
            }else if(hasSize()){
                int size=sizes[tool];
                label(g,"Size",6,24,WHITE);
                label(g,size+" px",43,24,GOLD);
                int thumb=11+(size-1)*13/2;
                g.fill(10,42,64,45,DARK);
                g.fill(10,42,thumb+1,45,GOLD);
                for(int i=0;i<5;i++)g.fill(11+13*i,46,12+13*i,48,0xffa196ad);
                panel(g,thumb-3,38,7,10,sliding?GOLD:WHITE);
                if(tool==3)field(g,x,y,SECONDARY,"Clear art",false,55);
                else if(tool==5)field(g,x,y,SECONDARY,shape.name()+"...",false,55);
                else{
                    g.fill(5,55,69,70,p.palette[p.paper]);
                    for(int i=0;i<49;i++){
                        int cy=62+Math.round(2*(float)Math.sin(i*.14));
                        int r=size/2;
                        g.fill(13+i,cy-r,14+i,cy+r+1,p.palette[paint]);
                    }
                }
            }else{
                label(g,"Fill mode",6,24,WHITE);
                field(g,x,y,PRIMARY,"Flood",!global,55);
                field(g,x,y,SECONDARY,"Replace",global,55);
            }
            g.fill(5,75,69,76,0xff63586f);
            label(g,"Colors",6,78,GOLD);
            if(tool!=3)colorRow(g,x,y,INK,tool==0?"Text color":"Paint",tool==0?visibleInk(p.ink):p.palette[paint],!paperMode);
            else label(g,"Page only",7,92,WHITE);
            colorRow(g,x,y,PAPER,"Paper color",background(),paperMode);
            for(int i=0;i<15;i++){
                int a=6+i%5*13,b=PALETTE+i/5*12;
                g.fill(a,b,a+11,b+10,p.palette[i+1]);
                if(i+1==slot() || Sidebar.swatch(x,y)==i+1)
                    g.drawBorder(a-1,b-1,13,12,i+1==slot()?GOLD:WHITE);
                if(i+1==slot()){
                    g.fill(a+3,b+3,a+8,b+8,DARK);
                    g.fill(a+4,b+4,a+7,b+7,WHITE);
                }
            }
            String rgb=String.format(Locale.ROOT,"%06X",p.palette[slot()]&0xffffff);
            field(g,x,y,HEX,"#"+(hex==null?rgb:hex+(hex.length()<6?"_":"")),hex!=null,54);
            if(hex==null){
                panel(g,5,APPLY,33,15,MID);
                fit(g,"Wheel",8,APPLY+4,28,WHITE);
                panel(g,42,APPLY,27,15,picking?GOLD:MID);
                fit(g,"Pick",46,APPLY+4,20,picking?DARK:WHITE);
            }
            else if(hex.length()==6)colorRow(g,x,y,APPLY,"Apply",0xff000000|Integer.parseInt(hex,16),true);
            else label(g,"6 digits",9,APPLY+4,WHITE);
            toggle(g,x,y,LINES,"Lines",p.ruled);
            toggle(g,x,y,BOXES,"Checkboxes",p.boxesEnabled());
            panel(g,5,MATCH,64,MATCH_HEIGHT,Sidebar.matchRow(x,y)?0xff615574:MID);
            fit(g,"Match checkbox",9,MATCH+4,56,WHITE);
            fit(g,"color with",9,MATCH+14,56,WHITE);
            fit(g,"text color",9,MATCH+24,39,WHITE);
            switchKnob(g,MATCH+20,p.matchInk);
            g.fill(5,SOUND-14,69,SOUND-13,0xff63586f);
            fit(g,"Page "+(index+1)+"/"+pages.length,6,SOUND-11,61,GOLD);
            toggle(g,x,y,SOUND,"Sound",sounds);
            field(g,x,y,TEMPLATE,"Template...",false,55);
            if(pages.length<edit.limit())field(g,x,y,ADD_PAGE,"+ Add page",false,55);
            else label(g,"Max pages",9,ADD_PAGE+4,0xffaea4bc);
            if(pages.length>1)field(g,x,y,DELETE_PAGE,"Delete page",false,55);
            else label(g,"Last page",9,DELETE_PAGE+4,0xffaea4bc);
            field(g,x,y,LINKS,"Links...",false,55);
            if(fonts){
                g.getMatrices().push();
                g.getMatrices().translate(0,0,10);
                panel(g,4,OPTIONS-1,66,(FONTS.length-1)*STEP+17,DARK);
                for(int i=0;i<FONTS.length;i++)field(g,x,y,OPTIONS+i*STEP,FONTS[i],i==p.font,55);
                g.getMatrices().pop();
            }
        }

        void dock(DrawContext g,int x,int y){

            for(int i=0;i<7;i++){
                int cy=center(i),cx=W+30;
                boolean hover=Math.abs(x-cx)<15 && Math.abs(y-cy)<15;
                float target=tool==i?1: hover?.6f:0;
                scale[i]+=(target-scale[i])*.35f;
                int r=9+Math.round(scale[i]*4);
                panel(g,cx-r,cy-r,r*2,r*2,tool==i?GOLD:hover?0xff78678e:MID);
                g.getMatrices().push();
                g.getMatrices().translate(cx,cy,1);
                float zoom=1.6f+scale[i]*1.15f;
                g.getMatrices().scale(zoom,zoom,1);
                for(int j=0;j<7;j++)for(int k=0;k<7;k++)
                    if((ICONS[i][j]&(64>>k))!=0)g.fill(k-3,j-3,k-2,j-2,tool==i?DARK:WHITE);
                g.getMatrices().pop();
            }
        }
        void select(int r){row=Math.clamp(r,0,ROWS-1);cursor=p.lines[row].length();anchor=position();}
        void check(){if(!p.hasBox(row))return;click();remember();p.checked^=1<<row;}
        void size(int x){sizes[tool]=Sidebar.sizeAt(x);}
        void applyHex(){
            if(hex.length()!=6)return;
            if(applyColor(0xff000000|Integer.parseInt(hex,16)))hex=null;
        }
        boolean applyColor(int rgb){
            int free=p.colorSlot(rgb);
            if(free<0){
                client.player.sendMessage(Text.literal("All 15 colors are in use on this page."),true);
                return false;
            }
            remember();
            p.palette[free]=rgb;
            if(paperMode){p.paper=free;if(p.template==Template.Blueprint)p.template=Template.Grid;}
            else if(tool==0)format(free,-1);
            else paint=free;
            return true;
        }
        void settingClick(int x,int y,int button){
            if(fonts){
                fonts=false;
                for(int i=0;i<FONTS.length;i++)if(Sidebar.row(x,y,OPTIONS+STEP*i)){
                    remember();format(-1,i);return;
                }
                if(Sidebar.row(x,y,PRIMARY))return;
            }
            if(Sidebar.row(x,y,SOUND)){sounds=!sounds;return;}
            if(Sidebar.row(x,y,TEMPLATE)){dialogs.show(Templates);return;}
            if(Sidebar.row(x,y,ADD_PAGE)){addPage();return;}
            if(Sidebar.row(x,y,DELETE_PAGE)){deletePage();return;}
            if(Sidebar.row(x,y,LINKS)){dialogs.show(Links);return;}
            if(Sidebar.row(x,y,APPLY)){
                if(hex!=null)applyHex();
                else if(x<38)dialogs.show(WheelMenu);
                else if(x>=42)picking=!picking;
                return;
            }
            hex=null;
            if(Sidebar.row(x,y,HEX))hex="";
            if(Sidebar.row(x,y,LINES)){remember();p.ruled=!p.ruled;}
            if(Sidebar.row(x,y,BOXES)){remember();p.invertBoxes=!p.invertBoxes;}
            if(Sidebar.matchRow(x,y)){remember();p.matchInk=!p.matchInk;}
            if(Sidebar.row(x,y,PRIMARY)){
                if(hasSize()){sliding=true;size(x);}
                if(tool==0)fonts=true;
                if(tool==6)global=false;
            }
            if(Sidebar.row(x,y,SECONDARY)){
                if(tool==0)dialogs.show(Style);
                if(tool==5)dialogs.show(ShapesMenu);
                if(tool==6)global=true;
                if(tool==3)dialogs.show(Clear);
            }
            if(tool!=3 && Sidebar.row(x,y,INK))paperMode=false;
            if(Sidebar.row(x,y,PAPER))paperMode=true;
            int c=Sidebar.swatch(x,y);
            if(c!=0){
                boolean old=paperMode;
                if(button==1)paperMode=true;
                choose(c);paperMode=old;
            }
        }
        public boolean mouseClicked(double mx,double my,int button){
            int x=(int)mx-left,y=(int)my-top;
            if(dialogs.open()){dialogs.click(x,y);click();return true;}
            if(picking){
                if(x>=0 && x<W && y>=0 && y<H && button==0)sample(x,y);
                else picking=false;
                return true;
            }
            if(pro && x>=arrow() && x<arrow()+14 && Math.abs(y-H/2)<=12){
                click();expanded=!expanded;fonts=false;hex=null;return true;
            }
            if(progress==1 && expanded && x>=X && x<X+WIDTH && y>=Y && y<Y+HEIGHT){
                int local=y-Y;
                if(local<HEADER)return true;
                if(x-X>=69){
                    fonts=false;
                    grab=local-thumbTop(scroll);
                    if(grab<0 || grab>=THUMB){grab=THUMB/2;scroll=scrollAt(local-grab);}
                    return true;
                }
                click();settingClick(x-X,local+scroll,button);return true;
            }
            hex=null;fonts=false;
            if(!pro && x>=W+16 && x<W+30){
                if(y>=H/2-16 && y<H/2-2){addPage();return true;}
                if(y>=H/2+2 && y<H/2+16){deletePage();return true;}
            }
            if(y>=H+8 && y<H+24 && x>=-10 && x<W+8){
                if(x>=106)close();
                else if(x>=76)restore(true);
                else if(x>=47)restore(false);
                else if(x>=4 && x<35)dialogs.show(Templates);
                else go(Math.floorMod(index+(x<4?-1:1),pages.length));
                return true;
            }
            if(expanded && progress==1 && Math.abs(x-W-30)<15){
                for(int i=0;i<7;i++)if(Math.abs(y-center(i))<15){
                    click();scroll=0;wheelOffset=0;tool=i;paperMode=tool==3;return true;
                }
            }
            if(x<0 || y<0 || x>=W || y>=H)return false;
            if(tool==0){
                if(x<11 && p.hasBox(y/16)){select(y/16);check();}
                else{
                    point(x,y);
                    if(!hasShiftDown())anchor=position();
                    selecting=true;
                }
            }else{
                if(p.landscape && (y<38 || y>=137))return true;
                x=artX(x);y=artY(y);
                remember();
                sx=x;sy=y;
                if(tool==6)fill(x,y);
                else {
                    dragging=true;
                    base=p.pixels.clone();
                    draw(x,y);
                }
            }
            return true;
        }
        public boolean mouseReleased(double x,double y,int b){grab=-1;selecting=sliding=dragging=false;dialogs.release();return true;}
        public boolean mouseDragged(double x,double y,int button,double dx,double dy){
            if(dialogs.open()){dialogs.move((int)x-left,(int)y-top);return true;}
            if(grabbing()){scroll=scrollAt((int)y-top-Y-grab);return true;}
            if(sliding){size((int)x-left-X);return true;}
            if(selecting){point((int)x-left,(int)y-top);return true;}
            if(!dragging)return false;
            draw(artX((int)x-left),artY((int)y-top));
            return true;
        }
        int artWidth(){return p.landscape?176:W;}
        int artHeight(){return p.landscape?132:H;}
        int artX(int x){return Math.clamp(p.landscape?x*4/3:x,0,artWidth()-1);}
        int artY(int y){return Math.clamp(p.landscape?(y-38)*4/3:y,0,artHeight()-1);}
        void draw(int x,int y){
            int W=artWidth(),H=artHeight();
            if(tool>=4)System.arraycopy(base,0,p.pixels,0,base.length);
            if(tool==5)shape.paint(sx,sy,x,y,solid,this::line);
            else line(sx,sy,x,y);
            if(tool<4){sx=x;sy=y;}
        }
        void line(int x,int y,int tx,int ty){
            int W=artWidth(),H=artHeight();
            int n=Math.max(1,Math.max(Math.abs(tx-x),Math.abs(ty-y))),r=sizes[tool]/2;
            for(int i=0;i<=n;i++){
                int a=x+Math.round((tx-x)*i/(float)n),b=y+Math.round((ty-y)*i/(float)n);
                for(int u=-r;u<=r;u++)for(int v=-r;v<=r;v++){
                    if(a+u<0 || a+u>=W || b+v<0 || b+v>=H)continue;
                    if(tool==2 && u*u+v*v>r*r)continue;
                    p.pixels[(b+v)*W+a+u]=(byte)(tool==3?0:paint);
                }
            }
        }
        void fill(int x,int y){
            int W=artWidth(),H=artHeight();
            byte old=p.pixels[y*W+x];
            if(old==paint)return;
            if(global){
                for(int i=0;i<p.pixels.length;i++)if(p.pixels[i]==old)p.pixels[i]=(byte)paint;
                return;
            }
            var queue=new ArrayDeque<Integer>();
            queue.add(y*W+x);
            while(!queue.isEmpty()){
                int i=queue.remove();
                if(p.pixels[i]!=old)continue;
                p.pixels[i]=(byte)paint;
                if(i%W!=0)queue.add(i-1);
                if(i%W<W-1)queue.add(i+1);
                if(i>=W)queue.add(i-W);
                if(i<W*(H-1))queue.add(i+W);
            }
        }
        public boolean charTyped(char c,int modifiers){
            if(dialogs.open() || picking)return true;
            if(hex!=null){
                if(hex.length()<6 && Character.digit(c,16)>=0)hex+=Character.toUpperCase(c);
                return true;
            }
            if(tool!=0 || c<32 || c==167 || Character.isSurrogate(c))return false;
            int first=Math.min(anchor,position())/100;
            if(p.lines[first].length()-end(first)+start(first)>=80)return true;
            if(!selected() && measure(row,p.lines[row].length())*textScale(row)>=W-15)return true;
            remember();
            if(selected())eraseSelection();
            if(System.nanoTime()-lastType>75000000L){
                sound(SoundEvents.BLOCK_NOTE_BLOCK_HAT.value(),1.55f,.13f);
                lastType=System.nanoTime();
            }
            p.replace(row,cursor,cursor,String.valueOf(c));
            cursor++;anchor=position();
            return true;
        }
        public boolean keyPressed(int key,int scan,int mods){
            if(dialogs.open() || picking){
                if(key==GLFW_KEY_ESCAPE){dialogs.close();picking=false;}
                return true;
            }
            if(hex!=null){
                if(key==GLFW_KEY_ESCAPE)hex=null;
                else if(key==GLFW_KEY_BACKSPACE && !hex.isEmpty())hex=hex.substring(0,hex.length()-1);
                else if(isPaste(key)){
                    String value=client.keyboard.getClipboard().strip().replaceFirst("^#","");
                    if(value.matches("[a-fA-F0-9]{6}"))hex=value.toUpperCase(Locale.ROOT);
                }else if(key==GLFW_KEY_ENTER || key==GLFW_KEY_KP_ENTER)applyHex();
                return true;
            }
            if(key==GLFW_KEY_ESCAPE && fonts){fonts=false;return true;}
            if(hasControlDown() && (key==GLFW_KEY_Z || key==GLFW_KEY_Y)){
                restore(key==GLFW_KEY_Y || hasShiftDown());return true;
            }
            if(tool!=0)return super.keyPressed(key,scan,mods);
            String s=p.lines[row];
            int oldAnchor=anchor;
            if(selected() && (isCopy(key) || isCut(key))){
                var copy=new StringJoiner("\n");
                for(int r=Math.min(position(),anchor)/100;r<=Math.max(position(),anchor)/100;r++)
                    copy.add(p.lines[r].substring(start(r),end(r)));
                client.keyboard.setClipboard(copy.toString());
                if(isCut(key)){remember();eraseSelection();}
                return true;
            }
            if(hasControlDown() && key==GLFW_KEY_A){
                anchor=0; row=ROWS-1;cursor=p.lines[row].length();return true;
            }
            if(selected() && (key==GLFW_KEY_DELETE || key==GLFW_KEY_BACKSPACE)){
                remember();eraseSelection();return true;
            }
            switch(key){
                case GLFW_KEY_ENTER,GLFW_KEY_KP_ENTER -> {select(row+1);return true;}
                case GLFW_KEY_DOWN -> select(row+1);
                case GLFW_KEY_UP -> select(row-1);
                case GLFW_KEY_LEFT -> cursor=Math.max(0,cursor-1);
                case GLFW_KEY_RIGHT -> cursor=Math.min(s.length(),cursor+1);
                case GLFW_KEY_HOME -> cursor=0;
                case GLFW_KEY_END -> cursor=s.length();
                case GLFW_KEY_BACKSPACE -> {
                    if(cursor>0){remember();p.replace(row,cursor-1,cursor,"");cursor--;}
                    else if(row>0)select(row-1);
                }
                case GLFW_KEY_DELETE -> {
                    if(cursor<s.length()){remember();p.replace(row,cursor,cursor+1,"");}
                }
                default -> {
                    if(isPaste(key)){
                        for(char c:client.keyboard.getClipboard().toCharArray()){
                            if(c=='\n'){if(row==ROWS-1)break;select(row+1);}
                            else charTyped(c,0);
                        }
                    } else return super.keyPressed(key,scan,mods);
                }
            }
            anchor=hasShiftDown() && key!=GLFW_KEY_BACKSPACE && key!=GLFW_KEY_DELETE?oldAnchor:position();
            return true;
        }
    }
}
