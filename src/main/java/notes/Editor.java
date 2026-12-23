package notes;

import java.io.IOException;
import java.util.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import static notes.Page.*;
import static org.lwjgl.glfw.GLFW.*;

public class Editor implements ClientModInitializer {
    public void onInitializeClient(){
        ClientPlayNetworking.registerGlobalReceiver(Notes.Edit.ID,(edit,ctx)->{
            try {ctx.client().setScreen(new Book(edit));}
            catch(IOException e){ctx.player().sendMessage(Text.literal("Cannot read this note."),false);}
        });
    }

    static class Book extends Screen {
        static final int DARK=0xff241e32,MID=0xff4b425c,GOLD=0xffffca59,WHITE=0xfffff6dc;
        static final String[] TOOLS={"Text","Pencil","Brush","Eraser","Line","Box","Fill"};
        static final String[] FONTS={"Regular","Bold","Italic","Uniform"};
        static final int[][] ICONS={
            {127,73,8,8,8,8,28},{3,7,14,28,56,112,96},{3,6,12,24,112,112,96},
            {12,30,63,126,60,24,127},{1,2,4,8,16,32,64},{127,65,65,65,65,65,127},
            {16,40,68,126,61,25,11}};
        final Notes.Edit edit;
        final boolean pro;
        Page[] pages;
        Page p;
        int left,top,index,row,cursor,tool,paint=3,sx,sy;
        int[] sizes={1,1,5,7,1,1,1};
        boolean settings,tools,fonts,sliding,paperMode;
        String hex;
        static final int GAP=30;
        static int center(int i){return H/2+(i-3)*GAP;}
        boolean dragging,solid,global;
        byte[] base;
        ArrayDeque<byte[]> undo=new ArrayDeque<>();
        float[] scale=new float[7];
        Book(Notes.Edit edit) throws IOException {
            super(Text.literal(edit.advanced()?"Advanced Noteblock":"Noteblock"));
            this.edit=edit;
            pro=edit.advanced();
            pages=Page.decode(edit.data(),pro);
            p=pages[0];
        }
        protected void init(){left=(width-W)/2+(pro?15:0);top=(height-H)/2;}
        public boolean shouldPause(){return false;}
        public void close(){
            try {
                byte[] data=Page.encode(pages);
                if(!Arrays.equals(data,edit.data())) ClientPlayNetworking.send(new Notes.Edit(edit.token(),pro,data));
            } catch(IOException e){throw new IllegalStateException(e);}
            super.close();
        }
        void remember(){
            try {undo.push(Page.encode(pages));if(undo.size()>32) undo.removeLast();}
            catch(IOException e){throw new IllegalStateException(e);}
        }
        void revert(){
            if(undo.isEmpty())return;
            try {pages=Page.decode(undo.pop(),true);p=pages[index];select(row);}
            catch(IOException e){throw new IllegalStateException(e);}
        }
        Text styled(String s){
            var t=Text.literal(s);
            if(p.font==3)t.styled(style->style.withFont(net.minecraft.util.Identifier.ofVanilla("uniform")));
            else if(p.font!=0)t.formatted(p.font==1?Formatting.BOLD:Formatting.ITALIC);
            return t;
        }
        int measure(String s){return textRenderer.getWidth(styled(s));}
        void label(DrawContext g,String s,int x,int y,int c){g.drawText(textRenderer,s,x,y,c,false);}
        void panel(DrawContext g,int x,int y,int w,int h,int color){
            g.fill(x-1,y-1,x+w+1,y+h+2,DARK);
            g.fill(x,y,x+w,y+h,color);
            g.fill(x,y,x+w,y+1,0x44ffffff);
        }
        void button(DrawContext g,int y,String s){
            panel(g,-81,y,60,14,MID);
            label(g,s,-51-textRenderer.getWidth(s)/2,y+3,WHITE);
        }
        public void render(DrawContext g,int mx,int my,float delta){
            int x=mx-left,y=my-top;
            g.fill(0,0,width,height,0x880e0920);
            g.getMatrices().push();
            g.getMatrices().translate(left,top,0);
            clipboard(g);
            int contrast=(p.palette[p.paper]&255)+(p.palette[p.paper]>>8&255)*2+(p.palette[p.paper]>>16&255)>540?DARK:WHITE;
            for(int i=0;i<ROWS;i++){
                int yy=i*12;
                if(p.ruled)g.fill(0,yy+11,W,yy+12,(contrast&0xffffff)|0x30000000);
                if(tool==0 || (p.checked&(1<<i))!=0){
                    g.drawBorder(1,yy+2,8,8,contrast);
                    if((p.checked&(1<<i))!=0){
                        for(int k=0;k<3;k++)g.fill(2+k,yy+5+k,4+k,yy+7+k,0xff289c53);
                        for(int k=0;k<6;k++)g.fill(4+k,yy+7-k,6+k,yy+9-k,0xff289c53);
                    }
                }
            }
            for(int i=0;i<p.pixels.length;){
                int a=i++,color=p.pixels[a];
                if(color==0)continue;
                while(i%W!=0 && p.pixels[i]==color)i++;
                g.fill(a%W,a/W,a%W+i-a,a/W+1,p.palette[color]);
            }
            for(int i=0;i<ROWS;i++){
                g.drawText(textRenderer,styled(p.lines[i]),13,i*12+2,p.palette[p.ink],false);
            }
            if(tool==0 && System.currentTimeMillis()%1000<600){
                int cx=13+measure(p.lines[row].substring(0,cursor));
                g.fill(cx,row*12+1,cx+1,row*12+11,contrast);
            }
            if(pro) dock(g,x,y);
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
            g.fill(-5,-17,W+5,H+4,p.palette[p.paper]);
            for(int k=0;k<8;k++)g.fill(W+4-k,H-4+k,W+5,H-3+k,0xffd5ba8e);
            // Raised metal jaw and loop.
            int metal=pro?0xffdb9f43:0xffa9afb9;
            int shine=pro?0xffffe296:0xffeef3ff;
            panel(g,41,-21,94,12,metal);
            g.fill(42,-12,134,-10,shine);
            panel(g,78,-35,20,16,metal);
            g.fill(80,-34,96,-32,shine);
            g.fill(83,-31,93,-24,DARK);
            g.fill(84,-30,92,-25,0xff68411f);
            g.fill(79,-21,97,-17,metal);
            label(g,"<",3,H+12,WHITE);
            label(g,"Page "+(index+1)+" / "+COUNT,17,H+12,WHITE);
            label(g,">",79,H+12,WHITE);
            label(g,"Undo",103,H+12,WHITE);
            label(g,"Done",146,H+12,GOLD);
            if(pro){
                panel(g,-8,-21,16,14,MID);
                panel(g,W-8,-21,16,14,MID);
                label(g,settings?">":"<",-3,-18,GOLD);
                label(g,tools?"<":">",W-3,-18,GOLD);
            }
        }

