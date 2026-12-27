package pe.tesoro.barco;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** El cliente hizo clic en la barra de cocina. */
public record Volteo(boolean acierto) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<Volteo> TIPO =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("tesoro_barco", "volteo"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Volteo> CODEC =
            StreamCodec.of((buf, v) -> buf.writeBoolean(v.acierto), buf -> new Volteo(buf.readBoolean()));

    @Override
    public CustomPacketPayload.Type<Volteo> type() { return TIPO; }
}
