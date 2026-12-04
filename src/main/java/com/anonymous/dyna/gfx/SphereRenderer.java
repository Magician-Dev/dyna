package com.anonymous.dyna.gfx;

import com.anonymous.dyna.world.SpherePart;

import static org.lwjgl.opengl.GL11.*;

public class SphereRenderer {
    public static void render(SpherePart sphere) {
        float radius = sphere.getRadius();
        int stacks = 24;
        int slices = 32;

        glPushMatrix();
        glTranslatef(sphere.x, sphere.y, sphere.z);

        glColor3f(sphere.red, sphere.green, sphere.blue);

        for (int i = 0; i < stacks; i++) {
            float phi1 = (float) (Math.PI * i / stacks);
            float phi2 = (float) (Math.PI * (i + 1) / stacks);

            glBegin(GL_TRIANGLE_STRIP);

            for (int j = 0; j <= slices; j++) {
                float shade = (((j / 3) + (i / 2)) % 2 == 0) ? 1f : 0.55f;
                glColor3f(sphere.red * shade, sphere.green * shade, sphere.blue * shade);

                float theta = (float) (2 * Math.PI * j / slices);

                float x1 = (float) (Math.sin(phi1) * Math.cos(theta));
                float y1 = (float) Math.cos(phi1);
                float z1 = (float) (Math.sin(phi1) * Math.sin(theta));

                float x2 = (float) (Math.sin(phi2) * Math.cos(theta));
                float y2 = (float) Math.cos(phi2);
                float z2 = (float) (Math.sin(phi2) * Math.sin(theta));

                glNormal3f(x1, y1, z1);
                glVertex3f(x1 * radius, y1 * radius, z1 * radius);

                glNormal3f(x2, y2, z2);
                glVertex3f(x2 * radius, y2 * radius, z2 * radius);
            }

            glEnd();
        }

        glPopMatrix();
    }
}
