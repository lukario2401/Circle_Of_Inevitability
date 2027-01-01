package net.lukario.circleofinevitability.item.spirit_forge;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.RegistryObject;

/**
 * What the forged weapons sound like: each weapon's own swing (swing_dagger ...), a breath of the spirit over it while it is awake, and the
 * blows. The moves' sounds are played by SpiritMoveFx. All of them are made by tools/model_gen/spirit_forge_moves/sounds.py and registered by
 * name in ModSounds.SPIRIT_FORGE: a new one is a function and a line there.
 */
public final class SpiritForgeSounds {
    private SpiritForgeSounds() {}

    /** One of the sounds by name; a name that is not there is not heard. */
    static void play(ServerLevel sl, Vec3 at, String name, float volume, float pitch) {
        RegistryObject<SoundEvent> sound = ModSounds.SPIRIT_FORGE.get(name);
        if (sound != null && sound.isPresent()) Spells.sound(sl, at, sound.get(), volume, pitch);
    }

    /** Never twice quite the same. */
    private static float about(ServerLevel sl, float pitch) { return pitch * (.96f + sl.getRandom().nextFloat() * .08f); }

    /** A step of a chain begins. Every step is a little higher than the one before; the last is deeper and louder. */
    public static void swing(ServerLevel sl, ServerPlayer player, WeaponType type, int step, boolean awake) {
        boolean last = last(type, step);
        float pitch = last ? .92f : 1 + .04f * step;
        play(sl, player.getEyePosition(), "swing_" + (type == WeaponType.SHURIKEN ? WeaponType.DAGGER : type).id(), (awake ? .8f : .6f) * (last ? 1.2f : 1), about(sl, pitch));
        if (awake) play(sl, player.getEyePosition(), "spirit_breath", last ? .6f : .42f, about(sl, breath(type) * pitch));
    }

    /** A blow landed on 'target'. 'last': the last step of the chain. Asleep it is only steel. */
    public static void hit(ServerLevel sl, LivingEntity target, WeaponType type, boolean awake, boolean last) {
        Vec3 at = target.getBoundingBox().getCenter();
        if (!awake) {
            play(sl, at, "hit_steel", last ? .7f : .5f, about(sl, weight(type)));
            return;
        }
        String kind = switch (type) {
            case RAPIER, SPEAR -> "hit_point";
            case SCYTHE -> "hit_heavy";
            case DAGGER, SWORD, KATANA, SHURIKEN -> "hit_blade";
        };
        play(sl, at, kind, last ? .95f : .75f, about(sl, weight(type)));
        if (last) play(sl, at, "hit_last", .7f, about(sl, weight(type)));
    }

    public static boolean last(WeaponType type, int step) { return step == AttackChains.CHAINS.get(type).size() - 1; }

    /** A small blade strikes higher than a large one. */
    static float weight(WeaponType type) {
        return switch (type) {
            case SHURIKEN -> 1.4f;
            case DAGGER -> 1.28f;
            case RAPIER -> 1.18f;
            case KATANA -> 1.1f;
            case SWORD -> 1f;
            case SPEAR -> .95f;
            case SCYTHE -> .88f;
        };
    }

    private static float breath(WeaponType type) { return .55f + .5f * weight(type); }
}
