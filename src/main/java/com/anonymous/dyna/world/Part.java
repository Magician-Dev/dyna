package com.anonymous.dyna.world;

import com.bulletphysics.collision.shapes.BoxShape;
import com.bulletphysics.collision.shapes.CollisionShape;

import javax.vecmath.Vector3f;

public class Part extends PartAbstract {
    @Override
    public CollisionShape createShape() {
        return new BoxShape(new Vector3f(width / 2f, height / 2f, depth / 2f));
    }

    @Override
    public float volume() {
        return width * height * depth;
    }
}