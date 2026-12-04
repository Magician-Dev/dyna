package com.anonymous.dyna;

import com.anonymous.dyna.gfx.Renderer;
import com.anonymous.dyna.world.World;
import org.lwjgl.*;
import org.lwjgl.glfw.*;
import org.lwjgl.opengl.GL;
import org.lwjgl.system.*;

import java.nio.*;

import static org.lwjgl.glfw.Callbacks.*;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.system.MemoryStack.*;
import static org.lwjgl.system.MemoryUtil.*;

public class Main {
    public static World world;
    public static Player player;
    private Renderer renderer;
    private long window;
    private static boolean mouseGrabbed = true;

    public static int windowWidth = 800;
    public static int windowHeight = 600;

    private double lastFrame;

    public void run(){
        System.out.println("Hello LWJGL version: " + Version.getVersion());

        init();
        loop();

        glfwFreeCallbacks(window);
        glfwDestroyWindow(window);

        glfwTerminate();
        glfwSetErrorCallback(null).free();
    }

    private void init(){
        renderer = new Renderer();
        player = new Player();
        world = new World();

        GLFWErrorCallback.createPrint(System.err).set();

        if(!glfwInit()){
            throw new IllegalStateException("Unable to initialize GLFW");
        }

        glfwDefaultWindowHints();
        glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
        glfwWindowHint(GLFW_RESIZABLE, GLFW_TRUE);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 2);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 1);
        glfwWindowHint(GLFW_DOUBLEBUFFER, GLFW_TRUE);
        glfwWindowHint(GLFW_DEPTH_BITS, 24);

        window = glfwCreateWindow(windowWidth, windowHeight, "Game", NULL, NULL);
        if(window == NULL){
            throw new RuntimeException("Failed to create the LWJGL window");
        }

        glfwSetKeyCallback(window, (window, key, scancode, action, mods) -> {
            if(key == GLFW_KEY_ESCAPE && action == GLFW_RELEASE){
                glfwSetWindowShouldClose(window, true);
            }
            if (key == GLFW_KEY_E && action == GLFW_PRESS) {
                player.testExplosion();
            }
        });

        glfwSetCursorPosCallback(window, (window, xpos, ypos) -> {
            player.mouseMove(xpos, ypos);
        });

        try ( MemoryStack stack = stackPush() ) {
            IntBuffer pWidth = stack.mallocInt(1);
            IntBuffer pHeight = stack.mallocInt(1);

            glfwGetWindowSize(window, pWidth, pHeight);

            GLFWVidMode vidmode = glfwGetVideoMode(glfwGetPrimaryMonitor());

            glfwSetWindowPos(window, (vidmode.width() - pWidth.get(0)) / 2, (vidmode.height() - pHeight.get(0)) / 2);
        }

        glfwMakeContextCurrent(window);
        GL.createCapabilities();
        glfwSwapInterval(1);

        if(mouseGrabbed) {
            glfwSetInputMode(window, GLFW_CURSOR, GLFW_CURSOR_DISABLED);
        }else{
            glfwSetInputMode(window, GLFW_CURSOR, GLFW_CURSOR_NORMAL);
        }

        renderer = new Renderer();
        player = new Player();
        world = new World();

        renderer.init();
        player.init();
        world.initGraphics();

        world.createDefaultWorld();
        lastFrame = glfwGetTime();

        glfwShowWindow(window);
    }

    private void loop() {
        while (!glfwWindowShouldClose(window)) {
            glfwPollEvents();

            double currentFrame = glfwGetTime();
            float deltaTime = (float) (currentFrame - lastFrame);
            lastFrame = currentFrame;

            player.update(window, deltaTime);   // input -> velocity
            Main.world.step(deltaTime);         // physics
            player.syncFromPhysics();           // position + camera after physics
            renderer.beginFrame();
            player.render();
            world.render();

            glfwSwapBuffers(window);
        }
    }

    static void main() {
        new Main().run();
    }
}
