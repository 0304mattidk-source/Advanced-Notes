package notes;

import java.util.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.*;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.*;
import net.minecraft.block.entity.*;
import net.minecraft.component.*;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.registry.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.*;

public class Notes implements ModInitializer {
    static Identifier id(String path) { return Identifier.of("advancednotes",path); }
    static final Pad BASIC = new Pad(), PRO = new Pad();
    static BlockEntityType<Sheet> type;
    static final Map<ServerPlayerEntity,Session> sessions = new WeakHashMap<>();
    static final int LIMIT = Transfer.LIMIT;

    static int maxPages=NoteConfig.DEFAULT;
    public void onInitialize() {
        var config=net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("advancednotes.properties");
        try { maxPages=NoteConfig.load(config); }
        catch(java.io.IOException | IllegalArgumentException ex){
            org.slf4j.LoggerFactory.getLogger("advancednotes").warn("Cannot read {}. Using {} pages.",config,maxPages,ex);
        }
        Registry.register(Registries.RECIPE_SERIALIZER,id("copy_note"),CopyRecipe.SERIALIZER);
        register("noteblock",BASIC);
        register("advanced_noteblock",PRO);
        type = Registry.register(Registries.BLOCK_ENTITY_TYPE,id("sheet"),
            FabricBlockEntityTypeBuilder.create(Sheet::new,BASIC,PRO).build());
        PayloadTypeRegistry.playS2C().register(Edit.ID,Edit.CODEC);
        PayloadTypeRegistry.playC2S().register(Save.ID,Save.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Save.ID,(edit,ctx)->{
            var p=ctx.player();
            var session=sessions.get(p);
            if(session==null || session.token!=edit.token) return;
            byte[] data;
            try {
                data=session.upload.accept(edit.offset,edit.total,edit.data);
                if(data==null)return;
                boolean advanced=session.sheet!=null ? session.sheet.getCachedState().isOf(PRO) : session.stack.isOf(PRO.asItem());
                if(Page.decode(data,advanced).length>NoteConfig.allowed(maxPages,session.before))
                    throw new java.io.IOException("Page limit exceeded");
            } catch(java.io.IOException | IllegalArgumentException invalid){
                sessions.remove(p);
                p.sendMessage(Text.literal("Invalid note. Changes were not saved."),false);
                return;
            }
            sessions.remove(p);
            if(!session.save(p,data))
                p.sendMessage(Text.literal("Note changed or out of reach. Changes were not saved."),false);
        });
    }

    static void register(String name,Pad pad) {
        Registry.register(Registries.BLOCK,id(name),pad);
        var item=Registry.register(Registries.ITEM,id(name),new BlockItem(pad,new Item.Settings().maxCount(1)){
            public TypedActionResult<ItemStack> use(World world,PlayerEntity user,Hand hand){
                ItemStack stack=user.getStackInHand(hand);
                if(user instanceof ServerPlayerEntity p) open(p,pad,null,hand,stack,read(stack));
                return TypedActionResult.success(stack,world.isClient);
            }
        });
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(entries->entries.add(item));
    }

    record Edit(long token,boolean advanced,int limit,byte[] data) implements CustomPayload {
        static final Id<Edit> ID=new Id<>(id("edit_v5"));
        static final PacketCodec<RegistryByteBuf,Edit> CODEC=PacketCodec.of(
            (e,b)->{b.writeLong(e.token); b.writeBoolean(e.advanced); b.writeByte(e.limit); b.writeByteArray(e.data);},
            b->new Edit(b.readLong(),b.readBoolean(),b.readUnsignedByte(),b.readByteArray(LIMIT)));
        public Id<Edit> getId(){return ID;}
    }

    record Save(long token,int offset,int total,byte[] data) implements CustomPayload {
        static final Id<Save> ID=new Id<>(id("save_v4"));
        static final PacketCodec<RegistryByteBuf,Save> CODEC=PacketCodec.of(
            (e,b)->{b.writeLong(e.token);b.writeInt(e.offset);b.writeInt(e.total);b.writeByteArray(e.data);},
            b->new Save(b.readLong(),b.readInt(),b.readInt(),b.readByteArray(Transfer.PART)));
        public Id<Save> getId(){return ID;}
    }

    static byte[] read(ItemStack stack){
        return stack.getOrDefault(DataComponentTypes.CUSTOM_DATA,NbtComponent.DEFAULT).copyNbt().getByteArray("notes");
    }
    static void write(ItemStack stack,byte[] bytes){
        NbtComponent.set(DataComponentTypes.CUSTOM_DATA,stack,n->n.putByteArray("notes",bytes));
    }

