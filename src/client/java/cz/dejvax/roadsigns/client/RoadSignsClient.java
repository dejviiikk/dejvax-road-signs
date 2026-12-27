package cz.dejvax.roadsigns.client;

import cz.dejvax.roadsigns.RoadSigns;
import cz.dejvax.roadsigns.editor.EditorPayloads;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;

public final class RoadSignsClient implements ClientModInitializer {
    @Override public void onInitializeClient() {
        BlockEntityRendererRegistry.register(RoadSigns.CUSTOM_SIGN_ENTITY,CustomSignRenderer::new);
        ClientPlayNetworking.registerGlobalReceiver(EditorPayloads.Open.TYPE,(payload,context)->{
            context.client().gui.setScreen(new SignEditorScreen(payload));
        });
        ClientPlayNetworking.registerGlobalReceiver(EditorPayloads.Result.TYPE,(payload,context)->{
            if (context.client().gui.screen() instanceof SignEditorScreen screen && screen.position().equals(payload.pos())) {
                screen.acceptResult(payload);
            }
        });
    }
}
