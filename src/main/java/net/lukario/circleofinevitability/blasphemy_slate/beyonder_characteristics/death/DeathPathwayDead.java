package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.death;

import net.lukario.circleofinevitability.combat.Fallen;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.Decay;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Legion;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.NoHeal;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Substitute;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

/**
 * Key 3, the Dead wheel (docs/pathways/death/DEATH.md, "Key 3 wheel"): Resurrection, Language of the
 * Dead and Spirit Swap (Spirit Guide 6), Withering Wind (Undying 4). Everything raised or taken here joins the Legion.
 */
final class DeathPathwayDead {

    private DeathPathwayDead() {}

    // =========================
    // Resurrection (Spirit Guide 6): the freshest dead within RAISE_RANGE (fallen in the last RAISE_FRESH) rise as
    // what they were and serve (DeathPathway.servantTicks), as many as the Legion has room for, RESURRECTION_COST each.
    // No fresh dead: one skeleton claws out where you aim, for twice that.
    // =========================
    static final int RESURRECTION_SEQUENCE = DeathPathway.SPIRIT_GUIDE;
    static final int RESURRECTION_COST = 700;
    static final double RAISE_RANGE = 12.0;
    static final int RAISE_FRESH = 600;
    static final double RAISE_AIM = 16.0;

    // =========================
    // Language of the Dead (Spirit Guide 6): a chant of CHANT ticks (CHANT_UNDYING from 4) while the target stays in
    // sight within LANGUAGE_RANGE. A mob of up to TAKES max health (TAKES_UNDYING from 4) is yours for TAKEN_TICKS and
    // joins the Legion; anything else is held LANGUAGE_HOLD, struck for LANGUAGE_DAMAGE and silenced LANGUAGE_SILENCE.
    // Paid when the chant ends.
    // =========================
    static final int LANGUAGE_SEQUENCE = DeathPathway.SPIRIT_GUIDE;
    static final int LANGUAGE_COST = 2000;
    static final int CHANT = DeathPathwayFx.CHANT_TICKS;
    static final int CHANT_UNDYING = 16;
    static final double LANGUAGE_RANGE = 24.0;
    static final float TAKES = 150f;
    static final float TAKES_UNDYING = 300f;
    static final int TAKEN_TICKS = 600;
    static final int LANGUAGE_HOLD = 40;
    static final float LANGUAGE_DAMAGE = 30f;
    static final int LANGUAGE_SILENCE = 60;
    static final int ENSLAVED_HOLD = 2;                    // Death Consul (2): lesser Death Beyonders are held twice as long
    static final String LEGION_GROUP = "pale_emperor_legion";      // Marionette.controlInGroup: the Legion holds the cap
    static final String CHANTING = "pale_emperor_chanting_until";

    // =========================
    // Spirit Swap (Spirit Guide 6): with the nearest servant within SWAP_RANGE, for SWAP_TICKS
    // =========================
    static final int SWAP_SEQUENCE = DeathPathway.SPIRIT_GUIDE;
    static final int SWAP_COST = 1250;
    static final double SWAP_RANGE = 16.0;
    static final int SWAP_TICKS = 160;
    static final String SWAP_UNTIL = "pale_emperor_swap_until";
    static final String SWAP_WITH = "pale_emperor_swap_with";
    static final String SWAP_TAG = "pale_emperor_swap_tag";

    // =========================
    // Withering Wind (Undying 4): a cone WIND_LENGTH long, WIND_ANGLE each side: Decay WIND_DECAY for WIND_TICKS and no
    // healing; non-boss mobs with up to WIND_KILLS max health, and summons, crumble
    // =========================
    static final int WIND_SEQUENCE = DeathPathway.UNDYING;
    static final int WIND_COST = 5000;
    static final double WIND_LENGTH = 10.0;
    static final double WIND_ANGLE = 35.0;
    static final float WIND_DECAY = 0.15f;
    static final int WIND_TICKS = 200;
    static final float WIND_KILLS = 60f;

    static void rules() {
        // Spirit Swap: sleep and fear go to the servant instead
        Slumber.addImmunity(DeathPathwayDead::isSwapped);
        Fear.addImmunity(DeathPathwayDead::isSwapped);
    }

    // =========================
    // Resurrection
    // =========================

    /** What the cast costs now: RESURRECTION_COST for every body it would raise, twice that for a skeleton from nothing. */
    static int resurrectionCost(ServerPlayer player, int cost) {
        if (!(player.level() instanceof ServerLevel sl)) return cost;
        int room = Legion.free(player);
        if (room <= 0) return cost;
        int bodies = Math.min(room, Fallen.near(sl, player.position(), RAISE_RANGE, RAISE_FRESH).size());
        return bodies > 0 ? cost * bodies : cost * 2;
    }

