package net.lukario.circleofinevitability.structure;

import net.lukario.circleofinevitability.item.ModItems;
import net.lukario.circleofinevitability.item.revolver.RevolverItem;
import net.lukario.circleofinevitability.network.CRevolverShotPacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The crew of the wreck: hands with cutlasses, and their captain with a revolver in one hand and a cutlass in the other. */
public class Pirate extends Monster implements RangedAttackMob {

    /** What of the revolver's damage his bullets do, how far he shoots, and how often (ticks). */
    private static final float DAMAGE_SHARE = .6f;
    private static final int RANGE = 24, SHOT_EVERY = 30, SHOT_EVERY_FAR = 45;
    /** Closer than this he uses the cutlass. */
    private static final double MELEE = 4;

    private static final EntityDataAccessor<Boolean> CAPTAIN = SynchedEntityData.defineId(Pirate.class, EntityDataSerializers.BOOLEAN);

    public Pirate(EntityType<? extends Pirate> type, Level level) {
        super(type, level);
        xpReward = 8;
        if (!level.isClientSide()) setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        setDropChance(EquipmentSlot.MAINHAND, .05f);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.MOVEMENT_SPEED, .28)
                .add(Attributes.FOLLOW_RANGE, 28).add(Attributes.ARMOR, 2);
    }

    /** Before BeyonderMobs.make, which multiplies his health. */
    public void makeCaptain() {
        entityData.set(CAPTAIN, true);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(60);
        getAttribute(Attributes.ARMOR).setBaseValue(8);
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(.4);
        setHealth(getMaxHealth());
        xpReward = 40;
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(RevolverItem.ITEMS.getFirst().get()));
        setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.IRON_SWORD));
        setDropChance(EquipmentSlot.MAINHAND, 2f);                                   // his revolver is always there to take
        setCustomName(Component.translatable("entity.circle_of_inevitability.pirate.captain"));
        setPersistenceRequired();
    }

    public boolean captain() {
        return entityData.get(CAPTAIN);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CAPTAIN, false);
    }

    private boolean near() {
        return getTarget() != null && distanceToSqr(getTarget()) < MELEE * MELEE;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.1, true) {
            @Override public boolean canUse() { return (!captain() || near()) && super.canUse(); }
            @Override public boolean canContinueToUse() { return (!captain() || near()) && super.canContinueToUse(); }
        });
        goalSelector.addGoal(2, new RangedAttackGoal(this, 1, SHOT_EVERY, SHOT_EVERY_FAR, RANGE) {
            @Override public boolean canUse() { return captain() && !near() && super.canUse(); }
            @Override public boolean canContinueToUse() { return !near() && super.canContinueToUse(); }
        });
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, .7));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** A shot from the revolver: at once, but worse the further away and the faster its target moves. */
    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        if (!(level() instanceof ServerLevel sl) || !(getMainHandItem().getItem() instanceof RevolverItem gun)) return;
        Vec3 from = getEyePosition(), aim = target.getEyePosition().subtract(0, target.getBbHeight() * .25, 0);
        double miss = .1 + .55 * from.distanceTo(aim) / RANGE + 1.5 * target.getKnownMovement().horizontalDistance();
        boolean hits = random.nextDouble() > Math.min(.8, miss);
        Vec3 end = hits ? aim : aim.add(random.nextGaussian() * .9, random.nextGaussian() * .5, random.nextGaussian() * .9);
        end = from.add(end.subtract(from).normalize().scale(hits ? from.distanceTo(aim) : RANGE));
        HitResult wall = sl.clip(new ClipContext(from, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (wall.getType() != HitResult.Type.MISS) {
            hits = false;
            end = wall.getLocation();
        }
        sl.playSound(null, getX(), getEyeY(), getZ(), ModSounds.REVOLVER_FIRE.get(Math.min(gun.tier, ModSounds.REVOLVER_FIRE.size()) - 1).get(), getSoundSource(), 1.5f, 1);
        PacketHandler.sendToTrackingAndSelf(new CRevolverShotPacket(getId(), false, end, gun.tier, hits, ModItems.REVOLVER_BULLET.get()), this);
        if (hits) target.hurtServer(sl, new DamageSource(sl.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(RevolverItem.BULLET), this),
                gun.stats().damage() * DAMAGE_SHARE);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean byPlayer) {
        super.dropCustomDeathLoot(level, source, byPlayer);
        if (captain()) spawnAtLocation(level, new ItemStack(ModItems.REVOLVER_BULLET.get(), 4 + random.nextInt(5)));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putBoolean("Captain", captain());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        entityData.set(CAPTAIN, in.getBooleanOr("Captain", false));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.VINDICATOR_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VINDICATOR_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VINDICATOR_DEATH;
    }
}
