package cz.dejvax.roadsigns;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;

public final class SignPostBlock extends Block {
    public final MountStyle style;
    public SignPostBlock(Properties properties, MountStyle style) { super(properties); this.style = style; }
    public static VoxelShape shape(MountStyle style) {
        return style == MountStyle.CONCRETE ? Block.box(6,0,6,10,16,10) : Block.box(7,0,7,9,16,9);
    }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape(style);
    }
    @Override protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        return context.getItemInHand().getItem() instanceof BlockItem item && item.getBlock() instanceof RoadSignBlock;
    }
}