    static AbilityWheel.Result resurrection(ServerPlayer player, ServerLevel sl) {
        int room = Legion.free(player);
        if (room <= 0) {
            Spells.tell(player, Component.literal(Legion.cap(player) <= 0 ? "You cannot hold a Legion yet."
                    : "Your Legion is full (" + Legion.count(player) + "/" + Legion.cap(player) + ")."));
            return AbilityWheel.Result.REFUSED;
        }
        int ticks = DeathPathway.servantTicks(player);
        List<Fallen.Body> bodies = Fallen.near(sl, player.position(), RAISE_RANGE, RAISE_FRESH);
        int raised = 0;
        for (Fallen.Body body : bodies) {
            if (raised >= room) break;
            if (!Fallen.take(body)) continue;
            raised++;
            DeathPathwayFx.resurrection(sl, body.where());
            Later.run(sl, DeathPathwayFx.RESURRECTION_RISES, () -> {
                if (!Spells.casterStillHere(player, sl)) return;
                Mob risen = Fallen.rise(body, player, sl, ticks);
                if (risen != null) DeathPathway.serve(player, sl, risen, ticks);
            });
        }
        if (raised > 0) return AbilityWheel.Result.DONE;
        // no fresh dead: one skeleton claws out of the ground you aim at
        Vec3 ground = Spells.aimGround(player, sl, RAISE_AIM);
        DeathPathwayFx.resurrection(sl, ground);
        Later.run(sl, DeathPathwayFx.RESURRECTION_RISES, () -> {
            if (!Spells.casterStillHere(player, sl)) return;
            Mob risen = Marionette.spawnSummon(EntityTypes.SKELETON, player, sl, ground, player.getYRot() + 180f, ticks);
            if (risen != null) DeathPathway.serve(player, sl, risen, ticks);
        });
        return AbilityWheel.Result.DONE;
    }

    // =========================
    // Language of the Dead
    // =========================

    static AbilityWheel.Result languageOfTheDead(ServerPlayer player, ServerLevel sl) {
        if (DeathPathway.isActive(player, CHANTING)) {
            Spells.tell(player, Component.literal("You are already speaking the language of the dead."));
            return AbilityWheel.Result.REFUSED;
        }
        LivingEntity target = Spells.aimEnemy(player, sl, LANGUAGE_RANGE);
        if (target == null) {
            Spells.tell(player, Component.literal("No one hears the language of the dead from you."));
            return AbilityWheel.Result.REFUSED;
        }
        int chant = DeathPathway.grown(player, DeathPathway.UNDYING) ? CHANT_UNDYING : CHANT;
        String tag = DeathPathwayFx.tagFor("language");
        player.getPersistentData().putLong(CHANTING, sl.getGameTime() + chant);
        DeathPathwayFx.languageOfTheDead(sl, player, target, chant, tag);
        chantBeat(player, sl, target, chant, 0, tag);
        return AbilityWheel.Result.FREE;                                        // paid when the chant is done
    }

    private static boolean heard(ServerPlayer player, LivingEntity target) {
        return target.isAlive() && player.isAlive() && player.level() == target.level()
                && player.distanceTo(target) <= LANGUAGE_RANGE && player.hasLineOfSight(target);
    }

    private static void chantBeat(ServerPlayer player, ServerLevel sl, LivingEntity target, int chant, int tick, String tag) {
        if (!Spells.casterStillHere(player, sl) || !heard(player, target)) {
            player.getPersistentData().remove(CHANTING);
            net.lukario.circleofinevitability.particles.fx.ParticleShapes.clearModels(sl, player.position().add(0, 0.05, 0), tag);
            Spells.tell(player, Component.literal("The chant breaks off."));
            return;
        }
        if (tick < chant) {
            Later.run(sl, 2, () -> chantBeat(player, sl, target, chant, tick + 2, tag));
            return;
        }
        player.getPersistentData().remove(CHANTING);
        if (!DeathPathway.pay(player, LANGUAGE_COST)) return;
        spoken(player, sl, target);
    }

    /** The chant is done: the target's Spirit is urged out of its body. */
    static void spoken(ServerPlayer player, ServerLevel sl, LivingEntity target) {
        float takes = DeathPathway.grown(player, DeathPathway.UNDYING) ? TAKES_UNDYING : TAKES;
        if (target instanceof Mob mob && !Spells.isNaturalBoss(mob) && mob.getMaxHealth() <= takes
                && Legion.cap(player) > 0 && Marionette.controlInGroup(mob, player, TAKEN_TICKS, LEGION_GROUP, 1000)) {
            DeathPathwayFx.spiritPulled(sl, player, mob, true);
            Legion.join(player, mob, 1);
            return;
        }
        DeathPathwayFx.spiritPulled(sl, player, target, false);
        Later.run(sl, DeathPathwayFx.PULL_TICKS / 2, () -> {
            if (!target.isAlive()) return;
            boolean enslaved = DeathPathway.grown(player, DeathPathway.DEATH_CONSUL) && DeathPathway.isDeathPathway(target, DeathPathway.CORPSE_COLLECTOR)
                    && !DeathPathway.isDeathPathway(target, DeathPathway.DEATH_CONSUL);
            int hold = LANGUAGE_HOLD * (enslaved ? ENSLAVED_HOLD : 1);
            Root.apply(target, Spells.holdLength(target, hold), RootRestriction.MOVE, RootRestriction.JUMP);
            DeathPathway.hitThrough(player, target, LANGUAGE_DAMAGE);
            Silence.apply(target, LANGUAGE_SILENCE);
        });
    }

