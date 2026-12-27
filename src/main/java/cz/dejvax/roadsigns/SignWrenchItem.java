package cz.dejvax.roadsigns;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

public final class SignWrenchItem extends Item {
    public SignWrenchItem(Properties properties) { super(properties); }
    @Override public InteractionResult useOn(UseOnContext context) {
        var level = context.getLevel();
        var pos = context.getClickedPos();
        var state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof RoadSignBlock)) return InteractionResult.PASS;
        var player = context.getPlayer();
        if (player == null || !player.mayBuild() || !level.mayInteract(player, pos)
                || !player.mayUseItemAt(pos, context.getClickedFace(), context.getItemInHand())) {
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide()) {
            int delta = context.isSecondaryUseActive() ? -1 : 1;
            level.setBlock(pos, RoadSignBlock.withStep(state, RoadSignBlock.step(state) + delta), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.35f, 1.5f);
        }
        return InteractionResult.SUCCESS;
    }
}
