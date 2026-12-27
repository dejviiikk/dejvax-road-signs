package cz.dejvax.roadsigns;

import cz.dejvax.roadsigns.client.SignEditorScreen;
import cz.dejvax.roadsigns.editor.*;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class CustomSignClientTest implements FabricClientGameTest {
    private static final BlockPos POS=new BlockPos(0,-58,0);
    @Override public void runTest(ClientGameTestContext context) {
        context.getInput().resizeWindow(1440,900);
        context.runOnClient(client->client.options.guiScale().set(2));
        TestWorldSave save;
        try(var world=context.worldBuilder().create()) {
            save=world.getWorldSave();
            setup(world.getServer(),world.getConnection());
            context.waitFor(client->client.level.getBlockEntity(POS) instanceof CustomSignBlockEntity);
            // Actual right-click -> server -> editor-open payload, no direct local screen creation.
            context.getInput().lookAt(POS);context.getInput().pressKey(options->options.keyUse);
            context.waitForScreen(SignEditorScreen.class);
            enterTextAndSave(context,world.getServer(),world.getConnection());
            context.takeScreenshot("editor_custom_world");
        }
        try(var reopened=save.open()) {
            context.waitFor(client->client.level.getBlockEntity(POS) instanceof CustomSignBlockEntity sign
                    && sign.design().rows().getFirst().text().equals("Olomouc 18 km"));
            reopened.getServer().runOnServer(server->{
                var sign=(CustomSignBlockEntity)reopened.getConnection().getServerLevel().getBlockEntity(POS);
                if(!sign.design().rows().get(1).text().equals("Prostějov 9 km")) throw new AssertionError("Reload lost Czech text");
            });
        }
        // Dedicated-server transport, block updates and initial chunk synchronization on reconnect.
        try(var server=context.worldBuilder().createServer()) {
            try(var connection=server.connect()) {
                setup(server,connection);context.waitFor(client->client.level.getBlockEntity(POS) instanceof CustomSignBlockEntity);
                server.runOnServer(instance->EditorNetworking.open(connection.getServerPlayer(),POS));
                context.waitForScreen(SignEditorScreen.class);
                enterTextAndSave(context,server,connection);
                server.runOnServer(instance->EditorNetworking.open(connection.getServerPlayer(),POS));
                context.waitForScreen(SignEditorScreen.class);
                server.runOnServer(instance->((CustomSignBlockEntity)connection.getServerLevel().getBlockEntity(POS)).updateDesign(SignDesign.template(1)));
                context.clickScreenButton("editor.dejvaxroadsigns.save");
                connection.waitForServerboundPackets();connection.waitForClientboundPackets();context.waitTick();
                context.runOnClient(client->{
                    if(!(client.gui.screen() instanceof SignEditorScreen)) throw new AssertionError("Conflict closed editor");
                });
                context.takeScreenshot("editor_multiplayer_conflict");
                context.clickScreenButton("editor.dejvaxroadsigns.reload");
                context.runOnClient(client->{
                    var screen=(SignEditorScreen)client.gui.screen();
                    if(!screen.draft().equals(SignDesign.template(1))) throw new AssertionError("Reload did not apply concurrent server changes");
                });
                context.clickScreenButton("editor.dejvaxroadsigns.cancel");
            }
            try(var connection=server.connect()) {
                connection.waitForChunksDownload();
                context.waitFor(client->client.level.getBlockEntity(POS) instanceof CustomSignBlockEntity sign
                        && sign.design().equals(SignDesign.template(1)));
                System.out.println("DEJVAX EDITOR: dedicated-server save, update, conflict and reconnect synchronization passed.");
            }
        }
    }
    private void setup(TestServerContext server,TestServerConnection connection) {
        server.runCommand("gamemode creative @a");server.runCommand("fill -5 -60 -5 5 -60 5 minecraft:smooth_stone");
        server.runCommand("setblock 0 -59 0 dejvaxroadsigns:sign_post");
        server.runCommand("setblock 0 -58 0 dejvaxroadsigns:custom_sign[facing=north,mount=steel]");
        server.runCommand("tp @a 0.5 -59 -3 0 0");
    }
    private void enterTextAndSave(ClientGameTestContext context,TestServerContext server,TestServerConnection connection) {
        context.clickScreenButton("editor.dejvaxroadsigns.appearance");
        String templateButton=context.computeOnClient(client->((SignEditorScreen)client.gui.screen()).children().stream()
                .filter(child->child instanceof net.minecraft.client.gui.components.Button button
                        && button.getMessage().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents tr
                        && tr.getKey().equals("editor.dejvaxroadsigns.template"))
                .map(child->((net.minecraft.client.gui.components.Button)child).getMessage().getString()).findFirst().orElseThrow());
        context.clickScreenButton(templateButton);
        context.runOnClient(client->{
            if(!((SignEditorScreen)client.gui.screen()).draft().equals(SignDesign.template(0))) throw new AssertionError("Template UI failed");
        });
        context.clickScreenButton("+");
        context.clickScreenButton("editor.dejvaxroadsigns.content");
        context.runOnClient(client->{
            var screen=(SignEditorScreen)client.gui.screen();
            var boxes=screen.children().stream().filter(child->child instanceof EditBox).map(child->(EditBox)child).toList();
            for(int i=0;i<3;i++) {
                boxes.get(i*2).setValue(List.of("Olomouc 18 km","Prostějov 9 km","Brno 48 km").get(i));
                boxes.get(i*2+1).setValue(List.of("I/46","II/150","D1").get(i));
            }
            boxes.get(6).setValue("MIMO DOPRAVNÍ OBSLUHY");
        });
        // The directions template has straight already enabled on its first row.
        context.clickScreenButton("←");context.clickScreenButton("→");
        context.runOnClient(client->{
            var screen=(SignEditorScreen)client.gui.screen();
            if(screen.draft().rows().getFirst().arrows()!=(SignDesign.LEFT|SignDesign.STRAIGHT|SignDesign.RIGHT)) {
                throw new AssertionError("Multi-direction editor toggles lost row content");
            }
        });
        context.takeScreenshot("editor_text_fields");
        context.clickScreenButton("editor.dejvaxroadsigns.appearance");
        context.takeScreenshot("editor_live_preview");
        context.clickScreenButton("editor.dejvaxroadsigns.preview");
        context.takeScreenshot("editor_full_preview");
        context.getInput().resizeWindow(854,480);
        context.waitTick();
        context.runOnClient(client->{
            var screen=(SignEditorScreen)client.gui.screen();
            if(!screen.draft().rows().getFirst().text().equals("Olomouc 18 km")) throw new AssertionError("Resizing discarded edited text");
            for(var child:screen.children()) if(child instanceof net.minecraft.client.gui.components.AbstractWidget widget) {
                if(widget.getX()<0||widget.getY()<0||widget.getX()+widget.getWidth()>screen.width||widget.getY()+widget.getHeight()>screen.height) {
                    throw new AssertionError("Editor widget lies outside small window");
                }
            }
        });
        context.takeScreenshot("editor_small_window_preview");
        context.getInput().resizeWindow(1440,900);context.waitTick();
        context.clickScreenButton("editor.dejvaxroadsigns.save");
        context.waitForScreen(null);
        context.waitFor(client->client.level.getBlockEntity(POS) instanceof CustomSignBlockEntity sign
                && sign.design().rows().get(1).text().equals("Prostějov 9 km") && !sign.design().supplement().isEmpty());
        server.runOnServer(instance->{
            var sign=(CustomSignBlockEntity)connection.getServerLevel().getBlockEntity(POS);
            if(!sign.design().rows().get(2).road().equals("D1")) throw new AssertionError("Server did not receive road number");
        });
        connection.waitForChunksRender();context.waitTicks(10);
    }
}
