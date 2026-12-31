package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Gaze;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.KeyTaps;
import net.lukario.circleofinevitability.combat.Leaning;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.Disordered;
import net.lukario.circleofinevitability.status.Form;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingAttackEvent;

import java.util.List;

/**
 * The Mythical Form of the Chaos Mist Pathway: shifting fog (status/Form). Sequence 4: incomplete, 30 seconds, the outline
 * leaks. Sequence 3: a body of fog that fits through gaps, 45 seconds, and stops the abilities of whoever touches it.
 * Sequence 2: the full form, a great fog 8 blocks wide that flies, puts whoever is in it in disorder and corrupts whoever
 * stares at it, 60 seconds. Sequence 0: the Chaos Mist itself, 16 blocks wide, until ended, with no price; a double sneak
 * puts it where it looks.
 *
 *   ChaosMistPathwayForm.isFog(player)      in the form now
 */
public final class ChaosMistPathwayForm {

    static final String NAME = "truth_mythical_form";
    static final int COST = 12000;
    static final int INCOMPLETE_TICKS = 600, BODY_TICKS = 900;
    static final float PASS_THROUGH = 0.5f;
    static final int AFTERMATH = 200;
    static final int CORRUPTION = 8;
    static final int TOUCH_TICKS = 20;
    // The full forms: a Blasphemer's great fog, and the Chaos Mist itself
    static final int GREAT_TICKS = 1200;
    static final double GREAT_REACH = 4, MIST_REACH = 8, STEP = 16;
    static final int STARE_TICKS = 60, STARE_CORRUPTION = 5;
    static final double STARE_RANGE = 24;
    private static final String TAP = "truth_form_step";

    private static final String TIMER = "truth_form";

    private ChaosMistPathwayForm() {}

    public static boolean isFog(Player player) {
        return Form.isIn(player, NAME);
    }

    /** A body of fog (Sequence 3), not only a leaking outline. */
    static boolean isBody(Player player) {
        return isFog(player) && Beyonder.hasSequence(player, ChaosMistPathway.VORTEX_WEAVER);
    }

    /** The full form (Sequence 2): a great fog. */
    static boolean isGreat(Player player) {
        return isFog(player) && Beyonder.hasSequence(player, ChaosMistPathway.BLASPHEMER);
    }

    /** The Chaos Mist itself (Sequence 0). */
    static boolean isMist(Player player) {
        return isFog(player) && Beyonder.hasSequence(player, ChaosMistPathway.CHAOS_MIST);
    }

    /** For somebody who is not of this Pathway (status/LentForm). */
    public static void lendsForm(net.minecraft.server.level.ServerPlayer player, net.minecraft.server.level.ServerLevel sl) { mythicalForm(player, sl); }

