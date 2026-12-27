package pe.tesoro.barco;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** El cliente avisa que terminó (completada) o que cerró el minijuego. */
public record FinMision(boolean completada) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<FinMision> TIPO =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("tesoro_barco", "fin_mision"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FinMision> CODEC =
            StreamCodec.of((buf, f) -> buf.writeBoolean(f.completada), buf -> new FinMision(buf.readBoolean()));

    @Override
    public CustomPacketPayload.Type<FinMision> type() { return TIPO; }
}
