package com.marrybye.skinrestorerretro.client;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.awt.image.BufferedImage;

import org.junit.Test;

public class SkinImageTest {

    private static BufferedImage image(int width, int height, int color) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                image.setRGB(x, y, color);
            }
        }
        return image;
    }

    @Test
    public void oldSkinGetsMirroredLeftLimbs() {
        BufferedImage old = image(64, 32, 0);
        old.setRGB(4, 20, 0xFF112233); // front of the right leg, outer edge
        old.setRGB(44, 20, 0xFF445566); // front of the right arm, outer edge
        SkinImage skin = new SkinImage(old);
        assertEquals(0xFF112233, skin.modern.getRGB(23, 52));
        assertEquals(0xFF445566, skin.modern.getRGB(39, 52));
        assertEquals(0, skin.layers);
        assertFalse(skin.translucent);
    }

    @Test
    public void solidHatIsRemovedOnlyFromOldSkins() {
        assertEquals(0, new SkinImage(image(64, 32, 0xFF808080)).layers);
        assertEquals(63, new SkinImage(image(64, 64, 0xFF808080)).layers);
    }

    @Test
    public void baseIsOpaqueAndLayersKeepTheirAlpha() {
        SkinImage skin = new SkinImage(image(64, 64, 0x80808080));
        assertEquals(0xFF808080, skin.modern.getRGB(8, 8)); // face
        assertEquals(0xFF808080, skin.modern.getRGB(36, 52)); // left arm
        assertEquals(0x80808080, skin.modern.getRGB(40, 8)); // hat
        assertEquals(0x80808080, skin.modern.getRGB(20, 36)); // jacket
        assertTrue(skin.translucent);
    }

    @Test
    public void onlyLayersWithPixelsAreDrawn() {
        BufferedImage source = image(64, 64, 0);
        source.setRGB(50, 50, 0xFFFFFFFF);
        assertEquals(SkinImage.LEFT_SLEEVE, new SkinImage(source).layers);
    }

    @Test
    public void legacyTextureIsTheUpperHalf() {
        SkinImage skin = new SkinImage(image(128, 128, 0xFF010203));
        assertEquals(128, skin.legacy.getWidth());
        assertEquals(64, skin.legacy.getHeight());
        assertEquals(0xFF010203, skin.legacy.getRGB(127, 63));
    }

    @Test(expected = IllegalArgumentException.class)
    public void otherSizesAreRejected() {
        new SkinImage(image(64, 48, 0));
    }
}
