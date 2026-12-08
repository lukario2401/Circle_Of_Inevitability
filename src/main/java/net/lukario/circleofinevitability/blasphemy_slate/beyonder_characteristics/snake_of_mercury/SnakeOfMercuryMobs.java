package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.snake_of_mercury;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.Falter;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.Vulnerable;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;

/**
 * Snake Of Mercury (fate) abilities as a Beyonder mob casts them (blasphemy_slate/beyonder_mobs: MobKit).
 *
 *   1  Premonition (9: it saw the blow coming)        2  Calculation (8: its weak spot found)
 *   3  Ill Luck (7)                                   4  Calamity (6: a blow of chance, half to half again)
 *   5  Misfortune (5)                                 6  Prophecy of Death (3: it falls three seconds later)
 *   7  Cycle (1: when badly hurt, its fate turns back)
 */
public final class SnakeOfMercuryMobs {

    private static final String P = "Snake Of Mercury";
    private static final int SILVER = 0xC9D3E0, RED = 0xC02838, GOLD = 0xD9B44A;

    private SnakeOfMercuryMobs() {}

    /** MobAbilities calls this once. */
    public static void register() {
        MobAbilities.register(MobKit.ability(P, 1, MobAbility.NORMAL, "Premonition", 9, 300, 8).weight(6)
                .cast((mob, target, sl) -> {
                    MobKit.effect(mob, MobEffects.RESISTANCE, 100, 0);
                    MobKit.effect(mob, MobEffects.SPEED, 100, 0);
                    SnakeOfMercuryPowers.ring(sl, mob.position(), 1, SILVER, 12);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 2, MobAbility.NORMAL, "Calculation", 8, 200, 16).weight(12).sight()
                .cast((mob, target, sl) -> {
                    Vulnerable.add(target, 0.2f, 0.3f, 120);
                    SnakeOfMercuryPowers.ring(sl, target.position(), 1, SILVER, 12);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.NORMAL, "Ill Luck", 7, 200, 16).weight(12).sight()
                .cast((mob, target, sl) -> {
                    Misfortune.add(target, mob, 2, 6, 200);
                    SnakeOfMercuryPowers.ring(sl, target.position().add(0, 1, 0), 0.5, GOLD, 15);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 4, MobAbility.NORMAL, "Calamity", 6, 120, 18).weight(14).sight()
                .cast((mob, target, sl) -> {
                    float chance = 0.5f + sl.getRandom().nextFloat();
                    SnakeOfMercuryPowers.ring(sl, target.position(), 2, RED, 12);
                    MobKit.bolt(mob, target, sl, MobKit.damage(6) * chance, RED, SoundEvents.ANVIL_LAND);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 5, MobAbility.NORMAL, "Misfortune", 5, 300, 18).sight()
                .cast((mob, target, sl) -> {
                    Misfortune.add(target, mob, 4, 10, 300);
                    Falter.apply(target, "snake_of_mercury_misfortune", 0.2f, 160);
                    SnakeOfMercuryPowers.ring(sl, target.position(), 2, GOLD, 20);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.NORMAL, "Prophecy of Death", 3, 400, 20).sight()
                .cast((mob, target, sl) -> {
                    SnakeOfMercuryPowers.ring(sl, target.position(), 1.5, RED, 60);
                    Later.run(sl, 60, () -> {
                        if (!MobSpells.casterStillHere(mob, sl) || !target.isAlive() || target.level() != sl) return;
                        Spells.strikeTrue(mob, target, MobKit.damage(3));
                        Spells.sound(sl, target.position(), SoundEvents.BELL_BLOCK, 1.5f, 0.5f);
                    });
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.NORMAL, "Cycle", 1, 1200, 32)
                .when((mob, target, sl) -> MobSpells.hurt(mob, 0.35f))
                .cast((mob, target, sl) -> {
                    mob.heal(mob.getMaxHealth() * 0.5f);
                    Spells.cleanse(mob);
                    SnakeOfMercuryPowers.ring(sl, mob.position(), 3, SILVER, 30);
                    Spells.sound(sl, mob.position(), SoundEvents.BEACON_DEACTIVATE, 1f, 0.6f);
                    return true;
                }));
    }
}
