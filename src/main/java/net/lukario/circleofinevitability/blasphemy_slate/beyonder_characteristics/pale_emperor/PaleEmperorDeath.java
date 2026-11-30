package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.pale_emperor;

import net.lukario.circleofinevitability.combat.Fallen;
import net.lukario.circleofinevitability.combat.Gaze;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Corrosion;
import net.lukario.circleofinevitability.status.Decay;
import net.lukario.circleofinevitability.status.Decree;
import net.lukario.circleofinevitability.status.Legion;
import net.lukario.circleofinevitability.status.NoHeal;
import net.lukario.circleofinevitability.status.Pallor;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Key 6, the Death wheel (docs/pathways/pale_emperor/PALE_EMPEROR.md, "Key 6 wheel"): Ferryman's Gaze, Hands of the
 * Ferryman and Ferry Across the Styx (Ferryman 3); Absolute Death, Nation of the Dead, Pale-White Flame and King of the
 * Dead (Death Consul 2).
 */
final class PaleEmperorDeath {

    private PaleEmperorDeath() {}

    // =========================
    // Ferryman's Gaze (Ferryman 3): GAZE_TICKS. Each second every enemy you look at within GAZE_RANGE rots GAZE_ROT deeper;
    // an enemy within MET_RANGE that looks back (within MET_ANGLE of you) meets your eyes: a non-boss mob of up to
    // MET_KILLS max health dies, a player loses MET_PLAYER of max health a second, a boss MET_BOSS (MET_BOSS_CONSUL at 2).
    // Death Consul (2): reach GAZE_RANGE_CONSUL.
    // =========================
    static final int GAZE_SEQUENCE = PaleEmperor.FERRYMAN;
    static final int GAZE_COST = 10000;
    static final int GAZE_TICKS = 120;
    static final double GAZE_RANGE = 24.0;
    static final double GAZE_RANGE_CONSUL = 40.0;
    static final double GAZE_ANGLE = 20.0;
    static final float GAZE_ROT = 0.08f;
    static final double MET_RANGE = 20.0;
    static final double MET_ANGLE = 25.0;
    static final float MET_KILLS = 80f;
    static final float MET_PLAYER = 0.30f;
    static final float MET_BOSS = 0.05f;
    static final float MET_BOSS_CONSUL = 0.10f;
    static final String GAZE_UNTIL = "pale_emperor_gaze_until";

    // =========================
    // Hands of the Ferryman (Ferryman 3): a touch within HANDS_REACH (HANDS_REACH_CONSUL at 2). On an enemy, the left
    // hand: Decay HANDS_ROT deeper, no healing for HANDS_TICKS, and the HANDS_CLAIM-th touch while that holds claims it
    // (a non-boss dies, anything else loses HANDS_TOLL). At 2 a touch counts as two. On an ally, yourself or nothing, the
    // right hand: half the missing health back, Decay, Corrosion, Pallor and Wither end, and every servant of yours that
    // fell in the last HANDS_RESTORE stands up whole.
    // =========================
    static final int HANDS_SEQUENCE = PaleEmperor.FERRYMAN;
    static final int HANDS_COST = 8000;
    static final double HANDS_REACH = 6.0;
    static final double HANDS_REACH_CONSUL = 12.0;
    static final float HANDS_ROT = 0.20f;
    static final int HANDS_TICKS = 300;
    static final int HANDS_CLAIM = 3;
    static final float HANDS_TOLL = 0.30f;
    static final int HANDS_RESTORE = 200;
    static final String TOUCHES = "pale_emperor_hand_touches";
    static final String TOUCHED_UNTIL = "pale_emperor_hand_until";

    // =========================
    // Ferry Across the Styx (Ferryman 3): you and up to FERRY_ALLIES allies within FERRY_GATHER cross to where you aim
    // (FERRY_RANGE), hidden on the way, Concealed FERRY_HIDDEN after. Both ends leave a pool of the Styx (POOL_RADIUS,
    // POOL_TICKS): enemies in it are Slow III and cannot heal. Obeys Teleport roots.
    // =========================
    static final int FERRY_SEQUENCE = PaleEmperor.FERRYMAN;
    static final int FERRY_COST = 12000;
    static final double FERRY_RANGE = 48.0;
    static final double FERRY_GATHER = 8.0;
    static final int FERRY_ALLIES = 6;
    static final int FERRY_HIDDEN = 40;
    static final double POOL_RADIUS = 3.0;
    static final int POOL_TICKS = 120;

