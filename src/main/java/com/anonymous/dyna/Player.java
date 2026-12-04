package com.anonymous.dyna;

import com.anonymous.dyna.world.World;
import com.bulletphysics.dynamics.RigidBody;
import com.bulletphysics.linearmath.Transform;

import javax.vecmath.Vector3f;

import static org.lwjgl.glfw.GLFW.*;

public class Player {
    public Camera camera;
    public float x, y, z;   // feet position

    private boolean firstPerson = true;

    private float mouseSensitivity = 0.15f;
    private double lastMouseX;
    private double lastMouseY;
    private boolean firstMouse = true;

    private static final float RADIUS = 1f;
    private static final float CYLINDER = 3f;
    public final float height = RADIUS * 2f + CYLINDER;   // 5 studs total

    private static final float MASS = 30f;
    private static final float SPEED = 19f;
    private static final float JUMP_SPEED = 55f;
    private static final float MAX_FALL_SPEED = 50f;

    private RigidBody body;
    private float spawnX, spawnY, spawnZ;
    private float controlLock;       // seconds of no steering after being blasted
    private boolean wasSpacePressed;

    private final Vector3f vel = new Vector3f();
    private final Vector3f tmp = new Vector3f();
    private final Transform tr = new Transform();

    public Player(float x, float y, float z) {
        this.camera = new Camera();
        spawnX = x; spawnY = y; spawnZ = z;
        this.x = x; this.y = y; this.z = z;
    }

    public Player() {
        this(0, 11, 0);
    }

    public void init() {
        camera.setupProjection(Main.windowWidth, Main.windowHeight);
        body = Main.world.createPlayerBody(spawnX, spawnY, spawnZ, RADIUS, CYLINDER, MASS);
    }

    public void mouseMove(double mouseX, double mouseY) {
        if (firstMouse) {
            lastMouseX = mouseX;
            lastMouseY = mouseY;
            firstMouse = false;
            return;
        }

        float deltaX = (float) (mouseX - lastMouseX);
        float deltaY = (float) (mouseY - lastMouseY);
        lastMouseX = mouseX;
        lastMouseY = mouseY;

        if (!firstPerson) deltaY = -deltaY;

        camera.yaw += deltaX * mouseSensitivity;
        camera.pitch += deltaY * mouseSensitivity;
        camera.pitch = Math.clamp(camera.pitch, -89.0f, 89.0f);
    }

    /** Input -> velocity. Call before world.step(). */
    public void update(long window, float deltaTime) {
        deltaTime = Math.min(deltaTime, 0.05f);
        controlLock = Math.max(0f, controlLock - deltaTime);

        float yawRad = (float) Math.toRadians(camera.yaw);
        float fx = (float) Math.sin(yawRad), fz = (float) -Math.cos(yawRad);
        float rx = (float) Math.cos(yawRad), rz = (float) Math.sin(yawRad);

        float mx = 0, mz = 0;
        if (glfwGetKey(window, GLFW_KEY_W) == GLFW_PRESS) { mx += fx; mz += fz; }
        if (glfwGetKey(window, GLFW_KEY_S) == GLFW_PRESS) { mx -= fx; mz -= fz; }
        if (glfwGetKey(window, GLFW_KEY_D) == GLFW_PRESS) { mx += rx; mz += rz; }
        if (glfwGetKey(window, GLFW_KEY_A) == GLFW_PRESS) { mx -= rx; mz -= rz; }
        float len = (float) Math.sqrt(mx * mx + mz * mz);

        World.Ground ground = Main.world.findGroundContact(body);

        // whatever you're standing on carries you (falling box, rolling ball...)
        float gvx = 0, gvz = 0;
        if (ground.found && ground.other != null && ground.other.getInvMass() > 0f) {
            ground.other.getLinearVelocity(tmp);
            gvx = tmp.x;
            gvz = tmp.z;
        }

        body.getLinearVelocity(vel);

        if (controlLock <= 0f) {
            if (len > 0f) {
                vel.x = gvx + mx / len * SPEED;
                vel.z = gvz + mz / len * SPEED;
            } else if (ground.found && ground.normalY > 0.7f) {
                // "friction": stop quickly relative to the ground, but only on walkable surfaces
                float k = Math.min(1f, 15f * deltaTime);
                vel.x += (gvx - vel.x) * k;
                vel.z += (gvz - vel.z) * k;
            }
        }

        boolean space = glfwGetKey(window, GLFW_KEY_SPACE) == GLFW_PRESS;
        if (space && !wasSpacePressed && ground.found && ground.normalY > 0.5f) {
            vel.y = JUMP_SPEED;
        }
        wasSpacePressed = space;

        if (vel.y < -MAX_FALL_SPEED) vel.y = -MAX_FALL_SPEED;

        body.setLinearVelocity(vel);
        body.activate();
    }

    /** Physics -> position and camera. Call after world.step(). */
    public void syncFromPhysics() {
        body.getMotionState().getWorldTransform(tr);
        x = tr.origin.x;
        y = tr.origin.y - height / 2f;
        z = tr.origin.z;

        if (y < -100) respawn();

        camera.x = x;
        camera.y = y + height;
        camera.z = z;
    }

    private void respawn() {
        tr.setIdentity();
        tr.origin.set(spawnX, spawnY + height / 2f, spawnZ);
        body.setCenterOfMassTransform(tr);
        body.getMotionState().setWorldTransform(tr);
        body.setLinearVelocity(new Vector3f(0, 0, 0));
    }

    /** Test explosion: press E to blow up a point 10 studs ahead, at your feet. */
    public void testExplosion() {
        float yawRad = (float) Math.toRadians(camera.yaw);
        float ex = x + (float) Math.sin(yawRad) * 10f;
        float ez = z - (float) Math.cos(yawRad) * 10f;
        float ey = y - 1f;
        final float radius = 30f, deltaV = 120f;

        Main.world.applyExplosion(ex, ey, ez, radius, deltaV);

        float dx = x - ex, dy = y - ey, dz = z - ez;
        if (Math.sqrt(dx * dx + dy * dy + dz * dz) < radius) controlLock = 0.5f; // no steering mid-air
    }

    public void render() {
        camera.apply();
    }
}