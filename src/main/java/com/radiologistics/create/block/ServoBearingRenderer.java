package com.radiologistics.create.block;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;

import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import dev.simulated_team.simulated.content.blocks.swivel_bearing.SwivelBearingBlock;
import dev.simulated_team.simulated.index.SimPartialModels;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

public class ServoBearingRenderer extends KineticBlockEntityRenderer<ServoBearingBlockEntity> {
    public ServoBearingRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderSafe(ServoBearingBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
        if (VisualizationManager.supportsVisualization(be.getLevel())) {
            return;
        }
        super.renderSafe(be, partialTicks, ms, buffer, light, overlay);

        BlockState state = be.getBlockState();
        Direction.Axis axis = ((IRotate) state.getBlock()).getRotationAxis(state);

        SuperByteBuffer cogBuffer = CachedBuffers.partialFacingVertical(
            SimPartialModels.SWIVEL_BEARING_COG,
            state,
            state.getValue(SwivelBearingBlock.FACING).getOpposite()
        );
        KineticBlockEntity extraKinetics = be.getExtraKinetics();
        float angle = getAngleForBe(extraKinetics, be.getBlockPos(), axis);
        SuperByteBuffer transformedCog = kineticRotationTransform(cogBuffer, extraKinetics, axis, angle, light);
        VertexConsumer solidBuffer = buffer.getBuffer(RenderType.solid());
        transformedCog.renderInto(ms, solidBuffer);

        SuperByteBuffer shaftBuffer = CachedBuffers.partialFacing(
            SimPartialModels.SHAFT_SIXTEENTH,
            state,
            state.getValue(SwivelBearingBlock.FACING)
        );
        renderRotatingBuffer(be, shaftBuffer, ms, solidBuffer, light);
    }

    @Override
    protected SuperByteBuffer getRotatedModel(ServoBearingBlockEntity be, BlockState state) {
        return CachedBuffers.partialFacing(
            SimPartialModels.SHAFT_SIXTEENTH,
            state,
            state.getValue(SwivelBearingBlock.FACING).getOpposite()
        );
    }
}
