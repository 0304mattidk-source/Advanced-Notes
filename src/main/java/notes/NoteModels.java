package notes;

import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

public final class NoteModels {
    private static final Identifier BASIC=Notes.id("item/noteblock_held");
    private static final Identifier ADVANCED=Notes.id("item/advanced_noteblock_held");

    static void register(){
        ModelLoadingPlugin.register(context->context.addModels(BASIC,ADVANCED));
    }

    public static BakedModel forDisplay(ItemStack stack,BakedModel fallback){
        Identifier id;
        if(stack.isOf(Notes.BASIC.asItem()))id=BASIC;
        else if(stack.isOf(Notes.PRO.asItem()))id=ADVANCED;
        else return fallback;
        var models=MinecraftClient.getInstance().getBakedModelManager();
        var result=models.getModel(id);
        return result==models.getMissingModel()?fallback:result;
    }
}
