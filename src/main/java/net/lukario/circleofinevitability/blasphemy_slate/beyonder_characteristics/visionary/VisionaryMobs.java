package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.visionary;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Falter;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Madness;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Vulnerable;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/**
 * Visionary (mind) abilities as a Beyonder mob casts them (blasphemy_slate/beyonder_mobs: MobKit).
 *
 *   1  Observation (9: it sees where it is weak)     2  Emotions (8: fear)
 *   3  Therapy (7: heals it and its friends)         4  Hypnosis (6: asleep)
 *   5  Nightmare (5)                                 6  Mind Burst (4: round it)
 *   7  Authorship (1: its story is written to stop)
 */
public final class VisionaryMobs {

    private static final String P = "Visionary";
    private static final int MIND = 0xB4D4E8, DREAM = 0xA8C0FF;

    private VisionaryMobs() {}

    /** MobAbilities calls this once. */
    public static void register() {
        MobAbilities.register(MobKit.ability(P, 1, MobAbility.NORMAL, "Observation", 9, 200, 16).weight(12).sight()
                .cast((mob, target, sl) -> {
                    Vulnerable.add(target, 0.15f, 0.25f, 160);
                    VisionaryFx.above(sl, target, "mind_eye");
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 2, MobAbility.NORMAL, "Emotions", 8, 200, 14).weight(12).sight()
                .cast((mob, target, sl) -> {
                    VisionaryFx.above(sl, target, "thought_shard");
                    return Fear.apply(target, mob, Spells.holdLength(target, 60));
                }));
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.NORMAL, "Therapy", 7, 300, 12)
                .when((mob, target, sl) -> MobSpells.hurtFriend(mob, sl, 8, 0.6f) != null)
                .cast((mob, target, sl) -> {
                    for (LivingEntity friend : MobKit.friends(mob, sl, mob.position(), 8)) {
                        friend.heal(friend.getMaxHealth() * 0.2f);
                        Spells.cleanse(friend);
                    }
                    VisionaryFx.above(sl, mob, "mind_ripple");
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 4, MobAbility.NORMAL, "Hypnosis", 6, 300, 14).sight()
                .cast((mob, target, sl) -> {
                    VisionaryFx.above(sl, target, "mind_crown");
                    return Slumber.put(target, Spells.holdLength(target, 60), Slumber.Kind.SLEEP);
                }));
        MobAbilities.register(MobKit.ability(P, 5, MobAbility.NORMAL, "Nightmare", 5, 240, 18).weight(12).sight()
                .cast((mob, target, sl) -> {
                    VisionaryFx.above(sl, target, "dream_gate");
                    Madness.add(mob, target, 3);
                    MobSpells.strike(mob, target, MobKit.damage(5));
                    MobKit.effect(target, MobEffects.DARKNESS, 100, 0);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.NORMAL, "Mind Burst", 4, 240, 8)
                .cast((mob, target, sl) -> {
                    VisionaryFx.above(sl, mob, "mind_ripple");
                    MobKit.burst(mob, sl, mob.position(), 8, MobKit.damage(4), MIND,
                            enemy -> Falter.apply(enemy, "author_mind_burst", 0.3f, 100));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.NORMAL, "Authorship", 1, 600, 24).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    VisionaryFx.above(sl, target, "script_seal");
                    Root.apply(target, Spells.holdLength(target, 40), RootRestriction.MOVE, RootRestriction.JUMP,
                            RootRestriction.ATTACK, RootRestriction.ABILITIES);
                    Spells.strikeTrue(mob, target, MobKit.damage(1));
                    MobKit.puff(sl, MobSpells.chestOf(target), DREAM, 30, 0.5);
                    return true;
                }));
    }
}
