package com.anonymous.dyna.gfx;

import com.anonymous.dyna.world.Face;
import com.anonymous.dyna.world.Part;
import com.anonymous.dyna.world.Surface;

import static org.lwjgl.opengl.GL11.*;

public class BoxRenderer {
    /** How many world units one stud covers. 1 = one stud per unit. */
    private static final float STUD_SIZE = 1f;

    public static void render(Part p) {
        float hw = p.width / 2f, hh = p.height / 2f, hd = p.depth / 2f;
        float x0 = p.x - hw, x1 = p.x + hw;
        float y0 = p.y - hh, y1 = p.y + hh;
        float z0 = p.z - hd, z1 = p.z + hd;

        // texture extents in studs (UV units)
        float w = p.width / STUD_SIZE, h = p.height / STUD_SIZE, d = p.depth / STUD_SIZE;

        glPushAttrib(GL_ENABLE_BIT | GL_TEXTURE_BIT | GL_LIGHTING_BIT | GL_CURRENT_BIT);
        glEnable(GL_COLOR_MATERIAL);
        glColorMaterial(GL_FRONT_AND_BACK, GL_AMBIENT_AND_DIFFUSE);

        // pass 1: plain faces
        glDisable(GL_TEXTURE_2D);
        glColor3f(p.red, p.green, p.blue);
        glBegin(GL_QUADS);
        for (Face f : Face.values()) {
            if (p.getSurface(f) == Surface.PLAIN) face(f, x0, x1, y0, y1, z0, z1, w, h, d);
        }
        glEnd();

        // pass 2: studded faces
        if (p.hasSurface(Surface.STUDS)) {
            glEnable(GL_TEXTURE_2D);
            glBindTexture(GL_TEXTURE_2D, TextureLoader.getStudTexture());
            glTexEnvi(GL_TEXTURE_ENV, GL_TEXTURE_ENV_MODE, GL_MODULATE);
            glColor3f(p.red, p.green, p.blue);
            glBegin(GL_QUADS);
            for (Face f : Face.values()) {
                if (p.getSurface(f) == Surface.STUDS) face(f, x0, x1, y0, y1, z0, z1, w, h, d);
            }
            glEnd();
        }

        glPopAttrib();
    }

    private static void v(float u, float v, float x, float y, float z) {
        glTexCoord2f(u, v);
        glVertex3f(x, y, z);
    }

    /** Counter-clockwise from outside. UVs run in studs, oriented so the texture never mirrors. */
    private static void face(Face f, float x0, float x1, float y0, float y1, float z0, float z1,
                             float w, float h, float d) {
        switch (f) {
            case TOP -> {
                glNormal3f(0, 1, 0);
                v(0, d, x0, y1, z1); v(w, d, x1, y1, z1); v(w, 0, x1, y1, z0); v(0, 0, x0, y1, z0);
            }
            case BOTTOM -> {
                glNormal3f(0, -1, 0);
                v(0, 0, x0, y0, z0); v(w, 0, x1, y0, z0); v(w, d, x1, y0, z1); v(0, d, x0, y0, z1);
            }
            case FRONT -> {  // -Z
                glNormal3f(0, 0, -1);
                v(0, 0, x1, y0, z0); v(w, 0, x0, y0, z0); v(w, h, x0, y1, z0); v(0, h, x1, y1, z0);
            }
            case BACK -> {   // +Z
                glNormal3f(0, 0, 1);
                v(0, 0, x0, y0, z1); v(w, 0, x1, y0, z1); v(w, h, x1, y1, z1); v(0, h, x0, y1, z1);
            }
            case LEFT -> {   // -X
                glNormal3f(-1, 0, 0);
                v(0, 0, x0, y0, z0); v(d, 0, x0, y0, z1); v(d, h, x0, y1, z1); v(0, h, x0, y1, z0);
            }
            case RIGHT -> {  // +X
                glNormal3f(1, 0, 0);
                v(0, 0, x1, y0, z1); v(d, 0, x1, y0, z0); v(d, h, x1, y1, z0); v(0, h, x1, y1, z1);
            }
        }
    }
}