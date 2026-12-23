package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Unbound;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import java.util.UUID;

/**
 * Key 4 of the Chaos Mist Pathway, Ambition (Ambitionist, Sequence 6): wanting something above you makes you stronger, and
 * nothing holds you while you want it. The Mythical Form is on the same wheel (ChaosMistPathwayForm).
 */
public final class ChaosMistPathwayAmbition {

    static final int NAME_COST = 1500;
    static final double NAME_RANGE = 48;
    static final int NAME_TICKS = 3600;
    static final float PER_SEQUENCE = 0.05f, AT_LEAST = 0.10f;

    static final int REST_COST = 1200;
    static final double REST_RADIUS = 4;
    static final float REST_DAMAGE = 30;
    static final int REST_FREE = 20;                            // for a second nothing holds you again

    static final int REACH_COST = 1000;
    static final double REACH_RANGE = 14, REACH_HITS = 3.2;
    static final int REACH_BEAT = 8;
    static final float[] REACH_DAMAGE = {8, 10, 16};

    /** Sleep, stun and fear last this much of their time on an Ambitionist. */
    static final float HOLDS_LAST = 1f / 3;

    private static final String TIMER = "truth_ambition";
    private static final Identifier SPEED = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "truth_ambition_speed");

    private record Ambition(UUID target, String name, float bonus, long until) {}

    private static final PlayerMap<Ambition> NAMED = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);

    static {
        Root.addDurationScale((target, restriction) -> ChaosMistPathway.isChaosMistPathway(target, ChaosMistPathway.AMBITIONIST) ? HOLDS_LAST : 1f);
        Fear.addDurationScale(target -> ChaosMistPathway.isChaosMistPathway(target, ChaosMistPathway.AMBITIONIST) ? HOLDS_LAST : 1.0);
        Silence.addCastsThrough((player, key) -> key == 4 && castsWhileHeld(player));
    }

    private ChaosMistPathwayAmbition() {}

    // =========================
    // Name Your Ambition
    // =========================

    static AbilityWheel.Result name(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, NAME_RANGE);
        if (target == null) return ChaosMistPathway.refuse(player, "Look at something worth having.");
        float bonus = bonus(player, target);
        end(player);
        NAMED.put(player, new Ambition(target.getUUID(), target.getDisplayName().getString(), bonus, sl.getGameTime() + NAME_TICKS));
        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.addOrUpdateTransientModifier(new AttributeModifier(SPEED, bonus, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        HudTimer.show(player, TIMER, "Ambition", NAME_TICKS, ChaosMistPathwayFx.GOLD);
        ChaosMistPathwayFxHigher.named(sl, player, target);
        Spells.tell(player, Component.literal(target.getDisplayName().getString() + " will be yours: +" + Math.round(bonus * 100) + "% damage, speed and resistance until it is dead."));
        return AbilityWheel.Result.DONE;
    }

    /** 5% for each Sequence it stands above you, 10% at least. */
    static float bonus(LivingEntity who, LivingEntity target) {
        return Math.max(AT_LEAST, -SequenceGap.of(who, target) * PER_SEQUENCE);
    }

    /** The bonus this player has now, 0 without an ambition. */
    static float bonus(Player player) {
        Ambition named = NAMED.get(player);
        return named == null ? 0 : named.bonus;
    }

    static void hurt(LivingHurtEvent event) {
        if (event.getSource().getEntity() instanceof Player attacker) event.setAmount(event.getAmount() * (1 + bonus(attacker)));
        if (event.getEntity() instanceof Player victim) event.setAmount(event.getAmount() * Math.max(0.2f, 1 - bonus(victim)));
    }

    static void secondTick(ServerPlayer player, ServerLevel sl) {
        // the hold of a sleep is over in a third of its time: so is the sleep
        if (Slumber.isAsleep(player) && ChaosMistPathway.isChaosMistPathway(player, ChaosMistPathway.AMBITIONIST) && !Root.has(player, RootRestriction.MOVE)) Slumber.wake(player);
        Ambition named = NAMED.get(player);
        if (named == null) return;
        if (sl.getGameTime() >= named.until) {
            end(player);
            return;
        }
        if (sl.getEntity(named.target) instanceof LivingEntity target) {
            if (!target.isAlive()) reached(player, target);
            else if (player.tickCount % 40 == 0) ChaosMistPathwayFxHigher.brand(player, target);
        }
    }

    /** It died: the ambition is reached, whoever killed it. */
    static void died(LivingEntity victim) {
        if (NAMED.isEmpty() || !(victim.level() instanceof ServerLevel sl)) return;
        for (ServerPlayer player : sl.getServer().getPlayerList().getPlayers()) {
            Ambition named = NAMED.get(player);
            if (named != null && named.target.equals(victim.getUUID())) reached(player, victim);
        }
    }

    private static void reached(ServerPlayer player, LivingEntity target) {
        end(player);
        Spells.tell(player, Component.literal("It is done. And now, what next?"));
        ChaosMistPathwayFxHigher.reached((ServerLevel) player.level(), player);
    }

    static void end(Player player) {
        if (NAMED.remove(player) != null) HudTimer.hide(player, TIMER);
        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(SPEED);
    }

    // =========================
    // Refuse to Rest
    // =========================

    /** A held Ambitionist may still press key 4 when Refuse to Rest is what it fires. */
    static boolean castsWhileHeld(Player player) {
        if (!ChaosMistPathway.isChaosMistPathway(player, ChaosMistPathway.AMBITIONIST)) return false;
        AbilityWheel.Entry last = ChaosMistPathway.AMBITION.lastPick(player);
        return last != null && last.key().equals("refuse_to_rest");
    }

    static AbilityWheel.Result refuseToRest(ServerPlayer player, ServerLevel sl) {
        release(player, REST_FREE);
        ChaosMistPathwayFxHigher.unbound(sl, player, REST_RADIUS);
        float damage = REST_DAMAGE * ChaosMistPathway.growth(player, ChaosMistPathway.AMBITIONIST);
        for (LivingEntity enemy : Spells.enemiesAround(player, sl, player.position(), REST_RADIUS)) {
            Spells.strike(player, enemy, damage);
            Spells.push(enemy, player.position(), 0.7, 0.25);
        }
        return AbilityWheel.Result.DONE;
    }

    /** Everything that holds a body, a mind or a voice lets go. */
    static void release(LivingEntity who, int freeTicks) {
        Slumber.wake(who);
        Fear.end(who);
        Silence.lift(who);
        AbilityLock.lift(who);
        Unbound.breakControl(who);
        Unbound.free(who, freeTicks, true);
        if (who instanceof Player player) Blind.remove(player);
        who.removeEffect(MobEffects.NAUSEA);
        who.removeEffect(MobEffects.DARKNESS);
        who.removeEffect(MobEffects.BLINDNESS);
    }

    // =========================
    // Reach for More
    // =========================

    static AbilityWheel.Result reachForMore(ServerPlayer player, ServerLevel sl) {
        if (Root.has(player, RootRestriction.MOVE)) return ChaosMistPathway.refuse(player, "You cannot move.");
        LivingEntity aimed = Spells.aimEnemy(player, sl, REACH_RANGE);
        float refund = Spells.costFor(player, REACH_COST) / 3f;
        for (int step = 0; step < 3; step++) {
            int now = step;
            Later.run(sl, step * REACH_BEAT, () -> {
                if (Spells.casterStillHere(player, sl)) step(player, sl, aimed, now, refund);
            });
        }
        return AbilityWheel.Result.DONE;
    }

    private static void step(ServerPlayer player, ServerLevel sl, LivingEntity aimed, int step, float refund) {
        LivingEntity target = aimed != null && aimed.isAlive() && aimed.level() == sl && aimed.distanceTo(player) < REACH_RANGE * 1.5
                ? aimed : Spells.nearest(Spells.enemiesAround(player, sl, player.position(), REACH_HITS * 2), player);
        Vec3 way = target == null ? Spells.flatLook(player) : target.position().subtract(player.position());
        double gap = target == null ? 5 : Math.max(0, way.horizontalDistance() - 1.2);
        if (gap > 0.4 && way.lengthSqr() > 1.0E-4) {
            Vec3 rush = way.normalize().scale(Math.min(2.2, 0.35 + gap * 0.28));
            player.setDeltaMovement(rush.x, Math.clamp(rush.y, -0.4, 0.6) + 0.12, rush.z);
            player.hurtMarked = true;
        }
        ChaosMistPathwayFxHigher.reach(sl, player, step);
        // the blow lands when the rush has carried them there
        Later.run(sl, gap > REACH_HITS ? 5 : 1, () -> {
            if (!Spells.casterStillHere(player, sl)) return;
            if (strike(player, sl, step)) Spells.giveSpirituality(player, refund);
        });
    }

    /** One blow at everything in front. True when it landed on something. */
    static boolean strike(ServerPlayer player, ServerLevel sl, int step) {
        float damage = REACH_DAMAGE[step] * ChaosMistPathway.growth(player, ChaosMistPathway.AMBITIONIST);
        boolean landed = false;
        for (LivingEntity enemy : Spells.enemiesAround(player, sl, player.position().add(Spells.flatLook(player).scale(1)), REACH_HITS)) {
            Spells.strike(player, enemy, damage);
            if (step == 2) Spells.push(enemy, player.position(), 1.0, 0.35);
            ChaosMistPathwayFxHigher.reachHit(sl, enemy);
            landed = true;
        }
        return landed;
    }

    // =========================
    // Passive: Ambitious Drive (the potion effect and the hearts are in SequencePassives)
    // =========================

    /** No phantoms and no need for sleep. Once a second. */
    public static void ambitiousDrive(Player player) {
        if (player instanceof ServerPlayer sp && Beyonder.hasSequence(sp, ChaosMistPathway.AMBITIONIST)) sp.resetStat(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
    }

    static void clearState(Player player) {
        end(player);
    }
}
