package fr.contraintessmp;

import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

/**
 * Sons natifs Minecraft (référencés par identifiant pour éviter les écarts de types entre versions)
 * et sons de voix personnalisés (fichiers .ogg à fournir dans assets/shine_roulettinette/sounds/voice/).
 */
public final class ShineSounds {
    private ShineSounds() {}

    // --- Voix personnalisée (silencieuses tant que les .ogg ne sont pas ajoutés) ---
    public static final SoundEvent VOICE_START = custom("voice_start");
    public static final SoundEvent VOICE_COUNTDOWN = custom("voice_countdown");
    public static final SoundEvent VOICE_SELECT = custom("voice_select");
    public static final SoundEvent VOICE_PAUSE = custom("voice_pause");
    public static final SoundEvent VOICE_EXHAUSTED = custom("voice_exhausted");
    public static final SoundEvent[] VOICE_LEVEL = {
        custom("voice_level_1"), custom("voice_level_2"), custom("voice_level_3"),
        custom("voice_level_4"), custom("voice_level_5")
    };

    // --- Effets sonores du mod (fichiers .ogg dans assets/shine_roulettinette/sounds/sfx/) ---
    public static final SoundEvent SFX_TICK = custom("sfx_tick");
    public static final SoundEvent SFX_COUNTDOWN = custom("sfx_countdown");
    public static final SoundEvent SFX_ANNOUNCE = custom("sfx_announce");
    public static final SoundEvent SFX_SPIN_START = custom("sfx_spin_start");
    public static final SoundEvent SFX_SLOWDOWN = custom("sfx_slowdown");
    public static final SoundEvent SFX_SELECT = custom("sfx_select");
    public static final SoundEvent SFX_REVEAL = custom("sfx_reveal");
    public static final SoundEvent SFX_CHAOS = custom("sfx_chaos");
    public static final SoundEvent SFX_LEVELUP = custom("sfx_levelup");
    public static final SoundEvent SFX_START = custom("sfx_start");
    public static final SoundEvent SFX_PAUSE = custom("sfx_pause");
    public static final SoundEvent[] SFX_LEVEL = {
        custom("sfx_level_1"), custom("sfx_level_2"), custom("sfx_level_3"),
        custom("sfx_level_4"), custom("sfx_level_5")
    };

    /** Son de révélation propre à un niveau de difficulté (1 à 5). */
    public static SoundEvent sfxLevel(int level) {
        return SFX_LEVEL[Math.max(1, Math.min(5, level)) - 1];
    }

    /** À appeler depuis onInitialize pour forcer l'enregistrement des sons personnalisés. */
    public static void init() {}

    public static SoundEvent voiceForLevel(int level) {
        return VOICE_LEVEL[Math.max(1, Math.min(5, level)) - 1];
    }

    private static SoundEvent custom(String path) {
        Identifier id = Identifier.of(ContraintesSmp.MOD_ID, path);
        return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
    }
}
