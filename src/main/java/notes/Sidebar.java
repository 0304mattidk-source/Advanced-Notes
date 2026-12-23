package notes;

/** Pixel positions relative to the upper left corner of the sliding panel. */
final class Sidebar {
    static final int X=-90,Y=-25,WIDTH=74,HEIGHT=227;
    static final int STEP=19,PRIMARY=36,SECONDARY=PRIMARY+STEP,OPTIONS=SECONDARY,INK=89,PAPER=INK+STEP,
        PALETTE=131,HEX=170,APPLY=HEX+STEP,LINES=APPLY+STEP;
    static final int BOXES=LINES+STEP,MATCH=BOXES+STEP,MATCH_HEIGHT=35;
    static final int HEADER=21,SOUND=MATCH+MATCH_HEIGHT+16,TEMPLATE=SOUND+STEP,ADD_PAGE=TEMPLATE+STEP,DELETE_PAGE=ADD_PAGE+STEP,LINKS=DELETE_PAGE+STEP;
    static final int MAX_SCROLL=LINKS+21-HEIGHT,TRACK=HEIGHT-HEADER-4;
    static final int THUMB=TRACK*TRACK/(TRACK+MAX_SCROLL);
    static int thumbTop(int scroll){return HEADER+2+Math.round(scroll*(TRACK-THUMB)/(float)MAX_SCROLL);}
    static int scrollAt(int thumb){
        return Math.clamp(Math.round((thumb-HEADER-2)*MAX_SCROLL/(float)(TRACK-THUMB)),0,MAX_SCROLL);
    }
    static boolean row(int x,int y,int top){
        return x>=5 && x<69 && y>=top && y<top+15;
    }
    static boolean matchRow(int x,int y){
        return x>=5 && x<69 && y>=MATCH && y<MATCH+MATCH_HEIGHT;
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
