package net.lukario.circleofinevitability.item.artifacts.uniqueness;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.prince_of_abolition.PrinceOfAbolitionMarks;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.BlackEmperorFx;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

/**
 * One of the Fallen Court: a corrupted courtier who climbs out of the ground to demand tribute from the bearer of the
 * Black Emperor (the Fallen Court downside). While it DEMANDS it only follows its owner, its price over its head; paid
 * in money (right-click it with emeralds, gold or diamonds: uniqueness/Valuables) it bows and fades. Unpaid when its
 * time runs out, or struck, it turns HOSTILE and hunts its owner, and its blows are never softened.
 *
 * Ranks (client/uniqueness/FallenCourtModel draws each differently):
 *   0 Barbarian  a brute with a studded club: heavy blows.
 *   1 Lawyer     wig, robe, ledger and gavel: each blow Compromises (you take more from it) and weakens.
 *   2 Briber     top hat and coat: each blow steals a stack from your inventory (killing it gives it back).
 *   3 Earl       cape, circlet and rapier: blows slow, and now and then everyone near must kneel.
 *   4 Emperor    the Fallen Emperor of the Emperor's Mausoleum: always hostile, carries the crown.
 */
public class FallenCourtier extends Monster {
    public static final int RISE_TICKS = 30, BARBARIAN = 0, LAWYER = 1, BRIBER = 2, EARL = 3, EMPEROR = 4;
    public static final int DEMANDING = 0, HOSTILE = 1, PAID = 2, LOYAL = 3;
    /** The tag its overhead marks are spawned under (BlackEmperorFx). */
    static final String FX_TAG = "fallen_court";
    public static final String[] TITLES = {"Fallen Barbarian", "Fallen Lawyer", "Fallen Briber", "Fallen Earl", "The Fallen Emperor"};

    private static final EntityDataAccessor<Integer> RANK = SynchedEntityData.defineId(FallenCourtier.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MOOD = SynchedEntityData.defineId(FallenCourtier.class, EntityDataSerializers.INT);

    /** Per rank: health, damage, armor, speed, knockback resistance, scale. */
    private static final double[] HEALTH = {32, 26, 22, 64, 320}, DAMAGE = {9, 5, 4, 10, 18}, ARMOR = {4, 2, 2, 10, 20},
            SPEED = {.3, .27, .33, .29, .31}, STEADY = {.3, 0, 0, .4, 1}, SCALE = {1.1, 1, .95, 1.1, 1.4};

    private UUID owner;
    private int price, deadline, lifetime = 20 * 120, paidAt = -1, kneelReady;
    private final List<ItemStack> pockets = new ArrayList<>();

    public FallenCourtier(EntityType<? extends FallenCourtier> type, Level level) {
        super(type, level);
        xpReward = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.ATTACK_DAMAGE, 6)
                .add(Attributes.MOVEMENT_SPEED, .3).add(Attributes.FOLLOW_RANGE, 48).add(Attributes.ARMOR, 2);
    }

