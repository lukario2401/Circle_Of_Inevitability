package net.lukario.circleofinevitability.sounds;
import net.minecraft.sounds.SoundEvent;
import java.util.*;
import java.util.function.Supplier;
/** Pretend: only what the looks ask of it (see ../../scenes.py). */
public final class ModSounds { public static final Map<String, Supplier<SoundEvent>> EVERLASTING = new HashMap<>() { public Supplier<SoundEvent> get(Object k) { film.Film.sound((String) k); return null; } };
    public static SoundEvent everlasting(String name) { film.Film.sound(name); return null; }
}
