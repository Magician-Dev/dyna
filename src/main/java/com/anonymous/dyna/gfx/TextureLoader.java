package com.anonymous.dyna.gfx;

import org.lwjgl.BufferUtils;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;

import org.lwjgl.opengl.GL14;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL12.GL_CLAMP_TO_EDGE;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL12.GL_CLAMP_TO_EDGE;

public class TextureLoader {
    private static int studTexture = 0;
    private static final float TILED_TARGET_BRIGHTNESS = 0.9f;

    public static int getStudTexture() {
        if (studTexture == 0) studTexture = loadTexture("/stud.png", true);
        return studTexture;
    }

    public static int loadTexture(String path) {
        return loadTexture(path, false);
    }

    public static int loadTexture(String path, boolean tiled) {
        BufferedImage image;

        try {
            InputStream stream = TextureLoader.class.getResourceAsStream(path);

            if (stream == null) {
                throw new RuntimeException("Texture not found: " + path);
            }

            image = ImageIO.read(stream);
            stream.close();

        } catch (Exception e) {
            throw new RuntimeException("Failed to load texture: " + path, e);
        }

        int width = image.getWidth();
        int height = image.getHeight();

// Gray textures darken whatever they're multiplied with. Normalize to the average brightness once, here.
        float scale = 1f;
        if (tiled) {
            double sum = 0;
            int count = 0;
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int pixel = image.getRGB(x, y);
                    if (((pixel >> 24) & 0xFF) == 0) continue;
                    float r = (pixel >> 16) & 0xFF, g = (pixel >> 8) & 0xFF, b = pixel & 0xFF;
                    sum += (0.299f * r + 0.587f * g + 0.114f * b) / 255.0;
                    count++;
                }
            }
            float avg = count > 0 ? (float) (sum / count) : 1f;
            if (avg > 0.01f) scale = TILED_TARGET_BRIGHTNESS / avg;
        }

        ByteBuffer buffer = BufferUtils.createByteBuffer(width * height * 4);

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int pixel = image.getRGB(x, y);

                int r = Math.min(255, Math.round(((pixel >> 16) & 0xFF) * scale));
                int g = Math.min(255, Math.round(((pixel >> 8) & 0xFF) * scale));
                int b = Math.min(255, Math.round((pixel & 0xFF) * scale));

                buffer.put((byte) r);
                buffer.put((byte) g);
                buffer.put((byte) b);
                buffer.put((byte) ((pixel >> 24) & 0xFF));
            }
        }
        buffer.flip();

        int textureID = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, textureID);

        int wrap = tiled ? GL_REPEAT : GL_CLAMP_TO_EDGE;
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, wrap);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, wrap);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);

        if (tiled) {
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR);
            glTexParameteri(GL_TEXTURE_2D, GL14.GL_GENERATE_MIPMAP, GL_TRUE); // must be set BEFORE glTexImage2D
        } else {
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
        }

        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, width, height, 0, GL_RGBA, GL_UNSIGNED_BYTE, buffer);
        glBindTexture(GL_TEXTURE_2D, 0);
        return textureID;
    }
}
