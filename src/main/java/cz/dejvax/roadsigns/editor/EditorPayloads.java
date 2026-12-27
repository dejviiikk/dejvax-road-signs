package cz.dejvax.roadsigns.editor;

import cz.dejvax.roadsigns.RoadSigns;
import java.util.ArrayList;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class EditorPayloads {
    private EditorPayloads() {}
    public static final StreamCodec<RegistryFriendlyByteBuf,SignDesign> DESIGN_CODEC=StreamCodec.of(EditorPayloads::write,EditorPayloads::read);
    public record Open(BlockPos pos,UUID token,int revision,SignDesign design) implements CustomPacketPayload {
        public static final Type<Open> TYPE=new Type<>(RoadSigns.id("editor_open"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Open> CODEC=StreamCodec.of(
                (buf,p)->{buf.writeBlockPos(p.pos);buf.writeUUID(p.token);buf.writeVarInt(p.revision);write(buf,p.design);},
                buf->new Open(buf.readBlockPos(),buf.readUUID(),buf.readVarInt(),read(buf)));
        @Override public Type<Open> type() { return TYPE; }
    }
    public record Save(BlockPos pos,UUID token,int revision,SignDesign design) implements CustomPacketPayload {
        public static final Type<Save> TYPE=new Type<>(RoadSigns.id("editor_save"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Save> CODEC=StreamCodec.of(
                (buf,p)->{buf.writeBlockPos(p.pos);buf.writeUUID(p.token);buf.writeVarInt(p.revision);write(buf,p.design);},
                buf->new Save(buf.readBlockPos(),buf.readUUID(),buf.readVarInt(),read(buf)));
        @Override public Type<Save> type() { return TYPE; }
    }
    /** status: 0 saved, 1 conflict (reload required), 2 permission/session/reach failed. */
    public record Result(BlockPos pos,int status,int revision,SignDesign design) implements CustomPacketPayload {
        public static final Type<Result> TYPE=new Type<>(RoadSigns.id("editor_result"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Result> CODEC=StreamCodec.of(
                (buf,p)->{buf.writeBlockPos(p.pos);buf.writeVarInt(p.status);buf.writeVarInt(p.revision);write(buf,p.design);},
                buf->new Result(buf.readBlockPos(),buf.readVarInt(),buf.readVarInt(),read(buf)));
        @Override public Type<Result> type() { return TYPE; }
    }
    private static void write(RegistryFriendlyByteBuf buf,SignDesign design) {
        for (var row:design.rows()) { buf.writeUtf(row.text(),64);buf.writeUtf(row.road(),12);buf.writeVarInt(row.arrows()); }
        buf.writeUtf(design.supplement(),64);buf.writeVarInt(design.style());buf.writeVarInt(design.fontSize());
        buf.writeVarInt(design.width());buf.writeVarInt(design.height());
    }
    private static SignDesign read(RegistryFriendlyByteBuf buf) {
        var rows=new ArrayList<SignDesign.Row>();
        for(int i=0;i<3;i++) rows.add(new SignDesign.Row(buf.readUtf(64),buf.readUtf(12),buf.readVarInt()));
        return new SignDesign(rows,buf.readUtf(64),buf.readVarInt(),buf.readVarInt(),buf.readVarInt(),buf.readVarInt());
    }
}
