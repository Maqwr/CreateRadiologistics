package com.radiologistics.create.ponder;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.createmod.catnip.render.SuperRenderTypeBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.TextureAtlas;

import java.util.LinkedHashMap;

public final class PonderTranslucency {
    private static RenderType translucent;
    private static MultiBufferSource.BufferSource own;
    private static Wrapped pending;

    private PonderTranslucency() {
    }

    public static SuperRenderTypeBuffer wrap(SuperRenderTypeBuffer buffer) {
        if (buffer instanceof Wrapped || !Minecraft.useShaderTransparency()) {
            return buffer;
        }
        Wrapped wrapped = new Wrapped(buffer);
        pending = wrapped;
        return wrapped;
    }

    public static void flush() {
        Wrapped wrapped = pending;
        pending = null;
        if (wrapped == null || !wrapped.used) {
            return;
        }
        wrapped.used = false;
        wrapped.delegate.draw();
        own().endBatch();
    }

    static RenderType map(RenderType type) {
        if (type == RenderType.translucent() || type == RenderType.translucentMovingBlock()) {
            return translucent();
        }
        if (type == Sheets.translucentCullBlockSheet() || type == Sheets.translucentItemSheet()) {
            return RenderType.entityTranslucentCull(TextureAtlas.LOCATION_BLOCKS);
        }
        return null;
    }

    private static RenderType translucent() {
        if (translucent == null) {
            translucent = RenderType.create("radiologistics_ponder_translucent", DefaultVertexFormat.BLOCK, VertexFormat.Mode.QUADS, 786432, true, true,
                RenderType.CompositeState.builder()
                    .setLightmapState(new RenderStateShard.LightmapStateShard(true))
                    .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getRendertypeTranslucentShader))
                    .setTextureState(new RenderStateShard.TextureStateShard(TextureAtlas.LOCATION_BLOCKS, false, true))
                    .setTransparencyState(new RenderStateShard.TransparencyStateShard("radiologistics_ponder_blend", () -> {
                        RenderSystem.enableBlend();
                        RenderSystem.defaultBlendFunc();
                    }, () -> {
                        RenderSystem.disableBlend();
                        RenderSystem.defaultBlendFunc();
                    }))
                    .createCompositeState(true));
        }
        return translucent;
    }

    private static MultiBufferSource.BufferSource own() {
        if (own == null) {
            LinkedHashMap<RenderType, ByteBufferBuilder> fixed = new LinkedHashMap<>();
            RenderType entity = RenderType.entityTranslucentCull(TextureAtlas.LOCATION_BLOCKS);
            fixed.put(translucent(), new ByteBufferBuilder(translucent().bufferSize()));
            fixed.put(entity, new ByteBufferBuilder(entity.bufferSize()));
            own = MultiBufferSource.immediateWithBuffers(fixed, new ByteBufferBuilder(1536));
        }
        return own;
    }

    private static final class Wrapped implements SuperRenderTypeBuffer {
        private final SuperRenderTypeBuffer delegate;
        private boolean used;

        Wrapped(SuperRenderTypeBuffer delegate) {
            this.delegate = delegate;
        }

        private VertexConsumer mapped(RenderType type) {
            used = true;
            return own().getBuffer(type);
        }

        @Override
        public VertexConsumer getEarlyBuffer(RenderType type) {
            RenderType mapped = map(type);
            return mapped == null ? delegate.getEarlyBuffer(type) : mapped(mapped);
        }

        @Override
        public VertexConsumer getBuffer(RenderType type) {
            RenderType mapped = map(type);
            return mapped == null ? delegate.getBuffer(type) : mapped(mapped);
        }

        @Override
        public VertexConsumer getLateBuffer(RenderType type) {
            RenderType mapped = map(type);
            return mapped == null ? delegate.getLateBuffer(type) : mapped(mapped);
        }

        @Override
        public void draw() {
            delegate.draw();
            if (used) {
                used = false;
                own().endBatch();
            }
        }

        @Override
        public void draw(RenderType type) {
            RenderType mapped = map(type);
            if (mapped == null) {
                delegate.draw(type);
            } else {
                own().endBatch(mapped);
            }
        }
    }
}
