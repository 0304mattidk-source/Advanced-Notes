package notes;

import java.awt.Color;

final class Wheel {
    static final int R=45;
    float hue,saturation,value;
    void reset(int rgb){
        float[] hsv=Color.RGBtoHSB(rgb>>16&255,rgb>>8&255,rgb&255,null);
        hue=hsv[0];saturation=hsv[1];value=hsv[2];
    }
    int color(){return Color.HSBtoRGB(hue,saturation,value);}
    void pick(int dx,int dy){
        hue=(float)(Math.atan2(dy,dx)/(Math.PI*2));
        saturation=(float)Math.min(1,Math.hypot(dx,dy)/R);
    }
    int x(){return Math.round((float)Math.cos(hue*2*Math.PI)*saturation*R);}
    int y(){return Math.round((float)Math.sin(hue*2*Math.PI)*saturation*R);}
}
