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

    private CopyGrid grid(CraftingRecipeInput in){return new CopyGrid(in.getSize(),in::getStackInSlot);}
    @Override public boolean matches(CraftingRecipeInput in,World world){return grid(in).matches();}
    @Override public ItemStack craft(CraftingRecipeInput in,RegistryWrapper.WrapperLookup lookup){return grid(in).craft();}
    @Override public DefaultedList<ItemStack> getRemainder(CraftingRecipeInput in){return grid(in).remainder();}
}
