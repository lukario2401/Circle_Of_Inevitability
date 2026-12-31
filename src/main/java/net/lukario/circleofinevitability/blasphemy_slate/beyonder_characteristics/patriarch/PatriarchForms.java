package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.status.Form;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** The Mythical Forms of Sequences 2 to 0: the Cupid, the Leviathan and the Patriarch. Those of 4 and 3 are in PatriarchPriest. */
final class PatriarchForms {

    static final String CUPID = "patriarch_cupid_form", LEVIATHAN = "patriarch_leviathan_form", PATRIARCH = "patriarch_patriarch_form";
    private static final String TAG = "patriarch_form";
    private static final int CUPID_TICKS = 1200;

    private PatriarchForms() {}

    static AbilityWheel.Result take(ServerPlayer player, ServerLevel sl, int sequence) {
        String name = sequence <= 0 ? PATRIARCH : sequence == 1 ? LEVIATHAN : CUPID;
        if (Form.isIn(player, name)) {
            Form.end(player);
            return AbilityWheel.Result.FREE;
        }
        form(name).take(player);
        PatriarchFx.at(sl, "falling_leaves", player.position().add(0, 2, 0), 0f, 40);
        Spells.sound(sl, player.position(), net.lukario.circleofinevitability.sounds.ModSounds.patriarch("creak_voice"), 3f, 0.3f);
        return AbilityWheel.Result.DONE;
    }

    private static Form form(String name) {
        boolean cupid = name.equals(CUPID), sea = name.equals(LEVIATHAN);
        String model = cupid ? "form_cupid" : sea ? "form_leviathan" : "form_patriarch";
        Form form = Form.of(name)
                .lasts(cupid ? CUPID_TICKS : 0)
                .cutsDamage(0.4f)
                .every(10, player -> wear(player, model))
                .keepWhile(player -> net.lukario.circleofinevitability.status.LentForm.is(player) || Patriarch.isPatriarch(player, sea ? Patriarch.LEVIATHAN : cupid ? Patriarch.CUPID : Patriarch.FATHER))
                .onEnd((player, why) -> {
                    if (player.level() instanceof ServerLevel sl) ParticleShapes.clearModels(sl, player, TAG);
                });
        if (cupid) return form.flies().everySecond(PatriarchForms::cupid);
        if (sea) return form.flies().attribute(Attributes.SCALE, 1.5, AttributeModifier.Operation.ADD_MULTIPLIED_BASE).everySecond(PatriarchForms::leviathan);
        return form.attribute(Attributes.SCALE, 2.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)
                .attribute(Attributes.STEP_HEIGHT, 1.5, AttributeModifier.Operation.ADD_VALUE)
                .everySecond(PatriarchForms::patriarch);
    }

    private static void wear(Player player, String model) {
        PatriarchModels.Entry entry = PatriarchModels.entry(model);
        if (entry == null || !(player.level() instanceof ServerLevel sl)) return;
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 25, 0, false, false));
        ParticleShapes.modelOnTurning(sl, entry.fx().lifetime(11).tag(TAG).unseenByWearer().shownWhileHidden()
                .key(0, ModelFx.pose().frame((player.tickCount / 10) % entry.frames())), player, Vec3.ZERO, 0f, 0f, 0f);
    }

    /** You fly, and every 3 seconds an arrow finds an enemy by itself: 20 damage and 40 Craving. */
    private static void cupid(Player player) {
        if (!(player instanceof ServerPlayer caster) || !(player.level() instanceof ServerLevel sl) || player.tickCount % 60 >= 20) return;
        LivingEntity target = Spells.nearest(Spells.enemiesAround(caster, sl, caster.position(), 48), caster.position());
        if (target == null) return;
        Vec3 from = caster.getEyePosition(), to = target.position().add(0, target.getBbHeight() * 0.6, 0);
        ParticleShapes.modelAlong(sl, PatriarchModels.of("true_arrow").glow().lifetime(8), from.lerp(to, 0.5), to.subtract(from).normalize());
        target.invulnerableTime = 0;
        Spells.strike(caster, target, 20f);
        Craving.Want most = Craving.strongest(target);
        Craving.add(caster, target, most != null ? most.desire : Desire.natureOf(target), 40, Patriarch.CUPID);
        Spells.sound(sl, from, net.lukario.circleofinevitability.sounds.ModSounds.patriarch("bowstring"), 1f, 1.5f);
    }

    /** Water only to look at: enemies wade in it, and whoever has more health than you loses 2% of it a second. */
    private static void leviathan(Player player) {
        if (!(player instanceof ServerPlayer caster) || !(player.level() instanceof ServerLevel sl)) return;
        PatriarchFx.at(sl, "leviathan_water", Spells.groundUnder(caster, sl, caster), 0f, 24);
        for (LivingEntity one : Spells.enemiesAround(caster, sl, caster.position(), 17)) {
            one.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 2, false, false), caster);
            if (one.getHealth() <= caster.getHealth()) continue;
            one.invulnerableTime = 0;
            Spells.strikeTrue(caster, one, one.getHealth() * (Spells.isBoss(one) ? 0.002f : 0.02f));
        }
    }

    /** One step every 2 seconds, everything wished for hangs in its branches. */
    private static void patriarch(Player player) {
        if (!(player instanceof ServerPlayer caster) || !(player.level() instanceof ServerLevel sl)) return;
        if (player.tickCount % 40 < 20) {
            boolean moving = player.getKnownMovement().horizontalDistanceSqr() > 0.001;
            if (moving) {
                for (LivingEntity one : Spells.enemiesAround(caster, sl, caster.position(), 8)) {
                    one.invulnerableTime = 0;
                    Spells.strike(caster, one, 30f);
                }
                Spells.sound(sl, caster.position(), SoundEvents.WARDEN_STEP, 4f, 0.5f);
            }
        }
        for (LivingEntity one : Spells.enemiesAround(caster, sl, caster.position(), 64)) {
            if (!one.hasLineOfSight(caster)) continue;
            Craving.Want most = Craving.strongest(one);
            Craving.add(caster, one, most != null ? most.desire : Desire.natureOf(one), 6, Patriarch.FATHER);
        }
    }

    /** Somebody became Lost: the closed eyes open for a moment, and all others lose 5% of their health. */
    static void eyes(LivingEntity caster, LivingEntity lost) {
        if (!(caster instanceof ServerPlayer player) || !Form.isIn(player, PATRIARCH) || !(player.level() instanceof ServerLevel sl)) return;
        PatriarchModels.Entry entry = PatriarchModels.entry("patriarch_eyes");
        if (entry != null) ParticleShapes.modelOnTurning(sl, entry.fx().glow().lifetime(20), player, Vec3.ZERO, 0f, 0f, 0f);
        for (LivingEntity one : Spells.enemiesAround(player, sl, player.position(), 64)) {
            if (one == lost) continue;
            one.invulnerableTime = 0;
            Spells.strikeTrue(player, one, one.getHealth() * (Spells.isBoss(one) ? 0.02f : 0.05f));
        }
    }
}