        int slot(){return paperMode?p.paper:tool==0?p.ink:paint;}
        boolean hasSize(){return tool>=1 && tool<=5;}
        void settingsPanel(DrawContext g,int x,int y){
            panel(g,-84,-28,67,190,DARK);
            label(g,"Settings",-78,-22,GOLD);
            button(g,-8,p.ruled?"Lines: On":"Lines: Off");
            label(g,TOOLS[tool],-78,12,WHITE);
            if(hasSize()){
                label(g,"Size "+sizes[tool],-78,25,WHITE);
                g.fill(-77,40,-24,43,MID);
                int thumb=-77+(sizes[tool]-1)*52/8;
                g.fill(-77,40,thumb,43,GOLD);
                panel(g,thumb-2,37,5,9,WHITE);
            }
            if(tool==0){
                label(g,"Font",-78,25,WHITE);
                button(g,36,FONTS[p.font]+" v");
                button(g,54,(p.checked&(1<<row))==0?"Check":"Uncheck");
            }
            if(tool==6)button(g,36,global?"Replace":"Flood");
            if(tool==5)button(g,54,solid?"Solid":"Outline");
            if(tool==3)button(g,54,"Clear art");
            label(g,"Paper",-80,75,paperMode?GOLD:WHITE);
            label(g,tool==0?"Ink":"Paint",-48,75,paperMode?WHITE:GOLD);
            for(int i=0;i<15;i++){
                int ax=-80+i%5*12,ay=89+i/5*12;
                g.fill(ax,ay,ax+10,ay+10,p.palette[i+1]);
                if(i+1==slot())g.drawBorder(ax-1,ay-1,12,12,GOLD);
            }
            String rgb=String.format(Locale.ROOT,"%06X",p.palette[slot()]&0xffffff);
            button(g,128,"#"+(hex==null?rgb:hex+(hex.length()<6?"_":"")));
            label(g,hex==null?"Edit slot":hex.length()==6?"Apply":"6 digits",-77,148,GOLD);
            if(hex!=null && hex.length()==6)
                g.fill(-34,147,-23,157,0xff000000|Integer.parseInt(hex,16));
            if(fonts){
                g.getMatrices().push();
                g.getMatrices().translate(0,0,10);
                panel(g,-82,51,63,58,DARK);
                for(int i=0;i<FONTS.length;i++){
                    int yy=52+14*i;
                    boolean fits=fits(i);
                    if(y>=yy && y<yy+14 && x>=-81 && x< -20)g.fill(-81,yy,-20,yy+14,MID);
                    label(g,FONTS[i],-78,yy+3,!fits?0xff89848d:i==p.font?GOLD:WHITE);
                }
                g.getMatrices().pop();
            }
        }

