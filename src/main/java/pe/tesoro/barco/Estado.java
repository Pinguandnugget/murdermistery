package pe.tesoro.barco;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Datos del panel que el servidor manda a cada jugador. rol -1 = ocultar. */
public record Estado(int rol, int cordura, int monedas, int progreso, List<Mapa.Punto> misiones, List<Integer> esperas)
        implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<Estado> TIPO =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("tesoro_barco", "estado"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Estado> CODEC = StreamCodec.of((buf, e) -> {
        buf.writeInt(e.rol);
        buf.writeInt(e.cordura);
        buf.writeInt(e.monedas);
        buf.writeInt(e.progreso);
        buf.writeInt(e.misiones.size());
        for (int i = 0; i < e.misiones.size(); i++) {
            Mapa.Punto p = e.misiones.get(i);
            buf.writeInt(e.esperas.get(i));
            buf.writeInt(p.mision().ordinal());
            buf.writeDouble(p.x());
            buf.writeDouble(p.y());
            buf.writeDouble(p.z());
        }
    }, buf -> {
        int rol = buf.readInt(), cordura = buf.readInt(), monedas = buf.readInt(), progreso = buf.readInt();
        int n = buf.readInt();
        List<Mapa.Punto> lista = new ArrayList<>();
        List<Integer> esperas = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            esperas.add(buf.readInt());
            lista.add(new Mapa.Punto(Mision.values()[buf.readInt()],
                    buf.readDouble(), buf.readDouble(), buf.readDouble()));
        }
        return new Estado(rol, cordura, monedas, progreso, lista, esperas);
    });

    @Override
    public CustomPacketPayload.Type<Estado> type() { return TIPO; }
}
