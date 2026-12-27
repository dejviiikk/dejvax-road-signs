package cz.dejvax.roadsigns;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.fabric.api.client.creativetab.v1.FabricCreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;

public final class RoadSignsClientTest implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext context) {
        context.getInput().resizeWindow(1280,720);
        context.runOnClient(client -> {
            var models=client.getModelManager().getBlockStateModelSet();
            for (var block : RoadSigns.BY_ID.values()) {
                for (var state : block.getStateDefinition().getPossibleStates()) {
                    if (models.get(state)==models.missingModel()) throw new AssertionError("Missing model: "+state);
                }
            }
        });
        TestWorldSave save;
        try (var world=context.worldBuilder().create()) {
            save=world.getWorldSave();
            var server=world.getServer();
            server.runCommand("gamemode spectator @a");
            server.runCommand("fill -3 -60 -3 23 -60 22 minecraft:smooth_stone");
            for (String category : List.of("warning","regulatory","mandatory","information")) {
                server.runCommand("fill -3 -59 -3 23 -56 22 minecraft:air");
                var signs=SignCatalog.ENTRIES.stream().filter(entry->entry.category().equals(category)).toList();
                for (int i=0;i<signs.size();i++) {
                    int x=i%6*3,z=i/6*4;
                    server.runCommand("setblock "+x+" -59 "+z+" dejvaxroadsigns:sign_post");
                    server.runCommand("setblock "+x+" -58 "+z+" dejvaxroadsigns:"+signs.get(i).id()+"[facing=north,mount=steel]");
                }
                server.runCommand("tp @a 8 -54 -8 0 18");
                world.getConnection().waitForChunksRender(); context.waitTicks(25);
                context.takeScreenshot("expansion_"+category);
            }
            server.runCommand("fill -3 -59 -3 23 -56 22 minecraft:air");
            int x=0;
            for (String mount : List.of("steel","galvanized","dark","concrete")) {
                String post=mount.equals("steel")?"sign_post":mount+"_post";
                server.runCommand("setblock "+x+" -59 0 dejvaxroadsigns:"+post);
                server.runCommand("setblock "+x+" -58 0 dejvaxroadsigns:roadworks[mount="+mount+"]");
                server.runCommand("setblock "+x+" -57 0 dejvaxroadsigns:speed_30[mount="+mount+"]");
                x+=3;
            }
            for (int step=0;step<16;step++) {
                String facing=List.of("north","east","south","west").get(step/4);
                server.runCommand("setblock "+(step%8*3)+" -59 "+(6+step/8*3)+" dejvaxroadsigns:galvanized_post");
                server.runCommand("setblock "+(step%8*3)+" -58 "+(6+step/8*3)
                        +" dejvaxroadsigns:parking[facing="+facing+",angle="+(step%4)+",mount=galvanized]");
            }
            server.runCommand("tp @a 5 -55 -6 0 15");
            world.getConnection().waitForChunksRender(); context.waitTicks(25);
            context.takeScreenshot("mounting_and_rotation");
            server.runCommand("gamemode creative @a");
            for (String id : List.of("roadworks","children","no_trucks","roundabout","town_begin","bus_stop","galvanized_post","dark_post","sign_wrench")) {
                server.runCommand("give @a dejvaxroadsigns:"+id);
            }
            world.getConnection().waitForClientboundPackets();
            context.getInput().pressKey(options->options.keyInventory); context.waitTicks(5);
            for (String tabId : List.of("signs","warning","mandatory","information","equipment")) {
                context.runOnClient(client->{
                    if (!(client.gui.screen() instanceof CreativeModeInventoryScreen screen)) throw new AssertionError("Creative inventory did not open");
                    var tabs=(FabricCreativeModeInventoryScreen)screen;
                    var tab=BuiltInRegistries.CREATIVE_MODE_TAB.getValue(RoadSigns.id(tabId));
                    if (!tabs.setSelectedTab(tab) || tabs.getSelectedTab()!=tab) throw new AssertionError("Creative tab is unreachable: "+tabId);
                    int expected=switch(tabId) {
                        case "signs" -> 30; case "warning" -> 18; case "mandatory" -> 11; case "information" -> 14; default -> 6;
                    };
                    if (tab.getDisplayItems().size()!=expected) throw new AssertionError("Incorrect creative category contents: "+tabId);
                });
                context.waitTicks(3); context.takeScreenshot("creative_"+tabId);
            }
            context.setScreen(()->null);
        }
        // Optional locally captured 0.1.0 world. It lives under ignored build/ and is never published.
        Path legacy=Path.of("../../compat-fixtures/0.1.0-world").toAbsolutePath().normalize();
        if (Files.isRegularFile(legacy.resolve("level.dat"))) {
            restoreFixture(legacy,save.getSaveDirectory());
            try (var world=save.open()) {
                world.getServer().runOnServer(server->{
                    var level=world.getConnection().getServerLevel();
                    for (int i=0;i<RoadSignsGameTests.LEGACY.size();i++) {
                        var pos=new BlockPos(i%6*3,-58,i/6*3);
                        var state=level.getBlockState(pos);
                        String name=RoadSignsGameTests.LEGACY.get(i);
                        if (!state.is(RoadSigns.BY_ID.get(name)) || state.getValue(RoadSignBlock.ANGLE)!=0
                                || state.getValue(RoadSignBlock.MOUNT)!=MountStyle.NONE) {
                            throw new AssertionError("0.1.0 world failed at "+pos+": "+name+" -> "+state);
                        }
                    }
                });
                world.getServer().runCommand("gamemode spectator @a");
                world.getServer().runCommand("tp @a 7.5 -55 -8 0 15");
                world.getConnection().waitForChunksRender(); context.waitTicks(20);
                context.takeScreenshot("legacy_0_1_0_world_upgraded");
                System.out.println("DEJVAX: verified 17 original boards in a real 0.1.0 world.");
            }
        } else {
            System.out.println("DEJVAX: optional 0.1.0 world fixture absent; permanent NBT compatibility tests still run with build.");
        }
    }

    private void restoreFixture(Path source,Path destination) {
        Path targetRoot=destination.toAbsolutePath().normalize();
        if (!targetRoot.startsWith(Path.of("").toAbsolutePath().normalize().resolve("saves"))) {
            throw new IllegalStateException("Fixture destination must be inside this test run's saves directory");
        }
        try (var paths=Files.walk(source)) {
            for (Path path : paths.toList()) {
                if (path.getFileName().toString().equals("session.lock")) continue;
                Path target=targetRoot.resolve(source.relativize(path)).normalize();
                if (!target.startsWith(targetRoot)) throw new IllegalStateException("Invalid fixture path");
                if (Files.isDirectory(path)) Files.createDirectories(target);
                else Files.copy(path,target,StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }
}