        void dock(DrawContext g,int x,int y){
            if(settings)settingsPanel(g,x,y);
            if(!tools)return;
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
                if(hover){
                    int w=textRenderer.getWidth(TOOLS[i]);
                    panel(g,W-w-4,cy-7,w+6,13,DARK);
                    label(g,TOOLS[i],W-w-1,cy-4,WHITE);
                }
            }
        }
        void select(int r){row=Math.clamp(r,0,ROWS-1);cursor=p.lines[row].length();}
        void check(){remember();p.checked^=1<<row;}
        boolean fits(int font){
            int old=p.font;
            p.font=font;
            boolean ok=Arrays.stream(p.lines).allMatch(s->measure(s)<=W-15);
            p.font=old;
            return ok;
        }
        void size(int x){sizes[tool]=1+2*Math.round(Math.clamp(x+77,0,52)/13f);}
        void applyHex(){
            if(hex.length()!=6)return;
            remember();
            p.palette[slot()]=0xff000000|Integer.parseInt(hex,16);
            hex=null;
        }
        void settingClick(int x,int y,int button){
            if(y>=-8 && y<6){remember();p.ruled=!p.ruled;}
            if(hasSize() && y>=34 && y<50){sliding=true;size(x);}
            if(y>=36 && y<50){
                if(tool==0)fonts=!fonts;
                if(tool==6)global=!global;
            }
            if(y>=54 && y<68){
                if(tool==0)check();
                if(tool==5)solid=!solid;
                if(tool==3){remember();Arrays.fill(p.pixels,(byte)0);}
            }
            if(y>=71 && y<87)paperMode=x< -49;
            if(y>=89 && y<125 && x>=-80 && x< -20){
                int c=1+(x+80)/12+5*((y-89)/12);
                if(paperMode || button==1){remember();p.paper=c;}
                else if(tool==0){remember();p.ink=c;}
                else paint=c;
            }
            if(y>=128 && y<160)hex="";
        }
        public boolean mouseClicked(double mx,double my,int button){
            int x=(int)mx-left,y=(int)my-top;
            boolean inside=settings && x>=-84 && x< -17;
            if(hex!=null){
                if(inside && y>=145 && y<160){applyHex();return true;}
                if(inside && y>=128 && y<143){hex="";return true;}
                hex=null;
            }
            if(fonts){
                fonts=false;
                if(inside && y>=52 && y<108){
                    int f=(y-52)/14;
                    if(fits(f)){remember();p.font=f;}
                    return true;
                }
                if(inside && y>=36 && y<50)return true;
            }
            if(pro && y>=-22 && y< -6){
                if(Math.abs(x)<=9){settings=!settings;return true;}
                if(Math.abs(x-W)<=9){tools=!tools;return true;}
            }
            if(y>=H+8 && y<H+24 && x>=-4 && x<W+4){
                if(x>=142){close();return true;}
                if(x>=98 && x<133){revert();return true;}
                if(x<15 || (x>=71 && x<94)){
                    index=Math.floorMod(index+(x<15?-1:1),COUNT);
                    p=pages[index];select(0);
                }
                return true;
            }
            if(tools && Math.abs(x-W-30)<15){
                for(int i=0;i<7;i++)if(Math.abs(y-center(i))<15){
                    tool=i;paperMode=false;return true;
                }
            }
            if(inside){settingClick(x,y,button);return true;}
            if(x<0 || y<0 || x>=W || y>=H)return false;
            if(tool==0){
                select(y/12);
                if(x<11) check();
                else while(cursor>0 && measure(p.lines[row].substring(0,cursor))>x-11)cursor--;
            }else{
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
        public boolean mouseReleased(double x,double y,int b){sliding=dragging=false;return true;}
        public boolean mouseDragged(double x,double y,int button,double dx,double dy){
            if(sliding){size((int)x-left);return true;}
            if(!dragging)return false;
            draw(Math.clamp((int)x-left,0,W-1),Math.clamp((int)y-top,0,H-1));
            return true;
        }
        void draw(int x,int y){
            if(tool>=4)System.arraycopy(base,0,p.pixels,0,base.length);
            if(tool==5){
                if(solid){
                    for(int j=Math.min(sy,y);j<=Math.max(sy,y);j++)
                        Arrays.fill(p.pixels,j*W+Math.min(sx,x),j*W+Math.max(sx,x)+1,(byte)paint);
                }else{
                    line(sx,sy,x,sy);line(x,sy,x,y);line(x,y,sx,y);line(sx,y,sx,sy);
                }
            }else line(sx,sy,x,y);
            if(tool<4){sx=x;sy=y;}
        }
        void line(int x,int y,int tx,int ty){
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
            if(hex!=null){
                if(hex.length()<6 && Character.digit(c,16)>=0)hex+=Character.toUpperCase(c);
                return true;
            }
            if(tool!=0 || c<32 || c==167 || Character.isSurrogate(c))return false;
            String s=p.lines[row];
            String next=s.substring(0,cursor)+c+s.substring(cursor);
            if(next.length()<=80 && measure(next)<=W-15){
                remember();p.lines[row]=next;cursor++;
            }
            return true;
        }
        public boolean keyPressed(int key,int scan,int mods){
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
            if(hasControlDown() && key==GLFW_KEY_Z){revert();return true;}
            if(tool!=0)return super.keyPressed(key,scan,mods);
            String s=p.lines[row];
            switch(key){
                case GLFW_KEY_ENTER,GLFW_KEY_KP_ENTER,GLFW_KEY_DOWN -> select(row+1);
                case GLFW_KEY_UP -> select(row-1);
                case GLFW_KEY_LEFT -> cursor=Math.max(0,cursor-1);
                case GLFW_KEY_RIGHT -> cursor=Math.min(s.length(),cursor+1);
                case GLFW_KEY_HOME -> cursor=0;
                case GLFW_KEY_END -> cursor=s.length();
                case GLFW_KEY_BACKSPACE -> {
                    if(cursor>0){remember();p.lines[row]=s.substring(0,cursor-1)+s.substring(cursor);cursor--;}
                    else if(row>0)select(row-1);
                }
                case GLFW_KEY_DELETE -> {
                    if(cursor<s.length()){remember();p.lines[row]=s.substring(0,cursor)+s.substring(cursor+1);}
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
            return true;
        }
    }
}
