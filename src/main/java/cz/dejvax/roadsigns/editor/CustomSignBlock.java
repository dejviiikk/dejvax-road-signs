package cz.dejvax.roadsigns.editor;

import cz.dejvax.roadsigns.RoadSignBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionHand;

public final class CustomSignBlock extends RoadSignBlock implements EntityBlock {
    public CustomSignBlock(Properties properties) { super(properties.dynamicShape(),12,12); }
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state) { return new CustomSignBlockEntity(pos,state); }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer) EditorNetworking.open(serverPlayer,pos);
        return InteractionResult.SUCCESS;
    }
    @Override protected InteractionResult useItemOn(ItemStack stack,BlockState state,Level level,BlockPos pos,
            Player player,InteractionHand hand,BlockHitResult hit) {
        // Explicitly let tools and block items perform their normal item action.
        return stack.isEmpty()?InteractionResult.TRY_WITH_EMPTY_HAND:InteractionResult.PASS;
    }
    @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context) {
        if (!(level.getBlockEntity(pos) instanceof CustomSignBlockEntity sign)) return super.getShape(state,level,pos,context);
        var data=sign.design();
        // A rotated panel envelope, plus the same support as ordinary signs.
        double radians=Math.toRadians(step(state)*22.5);
        double half=data.width()/2.0;
        double extentX=Math.abs(half*Math.cos(radians))+Math.abs(3*Math.sin(radians));
        double extentZ=Math.abs(half*Math.sin(radians))+Math.abs(3*Math.cos(radians));
        double minY=8-data.height()/2.0-(data.supplement().isEmpty()?0:5);
        return Shapes.or(super.getShape(state,level,pos,context),box(8-extentX,minY,8-extentZ,8+extentX,8+data.height()/2.0,8+extentZ));
    }
}
