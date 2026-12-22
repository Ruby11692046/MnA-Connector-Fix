package dev.mnafix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.RenderType;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;

/**
 * Leyline altar StackOverflow fix (candidate20261221-6 user machine).
 *
 * <p>MnA {@code MultiblockRenderer$GhostBuffers.getBuffer} remaps the
 * RenderType and calls {@code super.getBuffer}. LegacyConnector rewrites
 * that super call to {@code SharedBufferCompat.getBuffer(this, type)},
 * which itself calls {@code this.getBuffer(type)} virtually -- dispatching
 * straight back into GhostBuffers. The two frames recurse until
 * StackOverflow (1020 frames observed).
 *
 * <p>This overwrite keeps the remap, then replicates the 1.21.1
 * {@code MultiBufferSource.BufferSource.getBuffer} body directly
 * (startedBuilders / fixedBuffers / sharedBuffer / lastSharedType via
 * reflection, endBatch via reflection) so no virtual getBuffer call and
 * no SharedBufferCompat hop remains on this path. Reflection only.
 */
@Mixin(targets = "com.mna.tools.render.MultiblockRenderer$GhostBuffers", remap = false)
public abstract class GhostBuffersGetBufferMixin {

    @Overwrite(remap = false)
    public VertexConsumer getBuffer(RenderType renderType) { try { return (VertexConsumer) mnafix$getBuffer(renderType); } catch (Exception e) { throw new RuntimeException(e); } }

    private Object mnafix$getBuffer(Object renderType) throws Exception {
        Object type = mnafix$remap(renderType);
        Map<Object, Object> started = mnafix$fieldMap("startedBuilders");
        Object builder = started.get(type);
        if (builder != null && !mnafix$bool(type, "canConsolidateConsecutiveGeometry")) {
            mnafix$endBatch(type, builder);
            builder = null;
        }
        if (builder != null) {
            return builder;
        }
        Map<?, ?> fixed = (Map<?, ?>) mnafix$readField("fixedBuffers");
        Object fixedBuffer = fixed.get(type);
        if (fixedBuffer != null) {
            builder = mnafix$newBufferBuilder(fixedBuffer, type);
        } else {
            Object last = mnafix$readField("lastSharedType");
            if (last != null) {
                mnafix$endBatch(last, null);
            }
            builder = mnafix$newBufferBuilder(mnafix$readField("sharedBuffer"), type);
            mnafix$writeField("lastSharedType", type);
        }
        started.put(type, builder);
        return builder;
    }

    private Object mnafix$remap(Object renderType) throws Exception {
        Class<?> ghost = Class.forName("com.mna.tools.render.MultiblockRenderer$GhostRenderType");
        for (Method m : ghost.getDeclaredMethods()) {
            if (m.getName().equals("remap") && m.getParameterCount() == 1) {
                m.setAccessible(true);
                return m.invoke(null, renderType);
            }
        }
        throw new NoSuchMethodException("GhostRenderType.remap");
    }

    private Object mnafix$newBufferBuilder(Object byteBufferBuilder, Object type) throws Exception {
        Object memory = byteBufferBuilder;
        // Unwrap CompatBufferBuilder if the fixed/shared value is still wrapped.
        try {
            Method mem = byteBufferBuilder.getClass().getMethod("memory");
            Object unwrapped = mem.invoke(byteBufferBuilder);
            if (unwrapped != null) memory = unwrapped;
        } catch (NoSuchMethodException ignored) {
        }
        Class<?> bb = Class.forName("com.mojang.blaze3d.vertex.BufferBuilder");
        Object mode = type.getClass().getMethod("mode").invoke(type);
        Object format = type.getClass().getMethod("format").invoke(type);
        for (Constructor<?> c : bb.getConstructors()) {
            if (c.getParameterCount() == 3) {
                return c.newInstance(memory, mode, format);
            }
        }
        throw new NoSuchMethodException("BufferBuilder(ByteBufferBuilder,Mode,VertexFormat)");
    }

    private void mnafix$endBatch(Object type, Object builder) throws Exception {
        for (Class<?> k = getClass(); k != null; k = k.getSuperclass()) {
            for (Method m : k.getDeclaredMethods()) {
                if (!m.getName().equals("endBatch")) continue;
                if (builder != null && m.getParameterCount() == 2) {
                    m.setAccessible(true);
                    m.invoke(this, type, builder);
                    return;
                }
                if (builder == null && m.getParameterCount() == 1) {
                    m.setAccessible(true);
                    m.invoke(this, type);
                    return;
                }
            }
        }
        throw new NoSuchMethodException("endBatch");
    }

    private boolean mnafix$bool(Object target, String name) throws Exception {
        return (Boolean) target.getClass().getMethod(name).invoke(target);
    }

    @SuppressWarnings("unchecked")
    private Map<Object, Object> mnafix$fieldMap(String name) throws Exception {
        return (Map<Object, Object>) mnafix$readField(name);
    }

    private Object mnafix$readField(String name) throws Exception {
        for (Class<?> k = getClass(); k != null; k = k.getSuperclass()) {
            try {
                Field f = k.getDeclaredField(name);
                f.setAccessible(true);
                return f.get(this);
            } catch (NoSuchFieldException ignored) {
            }
        }
        throw new NoSuchFieldException(name);
    }

    private void mnafix$writeField(String name, Object value) throws Exception {
        for (Class<?> k = getClass(); k != null; k = k.getSuperclass()) {
            try {
                Field f = k.getDeclaredField(name);
                f.setAccessible(true);
                f.set(this, value);
                return;
            } catch (NoSuchFieldException ignored) {
            }
        }
        throw new NoSuchFieldException(name);
    }
}
