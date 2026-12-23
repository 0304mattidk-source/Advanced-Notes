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
        bytes[61]=-1;
        assertThrows(IOException.class,()->Page.decode(bytes,true));
    }

    @Test void upgradesExistingNotesWithIndependentPalettes() throws IOException {
        var buffer=new java.io.ByteArrayOutputStream();
        var legacy=new java.io.DataOutputStream(buffer);
        legacy.writeByte(1);
        for(int i=0;i<4;i++){
            legacy.write(new byte[]{14,1,0,0,1,1});
            legacy.writeUTF("Old note "+i);
            for(int j=1;j<11;j++)legacy.writeUTF("");
            legacy.writeBoolean(true);
            legacy.writeByte(0x32);
            legacy.write(new byte[176*132/2-1]);
        }
        var pages=Page.decode(buffer.toByteArray(),true);
        pages[0].palette[3]=0xff5678aa;
        var result=Page.decode(Page.encode(pages),true);
        assertEquals(0xff5678aa,result[0].palette[3]);
        assertEquals(0xffd84052,result[1].palette[3]);
        assertEquals("Old note 3",result[3].lines[0]);
        assertEquals(3,result[0].pixels[1]);
        assertEquals(2,result[0].pixels[0]);
        assertEquals(1,result[0].checked);
    }
}
