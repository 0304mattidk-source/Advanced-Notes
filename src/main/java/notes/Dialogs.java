package notes;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Locale;
import net.minecraft.client.gui.DrawContext;
import static notes.Editor.Book.*;
import static notes.Page.*;

final class Dialogs {
    enum Mode { Templates, Style, ShapesMenu, WheelMenu, Clear, Links }
    private enum Profile {
        Modrinth("https://modrinth.com/user/0304m",0xff46d573),
        GitHub("https://github.com/0304mattidk-source",0xff000000),
        CurseForge("https://www.curseforge.com/members/0304m/projects",0xfff16436);

        final String url;
        final int color;
        final net.minecraft.util.Identifier icon;
        Profile(String url,int color){
            this.url=url;
            this.color=color;
            icon=Notes.id("textures/gui/"+name().toLowerCase(Locale.ROOT)+".png");
        }
        int top(){return 29+38*ordinal();}
        boolean hit(int x,int y){return x>=10 && x<122 && y>=top() && y<top()+30;}
    }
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
            case Templates -> {
                for(var t:Template.values())add(21+16*t.ordinal(),t.name(),p.template==t,()->{
                    b.remember();p.template=t;p.invertBoxes=false;p.ruled=t==Template.Default || t==Template.Lined || t==Template.Shopping;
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
                if(p.hasBox(b.row))add(95,"Checked",p.isChecked(b.row),()->{b.check();layout();});
            }
            case ShapesMenu -> {
                for(Shapes s:Shapes.values())add(25+s.ordinal()*22,s.name(),s==b.shape,()->{b.shape=s;layout();});
                if(b.shape!=Shapes.Arrow)add(113,b.solid?"Solid":"Outline",b.solid,()->{b.solid=!b.solid;layout();});
            }
            case Clear -> add(95,"Clear drawing",false,()->{
                b.remember();
                java.util.Arrays.fill(p.pixels,(byte)0);p.landscape=false;
                close();
            });
            case WheelMenu -> choices.add(new Choice(10,153,53,"Apply",true,()->{
                if(b.applyColor(wheel.color()))close();
            }));
        }
        boolean cancel=mode==Mode.Clear || mode==Mode.WheelMenu;
        choices.add(new Choice(69,153,53,cancel?"Cancel":"Back",false,()->{
            close();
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
            case ShapesMenu -> "Shapes";
            case Style -> "Text style";
            case Templates -> "Page template";
            case Clear -> "Confirm deletion";
            case WheelMenu -> "Color wheel";
            case Links -> "Links";
        };
        b.fit(g,title,10,9,112,GOLD);
        if(mode==Mode.Links)for(Profile profile:Profile.values()){
            int top=profile.top();
            b.panel(g,10,top,112,30,profile==Profile.GitHub?0xffeeeaf3:0xff25222f);
            if(profile.hit(x,y))g.drawBorder(10,top,112,30,GOLD);
            com.mojang.blaze3d.systems.RenderSystem.enableBlend();
            g.drawTexture(profile.icon,16,top+5,20,20,0f,0f,64,64,64,64);
            com.mojang.blaze3d.systems.RenderSystem.disableBlend();
            b.fit(g,profile.name(),43,top+11,74,profile.color);
        }
        if(mode==Mode.Clear){
            b.fit(g,"Erase all strokes?",10,43,112,WHITE);
            b.fit(g,"Text will stay.",10,59,112,WHITE);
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
        if(mode==Mode.Links)for(Profile profile:Profile.values())if(profile.hit(x,y)){
            net.minecraft.client.gui.screen.ConfirmLinkScreen.open(b,profile.url,false);
            return;
        }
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
