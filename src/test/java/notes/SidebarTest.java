package notes;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static notes.Sidebar.*;

class SidebarTest {
    @Test void panelFitsSmallestGuiAndMatchesBoard(){
        int left=(320-Page.W)/2,top=(240-Page.H)/2+4;
        assertTrue(left+X-1>=0 && top+Y-1>=0 && top+Y+HEIGHT+2<=240);
        assertTrue(X+WIDTH+1 < -13);
        assertEquals(-25,Y);
        assertEquals(Page.H+51,HEIGHT);
    }

    @Test void swatchesMatchVisiblePixels(){
        for(int i=0;i<15;i++){
            int x=6+i%5*13,y=PALETTE+i/5*12;
            assertEquals(i+1,swatch(x,y));
            assertEquals(i+1,swatch(x+10,y+9));
            assertEquals(0,swatch(x+11,y));
            assertEquals(0,swatch(x,y+10));
        }
    }

    @Test void adjacentButtonsHaveFourPixelGaps(){
        for(int[] group:new int[][]{{PRIMARY,SECONDARY},{INK,PAPER},{HEX,APPLY,LINES,BOXES,MATCH},{SOUND,TEMPLATE,ADD_PAGE,DELETE_PAGE,LINKS}})
            for(int i=1;i<group.length;i++)assertEquals(4,group[i]-group[i-1]-15);
    }

    @Test void controlRowsDoNotOverlap(){
        for(int y=0;y<HEIGHT+MAX_SCROLL;y++){
            int hits=matchRow(6,y)?1:swatch(6,y)==0?0:1;
            for(int top:new int[]{PRIMARY,SECONDARY,INK,PAPER,HEX,APPLY,LINES,BOXES,SOUND,TEMPLATE,ADD_PAGE,DELETE_PAGE,LINKS})
                if(row(6,y,top))hits++;
            assertTrue(hits<=1);
        }
        for(int i=0;i<5;i++)assertEquals(1+2*i,sizeAt(11+i*13));
        assertEquals(1,sizeAt(-100));
        assertEquals(9,sizeAt(200));
    }

    @Test void scrollReachesPageButtonsAndClampsDrag(){
        assertEquals(0,scrollAt(-50));
        assertEquals(MAX_SCROLL,scrollAt(HEIGHT+100));
        for(int i=0;i<=MAX_SCROLL;i++){
            assertTrue(Math.abs(i-scrollAt(thumbTop(i)))<=1);
            assertTrue(thumbTop(i)>=HEADER && thumbTop(i)+THUMB<=HEIGHT);
        }
        assertTrue(LINES-MAX_SCROLL>=HEADER);
        for(int y:new int[]{SOUND,TEMPLATE,ADD_PAGE,DELETE_PAGE,LINKS}){
            assertTrue(y-MAX_SCROLL>=HEADER);
            assertTrue(y-MAX_SCROLL+15<=HEIGHT);
        }
    }
}