    /**
     * Raises one at 'at'. It demands 'price' coins from 'owner' within 'seconds' (price 0: hostile from the start).
     * Returns it, already in the world.
     */
    public static FallenCourtier rise(ServerLevel level, Vec3 at, int rank, ServerPlayer owner, int price, int seconds, int lifetimeTicks) {
        FallenCourtier courtier = new FallenCourtier(FallenCourt.COURTIER.get(), level);
        courtier.setRank(rank);
        courtier.owner = owner.getUUID();
        courtier.price = price;
        courtier.deadline = RISE_TICKS + seconds * 20;
        courtier.lifetime = lifetimeTicks;
        courtier.entityData.set(MOOD, price > 0 && rank != EMPEROR ? DEMANDING : HOSTILE);
        double dx = owner.getX() - at.x, dz = owner.getZ() - at.z;
        courtier.snapTo(at.x, at.y, at.z, (float) Math.toDegrees(Math.atan2(-dx, dz)), 0);
        courtier.setYHeadRot(courtier.getYRot());
        courtier.yBodyRot = courtier.getYRot();
        courtier.updateName();
        level.addFreshEntity(courtier);
        BlockState ground = level.getBlockState(BlockPos.containing(at).below());
        if (!ground.isAir())
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), at.x, at.y + .1, at.z, 30, .4, .1, .4, .1);
        BlackEmperorFx.courtRises(level, at);
        if (courtier.demanding()) BlackEmperorFx.courtDemands(level, courtier, courtier.deadline, FX_TAG);
        Spells.sound(level, at, SoundEvents.ROOTED_DIRT_BREAK, 1f, .6f);
        Spells.sound(level, at, SoundEvents.AMETHYST_BLOCK_RESONATE, 1f, .5f);
        return courtier;
    }

    /**
     * Raises one that serves 'owner' for 'lifetimeTicks' (the crown's Loyal Court): it fights whoever its owner fights,
     * or what is hostile near them, and follows them otherwise. Its rank's touch (the Lawyer's compromise, the Earl's
     * kneel) works for its owner then.
     */
    public static FallenCourtier riseLoyal(ServerLevel level, Vec3 at, int rank, ServerPlayer owner, int lifetimeTicks) {
        FallenCourtier courtier = rise(level, at, Math.min(rank, EARL), owner, 0, 0, lifetimeTicks);
        courtier.entityData.set(MOOD, LOYAL);
        courtier.setTarget(null);
        courtier.updateName();
        return courtier;
    }

    public void setRank(int rank) {
        rank = Math.clamp(rank, 0, EMPEROR);
        entityData.set(RANK, rank);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH[rank]);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(DAMAGE[rank]);
        getAttribute(Attributes.ARMOR).setBaseValue(ARMOR[rank]);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(SPEED[rank]);
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(STEADY[rank]);
        getAttribute(Attributes.SCALE).setBaseValue(SCALE[rank]);
        setHealth(getMaxHealth());
    }

    public int rank() { return entityData.get(RANK); }
    public int mood() { return entityData.get(MOOD); }
    public boolean hostile() { return mood() == HOSTILE; }
    public boolean demanding() { return mood() == DEMANDING; }
    public boolean loyal() { return mood() == LOYAL; }
    /** Fights: hostile to its owner, or loyal to them. */
    public boolean fighting() { return hostile() || loyal(); }
    public int price() { return price; }
    public UUID owner() { return owner; }
    public boolean rising() { return tickCount < RISE_TICKS; }

    /** Seconds left to pay. */
    public int secondsLeft() { return Math.max(0, (deadline - tickCount + 19) / 20); }

    /** Something to give back when it falls (the crown, for the Fallen Emperor). */
    public void carry(ItemStack stack) { if (!stack.isEmpty()) pockets.add(stack.copy()); }

    public @Nullable ServerPlayer ownerPlayer() {
        if (owner == null || !(level() instanceof ServerLevel level)) return null;
        return level.getServer().getPlayerList().getPlayer(owner);
    }

    private void updateName() {
        String title = TITLES[rank()];
        Component name = demanding()
                ? Component.literal(title + " · tribute " + price + (price == 1 ? " coin" : " coins") + " · " + secondsLeft() + " s")
                        .withStyle(ChatFormatting.GOLD)
                : loyal() ? Component.literal("Loyal " + title.substring("Fallen ".length())).withStyle(ChatFormatting.GOLD)
                : Component.literal(title).withStyle(hostile() ? ChatFormatting.DARK_PURPLE : ChatFormatting.GRAY);
        setCustomName(name);
        setCustomNameVisible(demanding() || loyal() || rank() == EMPEROR);
    }

    // ---------- paying and refusing

    /** It turns on its owner now. */
    public void turn(String why) {
        if (hostile() || mood() == PAID) return;
        entityData.set(MOOD, HOSTILE);
        updateName();
        ServerPlayer master = ownerPlayer();
        if (master != null) {
            setTarget(master);
            master.sendSystemMessage(Component.literal(TITLES[rank()] + ": \"" + why + "\"").withStyle(ChatFormatting.DARK_PURPLE));
        }
        if (level() instanceof ServerLevel sl) {
            Spells.sound(sl, position(), SoundEvents.EVOKER_PREPARE_ATTACK, 1f, .7f);
            BlackEmperorFx.courtTurns(sl, this, Math.max(40, lifetime - tickCount), FX_TAG);
        }
    }

    /** Takes coins out of 'stack' toward its price. Returns the coins taken; at zero it bows and leaves. */
    public int pay(ServerPlayer payer, ItemStack stack) {
        if (!demanding() || !(level() instanceof ServerLevel sl)) return 0;
        int taken = Valuables.takeFrom(stack, price);
        if (taken <= 0) return 0;
        price = Math.max(0, price - taken);
        Spells.sound(sl, position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1f, 1.4f);
        BlackEmperorFx.courtPaid(sl, payer, this, price <= 0 ? FX_TAG : "");
        if (price <= 0) {
            entityData.set(MOOD, PAID);
            paidAt = tickCount;
            getNavigation().stop();
            payer.sendSystemMessage(Component.literal(TITLES[rank()] + " bows. \"The Court thanks you.\"").withStyle(ChatFormatting.GOLD));
        }
        updateName();
        return taken;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer payer) || !demanding() || rising()) return super.mobInteract(player, hand);
        ItemStack held = player.getItemInHand(hand);
        if (!Valuables.is(held)) {
            payer.sendOverlayMessage(Component.literal("It wants money: emeralds, gold or diamonds.").withStyle(ChatFormatting.GOLD));
            return InteractionResult.SUCCESS;
        }
        pay(payer, held);
        return InteractionResult.SUCCESS;
    }

    // ---------- behaviour

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(RANK, 0);
        builder.define(MOOD, DEMANDING);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true) {
            @Override public boolean canUse() { return fighting() && !rising() && super.canUse(); }
            @Override public boolean canContinueToUse() { return fighting() && super.canContinueToUse(); }
        });
        goalSelector.addGoal(4, new HoundGoal());
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnTargetGoal());
    }

    /** Demanding, it keeps close to its owner, a few steps off, and stares. */
    private final class HoundGoal extends Goal {
        HoundGoal() { setFlags(EnumSet.of(Flag.MOVE)); }

        @Override
        public boolean canUse() {
            ServerPlayer master = ownerPlayer();
            if (rising() || master == null || master.level() != level()) return false;
            return demanding() ? distanceToSqr(master) > 9 : loyal() && getTarget() == null && distanceToSqr(master) > 36;
        }

        @Override
        public void tick() {
            ServerPlayer master = ownerPlayer();
            if (master == null) return;
            getLookControl().setLookAt(master, 30, 30);
            if (getNavigation().isDone() || tickCount % 10 == 0) getNavigation().moveTo(master, loyal() ? 1.2 : 1.0);
        }
    }

    /** Hostile, it hunts its owner (the Fallen Emperor anyone near if its owner is gone). */
    private final class OwnTargetGoal extends TargetGoal {
        OwnTargetGoal() {
            super(FallenCourtier.this, false, false);
            setFlags(EnumSet.of(Flag.TARGET));
        }

        private LivingEntity pick() {
            if (loyal()) return forOwner();
            if (!hostile()) return null;
            ServerPlayer master = ownerPlayer();
            boolean here = master != null && master.isAlive() && master.level() == level() && !master.isCreative() && !master.isSpectator();
            if (here && distanceToSqr(master) < 64 * 64) return master;
            if (rank() != EMPEROR) return null;
            return level().getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(32),
                            p -> p.isAlive() && !p.isCreative() && !p.isSpectator())
                    .stream().min(java.util.Comparator.comparingDouble(FallenCourtier.this::distanceToSqr)).orElse(null);
        }

        /** A loyal one: whoever its owner fights, whoever hurt them, or the nearest hostile thing near them. */
        private LivingEntity forOwner() {
            ServerPlayer master = ownerPlayer();
            if (master == null || !master.isAlive() || master.level() != level()) return null;
            LivingEntity fought = master.getLastHurtMob();
            if (worthFighting(fought, master) && distanceToSqr(fought) < 32 * 32) return fought;
            LivingEntity attacker = master.getLastHurtByMob();
            if (worthFighting(attacker, master)) return attacker;
            if (worthFighting(getTarget(), master)) return getTarget();
            return level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(16),
                            m -> m instanceof net.minecraft.world.entity.monster.Enemy && worthFighting(m, master))
                    .stream().min(java.util.Comparator.comparingDouble(FallenCourtier.this::distanceToSqr)).orElse(null);
        }

        private boolean worthFighting(LivingEntity other, ServerPlayer master) {
            return other != null && other.isAlive() && other != FallenCourtier.this && other != master
                    && !(other instanceof FallenCourtier c && c.loyal() && master.getUUID().equals(c.owner()))
                    && !net.lukario.circleofinevitability.combat.Spells.isFriend(master, other);
        }

        @Override
        public boolean canUse() {
            if (rising() || tickCount % 10 != 0) return false;
            LivingEntity target = pick();
            if (target == null || target == getTarget()) return false;
            targetMob = target;
            return true;
        }

        @Override
        public void start() {
            setTarget(targetMob);
            super.start();
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            if (random.nextInt(rising() ? 1 : 6) == 0)
                level().addParticle(rising() ? ParticleTypes.LARGE_SMOKE : ParticleTypes.SMOKE,
                        getRandomX(.6), getY() + random.nextDouble() * (rising() ? .4 : getBbHeight() * .4), getRandomZ(.6), 0, .02, 0);
            return;
        }
        if (rising()) setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
        ServerPlayer master = ownerPlayer();
        if (mood() == PAID) {
            setDeltaMovement(0, getDeltaMovement().y, 0);
            if (tickCount - paidAt > 30) unmake();
            return;
        }
        if (lifetime > 0 && --lifetime <= 0) {                     // 0: no time limit (one summoned by hand)
            unmake();
            return;
        }
        if (tickCount > 100 && rank() != EMPEROR && owner != null && (master == null || !master.isAlive() || master.level() != level())) {
            unmake();
            return;
        }
        if (demanding()) {
            if (tickCount % 20 == 0) updateName();
            if (master != null && tickCount % 100 == 40 && tickCount < deadline)
                master.sendOverlayMessage(Component.literal(TITLES[rank()] + " holds out its hand: " + price + " coins, "
                        + secondsLeft() + " s.").withStyle(ChatFormatting.GOLD));
            if (tickCount >= deadline) turn("Then we take it from your hide.");
        }
        if (fighting() && rank() == EARL && getTarget() != null && tickCount >= kneelReady && distanceToSqr(getTarget()) < 36
                && level() instanceof ServerLevel sl) {
            kneelReady = tickCount + 160;
            for (LivingEntity near : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(6),
                    e -> e != this && e.isAlive() && !(e instanceof FallenCourtier)
                            && !(loyal() && master != null && (e == master || Spells.isFriend(master, e)))))
                near.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 3));
            BlackEmperorFx.courtKneel(sl, this, 6);
            Spells.sound(sl, position(), SoundEvents.BELL_BLOCK, 1f, .5f);
            if (getTarget() instanceof ServerPlayer p)
                p.sendOverlayMessage(Component.literal("\"Kneel.\"").withStyle(ChatFormatting.GOLD));
        }
    }

    @Override
    public void checkDespawn() {
        // They come and go with the uniqueness: never despawned the usual way.
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        if (rising() || !fighting()) return false;
        boolean hit = super.doHurtTarget(level, target);
        if (!hit || !(target instanceof LivingEntity victim)) return hit;
        switch (rank()) {
            case LAWYER -> {
                PrinceOfAbolitionMarks.put(this, victim, PrinceOfAbolitionMarks.Kind.COMPROMISED, 100);
                victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
            }
            case BRIBER -> {
                if (hostile() && victim instanceof ServerPlayer player) steal(player);
            }
            case EARL -> victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1));
            case EMPEROR -> victim.igniteForSeconds(2);
            default -> { }
        }
        return hit;
    }

    /** The Briber's light fingers: one stack from the inventory (never a uniqueness) goes into its pockets. */
    private void steal(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty() && !(stack.getItem() instanceof UniquenessItem)) slots.add(i);
        }
        if (slots.isEmpty()) return;
        int slot = slots.get(random.nextInt(slots.size()));
        ItemStack stolen = inventory.getItem(slot).copy();
        inventory.setItem(slot, ItemStack.EMPTY);
        pockets.add(stolen);
        player.sendOverlayMessage(Component.literal("The Briber's hand was in your pocket: " + stolen.getHoverName().getString()
                + " is gone. Kill it to get it back.").withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (rising()) return false;
        if (demanding() && source.getEntity() != null && source.getEntity().getUUID().equals(owner)) turn("You strike the Court? Then pay in blood.");
        return super.hurtServer(level, source, damage);
    }

    /** It is gone in a puff of gold dust; what it held falls. */
    public void unmake() {
        if (level() instanceof ServerLevel level) {
            BlackEmperorFx.courtLeaves(level, this, FX_TAG);
            Spells.sound(level, position(), SoundEvents.SOUL_ESCAPE.value(), 1f, .8f);
            for (ItemStack stack : pockets) spawnAtLocation(level, stack);
            pockets.clear();
        }
        discard();
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide()) unmake();
    }

    @Override
    protected boolean shouldDropLoot(ServerLevel level) {
        return false;
    }

    @Override protected @Nullable SoundEvent getAmbientSound() { return demanding() ? SoundEvents.PILLAGER_AMBIENT : SoundEvents.EVOKER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.EVOKER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.EVOKER_DEATH; }
    @Override public float getVoicePitch() { return (rank() == EMPEROR ? .5f : .7f) + random.nextFloat() * .1f; }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("CourtRank", rank());
        out.putInt("CourtMood", mood());
        out.putString("CourtOwner", owner == null ? "" : owner.toString());
        out.putInt("CourtPrice", price);
        out.putInt("CourtDeadline", deadline);
        out.putInt("CourtLifetime", lifetime);
        for (int i = 0; i < pockets.size(); i++) out.store("CourtPocket" + i, ItemStack.CODEC, pockets.get(i));
        out.putInt("CourtPockets", pockets.size());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        entityData.set(RANK, in.getIntOr("CourtRank", 0));
        entityData.set(MOOD, in.getIntOr("CourtMood", HOSTILE));
        try {
            String id = in.getStringOr("CourtOwner", "");
            owner = id.isEmpty() ? null : UUID.fromString(id);
        } catch (IllegalArgumentException e) {
            owner = null;
        }
        price = in.getIntOr("CourtPrice", 0);
        deadline = in.getIntOr("CourtDeadline", 0);
        lifetime = in.getIntOr("CourtLifetime", 20 * 60);
        int count = in.getIntOr("CourtPockets", 0);
        for (int i = 0; i < count; i++) in.read("CourtPocket" + i, ItemStack.CODEC).ifPresent(pockets::add);
    }
}
