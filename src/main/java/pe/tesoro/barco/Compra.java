package pe.tesoro.barco;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Cliente a servidor: -1 pide abrir la tienda; 0 o más compra ese artículo. */
public record Compra(int articulo) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<Compra> TIPO =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("tesoro_barco", "compra"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Compra> CODEC =
            StreamCodec.of((buf, c) -> buf.writeInt(c.articulo), buf -> new Compra(buf.readInt()));

    @Override
    public CustomPacketPayload.Type<Compra> type() { return TIPO; }
}
