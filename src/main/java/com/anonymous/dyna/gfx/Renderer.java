package com.anonymous.dyna.gfx;

import org.lwjgl.opengl.GL;
import static org.lwjgl.opengl.GL11.*;

public class Renderer {
    public Renderer(){}

    private void setupLighting(){
        glEnable(GL_LIGHTING);      //self-explanatory
        glEnable(GL_LIGHT0);        //adds a light source

        glLightfv(GL_LIGHT0, GL_POSITION, new float[] {-0.5F, 1.0F, 0.5F, 0.0F});   //set lighting to be directional
        glLightfv(GL_LIGHT0, GL_AMBIENT, new float[] {0.45F, 0.45F, 0.45F, 1.0F});  //set gray ambient
        glLightfv(GL_LIGHT0, GL_DIFFUSE, new float[] {0.85f, 0.85F, 0.85F, 1.0F});  //diffuse light
        glLightfv(GL_LIGHT0, GL_SPECULAR, new float[] {0.1F, 0.1F, 0.1F, 1.0F});    //set specular (shiniest parts)
    }

    public void init(){
       // GL.createCapabilities();

        System.out.println("GPU: " + glGetString(GL_RENDERER)); //removal

        //glClearColor(105F / 255F, 180F / 255F, 255F / 255F, 1F);    //clear color
        glClearColor(0, 0, 0, 0);

        glEnable(GL_DEPTH_TEST);    //properly sets the 3d drawing order
        glDepthFunc(GL_LEQUAL);     //makes it so the depth test passes if less than or equal

        glEnable(GL_CULL_FACE);     //stops rendering of unnecessary faces (the ones you can't see)
        glCullFace(GL_BACK);        //culls back faces after setting GL_CULL_FACE

        glEnable(GL_NORMALIZE);     //makes lighting work... somehow
        glShadeModel(GL_SMOOTH);    //interpolates colors between polygon vertices (like color antialiasing)

        glEnable(GL_COLOR_MATERIAL);                                    //enables the color material for the line below
        glColorMaterial(GL_FRONT_AND_BACK, GL_AMBIENT_AND_DIFFUSE);     //makes it so lighting shades properly

        setupLighting();
    }

    public void beginFrame() {
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
    }
}
