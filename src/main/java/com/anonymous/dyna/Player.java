package com.anonymous.dyna;

import com.anonymous.dyna.gfx.TextureLoader;
import com.anonymous.dyna.inventory.BazookaItem;
import com.anonymous.dyna.inventory.BombItem;
import com.anonymous.dyna.inventory.Item;
import com.anonymous.dyna.world.*;
import com.bulletphysics.dynamics.RigidBody;
import com.bulletphysics.linearmath.Transform;
import org.lwjgl.opengl.GL11;

import javax.vecmath.Vector3f;

import java.util.ArrayList;
import java.util.List;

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

    /** Max horizontal acceleration the feet can get from the ground (studs/s^2). Lower = easier to be flung off. */
    private static final float TRACTION = 200f;
    /** How fast you can steer in the air. Only ever speeds you up toward the input. */
    private static final float AIR_ACCEL = 120f;

    public RigidBody body;
    private float spawnX, spawnY, spawnZ;
    private float controlLock;
    private boolean wasSpacePressed;

    private final Vector3f vel = new Vector3f();
    private final Transform tr = new Transform();

    private Bomb bomb;
    private BazookaMissile bm;

    public ArrayList<Item> items = new ArrayList<>();

    private final Vector3f tmp = new Vector3f();

    public PartAbstract head, torso, leftArm, rightArm, leftLeg, rightLeg;
    private final List<PartAbstract> bodyParts = new ArrayList<>();

    public Player(float x, float y, float z) {
        this.camera = new Camera();
        spawnX = x; spawnY = y; spawnZ = z;
        this.x = x; this.y = y; this.z = z;

        items.add(new BazookaItem(0));
        items.add(new BombItem(1));
    }

    public Player() {
        this(0, 11, 0);
    }

    public void init() {
        camera.setupProjection(Main.windowWidth, Main.windowHeight);
        body = Main.world.createPlayerBody(spawnX, spawnY, spawnZ, RADIUS, CYLINDER, MASS);
        buildBodyParts();
    }

    private void buildBodyParts() {
        float[] yellow = {0.97f, 0.8f, 0.1f};
        float[] green = {0.15f, 0.6f, 0.25f};
        float[] blue = {0.15f, 0.3f, 0.8f};

        SpherePart h = new SpherePart(0.5f);
        color(h, yellow);
        head = register(h);

        torso = register(box(2, 2, 1, green));
        leftArm = register(box(1, 2, 1, yellow));
        rightArm = register(box(1, 2, 1, yellow));
        leftLeg = register(box(1, 2, 1, blue));
        rightLeg = register(box(1, 2, 1, blue));
    }

    private Part box(float w, float h, float d, float[] rgb) {
        Part p = new Part();
        p.width = w; p.height = h; p.depth = d;
        color(p, rgb);
        return p;
    }

    private void color(PartAbstract p, float[] rgb) {
        p.red = rgb[0]; p.green = rgb[1]; p.blue = rgb[2];
    }

    private <T extends PartAbstract> T register(T p) {
        p.cosmetic = true;
        p.anchored = true;
        p.hiddenFromLocalCamera = firstPerson;
        bodyParts.add(p);
        Main.world.add(p);
        return p;
    }

    private void placeParts() {
        float yaw = (float) Math.toRadians(camera.yaw);
        float c = (float) Math.cos(yaw), s = (float) Math.sin(yaw);

        place(head, 0f, 4.5f, c, s);
        place(torso, 0f, 3f, c, s);
        place(leftArm, -1.5f, 3f, c, s);
        place(rightArm, 1.5f, 3f, c, s);
        place(leftLeg, -0.5f, 1f, c, s);
        place(rightLeg, 0.5f, 1f, c, s);

        for (PartAbstract p : bodyParts) p.hiddenFromLocalCamera = firstPerson;
    }

    private void place(PartAbstract p, float ox, float oy, float c, float s) {
        p.x = x + c * ox;
        p.y = y + oy;
        p.z = z + s * ox;
        // rotation about Y so the part's local -Z (its front) points where the camera looks
        p.rotation[0] = c;  p.rotation[2] = s;
        p.rotation[8] = -s; p.rotation[10] = c;
    }

    public void setFirstPerson(boolean firstPerson) {
        this.firstPerson = firstPerson;
    }

    public void addBomb(){
        if(bomb == null) {
            bomb = new Bomb(x, y, z, 60, camera.pitch, camera.yaw, Main.world);
        }
    }

    public void addMissile(){
        if(bm == null){
            float yawRad = (float) Math.toRadians(camera.yaw);
            float pitchRad = (float) Math.toRadians(camera.pitch);
            float dx = (float) (Math.cos(pitchRad) * Math.sin(yawRad));
            float dy = (float) -Math.sin(pitchRad);
            float dz = (float) (-Math.cos(pitchRad) * Math.cos(yawRad));

            float spawnX = x + dx * 3;
            float spawnY = y + height * 0.75f + dy * 3;
            float spawnZ = z + dz * 3;

            bm = new BazookaMissile(spawnX, spawnY, spawnZ, dx, dy, dz, 40);
        }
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
        float dt = Math.min(deltaTime, 0.05f);
        controlLock = Math.max(0f, controlLock - dt);

        if(bomb != null) {
            bomb.update();
        }

        if(bomb != null){
            if(!bomb.alive) {
                bomb = null;
            }
        }

        if(bm != null) {
            bm.update(deltaTime);
        }

        if(bm != null){
            if(!bm.alive) {
                bm = null;
            }
        }

        for(Item i : items){
            i.update(items);
        }

        boolean space = glfwGetKey(window, GLFW_KEY_SPACE) == GLFW_PRESS;
        boolean jumpPressed = space && !wasSpacePressed;
        wasSpacePressed = space;

        // pinned to a part (seat / vehicle): the constraint moves you; jump lets go with the part's momentum
        if (Main.world.isPlayerPinned()) {
            if (jumpPressed) {
                Main.world.unpinPlayer();
                body.getLinearVelocity(vel);
                vel.y += JUMP_SPEED;
                body.setLinearVelocity(vel);
            }
            body.activate();
            return;
        }

        float yawRad = (float) Math.toRadians(camera.yaw);
        float fx = (float) Math.sin(yawRad), fz = (float) -Math.cos(yawRad);
        float rx = (float) Math.cos(yawRad), rz = (float) Math.sin(yawRad);

        float mx = 0, mz = 0;
        if (glfwGetKey(window, GLFW_KEY_W) == GLFW_PRESS) { mx += fx; mz += fz; }
        if (glfwGetKey(window, GLFW_KEY_S) == GLFW_PRESS) { mx -= fx; mz -= fz; }
        if (glfwGetKey(window, GLFW_KEY_D) == GLFW_PRESS) { mx += rx; mz += rz; }
        if (glfwGetKey(window, GLFW_KEY_A) == GLFW_PRESS) { mx -= rx; mz -= rz; }
        float len = (float) Math.sqrt(mx * mx + mz * mz);
        float dirX = len > 0f ? mx / len : 0f;
        float dirZ = len > 0f ? mz / len : 0f;

        World.Ground ground = Main.world.findGroundContact(body);
        boolean onGround = ground.found;

        // velocity of the exact spot under your feet (includes spin), zero if airborne
        float gvx = onGround ? ground.velocity.x : 0f;
        float gvz = onGround ? ground.velocity.z : 0f;

        body.getLinearVelocity(vel);

        if (controlLock <= 0f) {
            if (onGround) {
                // grip is limited: you match the ground's velocity (plus your walking) only as fast as TRACTION allows.
                // Too fast a change (a fast spin, a sudden stop) and you slip, keeping your momentum.
                if (len > 0f || ground.normalY > 0.7f) {
                    float maxDv = TRACTION * ground.normalY * dt;
                    approachHorizontal(gvx + dirX * SPEED, gvz + dirZ * SPEED, maxDv);
                }
            } else if (len > 0f) {
                // air control only adds speed toward the input and never brakes launched momentum
                float along = vel.x * dirX + vel.z * dirZ;
                if (along < SPEED) {
                    float add = Math.min(SPEED - along, AIR_ACCEL * dt);
                    vel.x += dirX * add;
                    vel.z += dirZ * add;
                }
            }
        }

        if (jumpPressed && onGround && ground.normalY > 0.5f) {
            vel.y = JUMP_SPEED + Math.max(0f, ground.velocity.y);
        }

        if (vel.y < -MAX_FALL_SPEED) vel.y = -MAX_FALL_SPEED;

        body.setLinearVelocity(vel);
        body.activate();
    }

    private void approachHorizontal(float tx, float tz, float maxDv) {
        float dx = tx - vel.x, dz = tz - vel.z;
        float dist = (float) Math.sqrt(dx * dx + dz * dz);
        if (dist <= maxDv || dist < 1e-5f) {
            vel.x = tx;
            vel.z = tz;
        } else {
            float k = maxDv / dist;
            vel.x += dx * k;
            vel.z += dz * k;
        }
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

        placeParts();
    }

    private void respawn() {
        Main.world.unpinPlayer();
        tr.setIdentity();
        tr.origin.set(spawnX, spawnY + height / 2f, spawnZ);
        body.setCenterOfMassTransform(tr);
        body.getMotionState().setWorldTransform(tr);
        body.setLinearVelocity(new Vector3f(0, 0, 0));
    }

    public boolean pinTo(PartAbstract part) {
        return Main.world.pinPlayerTo(part);
    }

    public void unpin() {
        Main.world.unpinPlayer();
    }

    /** Test helper: pins you to whatever you're standing on, or lets go. */
    public void togglePin() {
        if (Main.world.isPlayerPinned()) {
            Main.world.unpinPlayer();
            return;
        }
        World.Ground g = Main.world.findGroundContact(body);
        PartAbstract target = Main.world.partOfBody(g.other);
        if (g.found && target != null) Main.world.pinPlayerTo(target);
    }

    /** Test explosion: press E to blow up a point 10 studs ahead, at your feet. */
    public void testExplosion() {
        float yawRad = (float) Math.toRadians(camera.yaw);
        float ex = x + (float) Math.sin(yawRad) * 10f;
        float ez = z - (float) Math.cos(yawRad) * 10f;
        float ey = y - 1f;
        final float radius = 30f, deltaV = 60f;

        Main.world.applyExplosion(ex, ey, ez, radius, deltaV);

        float dx = x - ex, dy = y - ey, dz = z - ez;
        if (Math.sqrt(dx * dx + dy * dy + dz * dz) < radius) controlLock = 0.5f;
    }

    public void drawRect(float x, float y, float width, float height, float r, float g, float b, float a) {
        GL11.glColor4f(r, g, b, a);

        GL11.glBegin(GL11.GL_QUADS);

        GL11.glVertex2f(x, y);
        GL11.glVertex2f(x + width, y);
        GL11.glVertex2f(x + width, y + height);
        GL11.glVertex2f(x, y + height);

        GL11.glEnd();
    }

    public void drawBorder(float x, float y, float width, float height, float r, float g, float b) {
        GL11.glColor3f(r, g, b);
        GL11.glLineWidth(2);

        GL11.glBegin(GL11.GL_LINE_LOOP);

        GL11.glVertex2f(x, y);
        GL11.glVertex2f(x + width, y);
        GL11.glVertex2f(x + width, y + height);
        GL11.glVertex2f(x, y + height);

        GL11.glEnd();
    }

    public void drawTexture(int texture, float x, float y, float width, float height) {
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);

        GL11.glColor4f(1, 1, 1, 1);

        GL11.glBegin(GL11.GL_QUADS);

        GL11.glTexCoord2f(0, 0);
        GL11.glVertex2f(x, y);

        GL11.glTexCoord2f(1, 0);
        GL11.glVertex2f(x + width, y);

        GL11.glTexCoord2f(1, 1);
        GL11.glVertex2f(x + width, y + height);

        GL11.glTexCoord2f(0, 1);
        GL11.glVertex2f(x, y + height);

        GL11.glEnd();

        GL11.glDisable(GL11.GL_TEXTURE_2D);
    }

    private final java.util.Map<String, Integer> iconCache = new java.util.HashMap<>();

    private int icon(String path) {
        return iconCache.computeIfAbsent(path, TextureLoader::loadTexture);
    }

    public void drawGUI() {

        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);

        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPushMatrix();

        GL11.glLoadIdentity();
        GL11.glOrtho(0, Main.windowWidth, Main.windowHeight, 0, -1, 1);

        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();

        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_TEXTURE_2D);

        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        float slotSize = 80f;
        float spacing = 8f;

        float totalWidth = items.size() * slotSize + Math.max(0, items.size() - 1) * spacing;
        float startX = (Main.windowWidth - totalWidth) / 2f;
        float y = Main.windowHeight - slotSize - 20f;

        for (int i = 0; i < items.size(); i++) {
            float x = startX + i * (slotSize + spacing);

            if(!items.get(i).selected) {
                drawRect(x, y, slotSize, slotSize, 0.15f, 0.15f, 0.15f, 0.3f);
            }else{
                drawRect(x, y, slotSize, slotSize, 0.15f, 0.15f, 0.65f, 0.3f);
            }
            drawBorder(x, y, slotSize, slotSize, 0.8f, 0.8f, 0.8f);
            drawTexture(icon(items.get(i).iconPath),
                    x, y, slotSize, slotSize);
        }

        GL11.glPopMatrix();

        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPopMatrix();

        GL11.glMatrixMode(GL11.GL_MODELVIEW);

        GL11.glPopAttrib();
    }

    public void action(){
        for(Item i : items){
            if(i instanceof BazookaItem && i.selected){
                addMissile();
            }else if(i instanceof BombItem && i.selected){
                addBomb();
            }
        }
    }

    public void render() {
        camera.apply();
        drawGUI();
    }
}