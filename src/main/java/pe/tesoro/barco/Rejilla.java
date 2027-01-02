package pe.tesoro.barco;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Estado de la alcantarilla: 0 fuera, 1 entrando, 2 saliendo. */
public record Rejilla(int fase) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<Rejilla> TIPO =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("tesoro_barco", "rejilla"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Rejilla> CODEC =
            StreamCodec.of((buf, r) -> buf.writeInt(r.fase), buf -> new Rejilla(buf.readInt()));

    @Override
    public CustomPacketPayload.Type<Rejilla> type() { return TIPO; }
}
