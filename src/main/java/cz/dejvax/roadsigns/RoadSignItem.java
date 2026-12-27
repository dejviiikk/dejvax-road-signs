package cz.dejvax.roadsigns;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Vanilla placement with resource accounting for automatically continued post segments. */
public final class RoadSignItem extends BlockItem {
    public RoadSignItem(Block block, Properties properties) { super(block, properties); }
    @Override public void appendHoverText(ItemStack stack,net.minecraft.world.item.Item.TooltipContext context,
            net.minecraft.world.item.component.TooltipDisplay display,java.util.function.Consumer<Component> output,
            net.minecraft.world.item.TooltipFlag flag) {
        super.appendHoverText(stack,context,display,output,flag);
        var design=stack.get(RoadSigns.SIGN_DESIGN);
        if(design!=null) {
            for(var row:design.rows()) if(!row.text().isEmpty()) output.accept(Component.literal(row.text()));
            if(!design.supplement().isEmpty()) output.accept(Component.literal(design.supplement()));
        }
    }

    @Override protected boolean placeBlock(BlockPlaceContext context, BlockState state) {
        MountStyle mount=state.getValue(RoadSignBlock.MOUNT);
        boolean replacesPost=context.getLevel().getBlockState(context.getClickedPos()).getBlock() instanceof SignPostBlock;
        var player=context.getPlayer();
        ItemStack postStack=ItemStack.EMPTY;
        if (mount!=MountStyle.NONE && !replacesPost && (player==null || !player.getAbilities().instabuild)) {
            if (player==null) return false;
            var post=RoadSigns.BY_ID.get(mount.blockId).asItem();
            for (int slot=0;slot<player.getInventory().getContainerSize();slot++) {
                var candidate=player.getInventory().getItem(slot);
                if (candidate.is(post) && !candidate.isEmpty()) { postStack=candidate; break; }
            }
            if (postStack.isEmpty()) {
                player.sendOverlayMessage(Component.translatable("message.dejvaxroadsigns.need_post",post.getName(new ItemStack(post))));
                return false;
            }
        }
        boolean placed=super.placeBlock(context,state);
        if (placed && !postStack.isEmpty()) {
            postStack.consume(1,player);
            player.getInventory().setChanged();
        }
        return placed;
    }
}
