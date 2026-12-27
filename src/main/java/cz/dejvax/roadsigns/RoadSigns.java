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
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.entity.BlockEntityType;
import cz.dejvax.roadsigns.editor.CustomSignBlock;
import cz.dejvax.roadsigns.editor.CustomSignBlockEntity;
import cz.dejvax.roadsigns.editor.EditorNetworking;
import cz.dejvax.roadsigns.editor.SignDesign;
import cz.dejvax.roadsigns.editor.EditorPayloads;
import net.minecraft.core.component.DataComponentType;

public final class RoadSigns implements ModInitializer {
    public static final String MOD_ID = "dejvaxroadsigns";
    public static final List<Block> SIGNS = new ArrayList<>();
    public static Block POST;
    public static Item WRENCH;
    public static Block CUSTOM_SIGN;
    public static BlockEntityType<CustomSignBlockEntity> CUSTOM_SIGN_ENTITY;
    public static DataComponentType<SignDesign> SIGN_DESIGN;
    public static final List<Block> POSTS = new ArrayList<>();
    public static final Map<String, Block> BY_ID = new LinkedHashMap<>();
    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
    @Override public void onInitialize() {
        SIGN_DESIGN=Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,id("sign_design"),
                DataComponentType.<SignDesign>builder().persistent(SignDesign.CODEC).networkSynchronized(EditorPayloads.DESIGN_CODEC).build());
        POST = registerPost("sign_post", MountStyle.STEEL);
        registerPost("galvanized_post", MountStyle.GALVANIZED);
        registerPost("dark_post", MountStyle.DARK);
        registerPost("concrete_post", MountStyle.CONCRETE);
        for (var entry : SignCatalog.ENTRIES) {
            SIGNS.add(register(entry.id(), entry.width(), entry.height(), null));
        }
        register("blank_sign", 12, 12, null);
        CUSTOM_SIGN=register("custom_sign",12,12,null);
        CUSTOM_SIGN_ENTITY=Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,id("custom_sign"),
                new BlockEntityType<>(CustomSignBlockEntity::new,java.util.Set.of(CUSTOM_SIGN)));
        EditorNetworking.initialize();
        WRENCH = Registry.register(BuiltInRegistries.ITEM, id("sign_wrench"),
                new SignWrenchItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id("sign_wrench"))).stacksTo(1)));
        for (String category : List.of("regulatory", "warning", "mandatory", "information", "equipment")) {
            String tabId = category.equals("regulatory") ? "signs" : category;
            Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id(tabId),
                FabricCreativeModeTab.builder()
                        .title(Component.translatable("itemGroup.dejvaxroadsigns." + category))
                        .icon(() -> BY_ID.get(switch (category) {
                            case "warning" -> "roadworks";
                            case "mandatory" -> "roundabout";
                            case "information" -> "bus_stop";
                            case "equipment" -> "sign_post";
                            default -> "stop";
                        }).asItem().getDefaultInstance())
                        .displayItems((parameters, output) -> {
                            if (category.equals("equipment")) {
                                POSTS.forEach(output::accept);
                                output.accept(BY_ID.get("blank_sign"));
                                output.accept(CUSTOM_SIGN);
                                output.accept(WRENCH);
                            } else {
                                SignCatalog.ENTRIES.stream().filter(entry -> entry.category().equals(category))
                                        .forEach(entry -> output.accept(BY_ID.get(entry.id())));
                            }
                        }).build());
        }
    }
    private static Block registerPost(String name, MountStyle style) {
        Block block = register(name, 0, 0, style);
        POSTS.add(block);
        return block;
    }
    private static Block register(String name, double width, double height, MountStyle style) {
        var key = ResourceKey.create(Registries.BLOCK, id(name));
        var properties = BlockBehaviour.Properties.of().setId(key)
                .mapColor(MapColor.METAL).strength(1.0f).sound(SoundType.METAL).noOcclusion();
        Block block = style != null ? new SignPostBlock(properties, style) : name.equals("custom_sign")
                ? new CustomSignBlock(properties) : new RoadSignBlock(properties, width, height);
        Registry.register(BuiltInRegistries.BLOCK, key, block);
        var itemKey = ResourceKey.create(Registries.ITEM, id(name));
        var itemProperties = new Item.Properties().setId(itemKey).useBlockDescriptionPrefix();
        Registry.register(BuiltInRegistries.ITEM, itemKey, style != null ? new BlockItem(block, itemProperties)
                : new RoadSignItem(block, itemProperties));
        BY_ID.put(name, block);
        return block;
    }
}