    // =========================
    // Spirit Swap
    // =========================

    static boolean isSwapped(LivingEntity entity) {
        return DeathPathway.isActive(entity, SWAP_UNTIL);
    }

    static AbilityWheel.Result spiritSwap(ServerPlayer player, ServerLevel sl) {
        Mob servant = Legion.nearest(player, player.position(), SWAP_RANGE);
        if (servant == null) {
            Spells.tell(player, Component.literal("No servant of yours is near enough to share your spirit."));
            return AbilityWheel.Result.REFUSED;
        }
        Vec3 mine = player.position();
        Vec3 theirs = servant.position();
        if (net.lukario.circleofinevitability.combat.Teleport.of(player).go(sl, theirs)) servant.teleportTo(mine.x, mine.y, mine.z);
        String tag = DeathPathwayFx.tagFor("spirit_swap");
        player.getPersistentData().putLong(SWAP_UNTIL, sl.getGameTime() + SWAP_TICKS);
        player.getPersistentData().putString(SWAP_WITH, servant.getUUID().toString());
        player.getPersistentData().putString(SWAP_TAG, tag);
        DeathPathwayFx.spiritSwap(sl, player, servant, SWAP_TICKS, tag);
        Substitute.arm(player, SWAP_TICKS, 1, (saved, source, amount, level) -> {
            Mob with = swappedWith(player, level);
            if (with == null) return;
            with.hurt(source, amount);
            DeathPathwayFx.spiritSwapTakes(level, with);
        });
        return AbilityWheel.Result.DONE;
    }

    private static Mob swappedWith(LivingEntity player, ServerLevel sl) {
        try {
            return sl.getEntity(UUID.fromString(player.getPersistentData().getStringOr(SWAP_WITH, ""))) instanceof Mob mob
                    && mob.isAlive() ? mob : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Once a second for every player: a silence passes to the swapped servant; the swap ends with its time or servant. */
    static void swapTick(Player player, ServerLevel sl) {
        if (!player.getPersistentData().contains(SWAP_TAG)) return;
        Mob with = swappedWith(player, sl);
        if (isSwapped(player) && with != null) {
            if (Silence.isSilenced(player)) {
                int left = Silence.ticksLeft(player);
                Silence.lift(player);
                Silence.apply(with, left);
                DeathPathwayFx.spiritSwapTakes(sl, with);
            }
            return;
        }
        DeathPathwayFx.spiritSwapEnd(sl, player, with, player.getPersistentData().getStringOr(SWAP_TAG, ""));
        Substitute.disarm(player);
        player.getPersistentData().remove(SWAP_UNTIL);
        player.getPersistentData().remove(SWAP_WITH);
        player.getPersistentData().remove(SWAP_TAG);
    }

    // =========================
    // Withering Wind
    // =========================

    static AbilityWheel.Result witheringWind(ServerPlayer player, ServerLevel sl) {
        DeathPathwayFx.witheringWind(sl, player, WIND_LENGTH, WIND_ANGLE);
        for (LivingEntity enemy : Spells.enemiesInCone(player, sl, player.getEyePosition(), player.getLookAngle(), WIND_LENGTH, WIND_ANGLE)) {
            boolean weak = enemy instanceof Mob && !(enemy instanceof Player) && !Spells.isBoss(enemy) && enemy.getMaxHealth() <= WIND_KILLS;
            boolean summoned = Marionette.isSummoned(enemy) || Construct.isBuilt(enemy);
            if (weak || summoned) {
                DeathPathwayFx.crumble(sl, enemy);
                DeathPathway.hitThrough(player, enemy, enemy.getMaxHealth() * 4f + 100f);
                if (enemy.isAlive() && summoned && enemy instanceof Mob mob) Marionette.collapse(mob);
                continue;
            }
            Decay.apply(enemy, WIND_TICKS, WIND_DECAY);
            NoHeal.apply(enemy, WIND_TICKS);
            DeathPathwayFx.withering(sl, enemy);
            DeathPathwayFx.status(enemy, DeathPathwayFx.Status.WITHERING, WIND_TICKS);
        }
        return AbilityWheel.Result.DONE;
    }

    static void clearState(Player player) {
        player.getPersistentData().remove(CHANTING);
        player.getPersistentData().remove(SWAP_UNTIL);
        player.getPersistentData().remove(SWAP_WITH);
        player.getPersistentData().remove(SWAP_TAG);
    }
}
