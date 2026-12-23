package notes;

/** Pixel positions relative to the upper left corner of the sliding panel. */
final class Sidebar {
    static final int X=-90,Y=-25,WIDTH=74,HEIGHT=227;
    static final int PRIMARY=36,SECONDARY=55,OPTIONS=52,INK=89,PAPER=107,
        PALETTE=127,HEX=166,APPLY=184,LINES=206;
    static final int HEADER=21,SOUND=239,TEMPLATE=257,ADD_PAGE=274,DELETE_PAGE=291;
    static final int MAX_SCROLL=DELETE_PAGE+21-HEIGHT,TRACK=HEIGHT-HEADER-4;
    static final int THUMB=TRACK*TRACK/(TRACK+MAX_SCROLL);
    static int thumbTop(int scroll){return HEADER+2+scroll*(TRACK-THUMB)/MAX_SCROLL;}
    static int scrollAt(int thumb){
        return Math.clamp(Math.round((thumb-HEADER-2)*MAX_SCROLL/(float)(TRACK-THUMB)),0,MAX_SCROLL);
    }
    static boolean row(int x,int y,int top){
        return x>=5 && x<69 && y>=top && y<top+15;
    }
    static int swatch(int x,int y){
        int u=x-6,v=y-PALETTE;
        if(u<0 || u>=65 || v<0 || v>=36 || u%13>=11 || v%12>=10)return 0;
        return 1+u/13+5*(v/12);
    }
    static int sizeAt(int x){
        return 1+2*Math.round(Math.clamp(x-11,0,52)/13f);
    }
}
