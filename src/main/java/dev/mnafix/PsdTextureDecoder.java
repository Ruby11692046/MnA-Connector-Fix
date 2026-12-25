package dev.mnafix;

import java.io.IOException;

/**
 * Minimal PSD (8BPS version 1, 8-bit RGB, PackBits RLE) decoder for the
 * composite Image Data section.
 *
 * <p>Scope is deliberately the verified subset only: the two Magichem
 * PSD-named {@code .png} textures (gui_materia_reflector 256x256 and
 * admixture_philosophers_concoction 16x128, both 4 channels, 8-bit,
 * mode RGB(3), RLE compression). No layer compositing is needed: the
 * trailing composite Image Data section is already flattened, and a
 * negative layer count only marks the first alpha channel as
 * transparency. No external library is used.</p>
 *
 * <p>Faithful Java port of the verified Python prototype
 * {@code psd_min_decode.py} (E1 evidence artifact
 * {@code 0mxz542jr54362x4z2t2b5f0l6m5o}): both PSDs decoded
 * pixel-identical (differing bytes 0) to the converted PNGs shipped in
 * mnafix 0.14.44 (SHA-256 {@code 0bc3526e...} /
 * {@code 4ad90fc7...}).</p>
 *
 * <p>Pure Java, no Minecraft dependency, so it can be unit-tested
 * standalone. Throws {@link IOException} (never an unchecked
 * exception) on any malformed or unsupported input, so the caller can
 * fall back to the original decode path.</p>
 */
public final class PsdTextureDecoder {

    private PsdTextureDecoder() {
    }

    /** Decoded image: row-major RGBA bytes plus ABGR packing for NativeImage. */
    public static final class DecodedImage {
        public final int width;
        public final int height;
        /** {@code width * height * 4} bytes, row-major, R, G, B, A per pixel. */
        public final byte[] rgba;

        public DecodedImage(int width, int height, byte[] rgba) {
            this.width = width;
            this.height = height;
            this.rgba = rgba;
        }

        /**
         * One pixel packed the way {@code NativeImage.setPixelRGBA}
         * expects it (ABGR: alpha in the high byte, red in the low
         * byte; STB stores pixels R,G,B,A in memory, which reads back
         * as an int {@code A<<24 | B<<16 | G<<8 | R} on little-endian).
         */
        public int pixelAbgr(int x, int y) {
            int i = (y * width + x) * 4;
            int r = rgba[i] & 0xFF;
            int g = rgba[i + 1] & 0xFF;
            int b = rgba[i + 2] & 0xFF;
            int a = rgba[i + 3] & 0xFF;
            return (a << 24) | (b << 16) | (g << 8) | r;
        }

        /** All pixels as ABGR ints, row-major. */
        public int[] pixelsAbgr() {
            int[] out = new int[width * height];
            for (int i = 0; i < out.length; i++) {
                out[i] = pixelAbgr(i % width, i / width);
            }
            return out;
        }
    }

    /** True when the bytes start with the PSD magic {@code 8BPS}. */
    public static boolean isPsd(byte[] data) {
        return data != null && data.length >= 4
                && data[0] == '8' && data[1] == 'B' && data[2] == 'P' && data[3] == 'S';
    }

