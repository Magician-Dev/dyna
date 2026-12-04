package com.anonymous.dyna.gfx;

import com.anonymous.dyna.world.Part;

import static org.lwjgl.opengl.GL11.*;

public class BoxRenderer {
    public static void render(Part part) {
        float x = part.x;
        float y = part.y;
        float z = part.z;

        float hx = part.width / 2.0F;
        float hy = part.height / 2.0F;
        float hz = part.depth / 2.0F;

        glPushMatrix();

        glTranslatef(x, y, z);

        glColor3f(part.red, part.green, part.blue);

        glBegin(GL_QUADS);

        glNormal3f(0, 0, 1);

        glVertex3f(-hx, -hy, hz);
        glVertex3f(hx, -hy, hz);
        glVertex3f(hx, hy, hz);
        glVertex3f(-hx, hy, hz);

        glNormal3f(0, 0, -1);

        glVertex3f(hx, -hy, -hz);
        glVertex3f(-hx, -hy, -hz);
        glVertex3f(-hx, hy, -hz);
        glVertex3f(hx, hy, -hz);

        glNormal3f(-1, 0, 0);

        glVertex3f(-hx, -hy, -hz);
        glVertex3f(-hx, -hy, hz);
        glVertex3f(-hx, hy, hz);
        glVertex3f(-hx, hy, -hz);

        glNormal3f(1, 0, 0);

        glVertex3f(hx, -hy, hz);
        glVertex3f(hx, -hy, -hz);
        glVertex3f(hx, hy, -hz);
        glVertex3f(hx, hy, hz);

        glNormal3f(0, 1, 0);

        glVertex3f(-hx, hy, hz);
        glVertex3f(hx, hy, hz);
        glVertex3f(hx, hy, -hz);
        glVertex3f(-hx, hy, -hz);

        glNormal3f(0, -1, 0);

        glVertex3f(-hx, -hy, -hz);
        glVertex3f(hx, -hy, -hz);
        glVertex3f(hx, -hy, hz);
        glVertex3f(-hx, -hy, hz);

        glEnd();

        glPopMatrix();
    }
}