    // =========================
    // Absolute Death (Death Consul 2): a sphere ABSOLUTE_RADIUS round the spot you aim at (ABSOLUTE_RANGE) for
    // ABSOLUTE_TICKS. Enemies inside cannot heal, be revived or leave a stand-in (a Decree), and lose ABSOLUTE_TOLL of
    // max health a second (a boss ABSOLUTE_BOSS_TOLL). The undead and your Legion are untouched.
    // =========================
    static final int ABSOLUTE_SEQUENCE = PaleEmperor.DEATH_CONSUL;
    static final int ABSOLUTE_COST = 22000;
    static final double ABSOLUTE_RANGE = 24.0;
    static final double ABSOLUTE_RADIUS = 7.0;
    static final int ABSOLUTE_TICKS = 120;
    static final float ABSOLUTE_TOLL = 0.03f;
    static final float ABSOLUTE_BOSS_TOLL = 0.01f;
    static final String ABSOLUTE = "pale_emperor_absolute_death";

    // =========================
    // Nation of the Dead (Death Consul 2): a domain NATION_RADIUS round where you stand for NATION_TICKS. Non-boss mobs
    // of up to NATION_KILLS max health inside die and rise as your Legion (the cap is doubled while it stands). The
    // stronger rot NATION_ROT deeper a second and gather Pallor (a level every NATION_PALLOR_EVERY, up to
    // NATION_PALLOR_MOST). Your servants inside heal NATION_HEAL a second. Cast again to end it (free).
    // =========================
    static final int NATION_SEQUENCE = PaleEmperor.DEATH_CONSUL;
    static final int NATION_COST = 26000;
    static final double NATION_RADIUS = 20.0;
    static final int NATION_TICKS = 800;
    static final float NATION_KILLS = 40f;
    static final float NATION_ROT = 0.10f;
    static final int NATION_PALLOR_EVERY = 40;
    static final int NATION_PALLOR_MOST = 3;
    static final float NATION_HEAL = 0.02f;
    static final String NATION = "pale_emperor_nation_of_the_dead";

    // =========================
    // Pale-White Flame (Death Consul 2): a cone FLAME_LENGTH long, FLAME_ANGLE each side: FLAME_DAMAGE, Decay
    // FLAME_DECAY_TICKS, Pallor FLAME_PALLOR. A pale fire stays at the cone's end (FIRE_RADIUS, FIRE_TICKS: FIRE_DAMAGE
    // and Pallor a second). In the Feathered Serpent: SERPENT_LENGTH, SERPENT_ANGLE, SERPENT_DAMAGE. No real fire.
    // =========================
    static final int FLAME_SEQUENCE = PaleEmperor.DEATH_CONSUL;
    static final int FLAME_COST = 20000;
    static final double FLAME_LENGTH = 20.0;
    static final double FLAME_ANGLE = 40.0;
    static final float FLAME_DAMAGE = 120f;
    static final double SERPENT_LENGTH = 40.0;
    static final double SERPENT_ANGLE = 60.0;
    static final float SERPENT_DAMAGE = 200f;
    static final int FLAME_DECAY_TICKS = 160;
    static final float FLAME_DECAY = 0.2f;
    static final int FLAME_PALLOR = 2;
    static final double FIRE_RADIUS = 3.0;
    static final int FIRE_TICKS = 120;
    static final float FIRE_DAMAGE = 15f;
    static final String PALE_FIRE = "pale_emperor_pale_fire";

