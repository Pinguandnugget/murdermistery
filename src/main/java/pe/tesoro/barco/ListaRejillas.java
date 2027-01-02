package pe.tesoro.barco;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Rejillas disponibles y cuánto se tarda en llegar a cada una. */
public record ListaRejillas(BlockPos actual, List<BlockPos> rejillas, List<Integer> ticks)
        implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ListaRejillas> TIPO =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("tesoro_barco", "lista_rejillas"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ListaRejillas> CODEC = StreamCodec.of((buf, l) -> {
        buf.writeBlockPos(l.actual);
        buf.writeInt(l.rejillas.size());
        for (int i = 0; i < l.rejillas.size(); i++) {
            buf.writeBlockPos(l.rejillas.get(i));
            buf.writeInt(l.ticks.get(i));
        }
    }, buf -> {
        BlockPos actual = buf.readBlockPos();
        int n = buf.readInt();
        List<BlockPos> rejillas = new ArrayList<>();
        List<Integer> ticks = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            rejillas.add(buf.readBlockPos());
            ticks.add(buf.readInt());
        }
        return new ListaRejillas(actual, rejillas, ticks);
    });

    @Override
    public CustomPacketPayload.Type<ListaRejillas> type() { return TIPO; }
}