    /**
     * Decodes a whole PSD file (composite Image Data section only).
     *
     * @throws IOException if the data is not a supported PSD (wrong
     *         magic/version, not 4-channel 8-bit RGB, not RLE
     *         compression, truncated, or a row length mismatch)
     */
    public static DecodedImage decode(byte[] data) throws IOException {
        if (!isPsd(data)) {
            throw new IOException("not a PSD (missing 8BPS magic)");
        }
        if (data.length < 26) {
            throw new IOException("PSD truncated: header is " + data.length + " bytes");
        }
        int version = u16(data, 4);
        if (version != 1) {
            throw new IOException("unsupported PSD version: " + version);
        }
        int channels = u16(data, 12);
        long height = u32(data, 14);
        long width = u32(data, 18);
        int depth = u16(data, 22);
        int mode = u16(data, 24);
        if (channels != 4) {
            throw new IOException("unsupported PSD channel count: " + channels + " (need 4)");
        }
        if (depth != 8 || mode != 3) {
            throw new IOException("unsupported PSD depth/mode: depth=" + depth + " mode=" + mode
                    + " (need 8-bit RGB)");
        }
        if (width <= 0 || height <= 0 || width > 16384 || height > 16384) {
            throw new IOException("unsupported PSD dimensions: " + width + "x" + height);
        }
        int w = (int) width;
        int h = (int) height;

        int off = 26;
        off = skipSection(data, off, "color mode data");
        off = skipSection(data, off, "image resources");
        off = skipSection(data, off, "layer and mask info");

        int compression = u16(data, off, "compression");
        off += 2;
        if (compression != 1) {
            throw new IOException("unsupported PSD compression: " + compression + " (need 1=RLE)");
        }

        int rows = h * channels;
        if (data.length < off + 2L * rows) {
            throw new IOException("PSD truncated: RLE row counts");
        }
        int[] counts = new int[rows];
        for (int r = 0; r < rows; r++) {
            counts[r] = u16(data, off + 2 * r);
        }
        off += 2 * rows;

        byte[][] chan = new byte[channels][w * h];
        int[] chanPos = new int[channels];
        for (int r = 0; r < rows; r++) {
            int n = counts[r];
            if (off + n > data.length) {
                throw new IOException("PSD truncated: RLE row " + r);
            }
            int channel = r / h;
            int outPos = chanPos[channel];
            int rowStart = outPos;
            int i = 0;
            while (i < n) { // PackBits
                int b = data[off + i] & 0xFF;
                i++;
                if (b <= 127) {
                    int k = b + 1;
                    if (i + k > n || outPos + k > rowStart + w) {
                        throw new IOException("PSD PackBits literal overrun at row " + r);
                    }
                    System.arraycopy(data, off + i, chan[channel], outPos, k);
                    i += k;
                    outPos += k;
                } else if (b >= 129) {
                    int k = 257 - b;
                    if (i >= n || outPos + k > rowStart + w) {
                        throw new IOException("PSD PackBits repeat overrun at row " + r);
                    }
                    byte v = data[off + i];
                    i++;
                    for (int j = 0; j < k; j++) {
                        chan[channel][outPos++] = v;
                    }
                }
                // b == 128: no-op
            }
            if (outPos - rowStart != w) {
                throw new IOException("PSD RLE row " + r + " decoded to " + (outPos - rowStart)
                        + " bytes, expected " + w);
            }
            chanPos[channel] = outPos;
            off += n;
        }
        for (int c = 0; c < channels; c++) {
            if (chanPos[c] != w * h) {
                throw new IOException("PSD channel " + c + " decoded to " + chanPos[c]
                        + " bytes, expected " + (w * h));
            }
        }

        byte[] px = new byte[w * h * 4];
        for (int i = 0; i < w * h; i++) {
            px[i * 4] = chan[0][i];
            px[i * 4 + 1] = chan[1][i];
            px[i * 4 + 2] = chan[2][i];
            px[i * 4 + 3] = chan[3][i];
        }
        return new DecodedImage(w, h, px);
    }

    private static int skipSection(byte[] data, int off, String name) throws IOException {
        if (off + 4 > data.length) {
            throw new IOException("PSD truncated: " + name + " length");
        }
        long len = u32(data, off);
        off += 4;
        if (len < 0 || off + len > data.length) {
            throw new IOException("PSD truncated: " + name + " section (" + len + " bytes)");
        }
        return (int) (off + len);
    }

    private static int u16(byte[] data, int off) throws IOException {
        return u16(data, off, "header");
    }

    private static int u16(byte[] data, int off, String what) throws IOException {
        if (off + 2 > data.length) {
            throw new IOException("PSD truncated: " + what);
        }
        return ((data[off] & 0xFF) << 8) | (data[off + 1] & 0xFF);
    }

    private static long u32(byte[] data, int off) throws IOException {
        if (off + 4 > data.length) {
            throw new IOException("PSD truncated: header");
        }
        return ((long) (data[off] & 0xFF) << 24)
                | ((long) (data[off + 1] & 0xFF) << 16)
                | ((long) (data[off + 2] & 0xFF) << 8)
                | (data[off + 3] & 0xFF);
    }
}
