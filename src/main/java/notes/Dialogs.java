package notes;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Locale;
import net.minecraft.client.gui.DrawContext;
import static notes.Editor.Book.*;
import static notes.Page.*;

final class Dialogs {
    enum Mode { Pages, Templates, Style, ShapesMenu, WheelMenu, Delete, Clear }
    private final Editor.Book b;
    private Mode mode;
    private final Wheel wheel=new Wheel();
    private int drag;
    private final ArrayList<Choice> choices=new ArrayList<>();
    private record Choice(int x,int y,int width,String label,boolean active,Runnable action){
        boolean hit(int mx,int my){return mx>=x && mx<x+width && my>=y && my<y+14;}
    }
    Dialogs(Editor.Book book){b=book;}
    boolean open(){return mode!=null;}
    void close(){mode=null;drag=0;choices.clear();}
    void show(Mode next){
        close();mode=next;
        b.hex=null;b.fonts=false;b.picking=false;b.dragging=b.sliding=b.selecting=false;
        if(next==Mode.WheelMenu)wheel.reset(b.p.palette[b.slot()]);
        layout();
    }
    private void add(int y,String label,boolean active,Runnable action){
        choices.add(new Choice(10,y,112,label,active,action));
    }
    private void layout(){
        choices.clear();
        Page p=b.p;
        switch(mode){
            case Pages -> {
                if(b.pages.length<MAX)add(29,"Add page after",false,()->{
                    b.remember();b.pages=Page.insert(b.pages,b.index+1);b.go(b.index+1);close();
                });
                add(49,"Template: "+p.template,false,()->show(Mode.Templates));
                add(69,b.sounds?"Sounds: on":"Sounds: off",b.sounds,()->{b.sounds=!b.sounds;layout();});
                if(b.pages.length>1)add(89,"Delete this page",false,()->show(Mode.Delete));
                if(b.history.available(false))add(109,"Undo",false,()->{close();b.restore(false);});
                if(b.history.available(true))add(129,"Redo",false,()->{close();b.restore(true);});
            }
            case Templates -> {
                for(var t:Template.values())add(21+16*t.ordinal(),t.name(),p.template==t,()->{
                    b.remember();p.template=t;p.ruled=t==Template.Default || t==Template.Lined || t==Template.Shopping;
                    close();
                });
            }
            case Style -> {
                add(29,"Underline",p.underline,()->{
                    b.remember();p.underline=!p.underline;
                    for(int r=0;r<ROWS;r++)for(int i=b.start(r);i<b.end(r);i++)
                        p.styles[r][i]=(byte)((p.styles[r][i]&63)|(p.underline?64:0));
                    layout();
                });
                add(51,"Size: "+new String[]{"Normal","Small","Large"}[p.size[b.row]],false,()->changeRows(p.size));
                add(73,"Align: "+new String[]{"Left","Center","Right"}[p.alignment[b.row]],false,()->changeRows(p.alignment));
                add(95,"Checked",(p.checked&(1<<b.row))!=0,()->{b.check();layout();});
            }
            case ShapesMenu -> {
                for(Shapes s:Shapes.values())add(25+s.ordinal()*21,s.name(),s==b.shape,()->{b.shape=s;layout();});
                if(b.shape!=Shapes.Arrow)add(116,b.solid?"Solid":"Outline",b.solid,()->{b.solid=!b.solid;layout();});
            }
            case Delete,Clear -> add(95,mode==Mode.Delete?"Delete page":"Clear drawing",false,()->{
                b.remember();
                if(mode==Mode.Delete){
                    b.pages=Page.remove(b.pages,b.index);b.go(Math.min(b.index,b.pages.length-1));
                }else{java.util.Arrays.fill(p.pixels,(byte)0);p.landscape=false;}
                close();
            });
            case WheelMenu -> choices.add(new Choice(10,153,53,"Apply",true,()->{
                if(b.applyColor(wheel.color()))close();
            }));
        }
        boolean cancel=mode==Mode.Clear || mode==Mode.Delete || mode==Mode.WheelMenu;
        choices.add(new Choice(69,153,53,cancel?"Cancel":"Back",false,()->{
            if(mode==Mode.Templates)show(Mode.Pages);else close();
        }));
    }
    private void changeRows(byte[] values){
        b.remember();
        byte next=(byte)((values[b.row]+1)%3);
        for(int r=Math.min(b.anchor/100,b.row);r<=Math.max(b.anchor/100,b.row);r++)values[r]=next;
        layout();
    }
    void render(DrawContext g,int x,int y){
        if(!open())return;
        g.getMatrices().push();
        g.getMatrices().translate(0,0,50);
        b.panel(g,2,2,128,172,DARK);
        String title=switch(mode){
            case Pages -> "Page "+(b.index+1)+" of "+b.pages.length;
            case ShapesMenu -> "Shapes";
            case Style -> "Text style";
            case Templates -> "Page template";
            case Delete,Clear -> "Confirm deletion";
            case WheelMenu -> "Color wheel";
        };
        b.fit(g,title,10,9,112,GOLD);
        if(mode==Mode.Delete || mode==Mode.Clear){
            b.fit(g,mode==Mode.Delete?"Delete page "+(b.index+1)+"?":"Erase all strokes?",10,43,112,WHITE);
            b.fit(g,mode==Mode.Delete?"Includes all artwork.":"Text will stay.",10,59,112,WHITE);
        }
        if(mode==Mode.WheelMenu)renderWheel(g);
        for(Choice c:choices){
            int col=c.active?GOLD:c.hit(x,y)?0xff78688e:MID;
            b.panel(g,c.x,c.y,c.width,14,col);
            b.fit(g,c.label,c.x+4,c.y+3,c.width-8,c.active?DARK:WHITE);
        }
        g.getMatrices().pop();
    }
    private void renderWheel(DrawContext g){
        for(int y=-44;y<=44;y+=2)for(int x=-44;x<=44;x+=2){
            double radius=Math.hypot(x,y);
            if(radius>Wheel.R)continue;
            int color=Color.HSBtoRGB((float)(Math.atan2(y,x)/(2*Math.PI)),(float)radius/Wheel.R,1f);
            g.fill(65+x,66+y,67+x,68+y,color);
        }
        int a=66+wheel.x(),c=67+wheel.y();
        g.drawBorder(a-3,c-3,7,7,DARK);g.drawBorder(a-2,c-2,5,5,WHITE);
        for(int i=0;i<=100;i++)g.fill(16+i,119,17+i,127,Color.HSBtoRGB(wheel.hue,wheel.saturation,i/100f));
        g.drawBorder(14+Math.round(wheel.value*100),117,5,12,WHITE);
        g.fill(16,134,40,146,wheel.color());
        b.label(g,String.format(Locale.ROOT,"#%06X",wheel.color()&0xffffff),48,136,WHITE);
    }
    void click(int x,int y){
        if(mode==Mode.WheelMenu){
            if(Math.hypot(x-66,y-67)<=46)drag=1;
            else if(y>=116 && y<=130 && x>=13 && x<=119)drag=2;
            if(drag!=0){move(x,y);return;}
        }
        for(Choice c:choices)if(c.hit(x,y)){c.action.run();return;}
    }
    void move(int x,int y){
        if(drag==1)wheel.pick(x-66,y-67);
        if(drag==2)wheel.value=Math.clamp((x-16)/100f,0f,1f);
    }
    void release(){drag=0;}
}
