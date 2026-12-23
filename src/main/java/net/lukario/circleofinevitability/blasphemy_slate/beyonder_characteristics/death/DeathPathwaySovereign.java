package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.death;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Dome;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Ray;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.DeathWard;
import net.lukario.circleofinevitability.status.Decree;
import net.lukario.circleofinevitability.status.Dispel;
import net.lukario.circleofinevitability.status.Exile;
import net.lukario.circleofinevitability.status.Form;
import net.lukario.circleofinevitability.status.GiantForm;
import net.lukario.circleofinevitability.status.Legion;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Nocturnality;
import net.lukario.circleofinevitability.status.Pallor;
import net.lukario.circleofinevitability.status.Seal;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.Slumber;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Key 7, the Death wheel (docs/pathways/death/DEATH.md, "Key 7 wheel"): Death Decree, Pale World,
 * Soul Control, Feather Seal and Pale Death (Pale Emperor 1); Eternal Sleep, Endpoint and the Cycle of Reincarnation
 * (Death 0).
 */
final class DeathPathwaySovereign {

    private DeathPathwaySovereign() {}

    // =========================
    // Death Decree (Pale Emperor 1): a Ray DECREE_RANGE along your look, piercing everything on the line, stopped by
    // walls, warned DeathPathwayFx.DECREE_WARN. A non-boss with up to DECREE_KILLS max health dies; anything else loses
    // DECREE_TOLL of max health (true damage), a boss DECREE_BOSS_TOLL.
    // =========================
    static final int DECREE_SEQUENCE = DeathPathway.PALE_EMPEROR;
    static final int DECREE_COST = 45000;
    static final double DECREE_RANGE = 48.0;
    static final float DECREE_KILLS = 300f;
    static final float DECREE_TOLL = 0.60f;
    static final float DECREE_BOSS_TOLL = 0.20f;

    // =========================
    // Pale World (Pale Emperor 1): a grey world WORLD_RADIUS round where you stand for WORLD_TICKS. Enemies inside gain a
    // level of Pallor every second (up to Pallor.MAX_LEVEL). Enemy zones, domes and decrees inside end at the cast. Falls
    // inside hurt WORLD_FALL as much. Cast again to end it (free).
    // =========================
    static final int WORLD_SEQUENCE = DeathPathway.PALE_EMPEROR;
    static final int WORLD_COST = 50000;
    static final double WORLD_RADIUS = 15.0;
    static final int WORLD_TICKS = 400;
    static final float WORLD_FALL = 0.12f;
    static final String PALE_WORLD = "pale_emperor_pale_world";

    // =========================
    // Soul Control (Pale Emperor 1): the Spirit Body of the one you look at (SOUL_RANGE) is drawn out. A non-boss mob of
    // up to SOUL_TAKES max health is yours for SOUL_TICKS (Legion). Anyone else collapses: held SOUL_HOLD, Silenced
    // SOUL_HOLD and loses SOUL_TOLL of max health. Either way: Weakness II and Slowness II for SOUL_CHAOS.
    // =========================
    static final int SOUL_SEQUENCE = DeathPathway.PALE_EMPEROR;
    static final int SOUL_COST = 30000;
    static final double SOUL_RANGE = 24.0;
    static final float SOUL_TAKES = 400f;
    static final int SOUL_TICKS = 2400;
    static final int SOUL_HOLD = 120;
    static final float SOUL_TOLL = 0.40f;
    static final int SOUL_CHAOS = 80;

    // =========================
    // Feather Seal (Pale Emperor 1): up to SEAL_TARGETS enemies you can see within SEAL_RANGE are sealed (held, Sealed,
    // forced night) while you stay within SEAL_LEASH, SEAL_TICKS at most, gaining a level of Pallor a second. At dead
    // color a non-boss dies, anything else loses SEAL_TOLL of max health, and the seal opens.
    // =========================
    static final int FEATHER_SEQUENCE = DeathPathway.PALE_EMPEROR;
    static final int FEATHER_COST = 35000;
    static final double SEAL_RANGE = 30.0;
    static final int SEAL_TARGETS = 3;
    static final double SEAL_LEASH = 40.0;
    static final int SEAL_TICKS = 400;
    static final float SEAL_TOLL = 0.25f;
    static final String FEATHER_HOLD = "pale_emperor_feather_seal";

