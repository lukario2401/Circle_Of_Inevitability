package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Gaze;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Flight;
import net.lukario.circleofinevitability.status.Form;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.lukario.circleofinevitability.status.Madness;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.List;

/**
 * The Mythical Form of the Eternal Edict Pathway (status/Form): three women in plain white, side by side. Sequence 4:
 * the eyeless weaver, blurred: she draws threads out of every enemy near, and whoever looks at her loses their mind.
 * Sequence 3: the armless gatherer beside her: what flows out of others near heals them. Sequence 2: the headless judge
 * as well: their blows cut deeper and end the nearly dead, and they fly. Sequence 1: all of her is clear, and it has no
 * end. Sequence 0: the Goddess, towering.
 *
 * The player's own body is hidden while it lasts; every other ability can still be used. The stage is the one they had
 * when they took the form: weaker than that, or of another Pathway, or in another world, it ends.
 */
public final class EternalEdictForm {

    static final int COST = 8000;
    static final String NAME = "blade_of_fate_mythical_form";
    private static final String TIMER = "blade_of_fate_form";

    /** By Sequence, 0 to 4. Ticks 0: until ended. */
    private static final int[] TICKS = {0, 0, 1200, 900, 600};
    private static final float[] CUT = {0.4f, 0.4f, 0.35f, 0.3f, 0.25f};
    private static final double[] CAMERA = {2, 2, 2, 1, 0};     // blocks further away
    private static final float[] FLIGHT = {0.045f, 0.035f, 0.025f, 0, 0};
    private static final float NORMAL_FLIGHT = 0.05f;
    static final double GODDESS_SIZE = 0.6, GODDESS_REACH = 1.5;
    static final int CORRUPTION = 8;                            // the price at Sequence 4

    static final int BEAT = 10;
    static final double WEAVE_RADIUS = 16;
    static final int WEAVE_EVERY = 40, WEAVE_MOST = 12;
    static final double STARE_RANGE = 24, STARE_ANGLE = 20;
    static final int STARE_TICKS = 40, STARE_MADNESS = 1;
    private static final String STARE = "blade_of_fate_form_";

    static final double GATHER_RADIUS = 16;
    static final float GATHERED = 0.1f;
    static final int GATHER_SHOWN_EVERY = 8;

    static final float JUDGED = 0.35f;                          // more damage by hand
    static final float ENDS_BELOW = 0.08f, ENDS_BOSS_BELOW = 0.03f;

    /** Which stage a player took, and where. */
    private static final class Taken {
        final int stage;
        final ResourceKey<Level> level;
        long shown;

        Taken(int stage, ResourceKey<Level> level) {
            this.stage = stage;
            this.level = level;
        }
    }

