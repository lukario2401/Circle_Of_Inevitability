package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.moon;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobRules;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Swarm;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Moon abilities as a Beyonder mob casts them (blasphemy_slate/beyonder_mobs: MobAbility, MobCasting).
 *
 * The Moon Pathway's abilities are written for any caster (its caster a LivingEntity, its aim the caster's facing),
 * so a mob runs the code a player does: the wheel entries through MobSpells.aimedEntry, the keys' parts once it has
 * paid (or MobSpells.paidCore for the ones that pay inside). As for a player, casting brings it out of its moonlight
 * and shadow forms first. MoonMobs.Events keeps its casts going as a player's tick does.
 *
 *   1  Medicine Concoction (9: when it or a friend near is hurt)
 *   2  Taming (8: a mob that fights it), Animal Sense (8, sneak)
 *   3  Abyss Shackles (7, sneak)
 *   4  Potions (6): Invisibility, Fire Breathing, Sun Water (5), Shadow (4)
 *   5  Lunar Battlefield (5), Flash Teleportation (5: in its own moon), Spectral Moonlight Form (5, sneak: when hurt)
 *   6  Gaze of Darkness (4) and crushing the eye, Bat Swarm Transformation (4, sneak: when hurt; the swarm does not fly)
 *   7  Moon (3): Door of Summoning, Creation (2; its plants grow only while mobGriefing allows), Beauty (1),
 *      Blood Moon (0)
 *
 * Left out: Spirit Vision (1, sneak: it shows a player what is near) and Wings of Darkness (3: a player's glide).
 */
public final class MoonMobs {

    private static final String P = Moon.PATHWAY;

    private MoonMobs() {}

    /** MobAbilities calls this once. */
    public static void register() {
        // ---- key 1: Medicine Concoction (Spirit Vision shows a player what is near: left out)
        MobAbilities.register(MobAbility.of(P, 1, MobAbility.NORMAL)
                .cost(Moon.MEDICINE_COST).cooldown(Moon.MEDICINE_TICKS + 100).range(Moon.MEDICINE_RANGE)
                .when((mob, target, sl) -> MobSpells.hurtFriend(mob, sl, Moon.MEDICINE_RADIUS + 2.0, 0.7f) != null)
                .cast(cast(MobSpells.aimedCore((caster, level) -> {
                    caster.setXRot(60f);                                            // the flask at its own feet
                    Moon.medicine(caster, level);
                }))));

        // ---- key 2: Taming / Animal Sense
        MobAbilities.register(MobAbility.of(P, 2, MobAbility.NORMAL)
                .cost(Moon.TAMING_COST).cooldown(600).range(Moon.TAMING_RANGE).sight()
                .when((mob, target, sl) -> target instanceof Mob && Marionette.of(mob).size() < BeyonderMobRules.MAX_SUMMONS)
                .cast(cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    Moon.tame(mob, sl, target);
                    return true;
                })));
        MobAbilities.register(MobAbility.of(P, 2, MobAbility.SNEAK).named("Animal Sense")
                .cost(Moon.SENSE_COST).cooldown(Moon.SENSE_TICKS + 200).range(Moon.SENSE_HUNT_RANGE).sight()
                .cast(cast(MobSpells.aimedCore(Moon::animalSense))));

        // ---- key 3: Abyss Shackles (the wings are a player's glide)
        MobAbilities.register(MobAbility.of(P, 3, MobAbility.SNEAK).named("Abyss Shackles")
                .cost(Moon.SHACKLES_COST).cooldown(Moon.SHACKLES_TICKS + 100)
                .range(Moon.SHACKLES_RANGE).sight()
                .when((mob, target, sl) -> !Moon.isActive(target, Moon.SHACKLED_UNTIL))
                .cast(cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    Moon.shackles(mob, sl, target);
                    return true;
                })));

        // ---- key 4: the Potions wheel
        entry(4, "invisibility", "Invisibility Potion", Moon.INVISIBILITY_SEQUENCE, Moon.INVISIBILITY_COST,
                Math.max(Moon.INVISIBILITY_COOLDOWN, Moon.INVISIBILITY_TICKS + 200), 16.0, false,
                Moon::invisibilityPotion, null);
        entry(4, "fire_breathing", "Fire Breathing Potion", Moon.BREATH_SEQUENCE, Moon.BREATH_COST,
                Moon.BREATH_COOLDOWN, Moon.BREATH_RANGE, true, Moon::fireBreathingPotion, null);
        entry(4, "sun_water", "Sun Water", Moon.SUN_SEQUENCE, Moon.SUN_COST,
                Moon.SUN_COOLDOWN, Moon.SUN_RANGE, true, Moon::sunWater,
                (mob, target, sl) -> mob.distanceTo(target) > Moon.SUN_RADIUS);
        entry(4, "shadow", "Shadow Potion", Moon.SHADOW_SEQUENCE, Moon.SHADOW_COST,
                Math.max(Moon.SHADOW_COOLDOWN, Moon.SHADOW_TICKS + 200), 16.0, false, Moon::shadowPotion,
                (mob, target, sl) -> MobSpells.hurt(mob, 0.5f));

        // ---- key 5: Lunar Battlefield / Flash Teleportation / Spectral Moonlight Form
        MobAbilities.register(MobAbility.of(P, 5, MobAbility.NORMAL)
                .cost(Moon.MOON_COST).cooldown(Moon.MOON_TICKS + 200).range(Moon.MOON_RANGE).sight()
                .when((mob, target, sl) -> !Moon.isActive(mob, Moon.MOON_UNTIL))
                .cast(cast(MobSpells.aimedCore(Moon::lunarBattlefield))));
        MobAbilities.register(MobAbility.of(P, 5, MobAbility.NORMAL).entry("flash_teleport").named("Flash Teleportation")
                .cost(Moon.FLASH_COST).cooldown(100).range(Moon.FLASH_RANGE).sight()
                .when((mob, target, sl) -> Moon.inOwnMoon(mob, sl) && mob.distanceTo(target) > 6.0)
                .cast(MobSpells.paidCore(Moon::flashTeleport)));
        MobAbilities.register(MobAbility.of(P, 5, MobAbility.SNEAK).named("Spectral Moonlight Form")
                .cost(Moon.MOONLIGHT_COST).cooldown(Moon.MOONLIGHT_TICKS + 400).range(16.0)
                .when((mob, target, sl) -> MobSpells.hurt(mob, 0.4f) && !Moon.isActive(mob, Moon.MOONLIGHT_UNTIL))
                .cast(MobSpells.paidCore(Moon::moonlightForm)));

        // ---- key 6: Gaze of Darkness (and crushing the eye) / Bat Swarm
        MobAbilities.register(MobAbility.of(P, 6, MobAbility.NORMAL)
                .cost(Moon.GAZE_COST).cooldown(Moon.GAZE_TICKS + 100).range(Moon.GAZE_RANGE).sight()
                .when((mob, target, sl) -> !Moon.GAZES.containsKey(mob.getUUID()))
                .cast(cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    Moon.gaze(mob, sl, target);
                    return true;
                })));
        MobAbilities.register(MobAbility.of(P, 6, MobAbility.NORMAL).entry("crush_gaze").named("Gaze of Darkness (crushed)")
                .sequence(Moon.GAZE_SEQUENCE).cooldown(60).weight(30).anyRange()      // free, as a player's
                .when((mob, target, sl) -> Moon.gazeHeld(mob) >= Moon.GAZE_TICKS / 2)   // held a while first
                .cast((mob, target, sl) -> Moon.crushHeldGaze(mob, sl)));
        MobAbilities.register(MobAbility.of(P, 6, MobAbility.SNEAK).named("Bat Swarm Transformation")
                .cost(Moon.SWARM_COST).cooldown(Moon.SWARM_TICKS + 400).range(8.0)
                .when((mob, target, sl) -> MobSpells.hurt(mob, 0.5f) && !Swarm.isActive(mob))
                .cast(MobSpells.aimedCore(Moon::batSwarm)));

        // ---- key 7: the Moon wheel
        entry(7, "door", "Door of Summoning", Moon.DOOR_SEQUENCE, Moon.DOOR_COST,
                Moon.DOOR_COOLDOWN, Moon.DOOR_RANGE, true, Moon::doorOfSummoning,
                (mob, target, sl) -> Marionette.of(mob).size() < BeyonderMobRules.MAX_SUMMONS);
        entry(7, "creation", "Creation", Moon.CREATION_SEQUENCE, Moon.CREATION_COST,
                Math.max(Moon.CREATION_COOLDOWN, Moon.CREATION_TICKS), 16.0, false,
                (mob, sl) -> {
                    mob.setXRot(60f);                                               // the seed at its own feet
                    return Moon.creation(mob, sl);
                },
                (mob, target, sl) -> MobSpells.hurt(mob, 0.6f));
        entry(7, "beauty", "Beauty", Moon.BEAUTY_SEQUENCE, Moon.BEAUTY_COST,
                Moon.BEAUTY_COOLDOWN, Moon.BEAUTY_RADIUS - 2.0, false, Moon::beauty, null);
        entry(7, "blood_moon", "Blood Moon", Moon.BLOOD_MOON_SEQUENCE, Moon.BLOOD_MOON_COST,
                Math.max(Moon.BLOOD_MOON_COOLDOWN, Moon.BLOOD_MOON_TICKS + 600), Moon.BLOOD_MOON_RANGE,
                true, Moon::bloodMoon, null);
    }

    /** One wheel entry as an ability of its own (aimed at its target; a refusal spends nothing). */
    private static void entry(int key, String entry, String name, int sequence, int cost, int cooldown, double range,
                              boolean sight, MobSpells.Entry cast, MobAbility.When when) {
        MobAbility ability = MobAbility.of(P, key, MobAbility.NORMAL).entry(entry).named(name)
                .sequence(sequence).cost(cost).cooldown(Math.max(100, cooldown))
                .range(range).cast(cast(MobSpells.aimedEntry(cast)));
        if (sight) ability.sight();
        if (when != null) ability.when(when);
        MobAbilities.register(ability);
    }

    /** Casting brings it out of its moonlight and shadow forms first, as for a player. */
    private static MobAbility.Cast cast(MobAbility.Cast cast) {
        return (mob, target, sl) -> {
            Moon.revealFromForms(mob, sl);
            return cast.run(mob, target, sl);
        };
    }

    // =========================
    // Events
    // =========================

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class Events {

        /** A Moon mob: its potions, forms and swarm run out as a player's do. */
        @SubscribeEvent
        public static void onMoonMobTick(LivingEvent.LivingTickEvent event) {
            if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel sl)) return;
            if (!P.equals(Beyonders.pathwayOf(mob))) return;
            Moon.invisibilityTick(mob, sl);
            Moon.breathTick(mob, sl);
            Moon.shadowTick(mob, sl);
            Moon.moonlightTick(mob, sl);
            Moon.swarmTick(mob, sl);
        }
    }
}
