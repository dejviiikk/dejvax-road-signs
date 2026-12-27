package cz.dejvax.roadsigns.editor;

import cz.dejvax.roadsigns.RoadSigns;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class CustomSignBlockEntity extends BlockEntity {
    private SignDesign design=SignDesign.blank();
    private int revision;
    public CustomSignBlockEntity(BlockPos pos,BlockState state) { super(RoadSigns.CUSTOM_SIGN_ENTITY,pos,state); }
    public SignDesign design() { return design; }
    public int revision() { return revision; }
    public void updateDesign(SignDesign design) {
        this.design=design;
        revision=revision==Integer.MAX_VALUE ? 0 : revision+1;
        setChanged();
        if (level!=null) level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),Block.UPDATE_ALL);
    }
    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        design=input.read("design",SignDesign.CODEC).orElse(SignDesign.blank());
        revision=Math.max(0,input.getIntOr("revision",0));
    }
    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("design_version",1);
        output.store("design",SignDesign.CODEC,design);
        output.putInt("revision",revision);
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider lookup) { return saveWithoutMetadata(lookup); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override protected void collectImplicitComponents(net.minecraft.core.component.DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);builder.set(RoadSigns.SIGN_DESIGN,design);
    }
    @Override protected void applyImplicitComponents(net.minecraft.core.component.DataComponentGetter components) {
        super.applyImplicitComponents(components);design=components.getOrDefault(RoadSigns.SIGN_DESIGN,design);
    }
}
