package notes;

import java.io.IOException;
import java.util.Arrays;
import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PageTest {
    @Test void fullNotebookRoundTrip() throws IOException {
        var pages=Page.decode(new byte[0],true);
        var random=new Random(42);
        for(Page p:pages){
            for(int i=0;i<p.pixels.length;i++) p.pixels[i]=(byte)random.nextInt(16);
            Arrays.fill(p.lines,"界".repeat(80));
            p.checked=2047;
            p.font=2;
            p.ink=7;
            p.paper=9;
            p.ruled=false;
        }
        byte[] bytes=Page.encode(pages);
        assertTrue(bytes.length<Notes.LIMIT);
        var restored=Page.decode(bytes,true);
        assertArrayEquals(bytes,Page.encode(restored));
        assertArrayEquals(pages[3].pixels,restored[3].pixels);
        assertEquals(2047,restored[2].checked);
        assertFalse(restored[0].ruled);
        assertEquals(7,restored[1].ink);
        assertEquals(9,restored[1].paper);
        assertEquals(2,restored[1].font);
    }

    @Test void rejectsInvalidInput() throws IOException {
        byte[] bytes=Page.encode(Page.decode(new byte[0],false));
        assertThrows(IOException.class,()->Page.decode(Arrays.copyOf(bytes,10),true));
        bytes[1]=-1;
        assertThrows(IOException.class,()->Page.decode(bytes,true));
    }
}
