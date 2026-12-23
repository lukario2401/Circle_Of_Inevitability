package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hanged_man;

import net.lukario.circleofinevitability.combat.Darkness;
import net.lukario.circleofinevitability.combat.FollowerSummon;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.EmpoweredHit;
import net.lukario.circleofinevitability.status.Phase;
import net.lukario.circleofinevitability.status.Vulnerable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.Result;
import net.minecraftforge.event.entity.living.MobEffectEvent;

/**
 * Key 2, Shadow: Shadow Step, Shadow Servant, Shadow Theft, Enter the Shadow World and Shadow of the Sun.
 */
final class HangedManPathwayShadow {

    private HangedManPathwayShadow() {}

    // Shadow Step (Listener 8): out of the shadow behind the one you look at
    static final int STEP_SEQUENCE = HangedManPathway.LISTENER;
    static final int STEP_COST = 120;
    static final int STEP_COOLDOWN = 80;
    static final double STEP_RANGE = 24.0;
    static final double STEP_BEHIND = 1.4;
    static final int STEP_HIDDEN = 20;                       // a moment unseen as you come up

    // Shadow Servant (Shadow Ascetic 7)
    static final int SERVANT_SEQUENCE = HangedManPathway.SHADOW_ASCETIC;
    static final int SERVANT_COST = 500;                     // Sequence 7 holds 1980
    static final int SERVANT_COOLDOWN = 400;
    static final int SERVANT_TICKS = 400;
    static final double SERVANT_RANGE = 10.0;
    static final int SERVANT_EVERY = 20;
    static final float SERVANT_DAMAGE = 5f;
    static final int SERVANT_FLIGHT = 12;                    // ticks there and back again
    static final String SERVANT = "dark_angel_shadow_servant";

    // Shadow Theft (Shepherd 5)
    static final int THEFT_SEQUENCE = HangedManPathway.SHEPHERD;
    static final int THEFT_COST = 2500;
    static final int THEFT_COOLDOWN = 300;
    static final double THEFT_RANGE = 20.0;
    static final int THEFT_TICKS = 200;
    static final float THEFT_EXTRA = 0.25f;                  // it takes 25% more damage while shadowless
    static final float THEFT_CLAW = 3f;                      // its torn shadow claws it every second

    // Enter the Shadow World (Trinity Templar 3)
    static final int WORLD_SEQUENCE = HangedManPathway.TRINITY_TEMPLAR;
    static final int WORLD_COST = 8000;
    static final int WORLD_COOLDOWN = 400;
    static final int WORLD_TICKS = 200;
    static final double WORLD_SIGHT = 32.0;                  // every living shadow this close shows
    static final int AMBUSH_WINDOW = 60;
    static final float AMBUSH_MULTIPLIER = 2.0f;
    static final String WORLD_SOURCE = "dark_angel_shadow_world";
    static final String AMBUSH = "dark_angel_shadow_ambush";
    static final String IN_WORLD = "dark_angel_in_shadow_world";    // set while this Phase is the Shadow World's

    // Shadow of the Sun (Dark Angel 1)
    static final int SUN_SEQUENCE = HangedManPathway.DARK_ANGEL;
    static final int SUN_COST = 30000;
    static final int SUN_COOLDOWN = 1200;
    static final int SUN_TICKS = 300;
    static final double SUN_RADIUS = 10.0;                   // enemies this close are swallowed by darkness
    static final float SUN_HEAL = 3f;                        // healed each second while in the dark
    static final String SUN_UNTIL = "dark_angel_shadow_sun_until";

    static {
        // leaving the Shadow World on purpose or by striking: the next hit is an ambush
        Phase.addListener((entity, why) -> {
            if (!(entity instanceof ServerPlayer player) || !player.getPersistentData().getBooleanOr(IN_WORLD, false)) return;
            player.getPersistentData().remove(IN_WORLD);
            if (!(player.level() instanceof ServerLevel sl)) return;
            HangedManPathwayFx.shadowWorld(sl, player, false);
            EmpoweredHit.arm(player, AMBUSH, AMBUSH_WINDOW, (attacker, target, amount, level) -> amount * AMBUSH_MULTIPLIER);
        });
        Phase.addCastException(cast -> cast.entry() != null && cast.entry().key().equals("enter_the_shadow_world"));
    }

    // =========================
    // Shadow Step
    // =========================

