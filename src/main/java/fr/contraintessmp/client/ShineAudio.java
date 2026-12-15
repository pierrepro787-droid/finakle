package fr.contraintessmp.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;

/** Lecture des sons de l'interface (non positionnés, indépendants de la caméra). */
final class ShineAudio {
    private ShineAudio() {}

    static void play(SoundEvent sound, float pitch, float volume) {
        MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(sound, pitch, volume));
    }

    static void play(SoundEvent sound, float pitch) {
        play(sound, pitch, 1.0f);
    }
}
