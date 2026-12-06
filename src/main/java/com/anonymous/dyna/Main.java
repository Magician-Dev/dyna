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
import org.lwjgl.stb.STBImage;
import org.lwjgl.stb.STBImageResize;
import org.lwjgl.system.*;

import java.io.IOException;
import java.io.InputStream;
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

    public static long defaultCursor;
    public static long osCursor;
    public static long crosshair;
    public static long reloadingCrosshair;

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

            if(!player.rightMouseDown){
                player.lastCx = xpos;
                player.lastCy = ypos;
            }
        });
        glfwSetMouseButtonCallback(window, (win, button, action, mods) -> player.onMouseButton(button, action));
        glfwSetScrollCallback(window, (win, xoff, yoff) -> player.onScroll((float) yoff));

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

        osCursor = glfwCreateStandardCursor(GLFW_ARROW_CURSOR);
        defaultCursor = loadCursor("defaultmouse.png");
        crosshair = loadCursor("GunCursor.png");
        reloadingCrosshair = loadCursor("GunWaitCursor.png");

        glfwSetCursor(window, defaultCursor);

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

    public static long loadCursor(String path){
        try (InputStream stream = Main.class.getResourceAsStream("/" + path)) {
            if (stream == null){
                throw new RuntimeException("Cursor resource not found: " + path);
            }

            byte[] bytes = stream.readAllBytes();

            ByteBuffer buffer = BufferUtils.createByteBuffer(bytes.length);
            buffer.put(bytes);
            buffer.flip();

            try (MemoryStack stack = stackPush()){
                IntBuffer width = stack.mallocInt(1);
                IntBuffer height = stack.mallocInt(1);
                IntBuffer channels = stack.mallocInt(1);

                ByteBuffer image = STBImage.stbi_load_from_memory(buffer, width, height, channels, 4);

                if (image == null){
                    throw new RuntimeException("Failed to decode cursor: " + STBImage.stbi_failure_reason());
                }

                float scale = 1.5f;

                int originalWidth = width.get(0);
                int originalHeight = height.get(0);

                int newWidth = Math.round(originalWidth * scale);
                int newHeight = Math.round(originalHeight * scale);

                ByteBuffer resizedImage = BufferUtils.createByteBuffer(newWidth * newHeight * 4);
                STBImageResize.stbir_resize_uint8_srgb(image, originalWidth, originalHeight, 0, resizedImage, newWidth, newHeight, 0, STBImage.STBI_rgb_alpha);

                try{
                    GLFWImage cursorImage = GLFWImage.malloc(stack).width(newWidth).height(newHeight).pixels(resizedImage);
                    return glfwCreateCursor(cursorImage, 0, 0);
                }finally{
                    STBImage.stbi_image_free(image);
                }
            }
        }catch (IOException e){
            throw new RuntimeException("Failed to read cursor resource", e);
        }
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
