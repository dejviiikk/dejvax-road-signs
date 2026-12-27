package cz.dejvax.roadsigns;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;

public final class RoadSignsClientTest implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().create()) {
            var server = world.getServer();
            server.runCommand("fill -3 -60 -3 20 -60 7 minecraft:smooth_stone");
            for (int i = 0; i < RoadSigns.SIGNS.size(); i++) {
                String id = BuiltInRegistries.BLOCK.getKey(RoadSigns.SIGNS.get(i)).toString();
                int x = i % 6 * 3;
                int z = i / 6 * 3;
                server.runCommand("setblock " + x + " -59 " + z + " dejvaxroadsigns:sign_post");
                server.runCommand("setblock " + x + " -58 " + z + " " + id + "[facing=north]");
            }
            server.runCommand("gamemode spectator @a");
            server.runCommand("tp @a 7.5 -55 -8 0 15");
            world.getConnection().waitForChunksRender();
            context.waitFor(client -> client.level.getBlockState(new BlockPos(0,-58,0)).is(RoadSigns.SIGNS.getFirst()));
            context.waitTicks(20);
            context.takeScreenshot("road_signs_world");
            server.runCommand("gamemode creative @a");
            for (int i = 0; i < 9; i++) {
                server.runCommand("give @a " + BuiltInRegistries.BLOCK.getKey(RoadSigns.SIGNS.get(i)));
            }
            world.getConnection().waitForClientboundPackets();
            context.getInput().pressKey(options -> options.keyInventory);
            context.waitTicks(5);
            context.takeScreenshot("road_signs_inventory");
            context.setScreen(() -> null);
        }
    }
}
