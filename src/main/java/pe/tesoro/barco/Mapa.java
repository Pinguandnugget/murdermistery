package pe.tesoro.barco;

import com.google.gson.Gson;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.BlockPos;

/** Puntos marcados por el administrador; se guardan en config/tesoro_barco.json. */
final class Mapa {
    record Punto(Mision mision, double x, double y, double z) {
        Vec3 pos() { return new Vec3(x, y, z); }
    }

    private static final class Datos {
        List<Punto> misiones = new ArrayList<>();
        double[] bote;
        List<int[]> rejillas = new ArrayList<>();
    }

    private static final Gson GSON = new Gson();
    private Datos datos = new Datos();

    Mapa() {
        try {
            if (Files.exists(archivo())) datos = GSON.fromJson(Files.readString(archivo()), Datos.class);
        } catch (IOException | RuntimeException e) {
            System.err.println("[tesoro_barco] No se pudo leer el mapa: " + e);
        }
    }

    private static Path archivo() {
        return FabricLoader.getInstance().getConfigDir().resolve("tesoro_barco.json");
    }

    private void guardar() {
        try {
            Files.writeString(archivo(), GSON.toJson(datos));
        } catch (IOException e) {
            System.err.println("[tesoro_barco] No se pudo guardar el mapa: " + e);
        }
    }

    List<Punto> misiones() { return datos.misiones; }

    void agregar(Mision m, Vec3 p) {
        datos.misiones.add(new Punto(m, p.x, p.y, p.z));
        guardar();
    }

    void borrarMisiones() {
        datos.misiones.clear();
        guardar();
    }

    List<BlockPos> rejillas() {
        return datos.rejillas.stream().map(a -> new BlockPos(a[0], a[1], a[2])).toList();
    }

    void rejilla(BlockPos p) {
        if (rejillas().contains(p)) return;
        datos.rejillas.add(new int[] {p.getX(), p.getY(), p.getZ()});
        guardar();
    }

    void quitarRejilla(BlockPos p) {
        if (datos.rejillas.removeIf(a -> a[0] == p.getX() && a[1] == p.getY() && a[2] == p.getZ())) guardar();
    }

    Vec3 bote() { return datos.bote == null ? null : new Vec3(datos.bote[0], datos.bote[1], datos.bote[2]); }

    void bote(Vec3 p) {
        datos.bote = new double[] {p.x, p.y, p.z};
        guardar();
    }
}
