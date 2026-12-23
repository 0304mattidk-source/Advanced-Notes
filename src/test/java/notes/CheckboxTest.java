package notes;

import java.io.IOException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CheckboxTest {
    @Test void blankRowsNeverShowBoxesOrKeepOldTicks(){
        Page p=new Page();
        assertFalse(p.hasBox(0));
        p.replace(0,0,0,"   ");
        assertFalse(p.hasBox(0));
        p.replace(0,3,3,"Task");
        assertTrue(p.hasBox(0));
        p.checked=1;
        p.replace(0,3,7,"");
        p.replace(0,3,3,"New task");
        assertFalse(p.isChecked(0));
    }

    @Test void firstVisibleCharacterControlsColorAfterFormatting(){
        Page p=new Page();
        p.replace(0,0,0,"  Two colors");
        p.format(0,2,5,7,2);
        p.format(0,6,12,3,1);
        assertEquals(7,p.boxInk(0));
        p.replace(0,2,6,"");
        assertEquals(3,p.boxInk(0));
    }

    @Test void pageSettingsAndLastRowTickRoundTripIndependently() throws IOException {
        Page a=new Page(),b=new Page();
        a.replace(10,0,0,"Task");
        a.checked=1<<10;
        a.matchInk=a.invertBoxes=true;
        b.template=Page.Template.Grid;
        b.invertBoxes=true;
        Page[] pages=Page.decode(Page.encode(new Page[]{a,b,new Page()}),true);
        assertFalse(pages[0].isChecked(10));
        assertTrue(pages[0].matchInk);
        pages[0].invertBoxes=false;
        assertTrue(pages[0].isChecked(10));
        assertTrue(pages[1].boxesEnabled());
        assertFalse(pages[1].matchInk);
        assertTrue(pages[2].boxesEnabled());
        assertFalse(pages[2].matchInk);
    }
}