    // =========================
    // King of the Dead (Death Consul 2): every fresh dead mob within KING_RANGE (fallen in the last KING_FRESH) rises,
    // and two Death Knights climb out. For KING_TICKS the Legion cap is doubled, servants hit KING_HITS as hard, heal
    // KING_HEAL a second and cannot rebel, and the Internal Underworld takes any number.
    // =========================
    static final int KING_SEQUENCE = PaleEmperor.DEATH_CONSUL;
    static final int KING_COST = 18000;
    static final double KING_RANGE = 30.0;
    static final int KING_FRESH = 1200;
    static final int KING_TICKS = 600;
    static final float KING_HITS = 1.5f;
    static final float KING_HEAL = 0.05f;
    static final String KING_UNTIL = "pale_emperor_king_until";

    // =========================
    // Ferryman's Gaze
    // =========================

    static AbilityWheel.Result ferrymansGaze(ServerPlayer player, ServerLevel sl) {
        if (PaleEmperor.isActive(player, GAZE_UNTIL)) {
            Spells.tell(player, Component.literal("Your eyes are already bottomless."));
            return AbilityWheel.Result.REFUSED;
        }
        String tag = PaleEmperorFx.tagFor("gaze");
        player.getPersistentData().putLong(GAZE_UNTIL, sl.getGameTime() + GAZE_TICKS);
        PaleEmperorFx.ferrymansGaze(sl, player, GAZE_TICKS, tag);
        gazeBeat(player, sl, 0, tag);
        return AbilityWheel.Result.DONE;
    }

    private static void gazeBeat(ServerPlayer player, ServerLevel sl, int tick, String tag) {
        if (tick >= GAZE_TICKS || !Spells.casterStillHere(player, sl)) {
            player.getPersistentData().remove(GAZE_UNTIL);
            PaleEmperorFx.ferrymansGazeEnd(sl, player, tag);
            return;
        }
        boolean consul = PaleEmperor.grown(player, PaleEmperor.DEATH_CONSUL);
        double range = consul ? GAZE_RANGE_CONSUL : GAZE_RANGE;
        double met = consul ? GAZE_RANGE_CONSUL : MET_RANGE;
        for (LivingEntity enemy : Spells.enemiesAround(player, sl, player.position(), range)) {
            if (Gaze.lookingAt(player, enemy, GAZE_ANGLE, range) && player.hasLineOfSight(enemy)) {
                Decay.apply(enemy, 60, Math.min(Decay.MAX_DEPTH, Decay.depth(enemy) + GAZE_ROT));
                PaleEmperorFx.gazeWithers(sl, player, enemy);
            }
            if (enemy.distanceTo(player) <= met && Gaze.lookingAt(enemy, player, MET_ANGLE, met) && enemy.hasLineOfSight(player)) {
                PaleEmperorFx.gazeMet(sl, player, enemy);
                if (weakMob(enemy, MET_KILLS)) {
                    kill(player, enemy);
                } else {
                    float share = enemy instanceof Player ? MET_PLAYER : Spells.isBoss(enemy) ? (consul ? MET_BOSS_CONSUL : MET_BOSS) : MET_PLAYER;
                    PaleEmperor.hitThrough(player, enemy, enemy.getMaxHealth() * share);
                }
            }
        }
        Later.run(sl, 20, () -> gazeBeat(player, sl, tick + 20, tag));
    }

    // =========================
    // Hands of the Ferryman
    // =========================

    static AbilityWheel.Result handsOfTheFerryman(ServerPlayer player, ServerLevel sl) {
        boolean consul = PaleEmperor.grown(player, PaleEmperor.DEATH_CONSUL);
        double reach = consul ? HANDS_REACH_CONSUL : HANDS_REACH;
        LivingEntity enemy = Spells.aimEnemy(player, sl, reach);
        if (enemy != null) {
            leftHand(player, sl, enemy, consul ? 2 : 1);
            return AbilityWheel.Result.DONE;
        }
        LivingEntity ally = Spells.aimAlly(player, sl, reach);
        rightHand(player, sl, ally != null ? ally : player);
        return AbilityWheel.Result.DONE;
    }

