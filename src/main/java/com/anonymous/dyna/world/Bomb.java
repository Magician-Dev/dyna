package com.anonymous.dyna.world;

import com.anonymous.dyna.Main;

import javax.vecmath.Vector3f;

public class Bomb {
    public float x, y, z;
    public float speed;

    public boolean alive = true;

    private int updates;

    public SpherePart bombBody;

    public Bomb(float x, float y, float z, float impulse, float pitch, float yaw, World world){
        this.x = x;
        this.y = y;
        this.z = z;

        bombBody = new SpherePart(1);
        bombBody.x = x;
        bombBody.y = y;
        bombBody.z = z;
        bombBody.red = 0;
        bombBody.green = 0;
        bombBody.blue = 0;
        bombBody.anchored = false;

        float yawRad = (float) Math.toRadians(yaw);
        float pitchRad = (float) Math.toRadians(pitch);

        float dx = (float) (Math.cos(pitchRad) * Math.sin(yawRad));
        float dy = (float) Math.sin(pitchRad);
        float dz = (float) (-Math.cos(pitchRad) * Math.cos(yawRad));

        bombBody.x = x + dx * 4;
        bombBody.y = y + 3f + dy * 4;
        bombBody.z = z + dz * 4;

        world.add(bombBody);
        bombBody.body.applyCentralImpulse(new Vector3f(dx * impulse, dy * impulse, dz * impulse));
    }

    public void update(){
        updates++;

        if((updates / 30) % 2 == 0){
            bombBody.red = 0;
            bombBody.green = 0;
            bombBody.blue = 0;
        }else{
            bombBody.red = 0xFF;
            bombBody.green = 0xFF;
            bombBody.blue = 0xFF;
        }

        x = bombBody.x;
        y = bombBody.y;
        z = bombBody.z;

        if(updates == 360){
            explode();
        }
    }

    public void explode(){
        float radius = 50;
        float delta = 240;
        Main.world.applyExplosion(x, y, z, radius, delta);
        Main.world.remove(bombBody);
        alive = false;
    }
}
