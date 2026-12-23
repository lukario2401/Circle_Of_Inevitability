package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.wheel_of_fortune;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobCasting;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.DeathWard;
import net.lukario.circleofinevitability.status.Falter;
import net.lukario.circleofinevitability.status.Luck;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.Substitute;
import net.lukario.circleofinevitability.status.Vulnerable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Wheel Of Fortune (fate) abilities as a Beyonder mob casts them (blasphemy_slate/beyonder_mobs: MobKit). Every key
 * and every wheel entry a player has, except Fate Authority (a player's own Wheel material).
 *
 *   1  Premonition (9)                 2  Calculation (8)
 *   3  Ill Luck (7, enemy) and Bestow Luck (7, helps: +LUCK_GIFT luck on an ally)
 *   4  Calamity (6)
 *   5  Misfortune wheel: Misfortune Bestowal (5), Winner's Gambit (5), Misfortune Chain (4), Silver Serpent Form (4)
 *   6  Prophecy of Death (3) and the Chaos and Prophecy wheel: Chaos Walk (3), Aura of Chaos (3),
 *      Words of Fortune (2, helps), Words of Misfortune (2), Fate Concealment (2, helps), Arranged Opportunity (2)
 *   7  Cycle wheel: Reboot (1), Fate Loop (1), Fated Connection (1), Reincarnation (1), The Wheel of Fortune (0)
 *
 * The helping ones (.support()) go on the player a friend belongs to when it casts them by itself, or on what you
 * look at (else you) when you pick them in its menu.
 */
public final class WheelOfFortunePathwayMobs {

    private static final String P = "Wheel Of Fortune";
    private static final int SILVER = 0xC9D3E0, RED = 0xC02838, GOLD = 0xD9B44A;

    /** Luck one Bestow Luck gives (Words of Fortune gives WORDS_LUCK and a blessing). */
    public static double LUCK_GIFT = 10, WORDS_LUCK = 30;
    /** A friend stops gifting luck past this much on its player (so it does not cast it forever). */
    public static double LUCK_ENOUGH = 60;

    private WheelOfFortunePathwayMobs() {}

    /** MobAbilities calls this once. */
    public static void register() {
        // ---------- keys 1-4
        MobAbilities.register(MobKit.ability(P, 1, MobAbility.NORMAL, "Premonition", 9, 300, 8).weight(6)
                .describe("It sees the blow coming: Resistance and Speed for 5 seconds.")
                .cast((mob, target, sl) -> {
                    MobKit.effect(mob, MobEffects.RESISTANCE, 100, 0);
                    MobKit.effect(mob, MobEffects.SPEED, 100, 0);
                    WheelOfFortunePathwayPowers.ring(sl, mob.position(), 1, SILVER, 12);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 2, MobAbility.NORMAL, "Calculation", 8, 200, 16).weight(12).sight()
                .describe("It finds the target's weak spot: it takes 20% more damage for 6 seconds.")
                .cast((mob, target, sl) -> {
                    Vulnerable.add(target, 0.2f, 0.3f, 120);
                    WheelOfFortunePathwayPowers.ring(sl, target.position(), 1, SILVER, 12);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.NORMAL, "Ill Luck", 7, 200, 16).weight(12).sight()
                .describe("Bad luck on an enemy: misfortune and " + Math.round(LUCK_GIFT) + " luck taken.")
                .cast((mob, target, sl) -> {
                    Misfortune.add(target, mob, 2, 6, 200);
                    Luck.bestow(mob, target, -LUCK_GIFT);
                    WheelOfFortunePathwayPowers.ring(sl, target.position().add(0, 1, 0), 0.5, GOLD, 15);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.NORMAL, "Bestow Luck", 7, 200, 24).entry("bestow_luck")
                .support().weight(8)
                .describe("Gives an ally +" + Math.round(LUCK_GIFT) + " luck (the signed luck reserve). A friend does it to you by itself until you have "
                        + Math.round(LUCK_ENOUGH) + ".")
                .when((mob, ally, sl) -> ally != mob && net.lukario.circleofinevitability.fate.LuckUse.luck(ally) < LUCK_ENOUGH)
                .cast((mob, ally, sl) -> {
                    Luck.bestow(mob, ally, LUCK_GIFT);
                    gift(mob, ally, sl, GOLD);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 4, MobAbility.NORMAL, "Calamity", 6, 120, 18).weight(14).sight()
                .describe("A blow of chance: half to one and a half times its usual damage.")
                .cast((mob, target, sl) -> {
                    float chance = 0.5f + sl.getRandom().nextFloat();
                    WheelOfFortunePathwayPowers.ring(sl, target.position(), 2, RED, 12);
                    MobKit.bolt(mob, target, sl, MobKit.damage(6) * chance, RED, SoundEvents.ANVIL_LAND);
                    return true;
                }));

        // ---------- key 5: the Misfortune wheel
        MobAbilities.register(MobKit.ability(P, 5, MobAbility.NORMAL, "Misfortune Bestowal", 5, 300, 24).entry("bestow")
                .previously(P + "/5").sight()
                .describe("Misfortune and a mishap at once on an enemy, and " + Math.round(LUCK_GIFT) + " luck taken.")
                .cast((mob, target, sl) -> {
                    Misfortune.add(target, mob, Spells.isBoss(target) ? 2 : 4, 10, 300);
                    Misfortune.trigger(target, false);
                    Falter.apply(target, "snake_of_mercury_misfortune", 0.2f, 160);
                    Luck.bestow(mob, target, -LUCK_GIFT);
                    WheelOfFortunePathwayPowers.ring(sl, target.position(), 1, RED, 30);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 5, MobAbility.NORMAL, "Winner's Gambit", 5, 300, 8).entry("gambit").weight(6)
                .describe("Stakes 20% of its health and spins three times: lucky stops heal it, strike enemies round it and cut its cooldowns.")
                .when((mob, target, sl) -> mob.getHealth() > mob.getMaxHealth() * 0.4f)
                .cast(WheelOfFortunePathwayMobs::gambit));
        MobAbilities.register(MobKit.ability(P, 5, MobAbility.NORMAL, "Misfortune Chain", 4, 160, 24).entry("chain").sight().weight(14)
                .describe("A chain of misfortune strikes that grows stronger and jumps to nearby enemies.")
                .cast((mob, target, sl) -> {
                    jump(mob, sl, target, new HashSet<>(), 0, MobSpells.hasSequence(mob, 2) ? 8 : 5);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 5, MobAbility.NORMAL, "Silver Serpent Form", 4, 900, 12).entry("serpent").weight(8)
                .describe("It becomes a silver serpent for 30 seconds: Strength, Resistance and Speed.")
                .cast((mob, target, sl) -> {
                    int ticks = 600;
                    MobKit.effect(mob, MobEffects.STRENGTH, ticks, 1);
                    MobKit.effect(mob, MobEffects.RESISTANCE, ticks, 1);
                    MobKit.effect(mob, MobEffects.SPEED, ticks, 1);
                    WheelOfFortunePathwayPowers.ring(sl, mob.position(), 2, SILVER, 40);
                    Spells.sound(sl, mob.position(), SoundEvents.ILLUSIONER_MIRROR_MOVE, 1f, 0.7f);
                    return true;
                }));

        // ---------- key 6: Prophecy of Death and the Chaos and Prophecy wheel
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.NORMAL, "Prophecy of Death", 3, 400, 20).sight()
                .describe("It foretells the target's death: three seconds later a true blow falls.")
                .cast((mob, target, sl) -> {
                    WheelOfFortunePathwayPowers.ring(sl, target.position(), 1.5, RED, 60);
                    Later.run(sl, 60, () -> {
                        if (!MobSpells.casterStillHere(mob, sl) || !target.isAlive() || target.level() != sl) return;
                        Spells.strikeTrue(mob, target, MobKit.damage(3));
                        Spells.sound(sl, target.position(), SoundEvents.BELL_BLOCK, 1.5f, 0.5f);
                    });
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.NORMAL, "Chaos Walk", 3, 240, 32).entry("walk").weight(6)
                .describe("It slips out of notice for 6 seconds: concealed, and the next projectile misses it.")
                .when((mob, target, sl) -> MobSpells.hurt(mob, 0.6f))
                .cast((mob, target, sl) -> {
                    Concealment.hide(mob, 120);
                    MobKit.effect(mob, MobEffects.INVISIBILITY, 120, 0);
                    WheelOfFortunePathwayPowers.ring(sl, mob.position(), 1, SILVER, 20);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.NORMAL, "Aura of Chaos", 3, 300, 10).entry("aura")
                .describe("An aura of chaos round it for 12 seconds: enemies inside stumble, slow down and gather misfortune.")
                .cast((mob, target, sl) -> {
                    for (int t = 0; t < 240; t += 20) {
                        Later.run(sl, t, () -> {
                            if (!MobSpells.casterStillHere(mob, sl)) return;
                            WheelOfFortunePathwayPowers.ring(sl, mob.position(), 10, SILVER, 20);
                            for (LivingEntity enemy : MobSpells.enemiesAround(mob, sl, mob.position(), 10)) {
                                MobKit.effect(enemy, MobEffects.SLOWNESS, 30, 1);
                                Falter.apply(enemy, "snake_of_mercury_aura", 0.15f, 30);
                                Misfortune.add(enemy, mob, 1, 6, 100);
                            }
                        });
                    }
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.NORMAL, "Words of Fortune", 2, 400, 32).entry("words_bless")
                .support().weight(8)
                .describe("Blesses an ally: +" + Math.round(WORDS_LUCK) + " luck and the Wheel Of Fortune's blessing for a minute (a third of blows miss them, 20% critical hits).")
                .when((mob, ally, sl) -> ally != mob && !WheelOfFortunePathwayPowers.active(ally, "blessing"))
                .cast((mob, ally, sl) -> {
                    Luck.bestow(mob, ally, WORDS_LUCK);
                    ally.getPersistentData().putLong(WheelOfFortunePathwayPowers.PREFIX + "blessing", sl.getGameTime() + 1200);
                    gift(mob, ally, sl, GOLD);
                    Spells.sound(sl, ally.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.5f, 1.2f);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.NORMAL, "Words of Misfortune", 2, 400, 32).entry("words_curse").sight()
                .describe("Curses an enemy: -" + Math.round(WORDS_LUCK) + " luck (half on bosses) and heavy misfortune.")
                .cast((mob, target, sl) -> {
                    boolean boss = Spells.isBoss(target);
                    Luck.bestow(mob, target, boss ? -WORDS_LUCK / 2 : -WORDS_LUCK);
                    Misfortune.add(target, mob, boss ? 5 : 10, 10, 200);
                    WheelOfFortunePathwayPowers.ring(sl, target.position(), 1.2, RED, 30);
                    Spells.sound(sl, target.position(), SoundEvents.WITHER_AMBIENT, 0.8f, 1.4f);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.NORMAL, "Fate Concealment", 2, 400, 32).entry("conceal")
                .support().weight(6)
                .describe("Hides an ally (or itself) from notice for 8 seconds and arms a stand-in that takes three blows for them.")
                .when((mob, ally, sl) -> MobSpells.hurt(ally, 0.5f) && !Substitute.isArmed(ally))
                .cast((mob, ally, sl) -> {
                    Concealment.hide(ally, 160);
                    Substitute.arm(ally, 160, 3, (saved, source, amount, world) -> WheelOfFortunePathwayPowers.ring(world, saved.position(), 1, SILVER, 10));
                    gift(mob, ally, sl, SILVER);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.NORMAL, "Arranged Opportunity", 2, 400, 32).entry("opportunity").sight()
                .describe("An area of chance round the target for 20 seconds: its allies there are quick and heal, its enemies are slowed and unlucky.")
                .cast((mob, target, sl) -> {
                    Vec3 at = target.position();
                    WheelOfFortunePathwayPowers.ring(sl, at, 8, GOLD, 400);
                    for (int t = 0; t < 400; t += 40) {
                        Later.run(sl, t, () -> {
                            if (!MobSpells.casterStillHere(mob, sl)) return;
                            for (LivingEntity ally : MobSpells.friendsAround(mob, sl, at, 8)) {
                                MobKit.effect(ally, MobEffects.SPEED, 50, 1);
                                MobKit.effect(ally, MobEffects.REGENERATION, 50, 0);
                            }
                            for (LivingEntity enemy : MobSpells.enemiesAround(mob, sl, at, 8)) {
                                MobKit.effect(enemy, MobEffects.SLOWNESS, 50, 1);
                                Misfortune.add(enemy, mob, 1, 6, 100);
                            }
                        });
                    }
                    return true;
                }));

        // ---------- key 7: the Cycle wheel
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.NORMAL, "Reboot", 1, 1200, 32).entry("reboot").previously(P + "/7")
                .describe("When badly hurt its fate turns back: half its health returns and every harmful effect is gone.")
                .when((mob, target, sl) -> MobSpells.hurt(mob, 0.35f))
                .cast((mob, target, sl) -> {
                    mob.heal(mob.getMaxHealth() * 0.5f);
                    Spells.cleanse(mob);
                    WheelOfFortunePathwayPowers.ring(sl, mob.position(), 3, SILVER, 30);
                    Spells.sound(sl, mob.position(), SoundEvents.BEACON_DEACTIVATE, 1f, 0.6f);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.NORMAL, "Fate Loop", 1, 400, 24).entry("loop").sight()
                .describe("Traps the enemies round the target in a loop for 8 seconds: every 2 seconds they are thrown back to where it began.")
                .cast((mob, target, sl) -> {
                    Vec3 at = target.position();
                    List<LivingEntity> caught = new ArrayList<>(MobSpells.enemiesAround(mob, sl, at, 5));
                    List<Vec3> starts = new ArrayList<>();
                    for (LivingEntity e : caught) starts.add(e.position());
                    WheelOfFortunePathwayPowers.ring(sl, at, 5, SILVER, 160);
                    for (int t = 40; t <= 160; t += 40) {
                        Later.run(sl, t, () -> {
                            if (!MobSpells.casterStillHere(mob, sl)) return;
                            for (int i = 0; i < caught.size(); i++) {
                                LivingEntity e = caught.get(i);
                                if (!e.isAlive() || e.level() != sl || Spells.cannotBeMoved(e)) continue;
                                e.teleportTo(starts.get(i).x, starts.get(i).y, starts.get(i).z);
                                Misfortune.add(e, mob, 1, 8, 100);
                            }
                            Spells.sound(sl, at, SoundEvents.CHORUS_FRUIT_TELEPORT, 1f, 0.6f);
                        });
                    }
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.NORMAL, "Fated Connection", 1, 300, 32).entry("connection").sight().weight(6)
                .describe("It swaps places with the target, fated to meet.")
                .when((mob, target, sl) -> !Spells.cannotBeMoved(target) && !Root.has(target, RootRestriction.TELEPORT))
                .cast((mob, target, sl) -> {
                    Vec3 mine = mob.position(), theirs = target.position();
                    WheelOfFortunePathwayPowers.ring(sl, mine, 1, SILVER, 20);
                    WheelOfFortunePathwayPowers.ring(sl, theirs, 1, SILVER, 20);
                    mob.teleportTo(theirs.x, theirs.y, theirs.z);
                    target.teleportTo(mine.x, mine.y, mine.z);
                    Spells.sound(sl, mine, SoundEvents.ENDERMAN_TELEPORT, 1f, 1.2f);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.NORMAL, "Reincarnation", 1, 6000, 32).entry("reincarnation").weight(4)
                .describe("Arms a death ward for 10 minutes: the blow that would kill it leaves it at half health, cleansed.")
                .when((mob, target, sl) -> !DeathWard.isArmed(mob))
                .cast((mob, target, sl) -> {
                    DeathWard.arm(mob, 12000, 0.5f, (saved, source, world) -> {
                        Spells.cleanse(saved);
                        WheelOfFortunePathwayPowers.ring(world, saved.position(), 3, GOLD, 40);
                    });
                    WheelOfFortunePathwayPowers.ring(sl, mob.position(), 2, GOLD, 30);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.NORMAL, "The Wheel of Fortune", 0, 2400, 24).entry("wheel")
                .describe("The Wheel of Fortune turns over a wide area for 20 seconds: every 4 seconds its enemies are struck and cursed and its allies heal and gain luck.")
                .cast((mob, target, sl) -> {
                    Vec3 at = mob.position();
                    for (int t = 0; t < 400; t += 80) {
                        Later.run(sl, t, () -> {
                            if (!MobSpells.casterStillHere(mob, sl)) return;
                            WheelOfFortunePathwayPowers.ring(sl, at, 24, GOLD, 40);
                            Spells.sound(sl, at, SoundEvents.BELL_RESONATE, 2f, 0.8f);
                            for (LivingEntity enemy : MobSpells.enemiesAround(mob, sl, at, 24)) {
                                MobSpells.strike(mob, enemy, MobKit.damage(0) * (0.5f + sl.getRandom().nextFloat() * 0.5f));
                                Misfortune.add(enemy, mob, 2, 10, 160);
                            }
                            for (LivingEntity ally : MobSpells.friendsAround(mob, sl, at, 24)) {
                                ally.heal(ally.getMaxHealth() * 0.1f);
                                if (ally != mob) Luck.bestow(mob, ally, 5);
                            }
                        });
                    }
                    return true;
                }));
    }

    /** A thread of light to an ally, and a ring on them. */
    private static void gift(Mob mob, LivingEntity ally, ServerLevel sl, int color) {
        if (ally != mob) MobKit.line(sl, MobSpells.chestOf(mob), MobSpells.chestOf(ally), color, 1f);
        WheelOfFortunePathwayPowers.ring(sl, ally.position(), 0.8, color, 20);
    }

    private static boolean gambit(Mob mob, LivingEntity target, ServerLevel sl) {
        float stake = mob.getHealth() * 0.2f;
        mob.setHealth(Math.max(1f, mob.getHealth() - stake));
        int lucky = 0;
        for (int i = 0; i < 3; i++) {
            boolean win = sl.getRandom().nextFloat() < 0.5f;
            WheelOfFortunePathwayPowers.ring(sl, mob.position().add(0, i * 0.5, 0), 1 + i, win ? GOLD : RED, 25);
            if (!win) continue;
            lucky++;
            if (lucky == 1) mob.heal(stake * 2);
            if (lucky == 2) MobKit.burst(mob, sl, mob.position(), 6, MobKit.damage(5), GOLD, null);
        }
        if (lucky == 3) MobCasting.clearCooldowns(mob);
        Spells.sound(sl, mob.position(), lucky == 3 ? SoundEvents.PLAYER_LEVELUP : SoundEvents.ITEM_PICKUP, 1f, 1f);
        return true;
    }

    private static void jump(Mob mob, ServerLevel sl, LivingEntity t, Set<UUID> hit, int index, int max) {
        if (!MobSpells.casterStillHere(mob, sl) || !t.isAlive() || t.level() != sl) return;
        hit.add(t.getUUID());
        Vec3 at = t.position();
        MobSpells.strike(mob, t, MobKit.damage(4) * (0.6f + index * 0.15f));
        Misfortune.add(t, mob, 1, 8, 160);
        WheelOfFortunePathwayPowers.ring(sl, at, 1, RED, 16);
        if (index + 1 >= max) return;
        Later.run(sl, 8, () -> {
            LivingEntity next = null;
            double best = Double.MAX_VALUE;
            for (LivingEntity e : MobSpells.enemiesAround(mob, sl, at, 8)) {
                if (hit.contains(e.getUUID())) continue;
                double d = e.position().distanceToSqr(at);
                if (d < best) { best = d; next = e; }
            }
            if (next != null) {
                MobKit.line(sl, at.add(0, 1, 0), MobSpells.chestOf(next), RED, 1f);
                jump(mob, sl, next, hit, index + 1, max);
            }
        });
    }
}
