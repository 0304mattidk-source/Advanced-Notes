package notes;

import java.io.*;
import java.util.Arrays;

final class Page {
    static final int W=132,H=176,ROWS=11,COUNT=4,MAX=32;
    private static final int[] COLORS={0,0xff29243b,0xff88533f,0xffd84052,0xffef8039,0xffffcb49,
            0xff70ba52,0xff157e70,0xff52cdda,0xff4272cb,0xff844bba,0xffed86ac,0xffb1c2d5,
            0xffd8f6ea,0xfffff0cc,0xffffffff};
    final int[] palette=COLORS.clone();
    int paper=14,ink=1,font,checked;
    boolean ruled=true,landscape,underline;
    enum Template { Default, Blank, Lined, Checklist, Grid, Dotted, Shopping, Blueprint }
    Template template=Template.Default;
    // Eleven rows leave spare bits in the existing unsigned short. Zero flags
    // preserve the template defaults of notes written before 1.5.2.
    private static final int ROW_MASK=(1<<ROWS)-1, INVERT_BOXES=1<<11, MATCH_INK=1<<12;
    boolean invertBoxes,matchInk;
    boolean boxesEnabled(){
        boolean byDefault=template==Template.Default || template==Template.Checklist || template==Template.Shopping;
        return byDefault!=invertBoxes;
    }
    boolean hasBox(int r){return boxesEnabled() && !lines[r].isBlank();}
    boolean isChecked(int r){return hasBox(r) && (checked&(1<<r))!=0;}
    int boxInk(int r){
        for(int i=0;i<lines[r].length();i++)
            if(!Character.isWhitespace(lines[r].charAt(i)))return styles[r][i]&15;
        return ink;
    }
    final byte[] alignment=new byte[ROWS],size=new byte[ROWS];
    static Page[] insert(Page[] pages,int at){
        if(pages.length>=MAX)throw new IllegalStateException();
        var next=Arrays.copyOf(pages,pages.length+1);
        System.arraycopy(pages,at,next,at+1,pages.length-at);
        next[at]=new Page();
        return next;
    }
    static Page[] remove(Page[] pages,int at){
        if(pages.length<=1)throw new IllegalStateException();
        var next=Arrays.copyOf(pages,pages.length-1);
        System.arraycopy(pages,at+1,next,at,pages.length-at-1);
        return next;
    }
    // Low nibble is a palette index, high nibble is the font.
    final byte[][] styles=new byte[ROWS][80];
    byte current(){return (byte)(font<<4|ink|(underline?64:0));}
    void format(int r,int start,int end,int color,int face){
        for(int i=start;i<end;i++){
            int old=styles[r][i];
            styles[r][i]=(byte)((old&64)|(face<0?old&48:face<<4)|(color<0?old&15:color));
        }
    }
    void replace(int r,int start,int end,String insert){
        String line=lines[r];
        int next=start+insert.length();
        System.arraycopy(styles[r],end,styles[r],next,line.length()-end);
        Arrays.fill(styles[r],start,next,current());
        lines[r]=line.substring(0,start)+insert+line.substring(end);
        if(lines[r].isBlank())checked&=~(1<<r);
    }
    int colorSlot(int rgb){
        boolean[] used=new boolean[16];
        used[paper]=true;
        for(byte pixel:pixels)used[pixel]=true;
        for(int r=0;r<ROWS;r++)for(int i=0;i<lines[r].length();i++)used[styles[r][i]&15]=true;
        for(int i=1;i<=15;i++)if(palette[i]==rgb)return i;
        for(int i=15;i>0;i--)if(!used[i])return i;
        return -1;
    }
    String[] lines=new String[ROWS];
    byte[] pixels=new byte[W*H];
    Page(){ Arrays.fill(lines,""); }

