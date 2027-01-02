package pe.tesoro.barco;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Rejilla plana en el suelo. */
public class BloqueAlcantarilla extends Block {
    private static final VoxelShape FORMA = Block.box(0, 0, 0, 16, 2, 16);

    BloqueAlcantarilla(BlockBehaviour.Properties propiedades) { super(propiedades); }

    @Override
    protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos pos, CollisionContext contexto) {
        return FORMA;
    }
}
