package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

/**
 * One Sand Self: a body the size of a person, never seen itself (it wears what SandSelves.look gives it). Whom it fights and
 * whom it follows is status/Marionette's business; when it comes and goes is SandSelves'. It hits by hand, and whoever it hits
 * catches its holder's Living Sand. Made as SecondLawAvatars' bodies are, without their casting.
 */
final class SandSelf extends PathfinderMob implements NeutralMob {
    private static final double WALK_SPEED = 0.35;

    final UUID owner;
    private boolean ended;

    SandSelf(ServerLevel sl, ServerPlayer bearer) {
        super(EntityTypes.PIGLIN_BRUTE, sl);                                    // as big as a person, and never seen
        owner = bearer.getUUID();
        xpReward = 0;
        set(Attributes.MAX_HEALTH, bearer.getMaxHealth() * HourglassTuning.SELF_HEALTH);
        set(Attributes.ATTACK_DAMAGE, bearer.getAttributeValue(Attributes.ATTACK_DAMAGE) * HourglassTuning.SELF_DAMAGE);
        set(Attributes.ARMOR, bearer.getAttributeValue(Attributes.ARMOR));
        set(Attributes.ARMOR_TOUGHNESS, bearer.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
        set(Attributes.MOVEMENT_SPEED, WALK_SPEED);
        setHealth(getMaxHealth());
        setSilent(true);
        setInvisible(true);
        setCustomName(bearer.getName());
    }

    private void set(Holder<Attribute> what, double value) {
        AttributeInstance instance = getAttribute(what);
        if (instance == null) return;
        instance.removeModifiers();
        instance.setBaseValue(value);
    }

    private @Nullable ServerPlayer bearer() {
        return level() instanceof ServerLevel sl ? sl.getServer().getPlayerList().getPlayer(owner) : null;
    }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override public boolean doHurtTarget(ServerLevel sl, Entity target) {
        boolean hit = super.doHurtTarget(sl, target);
        ServerPlayer bearer = bearer();
        if (hit && bearer != null && target instanceof LivingEntity victim && victim.isAlive()) LivingSand.infect(bearer, victim);
        return hit;
    }

    /** Killed: it falls to sand. It was only a part of someone: no drops, no experience, and no death to anyone who counts them. */
    @Override public void die(DamageSource source) {
        if (ended) return;
        ended = true;
        SandSelves.crumble(this);
    }

    @Override public boolean shouldBeSaved() { return false; }
    /** It goes when its holder's sand does, in Peaceful too. */
    @Override public void checkDespawn() {}

    // it holds no grudges: whom it fights is its holder's business (Marionette)
    @Override public long getPersistentAngerEndTime() { return NO_ANGER_END_TIME; }
    @Override public void setPersistentAngerEndTime(long time) {}
    @Override public @Nullable EntityReference<LivingEntity> getPersistentAngerTarget() { return null; }
    @Override public void setPersistentAngerTarget(@Nullable EntityReference<LivingEntity> target) {}
    @Override public void startPersistentAngerTimer() {}
}
