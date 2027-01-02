package pe.tesoro.barco;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** El cliente pide el mapa (pedirMapa) o viajar a la rejilla elegida. */
public record Viajar(boolean pedirMapa, BlockPos destino) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<Viajar> TIPO =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("tesoro_barco", "viajar"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Viajar> CODEC = StreamCodec.of((buf, v) -> {
        buf.writeBoolean(v.pedirMapa);
        buf.writeBlockPos(v.destino);
    }, buf -> new Viajar(buf.readBoolean(), buf.readBlockPos()));

    @Override
    public CustomPacketPayload.Type<Viajar> type() { return TIPO; }
}