    private static final PlayerMap<Taken> TAKEN = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);

    private EternalEdictForm() {}

    static boolean isInForm(ServerPlayer player) {
        return Form.isIn(player, NAME);
    }

    /** The Sequence of the form this one is in now, or 9 when in none. */
    static int stage(Player player) {
        Taken taken = Form.isIn(player, NAME) ? TAKEN.get(player) : null;
        return taken == null ? EternalEdict.DREAMLESS : taken.stage;
    }

    /** The form this player's own Sequence gives (4 to 0). */
    private static int ownStage(Player player) {
        int stage = EternalEdict.FATEBENDER;
        while (stage > 0 && Beyonder.hasSequence(player, stage - 1)) stage--;
        return stage;
    }

    // =========================
    // Taking it
    // =========================

    /** For somebody who is not of this Pathway (status/LentForm). */
    public static void lendsForm(net.minecraft.server.level.ServerPlayer player, net.minecraft.server.level.ServerLevel sl) { mythicalForm(player, sl); }

    static AbilityWheel.Result mythicalForm(ServerPlayer player, ServerLevel sl) {
        if (isInForm(player)) {
            Form.end(player);
            return AbilityWheel.Result.FREE;
        }
        int stage = ownStage(player), ticks = TICKS[stage];
        boolean flies = stage <= EternalEdict.WEB_WEAVER;
        Form form = Form.of(NAME).lasts(ticks).cutsDamage(CUT[stage])
                .attribute(Attributes.SAFE_FALL_DISTANCE, 100, AttributeModifier.Operation.ADD_VALUE)
                .attribute(Attributes.CAMERA_DISTANCE, CAMERA[stage], AttributeModifier.Operation.ADD_VALUE)
                .attribute(Attributes.STEP_HEIGHT, 1.0, AttributeModifier.Operation.ADD_VALUE)
                .attribute(Attributes.MOVEMENT_SPEED, 0.15, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)
                .keepWhile(p -> net.lukario.circleofinevitability.status.LentForm.is(p) || EternalEdict.isEternalEdict(p, stage))
                .every(BEAT, p -> beat((ServerPlayer) p))
                .onEnd((p, why) -> ended((ServerPlayer) p, why, stage));
        if (flies) form.flies();
        else form.attribute(Attributes.JUMP_STRENGTH, 0.25, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        if (stage == EternalEdict.ETERNAL_EDICT)
            form.attribute(Attributes.SCALE, GODDESS_SIZE, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)
                    .attribute(Attributes.ENTITY_INTERACTION_RANGE, GODDESS_REACH, AttributeModifier.Operation.ADD_VALUE)
                    .attribute(Attributes.BLOCK_INTERACTION_RANGE, GODDESS_REACH, AttributeModifier.Operation.ADD_VALUE);
        form.take(player);
        TAKEN.put(player, new Taken(stage, sl.dimension()));
        HiddenBody.hide(player, BEAT + 4);
        if (flies) flySpeed(player, FLIGHT[stage]);
        else drift(player);
        if (ticks > 0) HudTimer.show(player, TIMER, "Mythical Form", ticks, EternalEdictFx.SILVER & 0xFFFFFF);
        EternalEdictFxHigher.formBegins(sl, player, stage);
        Spells.tell(player, Component.literal(switch (stage) {
            case 0 -> "You are the Goddess of Fate.";
            case 1, 2 -> "You are the three who weave, gather and judge.";
            case 3 -> "You are the one who weaves and the one who gathers.";
            default -> "You are the one who weaves.";
        } + " Press the key again to be yourself."));
        return AbilityWheel.Result.DONE;
    }

    static String description(@Nullable ServerPlayer player) {
        int stage = player == null ? EternalEdict.FATEBENDER : ownStage(player);
        String who = switch (stage) {
            case 0 -> "Become the Goddess of Fate, towering, until you end it.";
            case 1 -> "Become the three women in white, clear to every eye, until you end it.";
            case 2 -> "Become the three women in white for " + TICKS[stage] / 20 + " seconds.";
            case 3 -> "Become the eyeless weaver and the armless gatherer for " + TICKS[stage] / 20 + " seconds.";
            default -> "Become the eyeless weaver, half made of threads, for " + TICKS[stage] / 20 + " seconds.";
        };
        return who + " Every 2 seconds you draw a thread out of each enemy within 16 blocks, and enemies who look at you slide into Madness."
                + (stage <= EternalEdict.FATES_ATTENDANT ? " A tenth of all harm done to others within 16 blocks heals you." : "")
                + (stage <= EternalEdict.WEB_WEAVER ? " Your blows cut 35% deeper and end whatever is left below 8% of its health (bosses 3%)." : "")
                + " You take " + Math.round(CUT[stage] * 100) + "% less damage and " + (stage <= EternalEdict.WEB_WEAVER ? "fly slowly." : "glide, with long steps and soft falls.")
                + (stage == EternalEdict.FATEBENDER ? " It leaves some corruption behind." : "") + " Pick it again to end it.";
    }

    private static void ended(ServerPlayer player, Form.Ending why, int stage) {
        Taken taken = TAKEN.remove(player);
        HudTimer.hide(player, TIMER);
        HiddenBody.show(player);
        flySpeed(player, NORMAL_FLIGHT);
        Gaze.forgetAll(stareKey(player));
        if (player.level() instanceof ServerLevel sl) {
            EternalEdictFxHigher.formEnds(sl, player);
            // they left for another world: what stayed behind there goes too
            ServerLevel old = taken == null || taken.level == sl.dimension() ? null : sl.getServer().getLevel(taken.level);
            if (old != null) EternalEdictFxHigher.formEnds(old, player);
        }
        if (stage == EternalEdict.FATEBENDER && (why == Form.Ending.TIME || why == Form.Ending.ENDED))
            SoulCore.setCorruption(player, SoulCore.getCorruption(player) + CORRUPTION);
    }

    private static void flySpeed(Player player, float speed) {
        if (player.getAbilities().getFlyingSpeed() == speed) return;
        player.getAbilities().setFlyingSpeed(speed);
        player.onUpdateAbilities();
    }

    /** They float down rather than fall. */
    private static void drift(ServerPlayer player) {
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 30, 0, false, false, true));
    }

    // =========================
    // While it lasts
    // =========================

    /** Twice a second. */
    static void beat(ServerPlayer player) {
        Taken taken = TAKEN.get(player);
        if (taken == null || !(player.level() instanceof ServerLevel sl)) return;
        if (sl.dimension() != taken.level) {
            Form.end(player);
            return;
        }
        HiddenBody.hide(player, BEAT + 4);
        if (taken.stage > EternalEdict.WEB_WEAVER) drift(player);
        else if (Flight.ticksLeft(player) < 1200 && TICKS[taken.stage] == 0) Flight.grant(player, 72000);
        EternalEdictFxHigher.formBeat(sl, player, taken.stage);
        if (player.tickCount % WEAVE_EVERY < BEAT) weave(player, sl);
        lookedAt(player, sl);
    }

    /** The weaver draws a thread out of every enemy near, the nearest first. */
    static void weave(ServerPlayer player, ServerLevel sl) {
        List<LivingEntity> near = Spells.enemiesAround(player, sl, player.position(), WEAVE_RADIUS);
        near.sort(Comparator.comparingDouble(one -> one.distanceToSqr(player)));
        for (LivingEntity one : near.subList(0, Math.min(WEAVE_MOST, near.size()))) {
            EternalEdict.gather(player, one, 1);
            EternalEdictFxHigher.woven(sl, player, one);
        }
    }

    /** Enemies who hold their eyes on her: a little more Madness each time. Never her friends. */
    static void lookedAt(ServerPlayer player, ServerLevel sl) {
        for (LivingEntity one : Spells.enemiesAround(player, sl, player.position(), STARE_RANGE)) {
            String key = stareKey(player);
            if (Gaze.stare(one, key, Gaze.lookingAt(one, player, STARE_ANGLE, STARE_RANGE), BEAT, STARE_TICKS) < 1) continue;
            Gaze.forget(one, key);
            Madness.add(player, one, STARE_MADNESS);
        }
    }

    private static String stareKey(Player player) {
        return STARE + player.getStringUUID();
    }

    /** Leaving for another world ends it at once. */
    static void tick(ServerPlayer player, ServerLevel sl) {
        Taken taken = TAKEN.get(player);
        if (taken != null && taken.level != sl.dimension() && isInForm(player)) Form.end(player);
    }

    /** True stops the blow. */
    static boolean attacked(LivingAttackEvent event) {
        return false;
    }

    static void hurt(LivingHurtEvent event) {
        if (TAKEN.isEmpty() || !(event.getEntity().level() instanceof ServerLevel sl)) return;
        LivingEntity victim = event.getEntity();
        if (event.getSource().getEntity() instanceof ServerPlayer judge && judge != victim && stage(judge) <= EternalEdict.WEB_WEAVER
                && Spells.isMelee(event.getSource(), victim) && !Spells.isSpellHit(victim) && !Spells.isPiercing(victim)) judge(event, judge, victim, sl);
        gather(victim, Math.min(event.getAmount(), victim.getHealth()), sl);
    }

    /** The judge's knife follows the hand: deeper, and it ends what is nearly over. */
    private static void judge(LivingHurtEvent event, ServerPlayer judge, LivingEntity victim, ServerLevel sl) {
        event.setAmount(event.getAmount() * (1 + JUDGED));
        EternalEdictFxHigher.judged(sl, judge, victim);
        Later.run(sl, 1, () -> {
            if (victim.isAlive() && victim.level() == sl && judge.isAlive() && judge.level() == sl && nearlyOver(victim)) Spells.execute(judge, victim);
        });
    }

    static boolean nearlyOver(LivingEntity one) {
        return one.getHealth() < one.getMaxHealth() * (Spells.isBoss(one) ? ENDS_BOSS_BELOW : ENDS_BELOW);
    }

    /** The gatherer takes in what flows out of someone near. */
    private static void gather(LivingEntity victim, float harm, ServerLevel sl) {
        if (harm <= 0) return;
        for (ServerPlayer player : List.copyOf(sl.players())) {
            if (player == victim || !player.isAlive() || stage(player) > EternalEdict.FATES_ATTENDANT
                    || player.distanceToSqr(victim) > GATHER_RADIUS * GATHER_RADIUS || player.getHealth() >= player.getMaxHealth()) continue;
            Healing.apply(player, harm * GATHERED);
            Taken taken = TAKEN.get(player);
            if (taken == null || taken.shown > sl.getGameTime()) continue;
            taken.shown = sl.getGameTime() + GATHER_SHOWN_EVERY;
            EternalEdictFxHigher.flowGathered(sl, player, victim.getBoundingBox().getCenter());
        }
    }

    /** The form itself ends by its own rules (status/Form); a slow flight kept through a restart does not stay. */
    static void clearState(Player player) {
        if (Form.isIn(player, NAME)) return;
        float speed = player.getAbilities().getFlyingSpeed();
        for (float slow : FLIGHT) if (slow > 0 && speed == slow) flySpeed(player, NORMAL_FLIGHT);
        HudTimer.hide(player, TIMER);
    }
}
