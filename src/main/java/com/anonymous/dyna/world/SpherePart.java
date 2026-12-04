package com.anonymous.dyna.world;

import com.bulletphysics.collision.shapes.CollisionShape;
import com.bulletphysics.collision.shapes.SphereShape;

public class SpherePart extends PartAbstract {
    public SpherePart() {}

    public SpherePart(float radius) {
        width = height = depth = radius * 2f;
    }

    public float getRadius() {
        return Math.min(width, Math.min(height, depth)) / 2f;
    }

    @Override
    public CollisionShape createShape() {
        return new SphereShape(getRadius());
    }

    @Override
    public float volume() {
        float r = getRadius();
        return (4f / 3f) * (float) Math.PI * r * r * r;
    }
}