package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAutoKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LightsOut;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

import java.util.HashSet;

/**
 * Creatures of the Darkness Pathway, for what keys 1 to 3 can do. Each can be beaten by noticing one thing (DARKNESS.md says which). Another power: one
 * more register(...) with an .entry of its own.
 */
public final class DarknessMobs {

    static final int SWINGS = 4, BETWEEN = 50;

    private DarknessMobs() {}

    /** MobAbilities calls this once. */
    public static void register() {
        MobAutoKit.handMadeOnly(DarknessPathway.PATHWAY);
        // the torch beside you goes out first: never rely on a single light
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 1, false, "Lights Out", 9, 200, 24).entry("lights_out").when((mob, target, sl) -> !LightsOut.near(sl, target.position(), 5, 1).isEmpty()).cast((mob, target, sl) -> {
            for (var pos : LightsOut.near(sl, target.position(), 5, 1)) Lamps.goesDark(mob, sl, net.minecraft.world.phys.Vec3.atCenterOf(pos), DarknessPathway.sequenceOf(mob));
            return true;
        }));
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 1, false, "Black Crescent", 9, 50, 16).entry("black_crescent").sight().cast((mob, target, sl) -> {
            MobSpells.face(mob, target);
            BlackCrescent.throwsOne(mob, sl);
            return true;
        }));
        // silver letters float round it: hit it
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 2, false, "Crimson Cry", 8, 100, 16).entry("crimson_cry").sight().cast((mob, target, sl) -> {
            MobSpells.face(mob, target);
            return CrimsonCry.cries(mob, sl);
        }));
        poem("lullaby", 8, 340);
        poem("the_threat_of_horror", 8, 400);
        poem("pacify", 6, 420);
        // your feet are wet, then your knees, and then it pulls: into the light in time
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 3, false, "Undertow", 7, 160, 24).entry("undertow").sight().when((mob, target, sl) -> Tide.of(target) >= 4).cast((mob, target, sl) -> {
            MobSpells.face(mob, target);
            Undertow.pulls(mob, sl, MobSpells.groundUnder(mob, sl, target));
            return true;
        }));
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 3, false, "Nightmare Limbs", 7, 700, 12).entry("nightmare_limbs").when((mob, target, sl) -> !NightmareLimbs.has(mob)).cast((mob, target, sl) -> {
            NightmareLimbs.grows(mob, sl, NightmareLimbs.LASTS);
            return true;
        }));
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 1, false, "Wolf's Jaws", 4, 120, 28).entry("wolfs_jaws").sight().cast((mob, target, sl) -> {
            WolfsJaws.bites(mob, sl, target, DarknessGrowth.JAWS.floatAt(DarknessPathway.sequenceOf(mob)), 1, new HashSet<>());
            return true;
        }));
        // darkness runs out of it like water: stay outside and shoot
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 1, false, "Night Domain", 4, 1000, 12).entry("night_domain").when((mob, target, sl) -> NightDomain.of(mob) == null).cast((mob, target, sl) -> {
            NightDomain.opens(mob, sl, NightFx.Water.BLACK);
            return true;
        }));
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 1, false, "Demonic Wolf", 4, 2400, 20).entry("demonic_wolf").when((mob, target, sl) -> mob.getHealth() < mob.getMaxHealth() * .6f && !DemonicWolf.is(mob)).cast((mob, target, sl) -> {
            DemonicWolf.grows(mob, sl);
            return true;
        }));
        // everybody hears it: one second for a ward or a lamp
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 1, false, "Sword of Darkness", 3, 700, 20).entry("sword_of_darkness").sight().when((mob, target, sl) -> !SwordOfDarkness.holds(mob)).cast(DarknessMobs::draws));
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 1, false, "Reap", 0, 500, 40).entry("reap").sight().cast((mob, target, sl) -> {
            MobSpells.face(mob, target);
            Endings.reaps(mob, sl);
            return true;
        }));
    }

    private static void poem(String id, int sequence, int cooldown) {
        Poems.Verse verse = Poems.POEMS.get(id);
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 2, false, verse.look.title, sequence, cooldown, 14).entry(id).sight().when((mob, target, sl) -> !Poems.isReciting(mob)).cast((mob, target, sl) -> {
            Poems.begins(mob, sl, verse, 1, 0);
            return true;
        }));
    }

    private static boolean draws(Mob mob, LivingEntity target, ServerLevel sl) {
        SwordOfDarkness.draws(mob, sl);
        for (int i = 0; i < SWINGS; i++) Later.run(sl, NightFx.SWORD_DRAWN + 10 + i * BETWEEN, () -> {
            if (!mob.isAlive() || !target.isAlive() || target.level() != sl || mob.level() != sl || mob.distanceTo(target) > 32) return;
            MobSpells.face(mob, target);
            SwordOfDarkness.swings(mob, sl);
        });
        Later.run(sl, NightFx.SWORD_DRAWN + 20 + SWINGS * BETWEEN, () -> SwordOfDarkness.ends(mob));
        return true;
    }
}
