package net.lukario.circleofinevitability.structure;

import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

/**
 * What comes when a candle goes out in the Catacombs. It cannot be killed, hurt or walled off: it walks through stone, straight at the one
 * whose light is gone, slowly at first. It goes when their candle burns again, or when they are out of there (CandleDark tells it).
 */
public class CatacombShade extends PathfinderMob {

    /** Blocks a tick: at first, more every second, and at most (a player walks .216, sprints .28). */
    private static final double SPEED = .10, FASTER = .004, FASTEST = .25;
    /** Its touch takes this share of all your health, at least so much; then it stands still for a while. */
    private static final float TOUCH_SHARE = .4f, TOUCH_LEAST = 8;
    private static final int REST = 50;

    private @Nullable UUID prey;
    private int resting = 20, leaving = -1;

    public CatacombShade(EntityType<? extends CatacombShade> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 100).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    /** One that hunts this player, 'away' blocks from them. */
    static CatacombShade rise(ServerLevel level, ServerPlayer prey, double away) {
        CatacombShade shade = new CatacombShade(StructureEntities.SHADE.get(), level);
        double angle = level.getRandom().nextDouble() * Math.PI * 2;
        Vec3 at = prey.position().add(Math.cos(angle) * away, 0, Math.sin(angle) * away);
        shade.snapTo(at.x, at.y, at.z, prey.getYRot(), 0);
        shade.prey = prey.getUUID();
        level.addFreshEntity(shade);
        return shade;
    }

    /** It loses them, and comes apart. */
    void leave() {
        if (leaving < 0) leaving = 12;
    }

    @Override
    public void tick() {
        noPhysics = true;
        super.tick();
        setNoGravity(true);
        if (!(level() instanceof ServerLevel sl)) return;
        ServerPlayer hunted = prey == null ? null : sl.getServer().getPlayerList().getPlayer(prey);
        if (hunted == null || !hunted.isAlive() || hunted.level() != sl || distanceToSqr(hunted) > 60 * 60) leave();
        if (leaving >= 0) {
            setDeltaMovement(Vec3.ZERO);
            sl.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1.3, getZ(), 6, .3, .8, .3, .01);
            if (leaving-- == 0) {
                Spells.sound(sl, position(), SoundEvents.SOUL_ESCAPE.value(), 1.6f, .6f);
                discard();
            }
            return;
        }
        Vec3 way = hunted.position().subtract(position());
        float yaw = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
        if (tickCount % 4 == 0) sl.sendParticles(ParticleTypes.SMOKE, getX(), getY() + .3, getZ(), 2, .3, .1, .3, 0);
        double distance = way.length();
        if (tickCount % (distance < 6 ? 14 : 26) == 0)
            sl.playSound(null, getX(), getY(), getZ(), SoundEvents.WARDEN_HEARTBEAT, getSoundSource(), distance < 6 ? 2f : 1.2f, .7f);
        if (tickCount % 37 == 0) sl.playSound(null, getX(), getY(), getZ(), SoundEvents.SOUL_SAND_STEP, getSoundSource(), 1.5f, .5f);
        if (distance < 10 && tickCount % 20 == 0) hunted.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, false, false));
        if (resting > 0) {
            resting--;
            return;
        }
        double speed = Math.min(FASTEST, SPEED + FASTER * tickCount / 20);
        if (distance > .1) setPos(position().add(way.scale(Math.min(1, speed / distance))));
        if (distance < 1.2 && hunted.hurtServer(sl, damageSources().indirectMagic(this, this), Math.max(TOUCH_LEAST, hunted.getMaxHealth() * TOUCH_SHARE))) {
            resting = REST;
            Spells.sound(sl, position(), SoundEvents.WARDEN_ATTACK_IMPACT, 1.4f, .5f);
        }
    }

    @Override
    protected void registerGoals() {}

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && source.getEntity() == null) discard();       // /kill, the void
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {}

    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) {
        return false;
    }
}
