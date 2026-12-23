package notes;

import net.minecraft.item.ItemStack;
import net.minecraft.recipe.*;
import net.minecraft.recipe.book.CraftingRecipeCategory;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.world.World;

final class CopyRecipe extends SpecialCraftingRecipe {
    static final SpecialRecipeSerializer<CopyRecipe> SERIALIZER=new SpecialRecipeSerializer<>(CopyRecipe::new);
    CopyRecipe(CraftingRecipeCategory category){super(category);}
    public RecipeSerializer<?> getSerializer(){return SERIALIZER;}
    public boolean fits(int width,int height){return width*height>=2;}

    // Preserve all components on the original. Only the note is copied to the blank.
    private int source(CraftingRecipeInput in){
        if(in.getStackCount()!=2)return -1;
        int original=-1,blank=-1;
        for(int i=0;i<in.getSize();i++){
            ItemStack stack=in.getStackInSlot(i);
            if(stack.isEmpty())continue;
            if(!stack.isOf(Notes.BASIC.asItem()) && !stack.isOf(Notes.PRO.asItem()))return -1;
            byte[] data=Notes.read(stack);
            if(data.length==0)blank=i;
            else if(data.length<=Transfer.LIMIT)original=i;
        }
        if(original<0 || blank<0 || !in.getStackInSlot(original).isOf(in.getStackInSlot(blank).getItem()))return -1;
        return original;
    }
    public boolean matches(CraftingRecipeInput in,World world){return source(in)>=0;}
    public ItemStack craft(CraftingRecipeInput in,RegistryWrapper.WrapperLookup lookup){
        int original=source(in);
        if(original<0)return ItemStack.EMPTY;
        var stack=in.getStackInSlot(original);
        var copy=new ItemStack(stack.getItem());
        Notes.write(copy,Notes.read(stack));
        return copy;
    }
    public DefaultedList<ItemStack> getRemainder(CraftingRecipeInput in){
        var result=DefaultedList.ofSize(in.getSize(),ItemStack.EMPTY);
        int original=source(in);
        if(original>=0)result.set(original,in.getStackInSlot(original).copyWithCount(1));
        return result;
    }
}
