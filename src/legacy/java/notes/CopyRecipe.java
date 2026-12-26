package notes;

import net.minecraft.item.ItemStack;
import net.minecraft.recipe.*;
import net.minecraft.recipe.book.CraftingRecipeCategory;
import net.minecraft.inventory.RecipeInputInventory;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.world.World;

final class CopyRecipe extends SpecialCraftingRecipe {
    static final SpecialRecipeSerializer<CopyRecipe> SERIALIZER=new SpecialRecipeSerializer<>(CopyRecipe::new);
    CopyRecipe(CraftingRecipeCategory category){super(category);}
    public RecipeSerializer<?> getSerializer(){return SERIALIZER;}
    public boolean fits(int width,int height){return width*height>=2;}

    private CopyGrid grid(RecipeInputInventory in){return new CopyGrid(in.size(),in::getStack);}
    @Override public boolean matches(RecipeInputInventory in,World world){return grid(in).matches();}
    @Override public ItemStack craft(RecipeInputInventory in,RegistryWrapper.WrapperLookup lookup){return grid(in).craft();}
    @Override public DefaultedList<ItemStack> getRemainder(RecipeInputInventory in){return grid(in).remainder();}
}
