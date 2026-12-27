package cz.dejvax.roadsigns;

import cz.dejvax.roadsigns.editor.*;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;

public final class CustomSignGameTests {
    public static SignDesign sample() {
        return new SignDesign(List.of(new SignDesign.Row("Olomouc 18 km","I/46",SignDesign.LEFT|SignDesign.STRAIGHT),
                new SignDesign.Row("Prostějov 9 km","II/150",SignDesign.RIGHT|SignDesign.UP_RIGHT),
                new SignDesign.Row("Brno 48 km – Žďár","D1",SignDesign.DOWN|SignDesign.UP_LEFT)),
                "MIMO DOPRAVNÍ OBSLUHY",3,13,38,22);
    }
    @GameTest public void literalDesignCodecAndBounds(GameTestHelper helper) {
        var data=sample();
        var encoded=SignDesign.CODEC.encodeStart(NbtOps.INSTANCE,data).getOrThrow();
        helper.assertTrue(SignDesign.CODEC.parse(NbtOps.INSTANCE,encoded).getOrThrow().equals(data),"Design codec lost diacritics or arrows");
        for(int i=0;i<4;i++) helper.assertTrue(SignDesign.template(i).rows().size()==3,"Invalid template");
        for(String invalid:List.of("x\ncommand","§aformatting","a\u202eb","x".repeat(65))) {
            boolean rejected=false;try {new SignDesign.Row(invalid,"",0);} catch(IllegalArgumentException ex) {rejected=true;}
            helper.assertTrue(rejected,"Unsafe or oversized literal accepted");
        }
        for(int value:List.of(-1,64,Integer.MAX_VALUE)) {
            boolean rejected=false;try {new SignDesign.Row("x","",value);} catch(IllegalArgumentException ex) {rejected=true;}
            helper.assertTrue(rejected,"Invalid arrow mask accepted");
        }
        var bad=((CompoundTag)encoded).copy();bad.putInt("width",10000);
        helper.assertTrue(SignDesign.CODEC.parse(NbtOps.INSTANCE,bad).error().isPresent(),"Disk codec allowed oversized board");
        bad=((CompoundTag)encoded).copy();bad.putInt("font_size",0);
        helper.assertTrue(SignDesign.CODEC.parse(NbtOps.INSTANCE,bad).error().isPresent(),"Disk codec allowed zero font size");
        bad=((CompoundTag)encoded).copy();bad.putString("supplement","bad\ntext");
        helper.assertTrue(SignDesign.CODEC.parse(NbtOps.INSTANCE,bad).error().isPresent(),"Disk codec allowed control characters");
        helper.succeed();
    }
    @GameTest public void diskAndUpdatePacketKeepAllContent(GameTestHelper helper) {
        var pos=helper.absolutePos(new BlockPos(2,2,2));
        var state=RoadSignBlock.withStep(RoadSigns.CUSTOM_SIGN.defaultBlockState(),7).setValue(RoadSignBlock.MOUNT,MountStyle.DARK);
        helper.getLevel().setBlock(pos,state,Block.UPDATE_ALL);
        var sign=(CustomSignBlockEntity)helper.getLevel().getBlockEntity(pos);sign.updateDesign(sample());
        var saved=sign.saveWithFullMetadata(helper.getLevel().registryAccess());
        var loaded=BlockEntity.loadStatic(pos,state,saved,helper.getLevel().registryAccess());
        helper.assertTrue(loaded instanceof CustomSignBlockEntity restored && restored.design().equals(sample())
                && restored.revision()==sign.revision(),"World-save roundtrip lost design");
        var packet=sign.getUpdatePacket();
        helper.assertTrue(packet.getPos().equals(pos)&&packet.getType()==RoadSigns.CUSTOM_SIGN_ENTITY,"Invalid update packet identity");
        var clientCopy=new CustomSignBlockEntity(pos,state);
        clientCopy.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,
                helper.getLevel().registryAccess(),packet.getTag()));
        helper.assertTrue(clientCopy.design().equals(sample())&&clientCopy.revision()==sign.revision(),"Block entity update lost data");
        var drops=Block.getDrops(state,helper.getLevel(),pos,sign);
        var item=drops.stream().filter(stack->stack.is(RoadSigns.CUSTOM_SIGN.asItem())).findFirst().orElseThrow();
        helper.assertTrue(sample().equals(item.get(RoadSigns.SIGN_DESIGN)),"Breaking sign lost its custom item content");
        var replanted=new CustomSignBlockEntity(pos,state);replanted.applyComponentsFromItemStack(item);
        helper.assertTrue(replanted.design().equals(sample()),"Placing saved sign item lost content");
        var partial=new CustomSignBlockEntity(pos,state);
        partial.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,
                helper.getLevel().registryAccess(),new CompoundTag()));
        helper.assertTrue(partial.design().equals(SignDesign.blank()),"Missing data did not receive safe defaults");
        helper.succeed();
    }
    @GameTest public void structureExportImportPreservesDesignAndRotation(GameTestHelper helper) {
        var source=helper.absolutePos(new BlockPos(1,2,1));var target=source.east(4);
        var state=RoadSignBlock.withStep(RoadSigns.CUSTOM_SIGN.defaultBlockState(),3).setValue(RoadSignBlock.MOUNT,MountStyle.GALVANIZED);
        helper.getLevel().setBlock(source,state,Block.UPDATE_ALL);
        ((CustomSignBlockEntity)helper.getLevel().getBlockEntity(source)).updateDesign(sample());
        var template=new StructureTemplate();
        template.fillFromWorld(helper.getLevel(),source,new Vec3i(1,1,1),false,List.of());
        // The serialized structure is exactly the format written by a structure block.
        CompoundTag export=template.save(new CompoundTag());var imported=new StructureTemplate();
        imported.load(BuiltInRegistries.BLOCK,export);
        for(Rotation rotation:Rotation.values()) {
            var settings=new StructurePlaceSettings().setRotation(rotation).setMirror(Mirror.FRONT_BACK);
            helper.assertTrue(imported.placeInWorld(helper.getLevel(),target,target,settings,RandomSource.create(1),Block.UPDATE_ALL),"Structure placement failed");
            helper.assertTrue(helper.getLevel().getBlockEntity(target) instanceof CustomSignBlockEntity copy && copy.design().equals(sample()),
                    "Exported structure lost editable content");
            helper.assertTrue(helper.getLevel().getBlockState(target).equals(state.mirror(Mirror.FRONT_BACK).rotate(rotation)),
                    "Structure rotation/mirror lost sign orientation or post");
            helper.getLevel().setBlock(target,Blocks.AIR.defaultBlockState(),Block.UPDATE_ALL);
        }
        helper.succeed();
    }
    @GameTest public void payloadRoundtripAndConcurrentEditors(GameTestHelper helper) {
        var pos=helper.absolutePos(new BlockPos(2,2,2));
        helper.getLevel().setBlock(pos,RoadSigns.CUSTOM_SIGN.defaultBlockState(),Block.UPDATE_ALL);
        ServerPlayer alice=(ServerPlayer)helper.makeMockServerPlayer(GameType.CREATIVE);
        ServerPlayer bob=(ServerPlayer)helper.makeMockServerPlayer(GameType.CREATIVE);
        alice.setPos(pos.getX(),pos.getY(),pos.getZ());bob.setPos(pos.getX()+1,pos.getY(),pos.getZ());
        var first=EditorNetworking.begin(alice,pos);var second=EditorNetworking.begin(bob,pos);
        helper.assertTrue(first!=null&&second!=null,"Eligible players could not open editor");
        var request=new EditorPayloads.Save(pos,first.token(),first.revision(),sample());
        var buf=new RegistryFriendlyByteBuf(Unpooled.buffer(),helper.getLevel().registryAccess());
        try {
            EditorPayloads.Save.CODEC.encode(buf,request);
            helper.assertTrue(EditorPayloads.Save.CODEC.decode(buf).equals(request),"Save packet serialization changed design");
        } finally {buf.release();}
        helper.assertTrue(EditorNetworking.apply(alice,request).status()==0,"Valid save was rejected");
        var conflict=EditorNetworking.apply(bob,new EditorPayloads.Save(pos,second.token(),second.revision(),SignDesign.blank()));
        helper.assertTrue(conflict.status()==1&&conflict.design().equals(sample()),"Concurrent edit silently overwrote data");
        helper.assertTrue(EditorNetworking.apply(bob,new EditorPayloads.Save(pos,second.token(),conflict.revision(),SignDesign.template(1))).status()==0,
                "Explicitly reloaded editor could not save");
        helper.assertTrue(EditorNetworking.apply(alice,request).status()==2,"Consumed editor session was reused");
        helper.succeed();
    }
    @GameTest public void editingChecksDistancePermissionsAndReplacement(GameTestHelper helper) {
        var pos=helper.absolutePos(new BlockPos(2,2,2));
        helper.getLevel().setBlock(pos,RoadSigns.CUSTOM_SIGN.defaultBlockState(),Block.UPDATE_ALL);
        ServerPlayer player=(ServerPlayer)helper.makeMockServerPlayer(GameType.CREATIVE);
        player.setPos(pos.getX()+100,pos.getY(),pos.getZ());
        helper.assertTrue(EditorNetworking.begin(player,pos)==null,"Remote editing allowed");
        player.setPos(pos.getX(),pos.getY(),pos.getZ());var open=EditorNetworking.begin(player,pos);
        helper.assertTrue(open!=null,"Player in range could not open editor");
        helper.getLevel().setBlock(pos,Blocks.AIR.defaultBlockState(),Block.UPDATE_ALL);
        helper.getLevel().setBlock(pos,RoadSigns.CUSTOM_SIGN.defaultBlockState(),Block.UPDATE_ALL);
        helper.assertTrue(EditorNetworking.apply(player,new EditorPayloads.Save(pos,open.token(),open.revision(),sample())).status()==2,
                "Old session edited a replacement sign");
        var current=EditorNetworking.begin(player,pos);
        helper.assertTrue(EditorNetworking.apply(player,new EditorPayloads.Save(pos,UUID.randomUUID(),current.revision(),sample())).status()==2,
                "Invented session accepted");
        ServerPlayer adventure=(ServerPlayer)helper.makeMockServerPlayer(GameType.ADVENTURE);
        adventure.setPos(pos.getX(),pos.getY(),pos.getZ());
        helper.assertTrue(EditorNetworking.begin(adventure,pos)==null,"Adventure player could edit");
        helper.succeed();
    }
}