    static AbilityWheel.Result mythicalForm(ServerPlayer player, ServerLevel sl) {
        if (isFog(player)) {
            Form.end(player);
            return AbilityWheel.Result.FREE;
        }
        if (Beyonder.hasSequence(player, ChaosMistPathway.BLASPHEMER)) return greatForm(player, sl);
        boolean body = Beyonder.hasSequence(player, ChaosMistPathway.VORTEX_WEAVER);
        int ticks = body ? BODY_TICKS : INCOMPLETE_TICKS;
        Form form = Form.of(NAME).lasts(ticks).aftermath(AFTERMATH)
                .attribute(Attributes.MOVEMENT_SPEED, 0.15, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)
                .attribute(Attributes.SAFE_FALL_DISTANCE, 100, AttributeModifier.Operation.ADD_VALUE)
                .keepWhile(p -> net.lukario.circleofinevitability.status.LentForm.is(p) || SoulCore.getPathway(p).equals(ChaosMistPathway.PATHWAY))
                .every(10, p -> beat((ServerPlayer) p))
                .onEnd((p, why) -> ended((ServerPlayer) p, why));
        if (body) {
            // small and high-stepping: half-block gaps, trapdoor holes and fences are no walls to fog
            form = form.attribute(Attributes.SCALE, -0.55, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)
                    .attribute(Attributes.CAMERA_DISTANCE, 5, AttributeModifier.Operation.ADD_VALUE)   // the camera shrinks with the body: back to where it was
                    .attribute(Attributes.STEP_HEIGHT, 1.0, AttributeModifier.Operation.ADD_VALUE)
                    .attribute(Attributes.JUMP_STRENGTH, 0.25, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        }
        form.take(player);
        drift(player);
        HudTimer.show(player, TIMER, body ? "Body of fog" : "Incomplete form", ticks, ChaosMistPathwayFx.PALE);
        ChaosMistPathwayFxHigher.fogBegins(sl, player);
        ChaosMistPathwayVortex.redraw(player);
        return AbilityWheel.Result.DONE;
    }

    private static AbilityWheel.Result greatForm(ServerPlayer player, ServerLevel sl) {
        boolean mist = Beyonder.hasSequence(player, ChaosMistPathway.CHAOS_MIST);
        Form form = Form.of(NAME).lasts(mist ? 0 : GREAT_TICKS).aftermath(mist ? 0 : AFTERMATH).flies()
                .attribute(Attributes.SAFE_FALL_DISTANCE, 100, AttributeModifier.Operation.ADD_VALUE)
                .attribute(Attributes.CAMERA_DISTANCE, mist ? 18 : 8, AttributeModifier.Operation.ADD_VALUE)   // third person: from outside the fog, not from inside it
                .keepWhile(p -> net.lukario.circleofinevitability.status.LentForm.is(p) || SoulCore.getPathway(p).equals(ChaosMistPathway.PATHWAY) && (!mist || Beyonder.hasSequence(p, ChaosMistPathway.CHAOS_MIST)))
                .every(10, p -> greatBeat((ServerPlayer) p))
                .onEnd((p, why) -> ended((ServerPlayer) p, why));
        form.take(player);
        flySpeed(player, mist ? NORMAL_FLIGHT : SLOW_FLIGHT);
        if (!mist) HudTimer.show(player, TIMER, "Great fog", GREAT_TICKS, ChaosMistPathwayFx.PALE);
        ChaosMistPathwayFxHigher.giantBegins(sl, player, mist);
        ChaosMistPathwayVortex.redraw(player);
        Spells.tell(player, net.minecraft.network.chat.Component.literal((mist ? "You are the Chaos Mist." : "You are the fog.") + " Press the key again to be yourself."));
        if (mist) Spells.tell(player, net.minecraft.network.chat.Component.literal("Sneak twice to be where you look."));
        return AbilityWheel.Result.DONE;
    }

    private static final float NORMAL_FLIGHT = 0.05f, SLOW_FLIGHT = 0.02f;

    private static void flySpeed(Player player, float speed) {
        if (player.getAbilities().getFlyingSpeed() == speed) return;
        player.getAbilities().setFlyingSpeed(speed);
        player.onUpdateAbilities();
    }

    /** After a relog or a death the fog is gone, and so is its slowness. */
    static void clearState(Player player) {
        if (player.getAbilities().getFlyingSpeed() == SLOW_FLIGHT) flySpeed(player, NORMAL_FLIGHT);
        SNEAKING.remove(player.getUUID());
    }

    /** Twice a second: whoever is in the fog is in disorder, and whoever looks at it too long sees what is in it. */
    private static void greatBeat(ServerPlayer player) {
        ServerLevel sl = (ServerLevel) player.level();
        boolean mist = isMist(player);
        ChaosMistPathwayFxHigher.giantBeat(sl, player, mist, false);
        HiddenBody.hide(player, 14);
        double reach = mist ? MIST_REACH : GREAT_REACH;
        List<LivingEntity> inside = Spells.enemiesAround(player, sl, player.position(), reach);
        for (LivingEntity one : inside) disorder(player, one);
        if (player.tickCount % 60 < 10) Taunt.brawl(inside.stream().filter(e -> e instanceof net.minecraft.world.entity.Mob).toList(), 50, player.getRandom());
        for (LivingEntity one : Spells.enemiesAround(player, sl, player.position(), STARE_RANGE)) {
            String key = TAP + player.getStringUUID();
            if (Gaze.stare(one, key, Gaze.lookingAt(one, player, 20, STARE_RANGE), 10, STARE_TICKS) < 1) continue;
            Gaze.forget(one, key);
            stared(player, one);
        }
    }

    static void disorder(ServerPlayer player, LivingEntity one) {
        Disordered.apply(one, player, 30, "truth_fog");
        touch(one);
    }

    /** It looked too long. */
    static void stared(ServerPlayer player, LivingEntity one) {
        SoulCore.setCorruption(one, SoulCore.getCorruption(one) + STARE_CORRUPTION);
        if (!(one instanceof Player)) net.lukario.circleofinevitability.status.Madness.add(player, one, 2);
        ChaosMistPathwayFxHigher.staredTooLong((ServerLevel) one.level(), one);
    }

    private static final java.util.Set<java.util.UUID> SNEAKING = new java.util.HashSet<>();

    static void tick(ServerPlayer player) {
        if (!player.isShiftKeyDown()) SNEAKING.remove(player.getUUID());
        else if (SNEAKING.add(player.getUUID())) sneaked(player);
    }

    /** The Chaos Mist chooses where in itself it is: a double sneak. */
    static void sneaked(ServerPlayer player) {
        if (!isMist(player) || !(player.level() instanceof ServerLevel sl)) return;
        KeyTaps.tap(player, TAP, KeyTaps.WINDOW, () -> { }, () -> step(player, sl));
    }

    static boolean step(ServerPlayer player, ServerLevel sl) {
        net.minecraft.world.phys.Vec3 from = player.position(), feet = Spells.blinkSpot(player, sl, STEP);
        if (feet == null || !Teleport.of(player).fallGuard(40).go(sl, feet)) return false;
        ChaosMistPathwayFxHigher.stepped(sl, from, feet);
        return true;
    }

    private static void beat(ServerPlayer player) {
        ServerLevel sl = (ServerLevel) player.level();
        drift(player);
        ChaosMistPathwayFxHigher.fogBeat(sl, player, false);
        if (!isBody(player)) return;
        HiddenBody.hide(player, 14);                                 // only the fog is left of it
        for (LivingEntity enemy : Spells.enemiesAround(player, sl, player.position(), 2)) {
            if (enemy.getBoundingBox().intersects(player.getBoundingBox().inflate(0.4))) touch(enemy);
        }
    }

    /** It drifts over gaps. Without the swirls of a potion in the middle of the fog. */
    private static void drift(ServerPlayer player) {
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 30, 0, false, false, true));
    }

    static void touch(LivingEntity enemy) {
        if (enemy instanceof Player) Silence.apply(enemy, TOUCH_TICKS);
        else AbilityLock.apply(enemy, TOUCH_TICKS);
    }

    private static void ended(ServerPlayer player, Form.Ending why) {
        HudTimer.hide(player, TIMER);
        HiddenBody.show(player);
        flySpeed(player, NORMAL_FLIGHT);
        if (!(player.level() instanceof ServerLevel sl)) return;
        ChaosMistPathwayFxHigher.fogEnds(sl, player);
        if (player.isAlive()) ChaosMistPathwayVortex.redraw(player);
        if (Beyonder.hasSequence(player, ChaosMistPathway.BLASPHEMER)) ChaosMistPathwayFxHigher.giantEnds(sl, player);
        if (Beyonder.hasSequence(player, ChaosMistPathway.CHAOS_MIST)) return;                   // it has no drawback any more
        if (why != Form.Ending.TIME && why != Form.Ending.ENDED) return;
        SoulCore.setCorruption(player, SoulCore.getCorruption(player) + CORRUPTION);
    }

    /** Fists, claws, arrows: anything that needs a body to hit. */
    static boolean isPhysical(LivingEntity victim, DamageSource source) {
        return source.getEntity() != null && !Spells.isSpellHit(victim) && !source.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION)
                && !source.is(net.minecraft.tags.DamageTypeTags.IS_FIRE) && !source.is(net.minecraft.tags.DamageTypeTags.WITCH_RESISTANT_TO);
    }

    /** Half of the blows go through the fog. */
    static boolean attacked(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !isFog(player) || !isPhysical(player, event.getSource())) return false;
        if (event.getSource().getEntity() instanceof LivingEntity attacker && isBody(player)
                && event.getSource().getDirectEntity() == attacker) touch(attacker);
        if (!Leaning.comes(player.getRandom(), PASS_THROUGH, player, event.getSource().getEntity())) return false;
        ChaosMistPathwayFxHigher.passedThrough((ServerLevel) player.level(), player);
        return true;
    }
}