    // =========================
    // Pale Death (Pale Emperor 1): the enemy you look at (PALE_DEATH_RANGE) loses its boons, wards, forms and giant
    // forms; every summon, marionette and construct of its within PALE_DEATH_REACH dies; its gear loses PALE_DEATH_WEAR.
    // =========================
    static final int PALE_DEATH_SEQUENCE = DeathPathway.PALE_EMPEROR;
    static final int PALE_DEATH_COST = 30000;
    static final double PALE_DEATH_RANGE = 30.0;
    static final double PALE_DEATH_REACH = 24.0;
    static final float PALE_DEATH_WEAR = 0.30f;

    // =========================
    // Eternal Sleep (Death 0): the enemy you look at (SLEEP_RANGE) loses its stand-ins and wards, and so does all it made
    // within PALE_DEATH_REACH (they die). A non-boss mob dies; a player falls into Eternal Slumber SLEEP_TICKS (a boss
    // SLEEP_BOSS_TICKS) and is Sealed as long.
    // =========================
    static final int SLEEP_SEQUENCE = DeathPathway.DEATH;
    static final int SLEEP_COST = 60000;
    static final double SLEEP_RANGE = 40.0;
    static final int SLEEP_TICKS = 400;
    static final int SLEEP_BOSS_TICKS = 200;

    // =========================
    // Endpoint (Death 0): a field ENDPOINT_RADIUS round where you stand for ENDPOINT_TICKS. Enemies cannot heal, be revived
    // or leave a stand-in (a Decree). Every mob that dies inside rises as your servant (the cap is doubled) and gives back
    // ENDPOINT_REFUND of your max spirituality (ENDPOINT_BOSS_REFUND for a boss). Cast again to end it (free).
    // =========================
    static final int ENDPOINT_SEQUENCE = DeathPathway.DEATH;
    static final int ENDPOINT_COST = 70000;
    static final double ENDPOINT_RADIUS = 15.0;
    static final int ENDPOINT_TICKS = 600;
    static final float ENDPOINT_REFUND = 0.02f;
    static final float ENDPOINT_BOSS_REFUND = 0.05f;
    static final String ENDPOINT = "pale_emperor_endpoint";

    // =========================
    // Cycle of Reincarnation (Death 0): up to CYCLE_ALLIES allies within CYCLE_RANGE (players and your servants) carry a
    // DeathWard for CYCLE_TICKS. One who would die goes back through the Underworld to the Door at your feet and rises
    // DeathPathwayFx.CYCLE_RISES later at CYCLE_HEALTH. Each is saved once.
    // =========================
    static final int CYCLE_SEQUENCE = DeathPathway.DEATH;
    static final int CYCLE_COST = 75000;
    static final double CYCLE_RANGE = 48.0;
    static final int CYCLE_ALLIES = 8;
    static final int CYCLE_TICKS = 6000;
    static final float CYCLE_HEALTH = 0.5f;

    static void rules() {
        // Pale World: falls inside are almost harmless; Feather Seal holds them whatever their Pallor does
        Pallor.addListener(new Pallor.Listener() {
            @Override
            public void dead(LivingEntity entity, int ticks) {
                if (entity.getPersistentData().contains(FEATHER_HOLD) && entity.level() instanceof ServerLevel sl) featherDead(sl, entity);
            }
        });
    }

    // =========================
    // Death Decree
    // =========================

    static AbilityWheel.Result deathDecree(ServerPlayer player, ServerLevel sl) {
        Ray.from(player.getEyePosition(), player.getLookAngle())
                .range(DECREE_RANGE).width(0.8).pierces()
                .warning(DeathPathwayFx.DECREE_WARN)
                .onWarn((from, to) -> DeathPathwayFx.decreeWarn(sl, from, to))
                .onFire((from, to) -> DeathPathwayFx.decree(sl, from, to))
                .onHit((target, at) -> {
                    DeathPathwayFx.decreeStruck(sl, target);
                    if (DeathPathwayDeath.weakMob(target, DECREE_KILLS)) {
                        DeathPathwayDeath.kill(player, target);
                    } else {
                        Spells.strikeTrue(player, target, target.getMaxHealth() * (Spells.isBoss(target) ? DECREE_BOSS_TOLL : DECREE_TOLL));
                    }
                })
                .fire(player, sl);
        return AbilityWheel.Result.DONE;
    }

    // =========================
    // Pale World
    // =========================

    static boolean hasPaleWorld(ServerPlayer player) {
        return Zone.isOpen(player, PALE_WORLD);
    }