    static AbilityWheel.Result shadowStep(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, STEP_RANGE);
        if (target == null) {
            Spells.tell(player, Component.literal("No shadow there to step into."));
            return AbilityWheel.Result.REFUSED;
        }
        Vec3 behind = target.position().subtract(Spells.flatLook(target).scale(STEP_BEHIND));
        Vec3 feet = Spells.fits(player, sl, behind) ? behind : Spells.freeSpotNear(player, sl, target.position(), behind, STEP_BEHIND);
        if (feet == null) {
            Spells.tell(player, Component.literal("There is no room in its shadow."));
            return AbilityWheel.Result.REFUSED;
        }
        Vec3 from = player.position();
        Vec3 look = target.getEyePosition().subtract(feet.add(0, player.getEyeHeight(), 0));
        player.teleportTo(feet.x, feet.y, feet.z);
        player.setYRot(Spells.yawOf(look));
        player.setYHeadRot(Spells.yawOf(look));
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, STEP_HIDDEN, 0, false, false));
        HangedManPathwayFx.shadowStep(sl, from, feet);
        return AbilityWheel.Result.DONE;
    }

    // =========================
    // Shadow Servant
    // =========================

    static AbilityWheel.Result shadowServant(ServerPlayer player, ServerLevel sl) {
        float damage = SERVANT_DAMAGE * HangedManPathway.growth(player, SERVANT_SEQUENCE);
        FollowerSummon.hover(HangedManPathwayFx.SHADOW_SERVANT, new Vec3(1.2, 0.9, 0.6))
                .strikes(SERVANT_RANGE, SERVANT_EVERY, damage)
                .lunges(SERVANT_FLIGHT)                              // flies to it, claws it, flies back: no ranged attack
                .lasts(SERVANT_TICKS)
                .onStrike((owner, target, from) -> HangedManPathwayFx.shadowServantStrike(sl, target, from))
                .summon(player, SERVANT);
        HangedManPathwayFx.shadowServant(sl, player);
        return AbilityWheel.Result.DONE;
    }

    // =========================
    // Shadow Theft
    // =========================

    static AbilityWheel.Result shadowTheft(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, THEFT_RANGE);
        if (target == null) {
            Spells.tell(player, Component.literal("No shadow there to tear away."));
            return AbilityWheel.Result.REFUSED;
        }
        int ticks = Spells.holdLength(target, THEFT_TICKS);
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 1));
        target.addEffect(new MobEffectInstance(MobEffects.GLOWING, ticks, 0));
        Vulnerable.add(target, THEFT_EXTRA, 0.5f, ticks);
        float claw = THEFT_CLAW * HangedManPathway.growth(player, THEFT_SEQUENCE);
        for (int second = 1; second * 20 <= ticks; second++) {
            Later.run(sl, second * 20, () -> {
                if (!target.isAlive() || !Spells.casterStillHere(player, sl)) return;
                HangedManPathway.hit(player, target, claw);
                HangedManPathwayFx.shadowClaws(sl, target);
            });
        }
        HangedManPathwayFx.shadowTheft(sl, player, target);
        return AbilityWheel.Result.DONE;
    }

    // =========================
    // Enter the Shadow World
    // =========================

    static AbilityWheel.Result enterTheShadowWorld(ServerPlayer player, ServerLevel sl) {
        if (Phase.isPhased(player) && WORLD_SOURCE.equals(Phase.source(player))) {
            Phase.leave(player);                                    // out again, free, with the ambush armed
            return AbilityWheel.Result.FREE;
        }
        if (!Phase.enter(player, WORLD_TICKS, WORLD_SOURCE)) {
            Spells.tell(player, Component.literal("The Shadow World is closed to you here."));
            return AbilityWheel.Result.REFUSED;
        }
        player.getPersistentData().putBoolean(IN_WORLD, true);
        player.addEffect(new MobEffectInstance(MobEffects.SPEED, WORLD_TICKS, 1, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, WORLD_TICKS + 20, 0, false, false));
        for (LivingEntity one : Spells.enemiesAround(player, sl, player.position(), WORLD_SIGHT)) {
            one.addEffect(new MobEffectInstance(MobEffects.GLOWING, WORLD_TICKS, 0, false, false));
        }
        HangedManPathwayFx.shadowWorld(sl, player, true);
        return AbilityWheel.Result.DONE;
    }

    static boolean inShadowWorld(Player player) {
        return Phase.isPhased(player) && WORLD_SOURCE.equals(Phase.source(player));
    }

    // =========================
    // Shadow of the Sun
    // =========================

    static AbilityWheel.Result shadowOfTheSun(ServerPlayer player, ServerLevel sl) {
        Spells.cleanse(player);
        player.getPersistentData().putLong(SUN_UNTIL, sl.getGameTime() + SUN_TICKS);
        HangedManPathwayFx.shadowOfTheSun(sl, player, SUN_TICKS);
        return AbilityWheel.Result.DONE;
    }

    static boolean isShadowOfTheSun(Player player) {
        return HangedManPathway.isActive(player, SUN_UNTIL);
    }

    /** Once a second: the darkness around the Shadow of the Sun, the healing, the Shadow World's trail. */
    static void secondTick(ServerPlayer player, ServerLevel sl) {
        if (inShadowWorld(player)) HangedManPathwayFx.shadowWorldTrail(sl, player);
        if (!isShadowOfTheSun(player)) return;
        for (LivingEntity enemy : Spells.enemiesAround(player, sl, player.position(), SUN_RADIUS)) {
            enemy.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 40, 0));
        }
        if (!Darkness.inSunlight(player)) player.heal(SUN_HEAL);
        HangedManPathwayFx.shadowOfTheSunPulse(sl, player);
    }

    /** Shadow of the Sun: nothing harmful takes hold. */
    static boolean blocks(MobEffectEvent.Applicable event) {
        if (!(event.getEntity() instanceof Player player) || !isShadowOfTheSun(player)) return false;
        if (event.getEffectInstance().getEffect().value().isBeneficial()) return false;
        event.setResult(Result.DENY);
        return true;
    }

    static void clearState(Player player) {
        player.getPersistentData().remove(SUN_UNTIL);
        player.getPersistentData().remove(IN_WORLD);
        if (player instanceof ServerPlayer sp) FollowerSummon.dismiss(sp, SERVANT);
    }
}
