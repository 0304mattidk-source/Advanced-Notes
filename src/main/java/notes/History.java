package notes;

import java.io.IOException;
import java.util.ArrayDeque;

final class History {
    record State(byte[] content,int index,int row,int cursor){}
    private final ArrayDeque<State> past=new ArrayDeque<>(),future=new ArrayDeque<>();
    static State snapshot(Page[] pages,int index,int row,int cursor){
        try{return new State(Page.encode(pages),index,row,cursor);}
        catch(IOException error){throw new IllegalStateException(error);}
    }
    void record(State before){
        future.clear();
        past.push(before);
        if(past.size()>32)past.removeLast();
    }
    boolean available(boolean redo){return !(redo?future:past).isEmpty();}
    State step(boolean redo,State current){
        var from=redo?future:past;
        if(from.isEmpty())return current;
        (redo?past:future).push(current);
        return from.pop();
    }
}
