package notes;

import java.io.*;
import java.util.Arrays;

final class Page {
    static final int W=176,H=132,ROWS=11,COUNT=4;
    private static final int[] COLORS={0,0xff29243b,0xff88533f,0xffd84052,0xffef8039,0xffffcb49,
            0xff70ba52,0xff157e70,0xff52cdda,0xff4272cb,0xff844bba,0xffed86ac,0xffb1c2d5,
            0xffd8f6ea,0xfffff0cc,0xffffffff};
    final int[] palette=COLORS.clone();
    int paper=14,ink=1,font,checked;
    boolean ruled=true;
    String[] lines=new String[ROWS];
    byte[] pixels=new byte[W*H];
    Page(){ Arrays.fill(lines,""); }

    static byte[] encode(Page[] pages) throws IOException {
        var buffer=new ByteArrayOutputStream();
        try(var out=new DataOutputStream(buffer)){
            out.writeByte(2);
            for(Page p:pages){
                for(int i=1;i<=15;i++) out.writeInt(p.palette[i]);
                out.writeByte(p.paper);
                out.writeByte(p.ink);
                out.writeByte(p.font);
                out.writeShort(p.checked);
                out.writeBoolean(p.ruled);
                for(String s:p.lines) out.writeUTF(s);
                boolean drawing=!Arrays.equals(p.pixels,new byte[W*H]);
                out.writeBoolean(drawing);
                if(drawing) for(int i=0;i<W*H;i+=2)
                    out.writeByte(p.pixels[i] | p.pixels[i+1]<<4);
            }
        }
        return buffer.toByteArray();
    }

    static Page[] decode(byte[] bytes,boolean advanced) throws IOException {
        Page[] pages=new Page[COUNT];
        Arrays.setAll(pages,i->new Page());
        if(bytes.length==0) return pages;
        try(var in=new DataInputStream(new ByteArrayInputStream(bytes))){
            int version=in.readUnsignedByte();
            if(version!=1 && version!=2) throw new IOException();
            for(Page p:pages){
                if(version==2) for(int i=1;i<=15;i++){
                    int color=in.readInt();
                    if(advanced) p.palette[i]=color|0xff000000;
                }
                int paper=in.readUnsignedByte(),ink=in.readUnsignedByte(),font=in.readUnsignedByte();
                if(paper<1 || paper>15 || ink<1 || ink>15 || font>3) throw new IOException();
                p.checked=in.readUnsignedShort();
                boolean ruled=in.readBoolean();
                if(advanced){p.paper=paper;p.ink=ink;p.font=font;p.ruled=ruled;}
                for(int i=0;i<ROWS;i++){
                    String s=in.readUTF();
                    if(s.length()>80 || s.chars().anyMatch(c->c<32 || c==167)) throw new IOException();
                    p.lines[i]=s;
                }
                if(in.readBoolean()) for(int i=0;i<W*H;i+=2){
                    int b=in.readUnsignedByte();
                    if(advanced){p.pixels[i]=(byte)(b&15);p.pixels[i+1]=(byte)(b>>4);}
                }
            }
            if(in.read()!=-1) throw new IOException();
        }
        return pages;
    }
}
