package notes;

import java.util.function.IntFunction;
import net.minecraft.item.ItemStack;
import net.minecraft.util.collection.DefaultedList;

record CopyGrid(int size, IntFunction<ItemStack> slot) {
    // Preserve all components on the original. Only the note is copied to the blank.
    private int source(){
        int occupied=0;
        int original=-1,blank=-1;
        for(int i=0;i<size;i++){
            ItemStack stack=slot.apply(i);
            if(stack.isEmpty())continue;
            if(++occupied>2)return -1;
            if(!stack.isOf(Notes.BASIC.asItem()) && !stack.isOf(Notes.PRO.asItem()))return -1;
            byte[] data=Notes.read(stack);
            if(data.length==0)blank=i;
            else if(data.length<=Transfer.LIMIT)original=i;
        }
        if(original<0 || blank<0 || !slot.apply(original).isOf(slot.apply(blank).getItem()))return -1;
        return original;
    }
    boolean matches(){return source()>=0;}
    ItemStack craft(){
        int original=source();
        if(original<0)return ItemStack.EMPTY;
        var stack=slot.apply(original);
        var copy=new ItemStack(stack.getItem());
        Notes.write(copy,Notes.read(stack));
        return copy;
    }
    DefaultedList<ItemStack> remainder(){
        var result=DefaultedList.ofSize(size,ItemStack.EMPTY);
        int original=source();
        if(original>=0)result.set(original,slot.apply(original).copyWithCount(1));
        return result;
    }
}
