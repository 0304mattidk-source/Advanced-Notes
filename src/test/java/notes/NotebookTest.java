package notes;

import java.io.IOException;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NotebookTest {
    @Test void largestDocumentTransfersAtomically() throws IOException {
        var pages=Page.decode(new byte[0],true);
        while(pages.length<Page.MAX)pages=Page.insert(pages,1);
        var random=new Random(783);
        for(Page page:pages){
            for(int i=0;i<page.pixels.length;i++)page.pixels[i]=(byte)random.nextInt(16);
            page.template=Page.Template.Dotted;
            page.underline=true;
            for(int i=0;i<Page.ROWS;i++){
                page.replace(i,0,0,"界".repeat(80));
                page.size[i]=2;page.alignment[i]=1;
            }
        }
        byte[] source=Page.encode(pages);
        assertTrue(source.length>64000 && source.length<=Transfer.LIMIT);
        var receiver=new Transfer();
        byte[] result=null;
        for(int i=0;i<source.length;i+=Transfer.PART){
            assertNull(result);
            result=receiver.accept(i,source.length,Arrays.copyOfRange(source,i,Math.min(i+Transfer.PART,source.length)));
        }
        assertArrayEquals(source,result);
        var restored=Page.decode(result,true);
        assertEquals(Page.MAX,restored.length);
        assertArrayEquals(source,Page.encode(restored));
        assertEquals(65,restored[15].styles[10][79]);
        assertEquals(Page.Template.Dotted,restored[15].template);
        assertThrows(IllegalStateException.class,()->Page.insert(restored,0));
    }
    @Test void rejectsBadTransfersAndCounts(){
        var t=new Transfer();
        assertThrows(IllegalArgumentException.class,()->t.accept(0,Transfer.LIMIT+1,new byte[1]));
        assertThrows(IllegalArgumentException.class,()->t.accept(1,12,new byte[11]));
        assertNull(t.accept(0,40000,new byte[Transfer.PART]));
        assertThrows(IllegalArgumentException.class,()->t.accept(0,40000,new byte[Transfer.PART]));
        assertThrows(IllegalArgumentException.class,()->t.accept(Transfer.PART,31000,new byte[1000]));
        assertThrows(IOException.class,()->Page.decode(new byte[]{4,33},true));
        assertThrows(IOException.class,()->Page.decode(new byte[]{4,0},true));
    }
    @Test void undoRedoRestoresPageAndBranches() throws IOException {
        var h=new History();
        var pages=Page.decode(new byte[0],true);
        pages[2].replace(0,0,0,"Hello");
        var before=History.snapshot(pages,2,0,5);
        h.record(before);
        var after=History.snapshot(Page.remove(pages,2),1,0,0);
        var undo=h.step(false,after);
        assertEquals("Hello",Page.decode(undo.content(),true)[undo.index()].lines[0]);
        assertEquals(after,h.step(true,undo));
        h.step(false,after);
        h.record(before);
        assertFalse(h.available(true));
        assertThrows(IllegalStateException.class,()->Page.remove(new Page[]{new Page()},0));
    }
    @Test void newStylesPreserveUnderline(){
        Page p=new Page();
        p.underline=true;p.replace(0,0,0,"Hello");
        p.format(0,0,2,3,2);
        assertEquals(99,p.styles[0][1]);
        assertEquals(65,p.styles[0][2]);
    }
    @Test void shapesAreReversibleAndHandleThinBounds(){
        for(Shapes shape:Shapes.values())for(boolean solid:new boolean[]{false,true}){
            var strokes=new ArrayList<String>();
            Shapes.Stroke pen=(x,y,u,v)->strokes.add(x+","+y+","+u+","+v);
            shape.paint(85,60,10,5,solid,pen);
            assertFalse(strokes.isEmpty());
            strokes.clear();
            shape.paint(3,3,3,3,solid,pen);
            assertEquals(List.of("3,3,3,3"),strokes);
        }
    }
    @Test void wheelHandlesPrimaryAndNeutralColors(){
        var wheel=new Wheel();
        for(int color:new int[]{0xff00ff00,0xff123456,0xff000000,0xffffffff}){
            wheel.reset(color);assertEquals(color,wheel.color());
        }
        wheel.pick(0,0);assertEquals(0xffffffff,wheel.color());
        wheel.pick(200,0);assertEquals(0xffff0000,wheel.color());
        wheel.value=0;assertEquals(0xff000000,wheel.color());
    }
    @Test void importsV13InlineFormattingAndNoTemplateChanges() throws IOException {
        var buffer=new java.io.ByteArrayOutputStream();
        var legacy=new java.io.DataOutputStream(buffer);
        legacy.writeByte(3);
        for(int i=0;i<4;i++){
            for(int j=1;j<=15;j++)legacy.writeInt(0xffaaaa00+j);
            legacy.write(new byte[]{14,6,3,0,1,1});
            legacy.writeUTF("Old");
            legacy.write(new byte[]{1,17,35});
            for(int j=1;j<11;j++)legacy.writeUTF("");
            legacy.writeBoolean(false);
            legacy.writeBoolean(false);
        }
        var result=Page.decode(Page.encode(Page.decode(buffer.toByteArray(),true)),true);
        assertEquals(4,result.length);
        assertEquals(Page.Template.Default,result[0].template);
        assertArrayEquals(new byte[]{1,17,35},Arrays.copyOf(result[0].styles[0],3));
        assertEquals(0xffaaaa06,result[0].palette[6]);
        assertFalse(result[0].underline);
    }
}