    /** Death comes closer: deeper rot, no healing, and the HANDS_CLAIM-th touch claims it. */
    static void leftHand(ServerPlayer player, ServerLevel sl, LivingEntity target, int count) {
        long now = sl.getGameTime();
        boolean holding = target.getPersistentData().getLongOr(TOUCHED_UNTIL, 0L) > now;
        int touches = (holding ? target.getPersistentData().getIntOr(TOUCHES, 0) : 0) + count;
        target.getPersistentData().putInt(TOUCHES, touches);
        target.getPersistentData().putLong(TOUCHED_UNTIL, now + HANDS_TICKS);
        Decay.apply(target, HANDS_TICKS, Math.min(Decay.MAX_DEPTH, Decay.depth(target) + HANDS_ROT));
        NoHeal.apply(target, HANDS_TICKS);
        PaleEmperorFx.handLeft(sl, player, target, Math.min(HANDS_CLAIM, touches), HANDS_TICKS);
        if (touches < HANDS_CLAIM) return;
        target.getPersistentData().remove(TOUCHES);
        target.getPersistentData().remove(TOUCHED_UNTIL);
        PaleEmperorFx.claimed(sl, target);
        if (weakMob(target, Float.MAX_VALUE)) kill(player, target);
        else PaleEmperor.hitThrough(player, target, target.getMaxHealth() * HANDS_TOLL);
    }

    /** Death reversed: half the missing health, the rot and pallor gone, and the servants that just fell stand up. */
    static void rightHand(ServerPlayer player, ServerLevel sl, LivingEntity healed) {
        healed.heal((healed.getMaxHealth() - healed.getHealth()) / 2f);
        Decay.cure(healed);
        Corrosion.remove(healed);
        Pallor.end(healed);
        healed.removeEffect(MobEffects.WITHER);
        PaleEmperorFx.handRight(sl, healed);
        for (Legion.Fell fell : Legion.fallen(player, HANDS_RESTORE)) {
            Mob back = Legion.raiseAgain(player, sl, fell, PaleEmperor.servantTicks(player));
            if (back != null) PaleEmperorFx.servantRestored(sl, back);
        }
    }

    // =========================
    // Ferry Across the Styx
    // =========================

    static AbilityWheel.Result ferryAcrossTheStyx(ServerPlayer player, ServerLevel sl) {
        if (!Teleport.canGo(player)) {
            Spells.tell(player, Component.literal("You cannot leave this place."));
            return AbilityWheel.Result.REFUSED;
        }
        Vec3 to = Spells.blinkSpot(player, sl, FERRY_RANGE);
        if (to == null) {
            Spells.tell(player, Component.literal("The Styx finds no shore where you aim."));
            return AbilityWheel.Result.REFUSED;
        }
        List<LivingEntity> passengers = new ArrayList<>();
        passengers.add(player);
        for (LivingEntity ally : Spells.alliesAround(player, sl, player.position(), FERRY_GATHER)) {
            if (passengers.size() > FERRY_ALLIES) break;
            if (ally != player && Teleport.canGo(ally)) passengers.add(ally);
        }
        Vec3 from = player.position();
        String tag = PaleEmperorFx.tagFor("ferry");
        PaleEmperorFx.ferryAcrossTheStyx(sl, from, to, passengers, POOL_TICKS, tag);
        styxPool(player, sl, from, "pale_emperor_styx_from", tag);
        Later.run(sl, PaleEmperorFx.FERRY_LEAVES, () -> {
            for (LivingEntity one : passengers) if (one.isAlive()) Concealment.hide(one, PaleEmperorFx.FERRY_ARRIVES - PaleEmperorFx.FERRY_LEAVES + 4);
        });
        Later.run(sl, PaleEmperorFx.FERRY_ARRIVES - 10, () -> styxPool(player, sl, to, "pale_emperor_styx_to", tag));
        Later.run(sl, PaleEmperorFx.FERRY_ARRIVES, () -> {
            int i = 0;
            for (LivingEntity one : passengers) {
                if (!one.isAlive() || one.level() != sl || !Teleport.canGo(one)) continue;
                double angle = Math.toRadians(i++ * 137.5);
                Vec3 wanted = i == 1 ? to : to.add(Math.sin(angle) * 1.5, 0, Math.cos(angle) * 1.5);
                Vec3 spot = Teleport.standNear(one, sl, wanted, 3.0);
                if (spot != null && Teleport.of(one).fallGuard(40).go(sl, spot)) Concealment.hide(one, FERRY_HIDDEN);
            }
        });
        return AbilityWheel.Result.DONE;
    }

