package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.thunder_god;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Falter;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * Thunder God abilities as a Beyonder mob casts them (blasphemy_slate/beyonder_mobs: MobAbility, MobKit). The player
 * abilities are written for players, so these are short mob versions of them.
 *
 *   1  Heavy Blow (9: in melee)                 2  Rage (8: when hurt, stronger and faster)
 *   3  Water Lash (7), Undertow (7, sneak)      4  Wind Blade (6), Gale (6, sneak: blows them away)
 *   5  Lightning (5)                            6  Ocean Song (5: fear and faltering round it)
 *   7  Thunderstorm (4), Calamity (2, sneak: a storm round the target)
 */
public final class ThunderGodMobs {

    private static final String P = "Thunder God";
    private static final int STORM = 0x8FB8FF, WATER = 0x2A6BD8, WIND = 0xCFE8F0;

    private ThunderGodMobs() {}

    /** MobAbilities calls this once. */
    public static void register() {
        MobAbilities.register(MobKit.ability(P, 1, MobAbility.NORMAL, "Heavy Blow", 9, 60, 3.5).weight(14)
                .when((mob, target, sl) -> MobSpells.inMelee(mob, target))
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    MobSpells.strike(mob, target, MobKit.damage(9) + 2f);
                    Spells.push(target, mob.position(), 1.2, 0.35);
                    Spells.sound(sl, target.position(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1f, 0.8f);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 2, MobAbility.NORMAL, "Rage", 8, 400, 12)
                .when((mob, target, sl) -> MobSpells.hurt(mob, 0.6f))
                .cast((mob, target, sl) -> {
                    MobKit.effect(mob, MobEffects.STRENGTH, 200, 0);
                    MobKit.effect(mob, MobEffects.SPEED, 200, 0);
                    MobKit.puff(sl, MobSpells.chestOf(mob), 0xC02020, 16, 0.4);
                    Spells.sound(sl, mob.position(), SoundEvents.RAVAGER_ROAR, 0.8f, 1.3f);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.NORMAL, "Water Lash", 7, 70, 14).weight(14).sight()
                .cast((mob, target, sl) -> {
                    MobKit.bolt(mob, target, sl, MobKit.damage(7), WATER, SoundEvents.PLAYER_SPLASH_HIGH_SPEED);
                    target.clearFire();
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.SNEAK, "Undertow", 7, 160, 14).sight()
                .when((mob, target, sl) -> mob.distanceTo(target) > 5)
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    MobKit.line(sl, MobSpells.chestOf(target), MobSpells.chestOf(mob), WATER, 1.4f);
                    Spells.pull(target, mob.position(), 1.4, 0.2);
                    MobKit.effect(target, MobEffects.SLOWNESS, 60, 1);
                    Spells.sound(sl, target.position(), SoundEvents.PLAYER_SPLASH, 1f, 0.7f);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 4, MobAbility.NORMAL, "Wind Blade", 6, 60, 18).weight(14).sight()
                .cast((mob, target, sl) -> MobKit.bolt(mob, target, sl, MobKit.damage(6), WIND, SoundEvents.BREEZE_SHOOT)));
        MobAbilities.register(MobKit.ability(P, 4, MobAbility.SNEAK, "Gale", 6, 160, 5)
                .cast((mob, target, sl) -> {
                    MobKit.burst(mob, sl, mob.position(), 5, MobKit.damage(6) * 0.5f, WIND,
                            enemy -> Spells.push(enemy, mob.position(), 1.8, 0.5));
                    Spells.sound(sl, mob.position(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 1f, 0.8f);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 5, MobAbility.NORMAL, "Lightning", 5, 100, 24).weight(14).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    lightning(mob, target, sl, MobKit.damage(5));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.NORMAL, "Ocean Song", 5, 300, 10)
                .cast((mob, target, sl) -> {
                    MobKit.burst(mob, sl, mob.position(), 10, 0f, WATER, enemy -> {
                        Fear.apply(enemy, mob, Spells.holdLength(enemy, 60));
                        Falter.apply(enemy, "thunder_god_song", 0.25f, 120);
                    });
                    Spells.sound(sl, mob.position(), SoundEvents.CONDUIT_ACTIVATE, 1f, 0.7f);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.NORMAL, "Thunderstorm", 4, 260, 28).sight()
                .cast((mob, target, sl) -> {
                    ThunderGodFx.cloud(sl, target.position().add(0, 14, 0), mob.getYRot(), 1.5f, 80, false);
                    MobKit.volley(mob, target, sl, 5, 14, t -> lightning(mob, t, sl, MobKit.damage(4)));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.SNEAK, "Calamity", 2, 500, 32).sight()
                .cast((mob, target, sl) -> {
                    Vec3 center = target.position();
                    ThunderGodFx.cloud(sl, center.add(0, 18, 0), mob.getYRot(), 3f, 140, true);
                    for (int i = 0; i < 12; i++) {
                        net.lukario.circleofinevitability.combat.Later.run(sl, i * 10, () -> {
                            if (!MobSpells.casterStillHere(mob, sl)) return;
                            Vec3 at = center.add((sl.getRandom().nextDouble() - 0.5) * 14, 0, (sl.getRandom().nextDouble() - 0.5) * 14);
                            ThunderGodFx.bolt(sl, at.add(0, 22, 0), at, 0.3f, 8);
                            MobKit.burst(mob, sl, at, 3.5, MobKit.damage(2), STORM, null);
                            Spells.sound(sl, at, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.5f, 1f);
                        });
                    }
                    return true;
                }));
    }

    /** A bolt from the sky onto it. */
    private static void lightning(Mob mob, LivingEntity target, ServerLevel sl, float damage) {
        Vec3 at = target.position();
        ThunderGodFx.bolt(sl, at.add(0, 20, 0), at, 0.2f, 8);
        MobSpells.strike(mob, target, damage);
        Spells.sound(sl, at, SoundEvents.LIGHTNING_BOLT_THUNDER, 1.5f, 1.2f);
    }
}
