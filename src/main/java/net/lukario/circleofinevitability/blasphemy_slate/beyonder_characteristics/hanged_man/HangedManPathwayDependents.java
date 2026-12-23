package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hanged_man;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.KeptSouls;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Key 5, Depraved Dependents: the Hanged Man's own Grazing. Every creature it kills (from Shepherd, 5) leaves its soul,
 * kept by kind (status/KeptSouls) up to SOUL_CAP; the wheel calls them back as Depraved Dependents: dark copies that
 * keep their powers and obey (status/Marionette summons). A Dependent that dies loses its soul; one recalled keeps it.
 */
final class HangedManPathwayDependents {

    private HangedManPathwayDependents() {}

    static final String STORE = "dark_angel_dependents";
    static final String DEPENDENT_OF = "dark_angel_dependent_of";      // on the Dependent: its owner's UUID
    /** Souls kept by Sequence, 9 to 0 (none before Shepherd). */
    static final int[] SOUL_CAP = {22, 22, 12, 6, 6, 3, 0, 0, 0, 0};
    static final int DEPENDENT_TICKS = 1200;                            // a Dependent serves 60 s
    static final double FIND_RANGE = 64.0;
    static final double CALL_RANGE = 16.0;

    // Release Dependent (Shepherd 5)
    static final int RELEASE_SEQUENCE = HangedManPathway.SHEPHERD;
    static final int RELEASE_COST = 1500;
    static final int RELEASE_COOLDOWN = 60;

    // Command (Shepherd 5)
    static final int COMMAND_SEQUENCE = HangedManPathway.SHEPHERD;
    static final int COMMAND_COST = 200;
    static final int COMMAND_COOLDOWN = 40;
    static final double COMMAND_RANGE = 32.0;

    // Devour Dependent (Black Knight 4)
    static final int DEVOUR_SEQUENCE = HangedManPathway.BLACK_KNIGHT;
    static final int DEVOUR_COOLDOWN = 200;
    static final float DEVOUR_SPIRITUALITY = 0.1f;                       // this share of max spirituality back

    // Recall (Black Knight 4)
    static final int RECALL_SEQUENCE = HangedManPathway.BLACK_KNIGHT;
    static final int RECALL_COOLDOWN = 100;

    // Release All (Dark Angel 1)
    static final int ALL_SEQUENCE = HangedManPathway.DARK_ANGEL;
    static final int ALL_COST = 20000;
    static final int ALL_COOLDOWN = 1200;

    static int cap(Player player) {
        return SOUL_CAP[Math.max(0, Math.min(9, SoulCore.getSequence(player)))];
    }

