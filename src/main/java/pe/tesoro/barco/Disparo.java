package pe.tesoro.barco;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Aviso del cliente: se pulsó el clic izquierdo con el revólver. */
public record Disparo() implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<Disparo> TIPO =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("tesoro_barco", "disparo"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Disparo> CODEC = StreamCodec.unit(new Disparo());

    @Override
    public CustomPacketPayload.Type<Disparo> type() { return TIPO; }
}