    static void open(ServerPlayerEntity p,Pad pad,Sheet sheet,Hand hand,ItemStack stack,byte[] data){
        if(p.isSpectator() || data.length>LIMIT) return;
        if(!ServerPlayNetworking.canSend(p,Edit.ID)){
            p.sendMessage(Text.literal("Install matching Advanced Notes 1.5 on both client and server."),false);
            return;
        }
        long token=p.getRandom().nextLong();
        sessions.put(p,new Session(token,sheet,hand,stack,data,new Transfer()));
        ServerPlayNetworking.send(p,new Edit(token,pad==PRO,maxPages,data));
    }

    record Session(long token,Sheet sheet,Hand hand,ItemStack stack,byte[] before,Transfer upload){
        boolean save(ServerPlayerEntity p,byte[] data){
            if(!p.isAlive() || p.isSpectator()) return false;
            if(sheet==null){
                if(p.getStackInHand(hand)!=stack || stack.isEmpty() || !Arrays.equals(before,read(stack))) return false;
                write(stack,data);
                p.getInventory().markDirty();
            } else {
                BlockPos pos=sheet.getPos();
                if(sheet.getWorld()!=p.getWorld() || !p.canInteractWithBlockAt(pos,1)
                    || !p.getWorld().canPlayerModifyAt(p,pos) || p.getWorld().getBlockEntity(pos)!=sheet
                    || sheet.bytes!=before) return false;
                sheet.bytes=data;
                sheet.markDirty();
            }
            return true;
        }
    }

    static class Sheet extends BlockEntity {
        byte[] bytes=new byte[0];
        Sheet(BlockPos pos,BlockState state){super(type,pos,state);}
        protected void writeNbt(NbtCompound n,RegistryWrapper.WrapperLookup lookup){
            super.writeNbt(n,lookup); n.putByteArray("notes",bytes);
        }
        protected void readNbt(NbtCompound n,RegistryWrapper.WrapperLookup lookup){
            super.readNbt(n,lookup); bytes=n.getByteArray("notes");
        }
    }

    static class Pad extends Block implements BlockEntityProvider {
        Pad(){super(Settings.create().strength(.5f).nonOpaque().noCollision().dropsNothing()
            .sounds(net.minecraft.sound.BlockSoundGroup.WOOD).pistonBehavior(net.minecraft.block.piston.PistonBehavior.BLOCK));}
        public BlockEntity createBlockEntity(BlockPos pos,BlockState state){return new Sheet(pos,state);}
        protected void appendProperties(StateManager.Builder<Block,BlockState> builder){builder.add(Properties.FACING);}
        public BlockState getPlacementState(ItemPlacementContext ctx){
            return getDefaultState().with(Properties.FACING,ctx.getSide());
        }
        protected VoxelShape getOutlineShape(BlockState state,BlockView view,BlockPos pos,ShapeContext ctx){
            return switch(state.get(Properties.FACING)){
                case NORTH -> createCuboidShape(3,1,14,13,15,16);
                case SOUTH -> createCuboidShape(3,1,0,13,15,2);
                case EAST -> createCuboidShape(0,1,3,2,15,13);
                case WEST -> createCuboidShape(14,1,3,16,15,13);
                case UP -> createCuboidShape(3,0,1,13,2,15);
                case DOWN -> createCuboidShape(3,14,1,13,16,15);
            };
        }
        public void onPlaced(World world,BlockPos pos,BlockState state,LivingEntity placer,ItemStack stack){
            if(world.getBlockEntity(pos) instanceof Sheet s){s.bytes=read(stack);s.markDirty();}
        }
        protected ActionResult onUse(BlockState state,World world,BlockPos pos,PlayerEntity player,BlockHitResult hit){
            if(player instanceof ServerPlayerEntity p && world.getBlockEntity(pos) instanceof Sheet s)
                open(p,this,s,null,null,s.bytes);
            return ActionResult.SUCCESS;
        }
        protected void onStateReplaced(BlockState state,World world,BlockPos pos,BlockState next,boolean moved){
            if(!next.isOf(this) && !world.isClient && world.getBlockEntity(pos) instanceof Sheet s){
                var stack=new ItemStack(this);
                if(s.bytes.length>0) write(stack,s.bytes);
                dropStack(world,pos,stack);
            }
            super.onStateReplaced(state,world,pos,next,moved);
        }
    }
}
