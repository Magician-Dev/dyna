package com.anonymous.dyna.util;

public class CoordinateDimensionsResult {
    public float x, y, z;
    public float width, height, depth;

    public CoordinateDimensionsResult(float x, float y, float z, float width, float height, float depth){
        this.x = x;
        this.y = y;
        this.z = z;
        this.width = width;
        this.height = height;
        this.depth = depth;
    }

    public CoordinateDimensionsResult(float x, float y, float z, int width, int height, int depth){
        this.x = x;
        this.y = y;
        this.z = z;
        this.width = width;
        this.height = height;
        this.depth = depth;
    }

    public CoordinateDimensionsResult(float x, float y, float z, double width, double height, double depth){
        this.x = x;
        this.y = y;
        this.z = z;
        this.width = (float) width;
        this.height = (float) height;
        this.depth = (float) depth;
    }
}
