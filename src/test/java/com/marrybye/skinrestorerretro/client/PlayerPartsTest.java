package com.marrybye.skinrestorerretro.client;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.List;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelBox;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.model.PositionTextureVertex;
import net.minecraft.client.model.TexturedQuad;

import org.junit.Test;

import cpw.mods.fml.relauncher.ReflectionHelper;

/** Compares every corner and texture coordinate with PlayerModel and ModelPart.Cube of Minecraft 26.4. */
public class PlayerPartsTest {

    private static final float DELTA = 1.0E-5F;

    @Test
    public void wideModelMatches() {
        check(false);
    }

    @Test
    public void slimModelMatches() {
        check(true);
    }

    private static void check(boolean slim) {
        ModelBiped model = new ModelBiped();
        PlayerParts.modern(slim)
            .applyTo(model);
        int arm = slim ? 3 : 4;
        float rightArm = slim ? -2 : -3;

        part("head", model.bipedHead, 0, 0, 0);
        cube("head", model.bipedHead, 0, 0, -4, -8, -4, 8, 8, 8, 0);
        part("hat", model.bipedHeadwear, 0, 0, 0);
        cube("hat", model.bipedHeadwear, 32, 0, -4, -8, -4, 8, 8, 8, 0.5F);
        part("body", model.bipedBody, 0, 0, 0);
        cube("body", model.bipedBody, 16, 16, -4, 0, -2, 8, 12, 4, 0);
        cube("jacket", layer(model.bipedBody), 16, 32, -4, 0, -2, 8, 12, 4, 0.25F);
        part("right arm", model.bipedRightArm, -5, 2, 0);
        cube("right arm", model.bipedRightArm, 40, 16, rightArm, -2, -2, arm, 12, 4, 0);
        cube("right sleeve", layer(model.bipedRightArm), 40, 32, rightArm, -2, -2, arm, 12, 4, 0.25F);
        part("left arm", model.bipedLeftArm, 5, 2, 0);
        cube("left arm", model.bipedLeftArm, 32, 48, -1, -2, -2, arm, 12, 4, 0);
        cube("left sleeve", layer(model.bipedLeftArm), 48, 48, -1, -2, -2, arm, 12, 4, 0.25F);
        part("right leg", model.bipedRightLeg, -1.9F, 12, 0);
        cube("right leg", model.bipedRightLeg, 0, 16, -2, 0, -2, 4, 12, 4, 0);
        cube("right pants", layer(model.bipedRightLeg), 0, 32, -2, 0, -2, 4, 12, 4, 0.25F);
        part("left leg", model.bipedLeftLeg, 1.9F, 12, 0);
        cube("left leg", model.bipedLeftLeg, 16, 48, -2, 0, -2, 4, 12, 4, 0);
        cube("left pants", layer(model.bipedLeftLeg), 0, 48, -2, 0, -2, 4, 12, 4, 0.25F);
    }

    private static ModelRenderer layer(ModelRenderer part) {
        assertEquals(1, part.childModels.size());
        ModelRenderer layer = (ModelRenderer) part.childModels.get(0);
        part("layer", layer, 0, 0, 0);
        return layer;
    }

    private static void part(String name, ModelRenderer part, float x, float y, float z) {
        assertEquals(name, x, part.rotationPointX, DELTA);
        assertEquals(name, y, part.rotationPointY, DELTA);
        assertEquals(name, z, part.rotationPointZ, DELTA);
    }

    private static void cube(String name, ModelRenderer part, int u, int v, float x, float y, float z, int width,
        int height, int depth, float grow) {
        assertEquals(name, 1, part.cubeList.size());
        TexturedQuad[] quads = ReflectionHelper
            .getPrivateValue(ModelBox.class, (ModelBox) part.cubeList.get(0), "quadList", "field_78254_i");
        float x0 = x - grow, y0 = y - grow, z0 = z - grow;
        float x1 = x + width + grow, y1 = y + height + grow, z1 = z + depth + grow;
        float[] t0 = { x0, y0, z0 }, t1 = { x1, y0, z0 }, t2 = { x1, y1, z0 }, t3 = { x0, y1, z0 };
        float[] l0 = { x0, y0, z1 }, l1 = { x1, y0, z1 }, l2 = { x1, y1, z1 }, l3 = { x0, y1, z1 };
        int u1 = u + depth, u2 = u1 + width, u22 = u2 + width, u3 = u2 + depth, u4 = u3 + width;
        int v1 = v + depth, v2 = v1 + height;
        // ModelBox keeps the faces in this order: east, west, down, up, north, south.
        quad(name + " east", quads[0], u2, v1, u3, v2, l1, t1, t2, l2);
        quad(name + " west", quads[1], u, v1, u1, v2, t0, l0, l3, t3);
        quad(name + " down", quads[2], u1, v, u2, v1, l1, l0, t0, t1);
        quad(name + " up", quads[3], u2, v1, u22, v, t2, t3, l3, l2);
        quad(name + " north", quads[4], u1, v1, u2, v2, t1, t0, t3, t2);
        quad(name + " south", quads[5], u3, v1, u4, v2, l0, l1, l2, l3);
    }

    private static void quad(String name, TexturedQuad quad, int u0, int v0, int u1, int v1, float[]... corners) {
        List<float[]> uv = Arrays
            .asList(new float[] { u1, v0 }, new float[] { u0, v0 }, new float[] { u0, v1 }, new float[] { u1, v1 });
        for (int i = 0; i < 4; i++) {
            PositionTextureVertex vertex = quad.vertexPositions[i];
            assertEquals(name, corners[i][0], vertex.vector3D.xCoord, DELTA);
            assertEquals(name, corners[i][1], vertex.vector3D.yCoord, DELTA);
            assertEquals(name, corners[i][2], vertex.vector3D.zCoord, DELTA);
            assertEquals(name, uv.get(i)[0] / 64, vertex.texturePositionX, DELTA);
            assertEquals(name, uv.get(i)[1] / 64, vertex.texturePositionY, DELTA);
        }
    }
}
