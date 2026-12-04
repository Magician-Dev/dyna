package com.anonymous.dyna;

import static org.lwjgl.opengl.GL11.*;

public class Camera {
    public float x, y, z, pitch, yaw;

    public Camera(){
        this.x = 0;
        this.y = 5;
        this.z = 10;
        this.pitch = 20;
        this.yaw = 0;
    }

    public void setupProjection(int width, int height){
        if(height <= 0){
            return;
        }

        float aspect = (float) width / (float) height;

        glViewport(0, 0, width, height);    //make rendering cover the entire window

        glMatrixMode(GL_PROJECTION);            //set the projection matrix
        glLoadIdentity();                       //(load it)

        float near = 0.1F;
        float far = 1000F;
        float fov = 70F;

        float top = (float) (near * Math.tan(Math.toRadians(fov / 2.0)));
        float right = top * aspect;

        glFrustum(-right, right, -top, top, near, far);     //create the perspective projection

        glMatrixMode(GL_MODELVIEW);                         //switch back to the other matrix
    }

    public void apply() {
        glLoadIdentity();

        glRotatef(pitch, 1, 0, 0);
        glRotatef(yaw, 0, 1, 0);

        glTranslatef(-x, -y, -z);
    }
}
