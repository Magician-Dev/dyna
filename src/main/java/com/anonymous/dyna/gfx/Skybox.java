package com.anonymous.dyna.gfx;

import static org.lwjgl.opengl.GL11.*;

public class Skybox {
    private int[] textures = new int[6];
    private float size = 500F;

    public Skybox(int right, int left, int top, int bottom, int front, int back){
        textures[0] = right;
        textures[1] = left;
        textures[2] = top;
        textures[3] = bottom;
        textures[4] = front;
        textures[5] = back;
    }

    private static final float[][] UV = {{0, 1}, {1, 1}, {1, 0}, {0, 0}};

    private int topRotation = 1;
    private int bottomRotation = 3;

    private void drawFace(int texture,
                          float x1, float y1, float z1,
                          float x2, float y2, float z2,
                          float x3, float y3, float z3,
                          float x4, float y4, float z4) {
        drawFace(texture, 0, x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4);
    }

    private void drawFace(int texture, int rot,
                          float x1, float y1, float z1,
                          float x2, float y2, float z2,
                          float x3, float y3, float z3,
                          float x4, float y4, float z4) {
        float[][] v = {{x1, y1, z1}, {x2, y2, z2}, {x3, y3, z3}, {x4, y4, z4}};

        glBindTexture(GL_TEXTURE_2D, textures[texture]);
        glBegin(GL_QUADS);
        for (int i = 0; i < 4; i++) {
            float[] uv = UV[(i + rot) & 3];
            glTexCoord2f(uv[0], uv[1]);
            glVertex3f(v[i][0], v[i][1], v[i][2]);
        }
        glEnd();
    }

    public void render(float cameraX, float cameraY, float cameraZ){
        glPushAttrib(GL_ENABLE_BIT | GL_DEPTH_BUFFER_BIT | GL_CURRENT_BIT
                | GL_TEXTURE_BIT | GL_COLOR_BUFFER_BIT);
        glPushMatrix();

        glTranslatef(cameraX, cameraY, cameraZ);

        glDisable(GL_LIGHTING);
        glDisable(GL_FOG);
        glDisable(GL_CULL_FACE);
        glDisable(GL_DEPTH_TEST);
        glDisable(GL_BLEND);
        glDepthMask(false);
        glEnable(GL_TEXTURE_2D);
        glTexEnvi(GL_TEXTURE_ENV, GL_TEXTURE_ENV_MODE, GL_REPLACE); // ignore vertex color entirely

        glColor3f(1, 1, 1);
        drawFace(0,
                size, -size, -size,
                size, -size, size,
                size, size, size,
                size, size, -size);

        drawFace(1,
                -size, -size, size,
                -size, -size, -size,
                -size, size, -size,
                -size, size, size);

        drawFace(2, topRotation,
                -size, size, -size,
                size, size, -size,
                size, size, size,
                -size, size, size);

        drawFace(3, bottomRotation,
                -size, -size, size,
                size, -size, size,
                size, -size, -size,
                -size, -size, -size);

        drawFace(4,
                -size, -size, -size,
                size, -size, -size,
                size, size, -size,
                -size, size, -size);

        drawFace(5,
                size, -size, size,
                -size, -size, size,
                -size, size, size,
                size, size, size);

        glEnable(GL_CULL_FACE);
        glEnable(GL_LIGHTING);

        glPopMatrix();
        glPopAttrib();
    }
}
