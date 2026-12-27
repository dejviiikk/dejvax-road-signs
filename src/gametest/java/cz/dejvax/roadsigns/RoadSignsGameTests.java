package cz.dejvax.roadsigns;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Rotation;

public final class RoadSignsGameTests {
    @GameTest
    public void signsPlaceAndRotate(GameTestHelper helper) {
        helper.assertTrue(RoadSigns.SIGNS.size() == 17, "Missing registered sign boards");
        helper.setBlock(1, 1, 1, RoadSigns.POST);
        for (Block block : RoadSigns.SIGNS) {
            helper.assertTrue(block.asItem() != Items.AIR, "Missing BlockItem");
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                var state = block.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, direction);
                helper.setBlock(new BlockPos(1, 2, 1), state);
                helper.assertTrue(helper.getBlockState(new BlockPos(1, 2, 1)).equals(state),
                        "Placed sign lost its direction");
                helper.assertTrue(state.rotate(Rotation.CLOCKWISE_90)
                        .getValue(HorizontalDirectionalBlock.FACING) == direction.getClockWise(),
                        "Structure rotation changed sign incorrectly");
            }
        }
        helper.succeed();
    }

    @GameTest
    public void survivalResourcesLoaded(GameTestHelper helper) {
        var blocks = new java.util.ArrayList<>(RoadSigns.SIGNS);
        blocks.add(RoadSigns.POST);
        for (Block block : blocks) {
            var id = BuiltInRegistries.BLOCK.getKey(block);
            helper.assertTrue(helper.getLevel().getServer().getRecipeManager()
                    .byKey(ResourceKey.create(Registries.RECIPE, id)).isPresent(),
                    "Recipe did not parse: " + id);
            var drops = Block.getDrops(block.defaultBlockState(), helper.getLevel(), helper.absolutePos(new BlockPos(1, 2, 1)), null);
            helper.assertTrue(drops.size() == 1 && drops.getFirst().is(block.asItem()) && drops.getFirst().getCount() == 1,
                    "Survival block drop is incorrect: " + id);
        }
        helper.succeed();
    }
}