    /** A Hanged Man from Shepherd keeps the soul of every creature it kills. */
    static void died(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(event.getSource().getEntity() instanceof ServerPlayer killer) || killer == victim) return;
        if (!HangedManPathway.isHangedManPathway(killer, HangedManPathway.SHEPHERD) || !(victim instanceof Mob) || isDependent(victim)) return;
        if (Spells.isNaturalBoss(victim) || !(victim.level() instanceof ServerLevel sl)) return;
        if (KeptSouls.keep(killer, STORE, victim, cap(killer))) HangedManPathwayFx.soulKept(sl, victim, killer);
    }

    // =========================
    // The wheel
    // =========================

    static AbilityWheel.Result releaseDependent(ServerPlayer player, ServerLevel sl) {
        String soul = KeptSouls.takeNewest(player, STORE);
        if (soul == null) {
            Spells.tell(player, Component.literal("You keep no souls. Kill something first."));
            return AbilityWheel.Result.REFUSED;
        }
        Mob dependent = release(player, sl, soul, Spells.aimGround(player, sl, CALL_RANGE));
        if (dependent == null) {
            if (KeptSouls.typeOf(soul) != null) KeptSouls.put(player, STORE, KeptSouls.typeOf(soul), cap(player));
            Spells.tell(player, Component.literal("There is no room for it there."));
            return AbilityWheel.Result.REFUSED;
        }
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result command(ServerPlayer player, ServerLevel sl) {
        List<Mob> dependents = dependentsOf(player, sl);
        LivingEntity target = Spells.aimEnemy(player, sl, COMMAND_RANGE);
        if (dependents.isEmpty() || target == null) {
            Spells.tell(player, Component.literal(dependents.isEmpty() ? "No Dependent of yours is out." : "Look at what they should kill."));
            return AbilityWheel.Result.REFUSED;
        }
        player.setLastHurtMob(target);
        for (Mob dependent : dependents) {
            dependent.setTarget(target);
            HangedManPathwayFx.commanded(sl, dependent, target);
        }
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result devourDependent(ServerPlayer player, ServerLevel sl) {
        Mob nearest = null;
        for (Mob dependent : dependentsOf(player, sl)) {
            if (nearest == null || dependent.distanceTo(player) < nearest.distanceTo(player)) nearest = dependent;
        }
        if (nearest == null) {
            Spells.tell(player, Component.literal("No Dependent of yours is out to devour."));
            return AbilityWheel.Result.REFUSED;
        }
        player.heal(nearest.getHealth());
        float max = Beyonder.maxSpirituality(player);
        SoulCore.setSpirituality(player, Math.min(max, SoulCore.getSpirituality(player) + max * DEVOUR_SPIRITUALITY));
        HangedManPathwayFx.devoured(sl, nearest, player);
        nearest.discard();
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result recall(ServerPlayer player, ServerLevel sl) {
        List<Mob> dependents = dependentsOf(player, sl);
        if (dependents.isEmpty()) {
            Spells.tell(player, Component.literal("No Dependent of yours is out."));
            return AbilityWheel.Result.REFUSED;
        }
        for (Mob dependent : dependents) {
            KeptSouls.put(player, STORE, dependent.getType(), cap(player));
            HangedManPathwayFx.devoured(sl, dependent, player);
            dependent.discard();
        }
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result releaseAll(ServerPlayer player, ServerLevel sl) {
        List<String> souls = KeptSouls.souls(player, STORE);
        if (souls.isEmpty()) {
            Spells.tell(player, Component.literal("You keep no souls. Kill something first."));
            return AbilityWheel.Result.REFUSED;
        }
        KeptSouls.clear(player, STORE);
        int i = 0;
        for (String soul : souls) {
            double angle = i++ * Math.PI * 2 / souls.size();
            Vec3 spot = player.position().add(Math.cos(angle) * 3, 0, Math.sin(angle) * 3);
            if (release(player, sl, soul, Spells.groundNear(player, sl, spot, 4)) == null) {
                EntityType<? extends Mob> type = KeptSouls.typeOf(soul);
                if (type != null) KeptSouls.put(player, STORE, type, cap(player));
            }
        }
        HangedManPathwayFx.releaseAll(sl, player);
        return AbilityWheel.Result.DONE;
    }

    // =========================
    // Helpers
    // =========================

    /** Calls one soul out as a Depraved Dependent at 'feet'. Null if it could not be. */
    static Mob release(ServerPlayer player, ServerLevel sl, String soul, Vec3 feet) {
        EntityType<? extends Mob> type = KeptSouls.typeOf(soul);
        if (type == null || feet == null) return null;
        Mob dependent;
        try {
            dependent = Marionette.spawnSummon(type, player, sl, feet, player.getYRot() + 180f, DEPENDENT_TICKS);
        } catch (ClassCastException notAMob) {
            return null;                                          // a kind that is no longer a creature
        }
        if (dependent == null) return null;
        dependent.getPersistentData().putString(DEPENDENT_OF, player.getUUID().toString());
        dependent.setCustomName(Component.literal("Depraved " + dependent.getType().getDescription().getString()));
        dependent.addEffect(new MobEffectInstance(MobEffects.STRENGTH, DEPENDENT_TICKS, 0, false, false));
        HangedManPathwayFx.dependentRises(sl, dependent);
        return dependent;
    }

    static boolean isDependent(LivingEntity entity) {
        return entity.getPersistentData().contains(DEPENDENT_OF);
    }

    static List<Mob> dependentsOf(ServerPlayer player, ServerLevel sl) {
        String id = player.getUUID().toString();
        return new ArrayList<>(sl.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(FIND_RANGE),
                m -> m.isAlive() && id.equals(m.getPersistentData().getStringOr(DEPENDENT_OF, ""))));
    }

    /** Once a second: the Dependents' dark look. */
    static void secondTick(ServerPlayer player, ServerLevel sl) {
        for (Mob dependent : dependentsOf(player, sl)) HangedManPathwayFx.dependentAura(sl, dependent);
    }
}
