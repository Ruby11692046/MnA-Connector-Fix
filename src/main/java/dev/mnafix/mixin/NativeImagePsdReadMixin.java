package dev.mnafix.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import dev.mnafix.PsdTextureDecoder;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import org.lwjgl.system.MemoryUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Client-only mixin: decode PSD textures at {@code NativeImage.read} time.
 *
 * <p>Both texture paths that matter go through
 * {@code NativeImage.read(InputStream)} (verified by javap on the
 * 1.21.1 mojmap client jar): {@code SimpleTexture$TextureImage} for
 * GUI textures and {@code SpriteResourceLoader} /
 * {@code LazyLoadedImage} for atlas sprites. Intercepting here is
 * therefore independent of pack order: whichever pack wins (the
 * magichem PSD or an LC-generated copy), PSD bytes are decoded and a
 * mnafix PNG passes through untouched.</p>
 *
 * <p>The stream is read fully first (an {@link InputStream} need not
 * support mark/reset), then:</p>
 * <ul>
 *   <li>bytes starting with {@code 8BPS} are decoded by
 *   {@link PsdTextureDecoder} and returned as a {@link NativeImage}
 *   built with {@code setPixelRGBA};</li>
 *   <li>anything else is delegated to {@code NativeImage.read(ByteBuffer)}
 *   over a {@link MemoryUtil#memAlloc(int)} buffer (a different overload,
 *   which never re-enters this injection, so there is no recursion).</li>
 * </ul>
 *
 * <p>{@code NativeImage.read(byte[])} must NOT be used for the delegate:
 * it copies the whole file onto the LWJGL {@code MemoryStack}
 * ({@code stackPush().malloc(bytes.length)}), whose default size is
 * 64 KiB, so every texture file larger than that dies with
 * {@code OutOfMemoryError: Out of stack space} (observed in all three
 * bundle-jar trials, 2026-12-23). The vanilla
 * {@code read(InputStream)} path instead goes through
 * {@code TextureUtil.readResource} into a heap-allocated direct buffer;
 * the delegate below mirrors that allocation.</p>
 *
 * <p>If PSD decoding fails, the bytes are passed to the same delegate
 * instead, so behaviour is exactly as without this mixin (STB fails on
 * PSD bytes the same way).</p>
 *
 * <p>Registered in the {@code client} array of
 * {@code legacyconnector.mnafix.mixins.json} only, so a dedicated
 * server never loads this class. No {@code read(Format, InputStream)}
 * interception: its only caller is the font {@code BitmapProvider},
 * which never serves PSD bytes.</p>
 */
@Mixin(value = NativeImage.class, remap = false)
public abstract class NativeImagePsdReadMixin {

    @Inject(method = "read(Ljava/io/InputStream;)Lcom/mojang/blaze3d/platform/NativeImage;",
            at = @At("HEAD"), cancellable = true, remap = false)
    private static void mnafix$readPsd(InputStream stream,
            CallbackInfoReturnable<NativeImage> cir) throws IOException {
        // Vanilla NativeImage.read(InputStream) takes ownership of and
        // closes the stream on both paths; this HEAD injection must
        // restore that contract (sister-b close/fallback patch
        // 0my1d0hga4r4d1u1m2i4f3s30140o). Double close by callers is
        // already the vanilla norm.
        try {
            byte[] bytes = stream.readAllBytes();
            if (!PsdTextureDecoder.isPsd(bytes)) {
                cir.setReturnValue(mnafix$readNonPsd(bytes));
                return;
            }
            PsdTextureDecoder.DecodedImage image;
            try {
                image = PsdTextureDecoder.decode(bytes);
            } catch (IOException | RuntimeException e) {
                // Unsupported PSD variant: fall back to the original path,
                // which fails exactly as it would without this mixin.
                cir.setReturnValue(mnafix$readNonPsd(bytes));
                return;
            } catch (OutOfMemoryError e) {
                // Crafted huge-dimension PSD: do not retry allocation in
                // a heap-exhausted state; convert so callers catching
                // IOException fall back to missing texture.
                throw new IOException("mnafix: PSD decode out of memory ("
                        + bytes.length + " bytes)", e);
            }
            NativeImage out = new NativeImage(image.width, image.height, false);
            try {
                int[] abgr = image.pixelsAbgr();
                for (int y = 0; y < image.height; y++) {
                    for (int x = 0; x < image.width; x++) {
                        out.setPixelRGBA(x, y, abgr[y * image.width + x]);
                    }
                }
            } catch (RuntimeException | Error e) {
                out.close();
                throw e;
            }
            cir.setReturnValue(out);
        } finally {
            try {
                stream.close();
            } catch (IOException ignored) {
                // closeQuietly equivalent
            }
        }
    }

    /** Vanilla-equivalent decode of non-PSD bytes without the MemoryStack. */
    private static NativeImage mnafix$readNonPsd(byte[] bytes) throws IOException {
        ByteBuffer buffer = MemoryUtil.memAlloc(bytes.length);
        try {
            buffer.put(bytes);
            buffer.flip();
            return NativeImage.read(buffer);
        } catch (OutOfMemoryError e) {
            // MemoryStack exhaustion (LWJGL "Out of stack space") is an
            // Error, so callers catching only IOException (e.g.
            // SpriteResourceLoader.loadSprite) let it fail the whole
            // resource reload. Convert that specific Error to IOException
            // so the sprite falls back to missing texture instead.
            // A genuine heap OOM (any other message) is rethrown.
            if (e.getMessage() != null && e.getMessage().contains("Out of stack space")) {
                throw new IOException("mnafix: MemoryStack exhausted reading texture ("
                        + bytes.length + " bytes)", e);
            }
            throw e;
        } finally {
            MemoryUtil.memFree(buffer);
        }
    }
}