    private static void styxPool(ServerPlayer player, ServerLevel sl, Vec3 ground, String name, String tag) {
        Zone.at(ground, POOL_RADIUS)
                .lasts(POOL_TICKS).every(10)
                .onInside((enemy, inside) -> {
                    enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 2));
                    NoHeal.apply(enemy, 30);
                    if (inside == 0) PaleEmperorFx.status(enemy, PaleEmperorFx.Status.STYX_WATER, 30);
                })
                .onEnd(() -> PaleEmperorFx.styxPoolEnd(sl, ground, tag))
                .open(player, sl, name);
    }

    // =========================
    // Absolute Death
    // =========================

    static AbilityWheel.Result absoluteDeath(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, ABSOLUTE_RANGE);
        Vec3 ground = target != null ? Spells.groundUnder(player, sl, target) : Spells.aimGround(player, sl, ABSOLUTE_RANGE);
        Vec3 center = ground.add(0, 1.5, 0);
        String tag = PaleEmperorFx.tagFor("absolute_death");
        PaleEmperorFx.absoluteDeath(sl, center, ground, ABSOLUTE_RADIUS, ABSOLUTE_TICKS, tag);
        Decree.at(ground, ABSOLUTE_RADIUS)
                .height(ABSOLUTE_RADIUS + 1.5)
                .forbid(Decree.Rule.HEALING, Decree.Rule.RESURRECTION, Decree.Rule.STAND_INS)
                .lasts(ABSOLUTE_TICKS)
                .binds(one -> stripped(player, one))
                .write(player, sl, ABSOLUTE);
        Zone.at(ground, ABSOLUTE_RADIUS)
                .height(ABSOLUTE_RADIUS + 1.5)
                .lasts(ABSOLUTE_TICKS).every(20)
                .affects(one -> stripped(player, one))
                .onEnter(one -> PaleEmperorFx.status(one, PaleEmperorFx.Status.ABSOLUTE_DEATH, ABSOLUTE_TICKS))
                .onInside((one, inside) -> PaleEmperor.hitThrough(player, one,
                        one.getMaxHealth() * (Spells.isBoss(one) ? ABSOLUTE_BOSS_TOLL : ABSOLUTE_TOLL)))
                .onLeave(one -> PaleEmperorFx.statusEnd(one, PaleEmperorFx.Status.ABSOLUTE_DEATH))
                .onPulse(left -> PaleEmperorFx.absoluteDeathPulse(sl, center, ABSOLUTE_RADIUS))
                .onEnd(() -> PaleEmperorFx.absoluteDeathEnd(sl, ground, tag))
                .open(player, sl, ABSOLUTE + "_zone");
        return AbilityWheel.Result.DONE;
    }

    /** Who Absolute Death takes the vitality of: the caster's enemies, not the undead and not their own Legion. */
    private static boolean stripped(ServerPlayer player, LivingEntity one) {
        return Spells.isEnemy(player, one) && !PaleEmperor.isDead(one) && !Legion.isServantOf(one, player);
    }

    // =========================
    // Nation of the Dead
    // =========================

    static boolean hasNation(ServerPlayer player) {
        return Zone.isOpen(player, NATION);
    }

    static AbilityWheel.Result nationOfTheDead(ServerPlayer player, ServerLevel sl) {
        if (hasNation(player)) {
            Zone.close(player, NATION);
            return AbilityWheel.Result.FREE;
        }
        Vec3 center = player.position();
        String tag = PaleEmperorFx.tagFor("nation");
        PaleEmperorFx.nationOfTheDead(sl, center, NATION_RADIUS, NATION_TICKS, tag);
        PaleEmperorFx.status(player, PaleEmperorFx.Status.NATION_OF_THE_DEAD, NATION_TICKS);
        Zone.at(center, NATION_RADIUS)
                .height(12).lasts(NATION_TICKS).every(20)
                .onInside((one, inside) -> nation(player, sl, one, inside))
                .onPulse(left -> {
                    for (Mob servant : Legion.members(player)) {
                        if (servant.position().distanceTo(center) <= NATION_RADIUS) servant.heal(servant.getMaxHealth() * NATION_HEAL);
                    }
                })
                .onEnd(() -> {
                    PaleEmperorFx.nationEnd(sl, center, NATION_RADIUS, tag);
                    PaleEmperorFx.statusEnd(player, PaleEmperorFx.Status.NATION_OF_THE_DEAD);
                })
                .open(player, sl, NATION);
        return AbilityWheel.Result.DONE;
    }

    private static void nation(ServerPlayer player, ServerLevel sl, LivingEntity one, int inside) {
        if (weakMob(one, NATION_KILLS) && !Legion.isServant(one)) {
            killAndRaise(player, sl, (Mob) one, PaleEmperorFx::nationRise);
            return;
        }
        float growing = 1f + inside / 200f;
        Decay.apply(one, 40, Math.min(Decay.MAX_DEPTH, Decay.depth(one) + NATION_ROT * growing));
        Pallor.gather(one, inside % NATION_PALLOR_EVERY == 0 ? 1 : 0, NATION_PALLOR_MOST, 60);
    }

    // =========================
    // Pale-White Flame
    // =========================

    static AbilityWheel.Result paleWhiteFlame(ServerPlayer player, ServerLevel sl) {
        boolean serpent = PaleEmperorBody.inForm(player, PaleEmperorBody.SERPENT_FORM);
        double length = serpent ? SERPENT_LENGTH : FLAME_LENGTH;
        double angle = serpent ? SERPENT_ANGLE : FLAME_ANGLE;
        float damage = serpent ? SERPENT_DAMAGE : FLAME_DAMAGE;
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = Spells.aimGround(player, sl, length);
        PaleEmperorFx.paleWhiteFlame(sl, player, length, angle, serpent);
        Later.run(sl, PaleEmperorFx.FLAME_REACHES, () -> {
            if (!Spells.casterStillHere(player, sl)) return;
            for (LivingEntity enemy : Spells.enemiesInCone(player, sl, eye, look, length, angle)) {
                PaleEmperor.hitThrough(player, enemy, damage);
                if (!enemy.isAlive()) continue;
                Decay.apply(enemy, FLAME_DECAY_TICKS, Math.max(Decay.depth(enemy), FLAME_DECAY));
                Pallor.apply(enemy, FLAME_PALLOR, FLAME_DECAY_TICKS);
                PaleEmperorFx.flameStruck(sl, enemy);
            }
            String tag = PaleEmperorFx.tagFor("pale_fire");
            PaleEmperorFx.paleFire(sl, end, FIRE_RADIUS, FIRE_TICKS, tag);
            Zone.at(end, FIRE_RADIUS)
                    .lasts(FIRE_TICKS).every(20)
                    .onInside((enemy, inside) -> {
                        PaleEmperor.hitThrough(player, enemy, FIRE_DAMAGE);
                        Pallor.gather(enemy, 1, FLAME_PALLOR + 1, 60);
                        PaleEmperorFx.status(enemy, PaleEmperorFx.Status.PALE_FIRE, 30);
                    })
                    .onEnd(() -> PaleEmperorFx.paleFireEnd(sl, end, tag))
                    .open(player, sl, PALE_FIRE);
        });
        return AbilityWheel.Result.DONE;
    }

    // =========================
    // King of the Dead
    // =========================

    static boolean isKing(LivingEntity owner) {
        return PaleEmperor.isActive(owner, KING_UNTIL);
    }

    static AbilityWheel.Result kingOfTheDead(ServerPlayer player, ServerLevel sl) {
        String tag = PaleEmperorFx.tagFor("king");
        player.getPersistentData().putLong(KING_UNTIL, sl.getGameTime() + KING_TICKS);
        PaleEmperorFx.kingOfTheDead(sl, player, KING_TICKS, tag);
        for (Mob servant : Legion.members(player)) PaleEmperorFx.kingMark(sl, servant, KING_TICKS, tag + "_mark");
        int room = Legion.free(player);
        int ticks = PaleEmperor.servantTicks(player);
        int raised = 0;
        for (Fallen.Body body : Fallen.near(sl, player.position(), KING_RANGE, KING_FRESH)) {
            if (raised >= room) break;
            if (!Fallen.take(body)) continue;
            raised++;
            PaleEmperorFx.resurrection(sl, body.where());
            Later.run(sl, PaleEmperorFx.RESURRECTION_RISES, () -> {
                if (!Spells.casterStillHere(player, sl)) return;
                Mob risen = Fallen.rise(body, player, sl, ticks);
                if (risen == null) return;
                PaleEmperor.serve(player, sl, risen, ticks);
                PaleEmperorFx.kingMark(sl, risen, KING_TICKS, tag + "_mark");
            });
        }
        float yaw = player.getYRot();
        for (float side : new float[]{50f, -50f}) {
            Vec3 at = player.position().add(Spells.flatLook(player).yRot((float) Math.toRadians(side)).scale(3));
            PaleEmperorFx.deathKnightRises(sl, at, yaw);
            Later.run(sl, PaleEmperorFx.KNIGHT_RISES, () -> {
                if (!Spells.casterStillHere(player, sl)) return;
                Mob knight = PaleEmperorUnderworld.deathKnight(player, sl, at, yaw, ticks);
                if (knight != null) Legion.join(player, knight, PaleEmperorUnderworld.KNIGHT_SLOTS, PaleEmperorUnderworld.KNIGHT);
            });
        }
        return AbilityWheel.Result.DONE;
    }

    /** Once a second for a king: the Legion regenerates. */
    static void kingTick(Player player) {
        if (!isKing(player)) return;
        for (Mob servant : Legion.members(player)) servant.heal(servant.getMaxHealth() * KING_HEAL);
    }

    // =========================
    // Shared
    // =========================

    /** A mob, not a player and not a boss, with up to 'most' max health. */
    static boolean weakMob(LivingEntity one, float most) {
        return one instanceof Mob && !(one instanceof Player) && !Spells.isBoss(one) && one.getMaxHealth() <= most;
    }

    /** Death takes it (past wards). */
    static void kill(LivingEntity caster, LivingEntity target) {
        PaleEmperor.hitThrough(caster, target, target.getMaxHealth() * 4f + 100f);
        if (target.isAlive() && target.level() instanceof ServerLevel sl) target.kill(sl);
    }

    /** It dies, and a moment later what it was rises in the caster's Legion (while there is room). */
    static void killAndRaise(ServerPlayer player, ServerLevel sl, Mob one, java.util.function.BiConsumer<ServerLevel, LivingEntity> look) {
        UUID id = one.getUUID();
        Vec3 where = one.position();
        kill(player, one);
        if (!one.isAlive()) raiseWhenFallen(player, sl, id, where, look);
    }

    /** What just died ('id', at 'where') rises in the caster's Legion a moment later, while there is room. */
    static void raiseWhenFallen(ServerPlayer player, ServerLevel sl, UUID id, Vec3 where, java.util.function.BiConsumer<ServerLevel, LivingEntity> look) {
        Later.run(sl, 4, () -> {
            if (!Spells.casterStillHere(player, sl) || Legion.free(player) <= 0) return;
            for (Fallen.Body body : Fallen.near(sl, where, 3, 40)) {
                if (!body.id().equals(id)) continue;
                int ticks = PaleEmperor.servantTicks(player);
                Mob risen = Fallen.rise(body, player, sl, ticks);
                if (risen == null) return;
                PaleEmperor.serve(player, sl, risen, ticks);
                look.accept(sl, risen);
                return;
            }
        });
    }

    static void clearState(Player player) {
        player.getPersistentData().remove(GAZE_UNTIL);
        player.getPersistentData().remove(KING_UNTIL);
    }
}
