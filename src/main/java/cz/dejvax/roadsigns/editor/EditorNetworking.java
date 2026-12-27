package cz.dejvax.roadsigns.editor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

public final class EditorNetworking {
    private record Session(ResourceKey<Level> dimension,BlockPos pos,CustomSignBlockEntity entity,UUID token,long expires) {}
    private static final Map<UUID,Session> SESSIONS=new HashMap<>();
    private EditorNetworking() {}
    public static void initialize() {
        PayloadTypeRegistry.clientboundPlay().register(EditorPayloads.Open.TYPE,EditorPayloads.Open.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(EditorPayloads.Result.TYPE,EditorPayloads.Result.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(EditorPayloads.Save.TYPE,EditorPayloads.Save.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(EditorPayloads.Save.TYPE,(payload,context)->{
            var result=apply(context.player(),payload);
            ServerPlayNetworking.send(context.player(),result);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler,server)->SESSIONS.remove(handler.player.getUUID()));
    }
    public static boolean mayEdit(ServerPlayer player,BlockPos pos) {
        var level=player.level();
        return player.isAlive() && !player.isSpectator() && player.mayBuild() && level.hasChunkAt(pos)
                && player.distanceToSqr(pos.getX()+0.5,pos.getY()+0.5,pos.getZ()+0.5)<=64
                && level.mayInteract(player,pos) && level.getBlockEntity(pos) instanceof CustomSignBlockEntity;
    }
    /** Shared with integration tests; server thread only. */
    public static EditorPayloads.Open begin(ServerPlayer player,BlockPos pos) {
        if (!mayEdit(player,pos)) return null;
        var sign=(CustomSignBlockEntity)player.level().getBlockEntity(pos);
        var token=UUID.randomUUID();
        SESSIONS.put(player.getUUID(),new Session(player.level().dimension(),pos.immutable(),sign,token,player.level().getGameTime()+12000));
        return new EditorPayloads.Open(pos,token,sign.revision(),sign.design());
    }
    public static void open(ServerPlayer player,BlockPos pos) {
        var payload=begin(player,pos);
        if (payload!=null) ServerPlayNetworking.send(player,payload);
    }
    public static EditorPayloads.Result apply(ServerPlayer player,EditorPayloads.Save payload) {
        var session=SESSIONS.get(player.getUUID());
        if (session==null || !session.token.equals(payload.token()) || !session.pos.equals(payload.pos())
                || session.dimension!=player.level().dimension() || session.expires<player.level().getGameTime()
                || !mayEdit(player,payload.pos()) || player.level().getBlockEntity(payload.pos())!=session.entity) {
            SESSIONS.remove(player.getUUID());
            return new EditorPayloads.Result(payload.pos(),2,0,SignDesign.blank());
        }
        var sign=(CustomSignBlockEntity)player.level().getBlockEntity(payload.pos());
        if (sign.revision()!=payload.revision()) return new EditorPayloads.Result(payload.pos(),1,sign.revision(),sign.design());
        sign.updateDesign(payload.design());
        SESSIONS.remove(player.getUUID());
        return new EditorPayloads.Result(payload.pos(),0,sign.revision(),sign.design());
    }
}
