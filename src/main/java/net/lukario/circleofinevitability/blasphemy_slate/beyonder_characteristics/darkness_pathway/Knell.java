package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Exile;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Phase;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.entity.player.Player;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.Set;

/** Knell: a bell nobody can see rings once beside somebody and strikes the soul. What dies of it rests: it does not rise again, does not split and does not burst. */
final class Knell {

    static final double REACH = 24, GOES_ON = 4, FOR_ALL = 48;
    static final int HORROR = 60, SOUL = 200;

    private Knell() {}

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        int sequence = DarknessPathway.sequenceOf(player);
        double reach = DarknessPathway.grownReach(player, 6, REACH);
        LivingEntity target = Spells.aimEnemy(player, sl, reach);
        if (target == null && sequence <= 2) target = Spells.aimLiving(player, sl, reach, false, one -> isHidden(one) && !Spells.isFriend(player, one) && !(one instanceof Player p && p.isCreative()));
        if (target == null && sequence == 0) target = Spells.nearest(Spells.enemiesAround(player, sl, player.position(), FOR_ALL).stream().filter(Moods::isMoved).toList(), player);
        if (target == null) return DarknessPathway.refuse(player, "Look at an enemy within " + (int) reach + " blocks.");
        rings(player, sl, target);
        return AbilityWheel.Result.DONE;
    }

    private static boolean isHidden(LivingEntity one) { return Concealment.isHidden(one) || Exile.isExiled(one) || Phase.isPhased(one); }

    static void rings(LivingEntity you, ServerLevel sl, LivingEntity target) {
        int sequence = DarknessPathway.sequenceOf(you);
        SpiritsFx.knell(Eyes.all(sl), target, GOES_ON);
        float damage = DarknessGrowth.KNELL.floatAt(sequence) * (sequence <= 1 ? 1 + .1f * Math.min(5, serving(you)) : 1);
        Later.run(sl, SpiritsFx.KNELL_STRIKES, () -> {
            if (!you.isAlive() || you.level() != sl) return;
            Set<LivingEntity> others = new LinkedHashSet<>();
            for (LivingEntity one : Spells.enemiesAround(you, sl, sequence == 0 ? you.position() : target.position(), sequence == 0 ? FOR_ALL : GOES_ON)) if (one != target && Moods.isMoved(one)) others.add(one);
            if (sequence <= 2) for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(GOES_ON), one -> one != target && one != you && isHidden(one) && !Spells.isFriend(you, one))) others.add(one);
            if (target.isAlive() && target.level() == sl) strikes(you, sl, target, damage, sequence);
            for (LivingEntity one : others) {
                SpiritsFx.knellAnswers(Eyes.all(sl), one);
                Later.run(sl, SpiritsFx.KNELL_GOES_ON, () -> { if (one.isAlive() && one.level() == sl && you.isAlive()) strikes(you, sl, one, damage, sequence); });
            }
        });
    }

    /** Spirits that are out of your teeth, and whatever undead and bodiless creatures serve you. */
    static int serving(LivingEntity you) {
        int many = Spirits.out(you).size();
        for (var one : Marionette.of(you)) if (one.isAlive() && BodyKind.of(one) != BodyKind.LIVING && Spirits.out(you).stream().noneMatch(out -> out.body == one)) many++;
        return many;
    }

    private static void strikes(LivingEntity you, ServerLevel sl, LivingEntity one, float damage, int sequence) {
        if (sequence <= 2 && isHidden(one)) {
            Exile.bringBack(one);
            Phase.leave(one);
            Concealment.reveal(one);
        }
        BodyKind kind = BodyKind.of(one);
        if (kind == BodyKind.SPIRIT || kind == BodyKind.UNDEAD) damage *= 2;
        if (sequence <= 4) putsOut(sl, one);
        boolean mine = Endings.REAPED.add(one.getUUID());                                                                 // it does not rise again
        try {
            DarknessPathway.strike(you, one, damage, DarknessPathway.How.TRUE);
        } finally {
            if (mine) Later.run(sl, 1, () -> Endings.REAPED.remove(one.getUUID()));
        }
        if (one.isAlive()) {
            if (sequence <= 3) Moods.horror(you, one, HORROR);
            return;
        }
        if (one instanceof Slime slime) slime.setSize(1, false);                                                           // ...does not split
        net.lukario.circleofinevitability.combat.Fallen.claim(one);
        if (sequence <= 5 && !(one instanceof Player) && !WildSpirits.isWild(one)) {                                      // its spirit stays, and you can seal it
            WildSpirits.comes(sl, one.position().add(0, .2, 0), WildSpirits.kindOf(one), SOUL, true);
        }
    }

    /** The strongest good effect on them ends. */
    private static void putsOut(ServerLevel sl, LivingEntity one) {
        MobEffectInstance best = one.getActiveEffects().stream().filter(effect -> effect.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL).max(Comparator.comparingInt(MobEffectInstance::getAmplifier).thenComparingInt(MobEffectInstance::getDuration)).orElse(null);
        if (best == null) return;
        one.removeEffect(best.getEffect());
        SpiritsFx.soulLightOut(Eyes.all(sl), one);
    }
}
