package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Song;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Support;
import net.lukario.circleofinevitability.combat.Voice;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Resonance;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * One bar of a song as it reaches the world: who hears it, and what a melody (EverlastingMelodies) can do to them. The strength of
 * the song (its swell, half as the second voice) is counted into every hurt, pierce, heal, hold and root; what else a melody
 * brings it multiplies with strength() itself.
 */
final class Sung {
    final LivingEntity singer;
    final ServerLevel sl;
    final Heaven heaven;
    /** 0 to 3, 4 for the climax. */
    final int bar;
    /** The enemies that hear it, nearest to a mouth first, and the friends, the singer first. */
    final List<LivingEntity> enemies, friends;
    private final float strength;

    Sung(LivingEntity singer, ServerLevel sl, Heaven heaven, Song song, int bar, double range) {
        this.singer = singer;
        this.sl = sl;
        this.heaven = heaven;
        this.bar = bar;
        this.strength = song.strength();
        enemies = List.copyOf(Voice.enemiesHearing(singer, sl, range));
        friends = new ArrayList<>(List.of(singer));
        // round a mob "not an enemy" is also every sheep that stands by: only its own are sung for
        for (LivingEntity friend : Voice.alliesHearing(singer, sl, range))
            if (friend != singer && Spells.isFriend(singer, friend) && !Support.blocked(singer, friend)) friends.add(friend);
    }

    boolean isClimax() { return bar >= EverlastingSongs.CLIMAX; }

    /** 1 to 1.45 with the swell; half of that as the second voice. */
    float strength() { return strength; }

    /** For each enemy that still stands. */
    void enemies(Consumer<LivingEntity> action) {
        for (LivingEntity one : enemies) if (one.isAlive() && !one.isRemoved()) action.accept(one);
    }

    void friends(Consumer<LivingEntity> action) {
        for (LivingEntity friend : friends) if (friend.isAlive()) action.accept(friend);
    }

    private float might(LivingEntity one) {
        return Everlasting.might(singer, one, heaven.sequenceOr(Everlasting.SINGER)) * strength;
    }

    void hurt(LivingEntity one, float damage) {
        Spells.strike(singer, one, damage * might(one));
    }

    /** Past all armour. */
    void pierce(LivingEntity one, float damage) {
        Spells.strikeTrue(singer, one, damage * might(one));
    }

    void heal(LivingEntity friend, float health) {
        Healing.apply(singer, friend, health * Everlasting.growth(singer, Everlasting.SINGER) * strength);
    }

    /** How long this holds that one. The swell does not make it longer, the second voice only half as long. */
    int hold(LivingEntity one, int ticks) {
        return Math.max(1, Everlasting.hold(singer, one, Math.round(ticks * Math.min(1, strength))));
    }

    void root(LivingEntity one, int ticks, RootRestriction... what) {
        Root.apply(one, hold(one, ticks), what);
    }

    boolean isMoved(LivingEntity one) { return Resonance.atLeast(singer, one, Resonance.Stage.MOVED); }
    boolean isEnthralled(LivingEntity one) { return Resonance.atLeast(singer, one, Resonance.Stage.ENTHRALLED); }

    /** The mouth this one hears the song from. */
    LivingEntity mouthNear(LivingEntity one) { return Voice.nearestMouth(singer, one); }
}
