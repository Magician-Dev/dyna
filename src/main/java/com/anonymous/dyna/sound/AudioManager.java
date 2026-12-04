package com.anonymous.dyna.sound;

public class AudioManager {
    public static Sound collideSound;

    public static void init(){
        collideSound = new Sound("/collide.ogg", false);
    }
}
