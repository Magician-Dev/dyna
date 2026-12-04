package com.anonymous.dyna.gfx;

import com.anonymous.dyna.world.SpherePart;
import com.anonymous.dyna.world.Surface;

import static org.lwjgl.opengl.GL11.*;

public class SphereRenderer {
    private static final float STUD_SIZE = 1f;
    private static final boolean ROLL_MARKERS = false;

    public static void render(SpherePart s) {
        float r = s.getRadius();
        int stacks = 24, slices = 32;
        boolean studs = s.hasSurface(Surface.STUDS);

        // whole-number repeat counts so the texture wraps cleanly around the sphere
        float repeatsU = Math.max(1, Math.round((float) (2 * Math.PI * r) / STUD_SIZE));
        float repeatsV = Math.max(1, Math.round((float) (Math.PI * r) / STUD_SIZE));

        glPushAttrib(GL_ENABLE_BIT | GL_TEXTURE_BIT | GL_LIGHTING_BIT | GL_CURRENT_BIT);
        glEnable(GL_COLOR_MATERIAL);
        glColorMaterial(GL_FRONT_AND_BACK, GL_AMBIENT_AND_DIFFUSE);

        if (studs) {
            glEnable(GL_TEXTURE_2D);
            glBindTexture(GL_TEXTURE_2D, TextureLoader.getStudTexture());
            glTexEnvi(GL_TEXTURE_ENV, GL_TEXTURE_ENV_MODE, GL_MODULATE);
            glColor3f(s.red, s.green, s.blue);
        } else {
            glDisable(GL_TEXTURE_2D);
        }

        glPushMatrix();
        glTranslatef(s.x, s.y, s.z);

        for (int i = 0; i < stacks; i++) {
            double lat0 = Math.PI * (-0.5 + (double) i / stacks);
            double lat1 = Math.PI * (-0.5 + (double) (i + 1) / stacks);
            float v0 = repeatsV * i / stacks;
            float v1 = repeatsV * (i + 1) / stacks;

            glBegin(GL_QUAD_STRIP);
            for (int j = 0; j <= slices; j++) {
                double lng = 2 * Math.PI * j / slices;
                float cx = (float) Math.cos(lng), cz = (float) Math.sin(lng);
                float u = repeatsU * j / slices;

                if (!studs) {
                    float shade = (ROLL_MARKERS && (((j / 4) + (i / 3)) % 2 != 0)) ? 0.6f : 1f;
                    glColor3f(s.red * shade, s.green * shade, s.blue * shade);
                }

                glNormal3f(cx * (float) Math.cos(lat0), (float) Math.sin(lat0), cz * (float) Math.cos(lat0));
                glTexCoord2f(u, v0);
                glVertex3f(r * cx * (float) Math.cos(lat0), r * (float) Math.sin(lat0), r * cz * (float) Math.cos(lat0));

                glNormal3f(cx * (float) Math.cos(lat1), (float) Math.sin(lat1), cz * (float) Math.cos(lat1));
                glTexCoord2f(u, v1);
                glVertex3f(r * cx * (float) Math.cos(lat1), r * (float) Math.sin(lat1), r * cz * (float) Math.cos(lat1));
            }
            glEnd();
        }

        glPopMatrix();
        glPopAttrib();
    }
}