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
        bytes[62]=-1;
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

    @Test void formatsOnlySelectedCharactersAndKeepsStylesAfterTyping() throws IOException {
        var pages=Page.decode(new byte[0],true);
        var p=pages[0];
        p.replace(0,0,0,"a word!");
        p.format(0,2,6,3,-1);
        p.format(0,3,5,-1,2);
        p.checked=1;
        p.replace(0,0,1,"one");
        p.replace(0,0,2,"");
        var saved=Page.decode(Page.encode(pages),true)[0];
        assertEquals("e word!",saved.lines[0]);
        assertArrayEquals(new byte[]{1,1,3,35,35,3,1},Arrays.copyOf(saved.styles[0],7));
        assertEquals(1,saved.checked);
        assertFalse(saved.landscape);
    }

    @Test void customInkAvoidsUsedColors() {
        var page=new Page();
        page.ink=15;
        page.replace(0,0,0,"Keep this white");
        page.pixels[0]=13;
        assertEquals(12,page.colorSlot(0xff123456));
        for(int i=1;i<=15;i++)page.pixels[i]=(byte)i;
        assertEquals(-1,page.colorSlot(0xff123456));
        assertEquals(15,page.colorSlot(0xffffffff));
    }

    @Test void importsV11TextAndArt() throws IOException {
        var buffer=new java.io.ByteArrayOutputStream();
        var legacy=new java.io.DataOutputStream(buffer);
        legacy.writeByte(2);
        for(int i=0;i<4;i++){
            for(int j=1;j<=15;j++)legacy.writeInt(0xffaaaa00+j);
            legacy.write(new byte[]{14,6,3,0,1,1});
            legacy.writeUTF("Old");
            for(int j=1;j<11;j++)legacy.writeUTF("");
            legacy.writeBoolean(true);
            legacy.writeByte(0x32);
            legacy.write(new byte[176*132/2-1]);
        }
        var result=Page.decode(Page.encode(Page.decode(buffer.toByteArray(),true)),true);
        assertTrue(result[0].landscape);
        assertEquals(54,result[0].styles[0][2]);
        assertEquals(0xffaaaa06,result[0].palette[6]);
        assertEquals(3,result[0].pixels[1]);
    }
}
