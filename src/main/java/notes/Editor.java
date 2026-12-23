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
        static final int[] COLORS={0,0xff29243b,0xff88533f,0xffd84052,0xffef8039,0xffffcb49,
            0xff70ba52,0xff157e70,0xff52cdda,0xff4272cb,0xff844bba,0xffed86ac,0xffb1c2d5,
            0xffd8f6ea,0xfffff0cc,0xffffffff};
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
        protected void init(){left=(width-W)/2+(pro?12:0);top=(height-H)/2;}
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
            panel(g,-73,y,60,14,MID);
            label(g,s,-43-textRenderer.getWidth(s)/2,y+3,WHITE);
        }
        public void render(DrawContext g,int mx,int my,float delta){
            int x=mx-left,y=my-top;
            g.fill(0,0,width,height,0x880e0920);
            g.getMatrices().push();
            g.getMatrices().translate(left,top,0);
            panel(g,-8,-24,W+16,H+48,pro?0xff594475:0xff925737);
            panel(g,-3,-3,W+6,H+6,COLORS[p.paper]);
            label(g,title.getString(),1,-18,WHITE);
            label(g,"Undo",W-27,-18,GOLD);
            label(g,"<",4,H+9,WHITE);
            label(g,(index+1)+" / "+COUNT,21,H+9,WHITE);
            label(g,">",55,H+9,WHITE);
            label(g,"Done",W-27,H+9,GOLD);
            int contrast=(COLORS[p.paper]&255)+(COLORS[p.paper]>>8&255)*2+(COLORS[p.paper]>>16&255)>540?DARK:WHITE;
            for(int i=0;i<ROWS;i++){
                int yy=i*12;
                if(p.ruled)g.fill(0,yy+11,W,yy+12,(contrast&0xffffff)|0x30000000);
                if(tool==0 || (p.checked&(1<<i))!=0){
                    g.drawBorder(1,yy+2,8,8,contrast);
                    if((p.checked&(1<<i))!=0)g.fill(3,yy+4,7,yy+8,contrast);
                }
            }
            for(int i=0;i<p.pixels.length;){
                int a=i++,color=p.pixels[a];
                if(color==0)continue;
                while(i%W!=0 && p.pixels[i]==color)i++;
                g.fill(a%W,a/W,a%W+i-a,a/W+1,COLORS[color]);
            }
            for(int i=0;i<ROWS;i++){
                g.drawText(textRenderer,styled(p.lines[i]),13,i*12+2,COLORS[p.ink],false);
            }
            if(tool==0 && System.currentTimeMillis()%1000<600){
                int cx=13+measure(p.lines[row].substring(0,cursor));
                g.fill(cx,row*12+1,cx+1,row*12+11,contrast);
            }
            if(pro) dock(g,x,y);
            g.getMatrices().pop();
        }

        void dock(DrawContext g,int x,int y){
            panel(g,-77,-24,68,H+48,DARK);
            label(g,"Paper",-72,-18,WHITE);
            g.fill(-27,-19,-15,-9,COLORS[p.paper]);
            button(g,-4,p.ruled?"Lines: On":"Lines: Off");
            label(g,TOOLS[tool],-72,17,GOLD);
            button(g,31,switch(tool){
                case 0 -> FONTS[p.font];
                case 6 -> global?"Replace":"Flood";
                default -> "Size: "+sizes[tool];
            });
            if(tool==5)button(g,49,solid?"Solid":"Outline");
            else if(tool==0)button(g,49,(p.checked&(1<<row))==0?"Check":"Uncheck");
            else if(tool==3)button(g,49,"Clear art");
            label(g,tool==0?"Text ink":"Paint",-72,73,WHITE);
            for(int i=0;i<15;i++){
                int ax=-72+i%5*12,ay=87+i/5*13;
                g.fill(ax,ay,ax+10,ay+10,COLORS[i+1]);
                if(i+1==(tool==0?p.ink:paint))g.drawBorder(ax-1,ay-1,12,12,GOLD);
            }
            label(g,"Page "+(index+1),-70,138,WHITE);
            for(int i=0;i<7;i++){
                int cy=-6+i*24,cx=W+27;
                boolean hover=Math.abs(x-cx)<15 && Math.abs(y-cy)<12;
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
        void change(int y,int direction){
            if(y< -6){remember();p.paper=1+Math.floorMod(p.paper-1+direction,15);}
            else if(y>=-4 && y<10){remember();p.ruled=!p.ruled;}
            else if(y>=31 && y<45){
                if(tool==0){
                    remember();
                    int old=p.font;
                    do {p.font=Math.floorMod(p.font+direction,FONTS.length);}
                    while(p.font!=old && Arrays.stream(p.lines).anyMatch(s->measure(s)>W-15));
                }else if(tool==6)global=!global;
                else sizes[tool]=1+Math.floorMod(sizes[tool]-1+direction*2,10);
            }else if(y>=49 && y<63){
                if(tool==0)check();
                if(tool==5)solid=!solid;
                if(tool==3){remember();Arrays.fill(p.pixels,(byte)0);}
            }
        }
        public boolean mouseClicked(double mx,double my,int button){
            int x=(int)mx-left,y=(int)my-top;
            if(y>=H+5 && y<H+23 && x>=0 && x<W){
                if(x>=W-32){close();return true;}
                if(x<16 || (x>=48 && x<70)){
                    index=Math.floorMod(index+(x<16?-1:1),COUNT);
                    p=pages[index];select(0);
                }
                return true;
            }
            if(y>=-24 && y< -5 && x>=W-32 && x<W){revert();return true;}
            if(pro && x>=W+12 && x<W+42 && y>=-18 && y<150){
                tool=(y+18)/24;return true;
            }
            if(pro && x>=-74 && x< -13 && y>=-22){
                if(y>=87 && y<126 && x>=-72){
                    int c=1+(x+72)/12+5*((y-87)/13);
                    if(button==1){remember();p.paper=c;}
                    else if(tool==0){remember();p.ink=c;}
                    else paint=c;
                }else change(y,button==1?-1:1);
                return true;
            }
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
        public boolean mouseReleased(double x,double y,int b){dragging=false;return true;}
        public boolean mouseDragged(double x,double y,int button,double dx,double dy){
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
            if(tool!=0 || c<32 || c==167 || Character.isSurrogate(c))return false;
            String s=p.lines[row];
            String next=s.substring(0,cursor)+c+s.substring(cursor);
            if(next.length()<=80 && measure(next)<=W-15){
                remember();p.lines[row]=next;cursor++;
            }
            return true;
        }
        public boolean keyPressed(int key,int scan,int mods){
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
