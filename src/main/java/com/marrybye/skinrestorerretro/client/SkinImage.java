package com.marrybye.skinrestorerretro.client;

import java.awt.image.BufferedImage;

/**
 * Turns a downloaded skin into the 64x64 layout by the rules of Minecraft 26.4 (SkinTextureDownloader). Also accepts
 * larger skins with the same proportions.
 */
public final class SkinImage {

    public static final int HAT = 1;
    public static final int JACKET = 1 << 1;
    public static final int RIGHT_SLEEVE = 1 << 2;
    public static final int LEFT_SLEEVE = 1 << 3;
    public static final int RIGHT_PANTS = 1 << 4;
    public static final int LEFT_PANTS = 1 << 5;

    private static final int MAX_SIZE = 1024;
    /** The game does not draw pixels with an alpha of 0.1 or less. */
    private static final int MIN_VISIBLE_ALPHA = 26;

    /** Skin in the 64x64 layout. */
    public final BufferedImage modern;
    /** Upper half of the skin: the 64x32 layout that Minecraft 1.7.10 and other mods expect. */
    public final BufferedImage legacy;
    /** Bits of the second layer parts that have at least one visible pixel. */
    public final int layers;
    /** Whether a second layer has half-transparent pixels and needs blending. */
    public final boolean translucent;

    private final int size;
    private final int scale;
    private final int[] pixels;

    public SkinImage(BufferedImage source) {
        size = source.getWidth();
        int height = source.getHeight();
        if (size < 64 || size > MAX_SIZE || size % 64 != 0 || height != size && height != size / 2) {
            throw new IllegalArgumentException("Not a skin: " + size + "x" + height);
        }
        scale = size / 64;
        pixels = new int[size * size];
        source.getRGB(0, 0, size, height, pixels, 0, size);

        boolean oldFormat = height != size;
        if (oldFormat) {
            addLeftLimbs();
        }
        makeOpaque(0, 0, 32, 16);
        if (oldFormat) {
            removeSolidHat();
        }
        makeOpaque(0, 16, 64, 32);
        makeOpaque(16, 48, 48, 64);

        layers = layer(HAT, 32, 0, 64, 16) | layer(JACKET, 16, 32, 40, 48)
            | layer(RIGHT_SLEEVE, 40, 32, 56, 48)
            | layer(LEFT_SLEEVE, 48, 48, 64, 64)
            | layer(RIGHT_PANTS, 0, 32, 16, 48)
            | layer(LEFT_PANTS, 0, 48, 16, 64);
        translucent = findTranslucent();
        modern = toImage(size);
        legacy = toImage(size / 2);
    }

    /** Old skins have one arm and one leg. The left ones are their mirror images. */
    private void addLeftLimbs() {
        copyMirrored(4, 16, 16, 32, 4, 4);
        copyMirrored(8, 16, 16, 32, 4, 4);
        copyMirrored(0, 20, 24, 32, 4, 12);
        copyMirrored(4, 20, 16, 32, 4, 12);
        copyMirrored(8, 20, 8, 32, 4, 12);
        copyMirrored(12, 20, 16, 32, 4, 12);
        copyMirrored(44, 16, -8, 32, 4, 4);
        copyMirrored(48, 16, -8, 32, 4, 4);
        copyMirrored(40, 20, 0, 32, 4, 12);
        copyMirrored(44, 20, -8, 32, 4, 12);
        copyMirrored(48, 20, -16, 32, 4, 12);
        copyMirrored(52, 20, -8, 32, 4, 12);
    }

    private void copyMirrored(int x, int y, int offsetX, int offsetY, int width, int height) {
        int w = width * scale;
        for (int row = 0; row < height * scale; row++) {
            int from = (y * scale + row) * size + x * scale;
            int to = ((y + offsetY) * scale + row) * size + (x + offsetX) * scale;
            for (int column = 0; column < w; column++) {
                pixels[to + w - 1 - column] = pixels[from + column];
            }
        }
    }

    /** Old skins without transparency have a meaningless solid box in place of the hat. */
    private void removeSolidHat() {
        for (int y = 0; y < 32 * scale; y++) {
            for (int x = 32 * scale; x < size; x++) {
                if (pixels[y * size + x] >>> 24 < 128) {
                    return;
                }
            }
        }
        for (int y = 0; y < 32 * scale; y++) {
            for (int x = 32 * scale; x < size; x++) {
                pixels[y * size + x] &= 0xFFFFFF;
            }
        }
    }

    private void makeOpaque(int x0, int y0, int x1, int y1) {
        for (int y = y0 * scale; y < y1 * scale; y++) {
            for (int x = x0 * scale; x < x1 * scale; x++) {
                pixels[y * size + x] |= 0xFF000000;
            }
        }
    }

    private int layer(int bit, int x0, int y0, int x1, int y1) {
        for (int y = y0 * scale; y < y1 * scale; y++) {
            for (int x = x0 * scale; x < x1 * scale; x++) {
                if (pixels[y * size + x] >>> 24 >= MIN_VISIBLE_ALPHA) {
                    return bit;
                }
            }
        }
        return 0;
    }

    private boolean findTranslucent() {
        for (int pixel : pixels) {
            int alpha = pixel >>> 24;
            if (alpha >= MIN_VISIBLE_ALPHA && alpha < 255) {
                return true;
            }
        }
        return false;
    }

    private BufferedImage toImage(int height) {
        BufferedImage image = new BufferedImage(size, height, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(0, 0, size, height, pixels, 0, size);
        return image;
    }
}