    static AbilityWheel.Result paleWorld(ServerPlayer player, ServerLevel sl) {
        if (hasPaleWorld(player)) {
            Zone.close(player, PALE_WORLD);
            return AbilityWheel.Result.FREE;
        }
        Vec3 center = player.position();
        String tag = DeathPathwayFx.tagFor("pale_world");
        Zone.closeNear(sl, center, WORLD_RADIUS, owner -> Spells.isEnemy(player, owner));
        Dome.closeNear(sl, center, WORLD_RADIUS, owner -> Spells.isEnemy(player, owner));
        DeathPathwayFx.paleWorld(sl, center, WORLD_RADIUS, WORLD_TICKS, tag);
        DeathPathwayFx.status(player, DeathPathwayFx.Status.PALE_WORLD, WORLD_TICKS);
        Zone.at(center, WORLD_RADIUS)
                .height(WORLD_RADIUS).lasts(WORLD_TICKS).every(20)
                .onInside((enemy, inside) -> Pallor.gather(enemy, 1, Pallor.MAX_LEVEL, 60))
                .onEnd(() -> {
                    DeathPathwayFx.paleWorldEnd(sl, center, tag);
                    DeathPathwayFx.statusEnd(player, DeathPathwayFx.Status.PALE_WORLD);
                })
                .open(player, sl, PALE_WORLD);
        return AbilityWheel.Result.DONE;
    }

    /** Falls inside any Pale World hurt WORLD_FALL as much. */
    static void hurt(LivingHurtEvent event) {
        if (!event.getSource().is(DamageTypeTags.IS_FALL) || !(event.getEntity().level() instanceof ServerLevel sl)) return;
        LivingEntity fallen = event.getEntity();
        for (Player owner : sl.players()) {
            if (Zone.covers(owner, PALE_WORLD, fallen.position())) {
                event.setAmount(event.getAmount() * WORLD_FALL);
                return;
            }
        }
    }

    // =========================
    // Soul Control
    // =========================

