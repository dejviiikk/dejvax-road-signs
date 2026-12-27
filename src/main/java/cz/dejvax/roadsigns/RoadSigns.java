package cz.dejvax.roadsigns;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

public final class RoadSigns implements ModInitializer {
    public static final String MOD_ID = "dejvaxroadsigns";
    public static final List<Block> SIGNS = new ArrayList<>();
    public static Block POST;
    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
    @Override public void onInitialize() {
        POST = register("sign_post", true);
        for (String name : List.of("stop", "give_way", "priority_road", "no_entry",
                "no_vehicles", "speed_30", "speed_50", "speed_70", "speed_90",
                "no_parking", "no_stopping", "mandatory_straight", "mandatory_right",
                "parking", "pedestrian_crossing", "warning", "blank_sign")) {
            SIGNS.add(register(name, false));
        }
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("signs"),
                FabricCreativeModeTab.builder()
                        .title(Component.translatable("itemGroup.dejvaxroadsigns"))
                        .icon(() -> SIGNS.getFirst().asItem().getDefaultInstance())
                        .displayItems((parameters, output) -> {
                            output.accept(POST);
                            SIGNS.forEach(output::accept);
                        }).build());
    }
    private static Block register(String name, boolean post) {
        var key = ResourceKey.create(Registries.BLOCK, id(name));
        var properties = BlockBehaviour.Properties.of().setId(key)
                .mapColor(MapColor.METAL).strength(1.0f).sound(SoundType.METAL).noOcclusion();
        Block block = post ? new SignPostBlock(properties) : new RoadSignBlock(properties);
        Registry.register(BuiltInRegistries.BLOCK, key, block);
        var itemKey = ResourceKey.create(Registries.ITEM, id(name));
        Registry.register(BuiltInRegistries.ITEM, itemKey,
                new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix()));
        return block;
    }
}
