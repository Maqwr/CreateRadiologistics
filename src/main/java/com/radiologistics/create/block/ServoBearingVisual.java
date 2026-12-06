package com.radiologistics.create.block;

import java.util.function.Consumer;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.OrientedRotatingVisual;
import com.simibubi.create.content.kinetics.base.RotatingInstance;
import com.simibubi.create.foundation.render.AllInstanceTypes;

import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.FlatLit;
import dev.engine_room.flywheel.lib.model.Models;
import dev.simulated_team.simulated.index.SimPartialModels;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public class ServoBearingVisual extends OrientedRotatingVisual<ServoBearingBlockEntity> {
    private final RotatingInstance topShaft;
    private final RotatingInstance cogInstance;

    public ServoBearingVisual(VisualizationContext context, ServoBearingBlockEntity blockEntity, float partialTick) {
        super(
            context,
            blockEntity,
            partialTick,
            Direction.SOUTH,
            blockEntity.getBlockState().getValue(BlockStateProperties.FACING).getOpposite(),
            Models.partial(SimPartialModels.SHAFT_SIXTEENTH)
        );

        this.topShaft = instancerProvider().instancer(AllInstanceTypes.ROTATING, Models.partial(SimPartialModels.SHAFT_SIXTEENTH))
            .createInstance()
            .rotateToFace(Direction.SOUTH, blockEntity.getBlockState().getValue(BlockStateProperties.FACING))
            .setup((KineticBlockEntity) blockEntity)
            .setPosition(getVisualPosition());
        this.topShaft.setVisible(true);

        this.cogInstance = instancerProvider().instancer(AllInstanceTypes.ROTATING, Models.partial(SimPartialModels.SWIVEL_BEARING_COG))
            .createInstance()
            .rotateToFace(Direction.UP, blockEntity.getBlockState().getValue(BlockStateProperties.FACING).getOpposite())
            .setup(blockEntity.getExtraKinetics())
            .setPosition(getVisualPosition());
    }

    @Override
    public void update(float partialTick) {
        super.update(partialTick);
        this.topShaft.setVisible(true);
        this.topShaft.setup((KineticBlockEntity) this.blockEntity);
        this.topShaft.setChanged();
        this.cogInstance.setup(this.blockEntity.getExtraKinetics());
        this.cogInstance.setChanged();
    }

    @Override
    public void updateLight(float partialTick) {
        super.updateLight(partialTick);
        relight(new FlatLit[] { this.topShaft, this.cogInstance });
    }

    @Override
    protected void _delete() {
        super._delete();
        this.topShaft.delete();
        this.cogInstance.delete();
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        super.collectCrumblingInstances(consumer);
        consumer.accept(this.topShaft);
        consumer.accept(this.cogInstance);
    }
}