    static AbilityWheel.Result soulControl(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, SOUL_RANGE);
        if (target == null) {
            Spells.tell(player, Component.literal("There is no spirit in front of you to draw out."));
            return AbilityWheel.Result.REFUSED;
        }
        boolean taken = target instanceof Mob mob && !Spells.isBoss(mob) && mob.getMaxHealth() <= SOUL_TAKES && Legion.cap(player) > 0;
        DeathPathwayFx.soulControl(sl, player, target, taken);
        Later.run(sl, DeathPathwayFx.SOUL_TAKEN, () -> {
            if (!target.isAlive() || !Spells.casterStillHere(player, sl)) return;
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, SOUL_CHAOS, 1));
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, SOUL_CHAOS, 1));
            if (taken && target instanceof Mob mob
                    && Marionette.controlInGroup(mob, player, SOUL_TICKS, DeathPathwayDead.LEGION_GROUP, 1000)) {
                Legion.join(player, mob, 1);
                return;
            }
            int hold = Spells.holdLength(target, SOUL_HOLD);
            Root.apply(target, hold, RootRestriction.EVERYTHING);
            Silence.apply(target, SOUL_HOLD);
            DeathPathway.hitThrough(player, target, target.getMaxHealth() * SOUL_TOLL);
        });
        return AbilityWheel.Result.DONE;
    }

    // =========================
    // Feather Seal
    // =========================

    static AbilityWheel.Result featherSeal(ServerPlayer player, ServerLevel sl) {
        List<LivingEntity> targets = new ArrayList<>();
        for (LivingEntity enemy : Spells.enemiesAround(player, sl, player.position(), SEAL_RANGE)) {
            if (player.hasLineOfSight(enemy) && !enemy.getPersistentData().contains(FEATHER_HOLD)) targets.add(enemy);
        }
        if (targets.isEmpty()) {
            Spells.tell(player, Component.literal("You see no one to seal."));
            return AbilityWheel.Result.REFUSED;
        }
        targets.sort(Comparator.comparingDouble(enemy -> enemy.distanceToSqr(player)));
        List<LivingEntity> sealed = targets.subList(0, Math.min(SEAL_TARGETS, targets.size()));
        boolean bird = !DeathPathwayBody.inForm(player, DeathPathwayBody.SERPENT_FORM);
        DeathPathwayFx.featherSeal(sl, player, sealed, bird);
        for (LivingEntity target : List.copyOf(sealed)) {
            Later.run(sl, DeathPathwayFx.FEATHER_SEAL_FUSES, () -> {
                if (!target.isAlive() || !Spells.casterStillHere(player, sl)) return;
                String tag = DeathPathwayFx.tagFor("feather_seal");
                target.getPersistentData().putString(FEATHER_HOLD, tag);
                Nocturnality.forceNight(target, SEAL_TICKS);
                Root.applyOwned(target, FEATHER_HOLD, SEAL_TICKS, RootRestriction.EVERYTHING);
                Seal.apply(target, SEAL_TICKS);
                DeathPathwayFx.featherSealed(sl, target, bird, SEAL_TICKS, tag);
                sealBeat(player, sl, target, 0);
            });
        }
        return AbilityWheel.Result.DONE;
    }

    private static void sealBeat(ServerPlayer player, ServerLevel sl, LivingEntity target, int tick) {
        if (!target.getPersistentData().contains(FEATHER_HOLD)) return;                 // already opened (dead color)
        if (tick >= SEAL_TICKS || !target.isAlive() || !Spells.casterStillHere(player, sl)
                || player.distanceTo(target) > SEAL_LEASH) {
            unseal(sl, target);
            return;
        }
        Pallor.gather(target, 1, Pallor.MAX_LEVEL, 60);                                  // at 5 the listener claims it
        Later.run(sl, 20, () -> sealBeat(player, sl, target, tick + 20));
    }

    /** Dead color under the Feather Seal: a non-boss dies, anything else pays SEAL_TOLL, and the seal opens. */
    private static void featherDead(ServerLevel sl, LivingEntity target) {
        unseal(sl, target);
        if (DeathPathwayDeath.weakMob(target, Float.MAX_VALUE)) {
            target.kill(sl);
        } else {
            target.hurt(sl.damageSources().magic(), target.getMaxHealth() * SEAL_TOLL);
        }
    }

    private static void unseal(ServerLevel sl, LivingEntity target) {
        String tag = target.getPersistentData().getStringOr(FEATHER_HOLD, "");
        target.getPersistentData().remove(FEATHER_HOLD);
        Root.removeOwned(target, FEATHER_HOLD);
        Seal.lift(target);
        Nocturnality.endNight(target);
        DeathPathwayFx.featherSealEnd(sl, target, tag);
    }

    // =========================
    // Pale Death
    // =========================

    static AbilityWheel.Result paleDeath(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, PALE_DEATH_RANGE);
        if (target == null) {
            Spells.tell(player, Component.literal("Nothing in front of you is kept alive by borrowed means."));
            return AbilityWheel.Result.REFUSED;
        }
        DeathPathwayFx.paleDeath(sl, target);
        Dispel.boons(target);
        Dispel.statuses(target);
        if (target instanceof Player victim && !Form.current(victim).isEmpty()) Form.end(victim);
        if (GiantForm.isGiant(target)) GiantForm.end(target);
        unmakeItsOwn(sl, target);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = target.getItemBySlot(slot);
            if (stack.isEmpty() || !stack.isDamageableItem()) continue;
            int wear = Math.max(1, (int) (stack.getMaxDamage() * PALE_DEATH_WEAR));
            stack.setDamageValue(Math.min(stack.getMaxDamage() - 1, stack.getDamageValue() + wear));
        }
        return AbilityWheel.Result.DONE;
    }

    /** Every summon, marionette and construct of 'master' within PALE_DEATH_REACH dies. Returns how many. */
    private static int unmakeItsOwn(ServerLevel sl, LivingEntity master) {
        int count = 0;
        for (Mob made : sl.getEntitiesOfClass(Mob.class, master.getBoundingBox().inflate(PALE_DEATH_REACH),
                mob -> mob.isAlive() && (Marionette.isMarionetteOf(mob, master)
                        || (Construct.isBuilt(mob) && master.getUUID().equals(Construct.ownerOf(mob)))))) {
            DeathPathwayFx.unmade(sl, made);
            if (Dispel.isConjured(made) || Marionette.isSummoned(made) || Construct.isBuilt(made)) Dispel.unmake(made);
            if (made.isAlive()) made.kill(sl);
            count++;
        }
        return count;
    }

    // =========================
    // Eternal Sleep
    // =========================

    static AbilityWheel.Result eternalSleep(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, SLEEP_RANGE);
        if (target == null) {
            Spells.tell(player, Component.literal("No one in front of you to put to sleep."));
            return AbilityWheel.Result.REFUSED;
        }
        Dispel.statuses(target);
        unmakeItsOwn(sl, target);
        if (DeathPathwayDeath.weakMob(target, Float.MAX_VALUE)) {
            DeathPathwayFx.crumble(sl, target);
            DeathPathwayDeath.kill(player, target);
            return AbilityWheel.Result.DONE;
        }
        int ticks = Spells.isBoss(target) ? SLEEP_BOSS_TICKS : SLEEP_TICKS;
        String tag = DeathPathwayFx.tagFor("sleep");
        Slumber.put(target, ticks, Slumber.Kind.ETERNAL);
        Seal.apply(target, ticks);
        DeathPathwayFx.eternalSleep(sl, target, ticks, tag);
        Later.run(sl, ticks, () -> DeathPathwayFx.eternalSleepEnd(sl, target, tag));
        return AbilityWheel.Result.DONE;
    }

    // =========================
    // Endpoint
    // =========================

    static boolean hasEndpoint(ServerPlayer player) {
        return Zone.isOpen(player, ENDPOINT);
    }

    static AbilityWheel.Result endpoint(ServerPlayer player, ServerLevel sl) {
        if (hasEndpoint(player)) {
            Zone.close(player, ENDPOINT);
            Decree.close(player, ENDPOINT + "_decree");
            return AbilityWheel.Result.FREE;
        }
        Vec3 center = player.position();
        String tag = DeathPathwayFx.tagFor("endpoint");
        DeathPathwayFx.endpoint(sl, center, ENDPOINT_RADIUS, ENDPOINT_TICKS, tag);
        DeathPathwayFx.status(player, DeathPathwayFx.Status.ENDPOINT, ENDPOINT_TICKS);
        Decree.at(center, ENDPOINT_RADIUS)
                .height(ENDPOINT_RADIUS)
                .forbid(Decree.Rule.HEALING, Decree.Rule.RESURRECTION, Decree.Rule.STAND_INS)
                .lasts(ENDPOINT_TICKS)
                .write(player, sl, ENDPOINT + "_decree");
        Zone.at(center, ENDPOINT_RADIUS)
                .height(ENDPOINT_RADIUS).lasts(ENDPOINT_TICKS).every(20)
                .onPulse(left -> DeathPathwayFx.endpointPulse(sl, center, ENDPOINT_RADIUS))
                .onEnd(() -> {
                    DeathPathwayFx.endpointEnd(sl, center, tag);
                    DeathPathwayFx.statusEnd(player, DeathPathwayFx.Status.ENDPOINT);
                })
                .open(player, sl, ENDPOINT);
        return AbilityWheel.Result.DONE;
    }

    /** Something died: inside an Endpoint it rises for that Death and gives back spirituality. */
    static void died(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel sl) || dead instanceof Player) return;
        for (ServerPlayer owner : sl.players()) {
            if (owner == dead || !Zone.covers(owner, ENDPOINT, dead.position())) continue;
            float share = Spells.isBoss(dead) ? ENDPOINT_BOSS_REFUND : ENDPOINT_REFUND;
            SoulCore.setSpirituality(owner, Math.min(Beyonder.maxSpirituality(owner),
                    SoulCore.getSpirituality(owner) + Beyonder.maxSpirituality(owner) * share));
            if (dead instanceof Mob && !Legion.isServant(dead)) {
                DeathPathwayDeath.raiseWhenFallen(owner, sl, dead.getUUID(), dead.position(), DeathPathwayFx::endpointRise);
            }
            return;
        }
    }

    // =========================
    // Cycle of Reincarnation
    // =========================

    static AbilityWheel.Result cycleOfReincarnation(ServerPlayer player, ServerLevel sl) {
        List<LivingEntity> allies = new ArrayList<>();
        for (LivingEntity ally : Spells.alliesAround(player, sl, player.position(), CYCLE_RANGE)) {
            if (allies.size() >= CYCLE_ALLIES) break;
            if (ally != player && (ally instanceof Player || Legion.isServantOf(ally, player))) allies.add(ally);
        }
        if (allies.isEmpty()) {
            Spells.tell(player, Component.literal("No ally of yours is near enough to join your Cycle."));
            return AbilityWheel.Result.REFUSED;
        }
        Vec3 door = player.position().add(Spells.flatLook(player).scale(2));
        float yaw = player.getYRot() + 180f;
        String tag = DeathPathwayFx.tagFor("cycle");
        DeathPathwayFx.cycleOfReincarnation(sl, player, allies, CYCLE_TICKS, tag);
        for (LivingEntity ally : allies) {
            DeathWard.arm(ally, CYCLE_TICKS, CYCLE_HEALTH, (saved, source, level) -> {
                DeathPathwayFx.statusEnd(saved, DeathPathwayFx.Status.CYCLE);
                DeathPathwayFx.cycleReturn(level, saved, door, yaw);
                Exile.banish(saved, DeathPathwayFx.CYCLE_RISES, door, (who, back) -> DeathPathwayFx.cycleRise(back, who));
            });
        }
        return AbilityWheel.Result.DONE;
    }
}
