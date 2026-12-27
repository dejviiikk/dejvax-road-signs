package cz.dejvax.roadsigns;

import net.minecraft.util.StringRepresentable;

public enum MountStyle implements StringRepresentable {
    NONE("none", ""), STEEL("steel", "sign_post"), GALVANIZED("galvanized", "galvanized_post"),
    DARK("dark", "dark_post"), CONCRETE("concrete", "concrete_post");
    private final String serialized;
    public final String blockId;
    MountStyle(String serialized, String blockId) { this.serialized = serialized; this.blockId = blockId; }
    @Override public String getSerializedName() { return serialized; }
}
