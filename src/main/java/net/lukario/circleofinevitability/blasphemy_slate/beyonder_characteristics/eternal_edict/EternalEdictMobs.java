package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobRules;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.CertainDamage;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Performance;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.DeathWard;
import net.lukario.circleofinevitability.status.FateThreads;
import net.lukario.circleofinevitability.status.Fear;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

/**
 * Eternal Edict abilities as a Beyonder mob casts them (blasphemy_slate/beyonder_mobs: MobKit). Keys 1 to 4 here, the
 * higher ones in EternalEdictHigherMobs. A mob gathers threads of its target as a player does, and they make what it does
 * to it stronger (status/FateThreads).
 *
 *   1  Pluck a Thread (9: a small wound, and what you prepared is gone), Feel the Change (9, sneak: steps out of a blow)
 *   2  A Phrase for One (8), Fate Symphony (8, sneak: a heavy blow breaks it off)
 *   3  Foretell (7: "you will strike"; for 5 seconds, do not), Read Ahead (7, sneak: your blows cost it threads and miss)
 *   4  It Cannot Be Avoided (6), You Will Not Reach Me (6, sneak: use spells, or wait)
 */
public final class EternalEdictMobs {

    private static final String P = EternalEdict.PATHWAY;

    static final int FORETOLD_TICKS = 100;
    private static final int FORETOLD_HOLD = 30;
    static final int THREAD_SHOWN = 20;

    private EternalEdictMobs() {}

    /** MobAbilities calls this once. */
    public static void register() {
        MobAbilities.register(MobKit.ability(P, 1, MobAbility.NORMAL, "Pluck a Thread", 9, 120, 18).entry("pluck_a_thread").weight(14).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    EternalEdictSensation.pluck(mob, target, sl);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 1, MobAbility.SNEAK, "Feel the Change", 9, 400, 16).entry("feel_the_change")
                .when((mob, target, sl) -> EternalEdictSensation.changeLeft(mob) == 0)
                .cast((mob, target, sl) -> {
                    EternalEdictSensation.feelTheChange(mob, sl);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 2, MobAbility.NORMAL, "A Phrase for One", 8, 200, 20).entry("phrase_for_one").weight(14).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    EternalEdictSymphony.phraseFor(mob, target, sl);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 2, MobAbility.SNEAK, "Fate Symphony", 8, 700, EternalEdictSymphony.RADIUS).entry("fate_symphony")
                .when((mob, target, sl) -> Performance.of(mob) == null)
                .cast((mob, target, sl) -> EternalEdictSymphony.play(mob, sl, false)));
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.NORMAL, "Foretell", 7, 400, 24).entry("foretell").weight(12).sight()
                .cast(EternalEdictMobs::foretell));
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.SNEAK, "Read Ahead", 7, 600, 24).entry("read_ahead")
                .when((mob, target, sl) -> FateThreads.count(mob, target) > 0)
                .cast((mob, target, sl) -> {
                    EternalEdictPrying.readAhead(mob, sl);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 4, MobAbility.NORMAL, "It Cannot Be Avoided", 6, 400, EternalEdictWords.AVOIDED_RANGE)
                .entry("it_cannot_be_avoided").weight(14).sight().cast(EternalEdictMobs::cannotBeAvoided));
        MobAbilities.register(MobKit.ability(P, 4, MobAbility.SNEAK, "You Will Not Reach Me", 6, 700, 12).entry("you_will_not_reach_me").sight()
                .when((mob, target, sl) -> MobSpells.hurt(mob, 0.7f))
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    EternalEdictFx.word(sl, mob, target);
                    EternalEdictWords.willNotReach(mob, target, sl);
                    Spells.tell(target, Component.literal("\"You will not reach me.\""));
                    return true;
                }));
        EternalEdictHigherMobs.register();
    }

    /** "You will strike." Whoever does in the next 5 seconds has settled their own fate: wounded, held, two threads gone. */
    static boolean foretell(Mob mob, LivingEntity target, ServerLevel sl) {
        MobSpells.face(mob, target);
        Spells.tell(target, Component.literal("\"You will strike.\" For 5 seconds it waits to be right."));
        int since = target.tickCount;
        LivingEntity last = target.getLastHurtMob();
        Later.repeat(sl, 2, FORETOLD_TICKS, tick -> {
            if (!MobSpells.casterStillHere(mob, sl) || !target.isAlive() || target.isRemoved() || target.level() != sl) return false;
            if (tick % THREAD_SHOWN == 0) EternalEdictFx.thread(sl, mob, target, EternalEdictFx.GOLD, THREAD_SHOWN);
            LivingEntity struck = target.getLastHurtMob();
            if (struck == null || struck == last && target.getLastHurtMobTimestamp() <= since) return true;
            EternalEdictFx.foretellTrue(sl, mob, target);
            Root.apply(target, Spells.holdLength(target, FORETOLD_HOLD), RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.ATTACK);
            MobSpells.strike(mob, target, MobKit.damage(7) * EternalEdict.growth(mob, EternalEdict.FATE_PRYER) * EternalEdict.grip(mob, target));
            if (target.isAlive()) EternalEdict.gather(mob, target, 2);
            return false;
        });
        return true;
    }

    /**
     * Its worst moment again. A player's Word counts all that was ever suffered; a mob's only what is missing now, so that
     * an old player is not hurt more by it than a new one.
     */
    static boolean cannotBeAvoided(Mob mob, LivingEntity target, ServerLevel sl) {
        MobSpells.face(mob, target);
        EternalEdictFx.word(sl, mob, target);
        EternalEdictFx.cannotBeAvoided(sl, mob, target);
        Root.apply(target, Spells.holdLength(target, EternalEdictWords.AVOIDED_HOLD), RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.ATTACK);
        Fear.apply(target, mob, Spells.holdLength(target, EternalEdictWords.AVOIDED_FEAR / 2));
        float missing = Math.min(MobKit.damage(6), (target.getMaxHealth() - target.getHealth()) * EternalEdictWords.SUFFERED_SHARE);
        float damage = (MobKit.damage(6) * 0.7f + missing) * EternalEdict.growth(mob, EternalEdict.MUTE) * EternalEdict.grip(mob, target);
        if (target instanceof Player) damage *= BeyonderMobRules.DAMAGE_TO_PLAYERS;      // certain damage does not go through Spells.strike
        CertainDamage.strike(mob, target, damage, DeathWard.snapshot(target));
        return true;
    }
}
