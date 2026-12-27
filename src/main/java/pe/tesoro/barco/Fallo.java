package pe.tesoro.barco;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** El cliente avisa de un error dentro de un minijuego. */
public record Fallo() implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<Fallo> TIPO =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("tesoro_barco", "fallo"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Fallo> CODEC = StreamCodec.unit(new Fallo());

    @Override
    public CustomPacketPayload.Type<Fallo> type() { return TIPO; }
}
