package cz.dejvax.roadsigns;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class RoadSignsGameTests {
    // Independent 0.1.0 save contract, intentionally not derived from the new catalogue.
    static final List<String> LEGACY = List.of("stop", "give_way", "priority_road", "no_entry", "no_vehicles",
            "speed_30", "speed_50", "speed_70", "speed_90", "no_parking", "no_stopping",
            "mandatory_straight", "mandatory_right", "parking", "pedestrian_crossing", "warning", "blank_sign");

    @GameTest public void signsPlaceRotateMirrorAndSave(GameTestHelper helper) {
        helper.assertTrue(RoadSigns.SIGNS.size() == 73, "Expected 73 signs, excluding blank boards and posts");
        for (Block block : RoadSigns.SIGNS) {
            helper.assertTrue(block.asItem() != Items.AIR, "Missing block item");
            for (int step=0; step<16; step++) {
                var state = RoadSignBlock.withStep(block.defaultBlockState(), step);
                helper.setBlock(new BlockPos(1,2,1), state);
                helper.assertTrue(helper.getBlockState(new BlockPos(1,2,1)).equals(state), "Placement lost orientation");
                helper.assertTrue(RoadSignBlock.step(state.rotate(Rotation.CLOCKWISE_90)) == (step+4)%16, "Incorrect quarter turn");
                helper.assertTrue(RoadSignBlock.step(state.mirror(Mirror.FRONT_BACK)) == Math.floorMod(-step,16), "Incorrect X mirror");
                helper.assertTrue(RoadSignBlock.step(state.mirror(Mirror.LEFT_RIGHT)) == Math.floorMod(8-step,16), "Incorrect Z mirror");
                helper.assertTrue(NbtUtils.readBlockState(BuiltInRegistries.BLOCK, NbtUtils.writeBlockState(state)).equals(state),
                        "Save roundtrip lost orientation");
                var bounds=state.getShape(helper.getLevel(),helper.absolutePos(new BlockPos(1,2,1))).bounds();
                helper.assertTrue(bounds.minX >= -0.125 && bounds.maxX <= 1.125 && bounds.minZ >= -0.125 && bounds.maxZ <= 1.125,
                        "Angled collision extends beyond the wide-board allowance");
            }
        }
        helper.succeed();
    }

    @GameTest public void oldWorldPalettesKeepAllBlocksAndFacings(GameTestHelper helper) {
        for (String name : LEGACY) {
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                var saved=new CompoundTag();
                saved.putString("id",RoadSigns.id(name).toString());
                var properties=new CompoundTag(); properties.putString("facing",facing.getSerializedName());
                saved.put("properties",properties);
                var restored=NbtUtils.readBlockState(BuiltInRegistries.BLOCK,saved);
                helper.assertTrue(restored.is(RoadSigns.BY_ID.get(name)), "Old sign became a different block: "+name);
                helper.assertTrue(restored.getValue(RoadSignBlock.FACING)==facing, "Old facing changed: "+name);
                helper.assertTrue(restored.getValue(RoadSignBlock.ANGLE)==0 && restored.getValue(RoadSignBlock.MOUNT)==MountStyle.NONE,
                        "Missing legacy properties did not receive compatible defaults");
                helper.assertTrue(BuiltInRegistries.ITEM.getValue(RoadSigns.id(name))==restored.getBlock().asItem(), "Old item ID changed");
            }
        }
        var oldPost=new CompoundTag(); oldPost.putString("id",RoadSigns.id("sign_post").toString());
        helper.assertTrue(NbtUtils.readBlockState(BuiltInRegistries.BLOCK,oldPost).is(RoadSigns.POST),"Old posts disappeared");
        helper.succeed();
    }

    @GameTest public void recipesAndMountedDropsLoad(GameTestHelper helper) {
        for (var entry : RoadSigns.BY_ID.entrySet()) {
            var id=RoadSigns.id(entry.getKey()); var block=entry.getValue();
            helper.assertTrue(helper.getLevel().getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE,id)).isPresent(),
                    "Recipe did not parse: "+id);
            assertDrops(helper,block.defaultBlockState(),block.asItem(),null);
            if (block instanceof RoadSignBlock) {
                for (MountStyle mount : MountStyle.values()) {
                    if (mount==MountStyle.NONE) continue;
                    assertDrops(helper,block.defaultBlockState().setValue(RoadSignBlock.MOUNT,mount),block.asItem(),
                            RoadSigns.BY_ID.get(mount.blockId).asItem());
                }
            }
        }
        helper.assertTrue(helper.getLevel().getServer().getRecipeManager()
                .byKey(ResourceKey.create(Registries.RECIPE,RoadSigns.id("sign_wrench"))).isPresent(),"Missing wrench recipe");
        helper.succeed();
    }

    private void assertDrops(GameTestHelper helper,BlockState state,net.minecraft.world.item.Item sign,net.minecraft.world.item.Item post) {
        var drops=Block.getDrops(state,helper.getLevel(),helper.absolutePos(new BlockPos(1,2,1)),null);
        helper.assertTrue(drops.size()==(post==null?1:2),"Incorrect drop count: "+state);
        helper.assertTrue(drops.stream().anyMatch(stack->stack.is(sign)&&stack.getCount()==1),"Missing sign drop");
        if (post!=null) helper.assertTrue(drops.stream().anyMatch(stack->stack.is(post)&&stack.getCount()==1),"Mounted post was lost");
    }

    @GameTest public void survivalMountsTwoSignsAndConsumesOneEach(GameTestHelper helper) {
        Player player=helper.makeMockPlayer(GameType.SURVIVAL);
        player.setYRot(37);
        for (Block post : RoadSigns.POSTS) {
            var pos=helper.absolutePos(new BlockPos(2,2,2));
            helper.getLevel().setBlock(pos,post.defaultBlockState(),Block.UPDATE_ALL);
            helper.getLevel().setBlock(pos.above(),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),Block.UPDATE_ALL);
            var item=RoadSigns.BY_ID.get("speed_50").asItem();
            var stack=new ItemStack(item,3); player.setItemInHand(InteractionHand.MAIN_HAND,stack);
            var result=((BlockItem)item).useOn(context(player,pos,Direction.NORTH));
            var mounted=helper.getLevel().getBlockState(pos);
            helper.assertTrue(result instanceof InteractionResult.Success && mounted.is(RoadSigns.BY_ID.get("speed_50")),"Sign did not replace post");
            helper.assertTrue(mounted.getValue(RoadSignBlock.MOUNT)==((SignPostBlock)post).style,"Post material was not preserved");
            helper.assertTrue(RoadSignBlock.step(mounted)==2,"Placement did not snap to 22.5-degree steps");
            helper.assertTrue(stack.getCount()==2,"Mounting did not consume exactly one sign");
            player.getInventory().setItem(9,new ItemStack(post.asItem()));
            ((BlockItem)item).useOn(context(player,pos,Direction.UP));
            var upper=helper.getLevel().getBlockState(pos.above());
            helper.assertTrue(upper.is(RoadSigns.BY_ID.get("speed_50")) && upper.getValue(RoadSignBlock.MOUNT)==((SignPostBlock)post).style,
                    "Second sign did not continue the same post");
            helper.assertTrue(stack.getCount()==1,"Second mount consumed the wrong item count");
            helper.assertTrue(player.getInventory().getItem(9).isEmpty(),"Automatic continuation did not consume its post");
            ((BlockItem)item).useOn(context(player,pos.above(),Direction.UP));
            helper.assertTrue(stack.getCount()==1 && helper.getLevel().getBlockState(pos.above(2)).isAir(),
                    "Automatic continuation created a free post without an inventory segment");
        }
        helper.succeed();
    }

    @GameTest public void wrenchRotatesBothWaysWithoutLosingMount(GameTestHelper helper) {
        Player player=helper.makeMockPlayer(GameType.SURVIVAL);
        var pos=helper.absolutePos(new BlockPos(2,2,2));
        var start=RoadSigns.BY_ID.get("roadworks").defaultBlockState().setValue(RoadSignBlock.MOUNT,MountStyle.DARK);
        helper.getLevel().setBlock(pos,start,Block.UPDATE_ALL);
        player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(RoadSigns.WRENCH));
        for (int step=1;step<=16;step++) {
            RoadSigns.WRENCH.useOn(context(player,pos,Direction.NORTH));
            var state=helper.getLevel().getBlockState(pos);
            helper.assertTrue(RoadSignBlock.step(state)==step%16 && state.getValue(RoadSignBlock.MOUNT)==MountStyle.DARK,
                    "Wrench lost angle or mounting material");
        }
        player.setShiftKeyDown(true);
        RoadSigns.WRENCH.useOn(context(player,pos,Direction.NORTH));
        helper.assertTrue(RoadSignBlock.step(helper.getLevel().getBlockState(pos))==15,"Sneak rotation did not reverse");
        Player adventure=helper.makeMockServerPlayer(GameType.ADVENTURE);
        adventure.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(RoadSigns.WRENCH));
        helper.assertTrue(RoadSigns.WRENCH.useOn(context(adventure,pos,Direction.NORTH))==InteractionResult.FAIL,"Adventure permissions bypassed");
        helper.assertTrue(RoadSignBlock.step(helper.getLevel().getBlockState(pos))==15,"Unauthorized wrench changed sign");
        helper.succeed();
    }

    private UseOnContext context(Player player,BlockPos pos,Direction face) {
        return new UseOnContext(player,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(pos),face,pos,false));
    }
}
