package notes;

import java.io.ByteArrayOutputStream;

/** One ordered, bounded upload per open editor. Never expose a partial document. */
final class Transfer {
    static final int PART=30_000, LIMIT=256_000;
    private final ByteArrayOutputStream data=new ByteArrayOutputStream();
    private int total=-1;
    byte[] accept(int offset,int length,byte[] chunk){
        if(length<1 || length>LIMIT || offset!=data.size() || (total!=-1 && total!=length)
            || chunk.length!=Math.min(PART,length-offset) || chunk.length==0)
            throw new IllegalArgumentException("Invalid note fragment");
        total=length;
        data.writeBytes(chunk);
        return data.size()==total?data.toByteArray():null;
    }
}
