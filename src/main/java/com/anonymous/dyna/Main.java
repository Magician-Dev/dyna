package com.anonymous.dyna;

import com.anonymous.dyna.gfx.Renderer;
import com.anonymous.dyna.sound.AudioManager;
import com.anonymous.dyna.world.World;
import org.lwjgl.*;
import org.lwjgl.glfw.*;
import org.lwjgl.openal.AL;
import org.lwjgl.openal.ALC;
import org.lwjgl.openal.ALCCapabilities;
import org.lwjgl.openal.ALCapabilities;
import org.lwjgl.opengl.GL;
import org.lwjgl.system.*;

import java.nio.*;

import static org.lwjgl.glfw.Callbacks.*;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.system.MemoryStack.*;
import static org.lwjgl.system.MemoryUtil.*;

import static org.lwjgl.openal.ALC11.*;

public class Main {
    public static World world;
    public static Player player;
    private Renderer renderer;
    public static long window;
    private static boolean mouseGrabbed = true;

    private int windowedX = 0;
    private int windowedY = 0;
    private int windowedWidth = 1024;
    private int windowedHeight = 768;
    public static int windowWidth = 1024;
    public static int windowHeight = 768;

    public long audioContext, audioDevice;

    private boolean fullscreen;

    private double lastFrame;

    public void run(){
        System.out.println("Hello LWJGL version: " + Version.getVersion());

        init();
        loop();

        glfwFreeCallbacks(window);
        glfwDestroyWindow(window);

        alcDestroyContext(audioContext);
        alcCloseDevice(audioDevice);

        glfwTerminate();
        glfwSetErrorCallback(null).free();
    }

    private void updateViewport(int width, int height) {

        float targetAspect = 4.0f / 3.0f;
        float windowAspect = (float) width / height;

        int viewportWidth;
        int viewportHeight;

        if (windowAspect > targetAspect) {
            // Screen is wider than 4:3
            viewportHeight = height;
            viewportWidth = (int) (height * targetAspect);
        } else {
            // Screen is taller than 4:3
            viewportWidth = width;
            viewportHeight = (int) (width / targetAspect);
        }

        int x = (width - viewportWidth) / 2;
        int y = (height - viewportHeight) / 2;

        glViewport(x, y, viewportWidth, viewportHeight);
    }

    private void toggleFullscreen() {
        long monitor = glfwGetPrimaryMonitor();

        if (!fullscreen) {
            try (MemoryStack stack = stackPush()) {
                IntBuffer x = stack.mallocInt(1);
                IntBuffer y = stack.mallocInt(1);
                IntBuffer width = stack.mallocInt(1);
                IntBuffer height = stack.mallocInt(1);

                glfwGetWindowPos(window, x, y);
                glfwGetWindowSize(window, width, height);

                windowedX = x.get(0);
                windowedY = y.get(0);
                windowedWidth = width.get(0);
                windowedHeight = height.get(0);
            }
            GLFWVidMode mode = glfwGetVideoMode(monitor);
            glfwSetWindowMonitor(window, monitor, 0, 0, mode.width(), mode.height(), mode.refreshRate());
            fullscreen = true;

        }else{
            glfwSetWindowMonitor(window, NULL, windowedX, windowedY, windowedWidth, windowedHeight, GLFW_DONT_CARE);
            fullscreen = false;
        }
    }

    private void init(){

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
            if(key == GLFW_KEY_E && action == GLFW_PRESS) {
                player.action();
            }
            if(key == GLFW_KEY_F11 && action == GLFW_RELEASE){
                toggleFullscreen();
            }
            if (key == GLFW_KEY_F && action == GLFW_PRESS) {
                player.togglePin();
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

        glfwSetFramebufferSizeCallback(window, (win, width, height) -> {
            updateViewport(width, height);
        });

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

        String defaultDeviceName = alcGetString(0, ALC_DEFAULT_DEVICE_SPECIFIER);
        audioDevice = alcOpenDevice(defaultDeviceName);

        int[] attributes = {0};
        audioContext = alcCreateContext(audioDevice, attributes);
        alcMakeContextCurrent(audioContext);

        ALCCapabilities alcCapabilities = ALC.createCapabilities(audioDevice);
        ALCapabilities alCapabilities = AL.createCapabilities(alcCapabilities);

        if(!alCapabilities.OpenAL10 && !alCapabilities.OpenAL11){
            assert false : "Audio library not supported";
        }

        AudioManager.init();
    }

    private void loop() {
        while (!glfwWindowShouldClose(window)) {
            glfwPollEvents();

            double currentFrame = glfwGetTime();
            float deltaTime = (float) (currentFrame - lastFrame);
            lastFrame = currentFrame;

            player.update(window, deltaTime);
            Main.world.step(deltaTime);
            player.syncFromPhysics();
            renderer.beginFrame();
            player.camera.apply();
            world.render();
            player.drawGUI();

            glfwSwapBuffers(window);
        }
    }

    static void main() {
        new Main().run();
    }
}
