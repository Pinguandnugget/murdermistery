package pe.tesoro.barco;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** El servidor abre un minijuego en el cliente; -1 lo cierra. */
public record AbrirMision(int mision) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<AbrirMision> TIPO =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("tesoro_barco", "abrir_mision"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AbrirMision> CODEC =
            StreamCodec.of((buf, a) -> buf.writeInt(a.mision), buf -> new AbrirMision(buf.readInt()));

    @Override
    public CustomPacketPayload.Type<AbrirMision> type() { return TIPO; }
}
