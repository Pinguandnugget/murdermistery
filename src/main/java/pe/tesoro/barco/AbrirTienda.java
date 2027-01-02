package pe.tesoro.barco;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Servidor a cliente: abre la tienda que corresponde al jugador. */
public record AbrirTienda(boolean asesino) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<AbrirTienda> TIPO =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("tesoro_barco", "abrir_tienda"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AbrirTienda> CODEC =
            StreamCodec.of((buf, a) -> buf.writeBoolean(a.asesino), buf -> new AbrirTienda(buf.readBoolean()));

    @Override
    public CustomPacketPayload.Type<AbrirTienda> type() { return TIPO; }
}
