package net.lukario.circleofinevitability.item.revolver;

import net.lukario.circleofinevitability.combat.Shot;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A bullet with an effect of its own. Out of a revolver it does the gun's damage and its effect; thrown by hand only its effect.
 * Anyone may use one.
 *
 *   ModItems:  POISON_BULLET = bullet("poison_bullet", () -> ChaosMistPathwayBullets::poison);
 *
 * A new one: that line, its id in the item tag revolver_ammo, a name and a tooltip in the lang file, and its looks: a function in
 * tools/model_gen/gear/bullets.py (the item, the picture in lists, models/model_fx/gear/bullet_<name>.json that flies when it is thrown), a line in BULLETS of
 * revolver.py and one in client/revolver/RevolverLooks (docs/GEAR_MODELS.md).
 */
public class SpecialBullet extends Item implements RevolverRound {

    /** How far one flies that is thrown by hand. */
    private static final double RANGE = 40;

    private final ModelFx flying;
    private final RevolverRound effect;

    /** model: models/model_fx/gear/bullet_[model].json. */
    public SpecialBullet(Properties properties, String model, RevolverRound effect) {
        super(properties);
        flying = ModelFx.of("gear/bullet_" + model).pivot(8, 8, 8).scale(0.5f).glow();
        this.effect = effect;
    }

    @Override
    public void landed(ServerPlayer shooter, ServerLevel sl, Vec3 at, LivingEntity target) {
        effect.landed(shooter, sl, at, target);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (RevolverItem.inOtherHand(player, hand)) return InteractionResult.PASS;               // it is for the gun
        if (!(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer shooter)) return InteractionResult.SUCCESS;
        Vec3 from = shooter.getEyePosition().add(shooter.getLookAngle().scale(0.6)).add(0, -0.15, 0);
        LivingEntity[] hit = new LivingEntity[1];
        Shot.of(flying).speed(3).range(RANGE).width(0.4)
                .onHit((target, at) -> hit[0] = target)
                .onEnd((at, hitBlock) -> landed(shooter, sl, at, hit[0]))
                .fire(shooter, sl, from, Spells.aimFrom(shooter, sl, from, RANGE));
        Spells.sound(sl, from, SoundEvents.CROSSBOW_SHOOT, 1f, 0.6f);
        Spells.sound(sl, from, SoundEvents.FIREWORK_ROCKET_BLAST, 0.6f, 1.6f);
        player.getItemInHand(hand).consume(1, player);
        return InteractionResult.SUCCESS;
    }
}
