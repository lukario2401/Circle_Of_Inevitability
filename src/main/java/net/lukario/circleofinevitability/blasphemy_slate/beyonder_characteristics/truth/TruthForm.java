package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.truth;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.Form;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.lukario.circleofinevitability.status.Silence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingAttackEvent;

/**
 * The Mythical Form of the Truth Pathway: shifting fog (status/Form). Sequence 4: incomplete, 30 seconds, the outline
 * leaks. Sequence 3: a body of fog that fits through gaps, 45 seconds, and stops the abilities of whoever touches it.
 * The full forms of Sequence 2 and 0 replace shape(...) when they are built.
 *
 *   TruthForm.isFog(player)      in the form now
 */
public final class TruthForm {

    static final String NAME = "truth_mythical_form";
    static final int COST = 12000;
    static final int INCOMPLETE_TICKS = 600, BODY_TICKS = 900;
    static final float PASS_THROUGH = 0.5f;
    static final int AFTERMATH = 200;
    static final int CORRUPTION = 8;
    static final int TOUCH_TICKS = 20;

    private static final String TIMER = "truth_form";

    private TruthForm() {}

    public static boolean isFog(Player player) {
        return Form.isIn(player, NAME);
    }

    /** A body of fog (Sequence 3), not only a leaking outline. */
    static boolean isBody(Player player) {
        return isFog(player) && Beyonder.hasSequence(player, Truth.VORTEX_WEAVER);
    }

    static AbilityWheel.Result mythicalForm(ServerPlayer player, ServerLevel sl) {
        if (isFog(player)) {
            Form.end(player);
            return AbilityWheel.Result.FREE;
        }
        boolean body = Beyonder.hasSequence(player, Truth.VORTEX_WEAVER);
        int ticks = body ? BODY_TICKS : INCOMPLETE_TICKS;
        Form form = Form.of(NAME).lasts(ticks).aftermath(AFTERMATH)
                .attribute(Attributes.MOVEMENT_SPEED, 0.15, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)
                .attribute(Attributes.SAFE_FALL_DISTANCE, 100, AttributeModifier.Operation.ADD_VALUE)
                .keepWhile(p -> SoulCore.getPathway(p).equals(Truth.PATHWAY))
                .effect(MobEffects.SLOW_FALLING, 0)                      // it drifts over gaps
                .every(10, p -> beat((ServerPlayer) p))
                .onEnd((p, why) -> ended((ServerPlayer) p, why));
        if (body) {
            // small and high-stepping: half-block gaps, trapdoor holes and fences are no walls to fog
            form = form.attribute(Attributes.SCALE, -0.55, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)
                    .attribute(Attributes.STEP_HEIGHT, 1.0, AttributeModifier.Operation.ADD_VALUE)
                    .attribute(Attributes.JUMP_STRENGTH, 0.25, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        }
        form.take(player);
        HudTimer.show(player, TIMER, body ? "Body of fog" : "Incomplete form", ticks, TruthFx.PALE);
        TruthFxHigher.fogBegins(sl, player, body, ticks);
        return AbilityWheel.Result.DONE;
    }

    private static void beat(ServerPlayer player) {
        ServerLevel sl = (ServerLevel) player.level();
        TruthFxHigher.fogBeat(sl, player);
        if (!isBody(player)) return;
        HiddenBody.hide(player, 14);                                 // only the fog is left of it
        for (LivingEntity enemy : Spells.enemiesAround(player, sl, player.position(), 2)) {
            if (enemy.getBoundingBox().intersects(player.getBoundingBox().inflate(0.4))) touch(enemy);
        }
    }

    static void touch(LivingEntity enemy) {
        if (enemy instanceof Player) Silence.apply(enemy, TOUCH_TICKS);
        else AbilityLock.apply(enemy, TOUCH_TICKS);
    }

    private static void ended(ServerPlayer player, Form.Ending why) {
        HudTimer.hide(player, TIMER);
        HiddenBody.show(player);
        if (!(player.level() instanceof ServerLevel sl)) return;
        TruthFxHigher.fogEnds(sl, player);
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
        if (player.getRandom().nextFloat() >= PASS_THROUGH) return false;
        TruthFxHigher.passedThrough((ServerLevel) player.level(), player);
        return true;
    }
}
