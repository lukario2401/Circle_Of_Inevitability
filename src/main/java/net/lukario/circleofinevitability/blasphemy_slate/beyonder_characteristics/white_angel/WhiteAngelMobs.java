package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.white_angel;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Blind;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * White Angel (Sun) abilities as a Beyonder mob casts them (blasphemy_slate/beyonder_mobs: MobAbility, MobKit). Its
 * light burns the evil (Spells.isEvil: undead, the corrupted) twice as hard, as the player's does.
 *
 *   1  Hymn (9: heals it and its friends)       2  Holy Light (8: blinds), Courage (8, sneak)
 *   3  Sunlight Spear (7)                       4  Notarize Strength (6: stronger, tougher)
 *   5  Radiance (4: a burst of sun round it)    6  Judgment (3: bound and struck)
 *   7  Descent of the Sun (2)
 */
public final class WhiteAngelMobs {

    private static final String P = "White Angel";
    private static final int GOLD = 0xFFD85B;

    private WhiteAngelMobs() {}

    /** MobAbilities calls this once. */
    public static void register() {
        MobAbilities.register(MobKit.ability(P, 1, MobAbility.NORMAL, "Hymn", 9, 200, 12)
                .when((mob, target, sl) -> MobSpells.hurtFriend(mob, sl, 8, 0.7f) != null)
                .cast((mob, target, sl) -> {
                    for (LivingEntity friend : MobKit.friends(mob, sl, mob.position(), 8)) {
                        friend.heal(4f);
                        MobKit.effect(friend, MobEffects.REGENERATION, 100, 0);
                    }
                    WhiteAngelFx.above(sl, mob, "hymn_note", 30);
                    Spells.sound(sl, mob.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1f, 1.4f);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 2, MobAbility.NORMAL, "Holy Light", 8, 120, 14).weight(14).sight()
                .cast((mob, target, sl) -> {
                    MobKit.bolt(mob, target, sl, holy(target, MobKit.damage(8)), GOLD, SoundEvents.BEACON_POWER_SELECT);
                    Blind.apply(target, Spells.holdLength(target, 40));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 2, MobAbility.SNEAK, "Courage", 8, 400, 12)
                .cast((mob, target, sl) -> {
                    for (LivingEntity friend : MobKit.friends(mob, sl, mob.position(), 8)) MobKit.effect(friend, MobEffects.STRENGTH, 200, 0);
                    WhiteAngelFx.ring(sl, mob.position(), "purification_ring", 4, 30);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.NORMAL, "Sunlight Spear", 7, 70, 20).weight(14).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    WhiteAngelFx.beam(sl, MobSpells.chestOf(mob), MobSpells.chestOf(target), 10);
                    MobSpells.strike(mob, target, holy(target, MobKit.damage(7)));
                    target.igniteForSeconds(3);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 4, MobAbility.NORMAL, "Notarize Strength", 6, 500, 16)
                .cast((mob, target, sl) -> {
                    MobKit.effect(mob, MobEffects.STRENGTH, 300, 1);
                    MobKit.effect(mob, MobEffects.RESISTANCE, 300, 0);
                    WhiteAngelFx.above(sl, mob, "notary_seal", 40);
                    Spells.sound(sl, mob.position(), SoundEvents.ANVIL_LAND, 0.6f, 1.6f);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 5, MobAbility.NORMAL, "Radiance", 4, 220, 8)
                .cast((mob, target, sl) -> {
                    WhiteAngelFx.at(sl, mob.position().add(0, 1, 0), "sun_halo", 20);
                    MobKit.burst(mob, sl, mob.position(), 8, 0f, GOLD, enemy -> {
                        MobSpells.strike(mob, enemy, holy(enemy, MobKit.damage(4)));
                        enemy.igniteForSeconds(4);
                    });
                    Spells.sound(sl, mob.position(), SoundEvents.BEACON_ACTIVATE, 1.2f, 1.4f);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.NORMAL, "Judgment", 3, 300, 20).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    WhiteAngelFx.above(sl, target, "golden_scales", 40);
                    Root.apply(target, Spells.holdLength(target, 40), RootRestriction.MOVE, RootRestriction.JUMP);
                    Later.run(sl, 20, () -> {
                        if (!MobSpells.casterStillHere(mob, sl) || !target.isAlive()) return;
                        WhiteAngelFx.beam(sl, target.position().add(0, 12, 0), target.position(), 10);
                        MobSpells.strike(mob, target, holy(target, MobKit.damage(3)));
                    });
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.NORMAL, "Descent of the Sun", 2, 600, 28).sight()
                .cast((mob, target, sl) -> {
                    Vec3 center = target.position();
                    WhiteAngelFx.sun(sl, center, 3, 60);
                    MobKit.zone(mob, sl, center, 6, 60, 20, 0f, GOLD, enemy -> {
                        MobSpells.strike(mob, enemy, holy(enemy, MobKit.damage(2) / 3f));
                        enemy.igniteForSeconds(4);
                    });
                    Spells.sound(sl, center, SoundEvents.BEACON_ACTIVATE, 2f, 0.6f);
                    return true;
                }));
    }

    /** Its light burns the evil twice as hard. */
    private static float holy(LivingEntity target, float damage) {
        return Spells.isEvil(target) ? damage * 2f : damage;
    }
}