    static byte[] encode(Page[] pages) throws IOException {
        var buffer=new ByteArrayOutputStream();
        try(var out=new DataOutputStream(buffer)){
            if(pages.length<1 || pages.length>MAX)throw new IOException();
            out.writeByte(4);
            out.writeByte(pages.length);
            for(Page p:pages){
                for(int i=1;i<=15;i++) out.writeInt(p.palette[i]);
                out.writeByte(p.paper);
                out.writeByte(p.ink);
                out.writeByte(p.font);
                out.writeShort((p.checked&ROW_MASK)|(p.invertBoxes?INVERT_BOXES:0)|(p.matchInk?MATCH_INK:0));
                out.writeBoolean(p.ruled);
                out.writeByte(p.template.ordinal());
                out.writeBoolean(p.underline);
                out.write(p.size);
                out.write(p.alignment);
                for(int r=0;r<ROWS;r++){
                    out.writeUTF(p.lines[r]);
                    for(int i=0;i<p.lines[r].length();i++){
                        byte style=p.styles[r][i];
                        out.writeByte(style==0?p.current():style);
                    }
                }
                out.writeBoolean(p.landscape);
                boolean drawing=!Arrays.equals(p.pixels,new byte[W*H]);
                out.writeBoolean(drawing);
                if(drawing) for(int i=0;i<W*H;i+=2)
                    out.writeByte(p.pixels[i] | p.pixels[i+1]<<4);
            }
        }
        return buffer.toByteArray();
    }

    static Page[] decode(byte[] bytes,boolean advanced) throws IOException {
        Page[] pages;
        try(var in=new DataInputStream(new ByteArrayInputStream(bytes))){
            int version=bytes.length==0?1:in.readUnsignedByte();
            if(version<1 || version>4)throw new IOException();
            int count=version>=4?in.readUnsignedByte():COUNT;
            if(count<1 || count>MAX)throw new IOException();
            pages=new Page[count];
            Arrays.setAll(pages,i->new Page());
            if(bytes.length==0)return pages;
            for(Page p:pages){
                if(version>=2) for(int i=1;i<=15;i++){
                    int color=in.readInt();
                    if(advanced) p.palette[i]=color|0xff000000;
                }
                int paper=in.readUnsignedByte(),ink=in.readUnsignedByte(),font=in.readUnsignedByte();
                if(paper<1 || paper>15 || ink<1 || ink>15 || font>3) throw new IOException();
                int flags=in.readUnsignedShort();
                p.checked=flags&ROW_MASK;
                if(advanced && version>=4){
                    p.invertBoxes=(flags&INVERT_BOXES)!=0;
                    p.matchInk=(flags&MATCH_INK)!=0;
                }
                boolean ruled=in.readBoolean();
                if(version>=4){
                    int template=in.readUnsignedByte();
                    if(template>=Template.values().length)throw new IOException();
                    p.template=Template.values()[template];
                    p.underline=in.readBoolean();
                    in.readFully(p.size);
                    in.readFully(p.alignment);
                    for(int i=0;i<ROWS;i++)if(p.size[i]<0 || p.size[i]>2 || p.alignment[i]<0 || p.alignment[i]>2)throw new IOException();
                }
                if(advanced){p.paper=paper;p.ink=ink;p.font=font;p.ruled=ruled;}
                for(int i=0;i<ROWS;i++){
                    String s=in.readUTF();
                    if(s.length()>80 || s.chars().anyMatch(c->c<32 || c==167)) throw new IOException();
                    p.lines[i]=s;
                    for(int j=0;j<s.length();j++){
                        int style=version>=3?in.readUnsignedByte():p.current();
                        if(style>(version>=4?127:63) || (style&15)==0)throw new IOException();
                        p.styles[i][j]=advanced?(byte)style:p.current();
                    }
                }
                p.landscape=version>=3 && in.readBoolean();
                boolean drawing=in.readBoolean();
                if(version<3 && drawing)p.landscape=true;
                if(drawing) for(int i=0;i<W*H;i+=2){
                    int b=in.readUnsignedByte();
                    if(advanced){p.pixels[i]=(byte)(b&15);p.pixels[i+1]=(byte)(b>>4);}
                }
            }
            if(in.read()!=-1) throw new IOException();
        }
        return pages;
    }
}
