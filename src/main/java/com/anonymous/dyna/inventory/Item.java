package com.anonymous.dyna.inventory;

import com.anonymous.dyna.Main;

import java.awt.image.BufferedImage;
import java.nio.file.Path;

import static org.lwjgl.glfw.GLFW.*;

public abstract class Item {
    public String iconPath;
    public boolean selected;
    public int id;

    protected Item(String iconPath, int id){
        this.iconPath = iconPath;
        this.id = id;
    }

    public void update(){
        boolean space = glfwGetKey(Main.window, id + 48) == GLFW_PRESS;
        if(space){
            selected = true;
        }
    }
}
