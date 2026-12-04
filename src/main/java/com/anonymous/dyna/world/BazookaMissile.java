package com.anonymous.dyna.world;

import com.anonymous.dyna.Main;
import com.bulletphysics.collision.dispatch.CollisionWorld;

import com.bulletphysics.collision.shapes.SphereShape;
import com.bulletphysics.linearmath.Transform;
import javax.vecmath.Vector3f;

import javax.vecmath.Vector3f;

public class BazookaMissile {
    float x, y, z;
    float dx, dy, dz;
    float speed;

    private float age = 0f;

    private Part missile;
    private int updates;

    private SphereShape collisionShape = new SphereShape(0.5f);

    public boolean alive = true;

    public BazookaMissile(float x, float y, float z, float dx, float dy, float dz, float speed){
        this.x = x;
        this.y = y;
        this.z = z;
        this.dx = dx;
        this.dy = dy;
        this.dz = dz;
        this.speed = speed;

        missile = new Part();
        missile.x = x;
        missile.y = y;
        missile.z = z;
        missile.width = 3;
        missile.height = 1;
        missile.depth = 1;
        missile.red = 0;
        missile.green = 0.1F;
        missile.blue = 0.9F;
        missile.anchored = true;

        Main.world.add(missile);
    }

    private boolean checkCollision(
            float oldX, float oldY, float oldZ,
            float newX, float newY, float newZ
    ) {
        Vector3f direction = new Vector3f(
                newX - oldX,
                newY - oldY,
                newZ - oldZ
        );

        direction.normalize();

        // Construct two perpendicular vectors.
        Vector3f right = new Vector3f();
        Vector3f up = new Vector3f();

        Vector3f reference = Math.abs(direction.y) < 0.9f
                ? new Vector3f(0, 1, 0)
                : new Vector3f(1, 0, 0);

        right.cross(direction, reference);
        right.normalize();

        up.cross(right, direction);
        up.normalize();

        float radius = 0.75f;

        // Center ray.
        if (rayHits(oldX, oldY, oldZ, newX, newY, newZ)) {
            return true;
        }

        // Rays distributed around the missile.
        for (int i = 0; i < 16; i++) {
            double angle = 2.0 * Math.PI * i / 16.0;

            float ox = (float) (
                    radius * (right.x * Math.cos(angle) +
                            up.x * Math.sin(angle))
            );

            float oy = (float) (
                    radius * (right.y * Math.cos(angle) +
                            up.y * Math.sin(angle))
            );

            float oz = (float) (
                    radius * (right.z * Math.cos(angle) +
                            up.z * Math.sin(angle))
            );

            if (rayHits(
                    oldX + ox, oldY + oy, oldZ + oz,
                    newX + ox, newY + oy, newZ + oz
            )) {
                return true;
            }
        }

        return false;
    }

    private boolean rayHits(
            float x1, float y1, float z1,
            float x2, float y2, float z2
    ) {
        Vector3f from = new Vector3f(x1, y1, z1);
        Vector3f to = new Vector3f(x2, y2, z2);

        CollisionWorld.ClosestRayResultCallback callback =
                new CollisionWorld.ClosestRayResultCallback(from, to);

        Main.world.getPhysicsWorld().rayTest(from, to, callback);

        if (!callback.hasHit()) {
            return false;
        }

        // Ignore the player.
        return callback.collisionObject != Main.player.body;
    }

    public void update(float deltaTime){
        if (!alive) return;

        age += deltaTime;

        int steps = Math.max(
                1,
                (int) Math.ceil(speed * deltaTime / 0.25f)
        );

        float stepTime = deltaTime / steps;

        for (int i = 0; i < steps; i++) {
            float oldX = x;
            float oldY = y;
            float oldZ = z;

            x += dx * speed * stepTime;
            y += dy * speed * stepTime;
            z += dz * speed * stepTime;

            if (age > 0.15f &&
                    checkCollision(oldX, oldY, oldZ, x, y, z)) {
                explode();
                return;
            }
        }

        missile.x = x;
        missile.y = y;
        missile.z = z;

        updates++;

        if (updates > 360) {
            explode();
        }
    }

    public void explode(){
        Main.world.applyExplosion(x, y, z, 30, 120);
        Main.world.remove(missile);
        alive = false;
    }
}
