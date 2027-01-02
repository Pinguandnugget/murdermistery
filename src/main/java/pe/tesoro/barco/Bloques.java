package pe.tesoro.barco;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

final class Bloques {
    static final Block ALCANTARILLA = registrar();

    static void iniciar() {}

    private static Block registrar() {
        Identifier id = Identifier.fromNamespaceAndPath("tesoro_barco", "alcantarilla");
        ResourceKey<Block> bloque = ResourceKey.create(Registries.BLOCK, id);
        Block b = Registry.register(BuiltInRegistries.BLOCK, bloque, new BloqueAlcantarilla(
                BlockBehaviour.Properties.of().setId(bloque).strength(-1.0F, 3600000.0F).noOcclusion()));
        ResourceKey<Item> objeto = ResourceKey.create(Registries.ITEM, id);
        Registry.register(BuiltInRegistries.ITEM, objeto,
                new BlockItem(b, new Item.Properties().setId(objeto).useBlockDescriptionPrefix()));
        return b;
    }
}
