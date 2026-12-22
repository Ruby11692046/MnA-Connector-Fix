package dev.mnafix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Leyline altar (multiblock ghost) crash fix.
 *
 * <p>MnA 1.20.1 {@code MultiblockRenderer.initBuffers} reads the private
 * {@code builder} (SRG f_109904_) and {@code fixedBuffers} (f_109905_)
 * fields of {@code MultiBufferSource.BufferSource} via
 * {@code ObfuscationReflectionHelper.getPrivateValue}, casting the first
 * to {@code BufferBuilder} and each fixed-buffer value likewise.
 *
 * <p>Under LegacyConnector the reflection name becomes the 1.20.1 Mojang
 * name {@code "builder"} and the casts become {@code CompatBufferBuilder},
 * but 1.21.1 renamed the field to {@code sharedBuffer} and changed its
 * type to {@code ByteBufferBuilder} (fixedBuffers is now
 * {@code SequencedMap<RenderType, ByteBufferBuilder>}). The lookup therefore
 * throws {@code UnableToFindFieldException: builder}, and a plain
 * name substitution would still fail the CompatBufferBuilder cast.
 *
 * <p>This redirect answers both lookups with CompatBufferBuilder wrappers
 * ({@code CompatBufferBuilder.over(ByteBufferBuilder)}, whose
 * {@code memory()} is the wrapped builder) so the transformed
 * {@code GhostBuffers(CompatBufferBuilder, Map)} construction receives the
 * same underlying buffers the original code intended. Reflection only:
 * no compile-time dependency on LegacyConnector internals.
 */
@Mixin(targets = "com.mna.tools.render.MultiblockRenderer", remap = false)
public abstract class MultiblockRendererInitBuffersMixin {

    @Redirect(
        method = "initBuffers",
        at = @At(
            value = "INVOKE",
            target = "Lnet/neoforged/fml/util/ObfuscationReflectionHelper;getPrivateValue(Ljava/lang/Class;Ljava/lang/Object;Ljava/lang/String;)Ljava/lang/Object;"
        ),
        remap = false
    )
    private static Object mnafix$bufferSourceField(Class<?> clazz, Object instance, String name) throws Exception {
        if ("builder".equals(name) || "sharedBuffer".equals(name)) {
            return mnafix$compatOver(mnafix$readField(instance, "sharedBuffer"));
        }
        if ("fixedBuffers".equals(name)) {
            Map<?, ?> fixed = (Map<?, ?>) mnafix$readField(instance, "fixedBuffers");
            Map<Object, Object> wrapped = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : fixed.entrySet()) {
                wrapped.put(entry.getKey(), mnafix$compatOver(entry.getValue()));
            }
            return wrapped;
        }
        return mnafix$readField(instance, name);
    }

    private static Object mnafix$readField(Object instance, String name) throws Exception {
        for (Class<?> k = instance.getClass(); k != null; k = k.getSuperclass()) {
            try {
                Field f = k.getDeclaredField(name);
                f.setAccessible(true);
                return f.get(instance);
            } catch (NoSuchFieldException ignored) {
            }
        }
        throw new NoSuchFieldException(name);
    }

    private static Object mnafix$compatOver(Object byteBufferBuilder) throws Exception {
        Class<?> compat = Class.forName(
            "org.kylepitcock.legacyconnector.v1_20_1.migrate.CompatBufferBuilder");
        Method over = compat.getMethod("over", byteBufferBuilder.getClass());
        return over.invoke(null, byteBufferBuilder);
    }
}
