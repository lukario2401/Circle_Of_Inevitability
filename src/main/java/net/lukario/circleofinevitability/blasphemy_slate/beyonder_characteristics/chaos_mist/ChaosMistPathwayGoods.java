package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Shot;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.item.revolver.RevolverItem;
import net.lukario.circleofinevitability.item.revolver.RevolverRound;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * What a Broker's contacts can get that no one else can: the bullets, the Substitute Figurine and the Counterfeit Exit.
 * Anyone may use them. They are sold in ChaosMistPathwayContacts.
 */
public final class ChaosMistPathwayGoods {

    static final double SHOT_RANGE = 40;
    static final float LIFE_SHARE = 0.2f, LIFE_MOST = 100f;
    static final double IMPLOSION_RADIUS = 7;
    static final float IMPLOSION_DAMAGE = 24;
    static final int FIGURINE_TICKS = 600;
    static final int DOOR_TICKS = 600;

    private ChaosMistPathwayGoods() {}

    /** An item used up by one use on the server; 'use' says whether it worked. */
    private abstract static class Consumed extends Item {
        Consumed(Properties properties) {
            super(properties);
        }

        abstract boolean use(ServerPlayer player, ServerLevel sl, ItemStack stack);

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (!(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer user)) return InteractionResult.SUCCESS;
            ItemStack stack = player.getItemInHand(hand);
            if (!use(user, sl, stack)) return InteractionResult.FAIL;
            stack.consume(1, player);
            return InteractionResult.SUCCESS;
        }
    }

    private static void shoot(ServerPlayer player, ServerLevel sl) {
        Vec3 hand = player.getEyePosition().add(player.getLookAngle().scale(0.6)).add(0, -0.2, 0);
        Spells.sound(sl, hand, SoundEvents.CROSSBOW_SHOOT, 1f, 0.6f);
        Spells.sound(sl, hand, SoundEvents.FIREWORK_ROCKET_BLAST, 0.6f, 1.6f);
    }

    private static Vec3 muzzle(ServerPlayer player) {
        return player.getEyePosition().add(player.getLookAngle().scale(0.6)).add(0, -0.15, 0);
    }

    // =========================
    // The bullets
    // =========================

    /** Takes 20% of the target's health and gives it to the shooter. */
    public static final class LifeDrinkingBullet extends Consumed implements RevolverRound {
        public LifeDrinkingBullet(Properties properties) {
            super(properties);
        }

        @Override
        boolean use(ServerPlayer player, ServerLevel sl, ItemStack stack) {
            Vec3 from = muzzle(player);
            Shot.of(ChaosMistPathwayFx.LIFE_BULLET.scale(0.5f)).speed(3).range(SHOT_RANGE).width(0.4)
                    .onHit((target, at) -> drink(player, sl, target))
                    .fire(player, sl, from, Spells.aimFrom(player, sl, from, SHOT_RANGE));
            shoot(player, sl);
            return true;
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            return RevolverItem.inOtherHand(player, hand) ? InteractionResult.PASS : super.use(level, player, hand);      // it is for the gun
        }

        /** Out of a revolver (item/revolver): the gun's damage, and this. */
        @Override
        public void landed(ServerPlayer shooter, ServerLevel sl, Vec3 at, LivingEntity target) {
            if (target != null && target.isAlive()) drink(shooter, sl, target);
        }
    }

    static void drink(LivingEntity shooter, ServerLevel sl, LivingEntity target) {
        float before = target.getHealth();
        Spells.strikeTrue(shooter, target, Math.min(LIFE_MOST, before * LIFE_SHARE));
        float taken = Math.max(0, before - target.getHealth());
        if (taken > 0) Healing.apply(shooter, taken);
        ChaosMistPathwayFx.drained(sl, target, shooter);
    }

    /** Drags enemies together where it ends, then bursts. */
    public static final class ImplosionBullet extends Consumed implements RevolverRound {
        public ImplosionBullet(Properties properties) {
            super(properties);
        }

        @Override
        boolean use(ServerPlayer player, ServerLevel sl, ItemStack stack) {
            Vec3 from = muzzle(player);
            Shot.of(ChaosMistPathwayFx.IMPLOSION_BULLET.scale(0.5f)).speed(3).range(SHOT_RANGE).width(0.4)
                    .onEnd((at, hitBlock) -> implode(player, sl, at))
                    .fire(player, sl, from, Spells.aimFrom(player, sl, from, SHOT_RANGE));
            shoot(player, sl);
            return true;
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            return RevolverItem.inOtherHand(player, hand) ? InteractionResult.PASS : super.use(level, player, hand);      // it is for the gun
        }

        /** Out of a revolver (item/revolver): the gun's damage, and this. */
        @Override
        public void landed(ServerPlayer shooter, ServerLevel sl, Vec3 at, LivingEntity target) {
            implode(shooter, sl, at);
        }
    }

    static void implode(LivingEntity shooter, ServerLevel sl, Vec3 at) {
        int ticks = 16;
        ChaosMistPathwayFx.implosion(sl, at, IMPLOSION_RADIUS, ticks);
        for (int t = 0; t < ticks; t += 4) Later.run(sl, t, () -> {
            for (LivingEntity enemy : Spells.enemiesAround(shooter, sl, at, IMPLOSION_RADIUS)) Spells.pull(enemy, at, 0.7, 0.1);
        });
        Later.run(sl, ticks, () -> {
            for (LivingEntity enemy : Spells.enemiesAround(shooter, sl, at, IMPLOSION_RADIUS * 0.6)) Spells.strike(shooter, enemy, IMPLOSION_DAMAGE);
        });
    }

    // =========================
    // Substitute Figurine
    // =========================

    /** A copy of its user steps out and fights with their abilities for 30 seconds. */
    public static final class SubstituteFigurine extends Consumed {
        public SubstituteFigurine(Properties properties) {
            super(properties);
        }

        @Override
        boolean use(ServerPlayer player, ServerLevel sl, ItemStack stack) {
            return copy(player, sl) != null;
        }
    }

    /** The copy: a servant with the user's Pathway, Sequence, health and hands, wearing their face. */
    static Mob copy(ServerPlayer player, ServerLevel sl) {
        Vec3 beside = Spells.freeSpotNear(player, sl, player.position(), Spells.flatLook(player).add(Spells.rightOf(player)), 2);
        Vec3 feet = beside == null ? player.position() : beside;
        Mob body = Marionette.spawnSummon(EntityTypes.HUSK, player, sl, feet, player.getYRot(), FIGURINE_TICKS);
        if (body == null) return null;
        var health = body.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) health.setBaseValue(player.getMaxHealth());
        body.setHealth(player.getMaxHealth());
        var speed = body.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.setBaseValue(0.3);
        if (Beyonders.isBeyonder(player)) BeyonderMobs.make(body, Beyonders.pathwayOf(player), Beyonders.sequenceOf(player));
        body.setSilent(true);
        LivingEntity near = Spells.nearest(Spells.enemiesAround(player, sl, player.position(), 24), player);
        if (near != null) body.setTarget(near);

        // its body is hidden; a likeness of the player walks where it walks
        Mannequin face = new Likeness(sl, body);
        face.setComponent(DataComponents.PROFILE, ResolvableProfile.createResolved(player.getGameProfile()));
        for (var slot : net.minecraft.world.entity.EquipmentSlot.values()) face.setItemSlot(slot, player.getItemBySlot(slot).copy());
        face.setInvulnerable(true);
        face.setNoGravity(true);
        face.noPhysics = true;
        face.snapTo(feet.x, feet.y, feet.z, player.getYRot(), 0);
        sl.addFreshEntity(face);
        follow(sl, body, face);
        ChaosMistPathwayFx.figurine(sl, feet);
        return body;
    }

    /** What is seen of the copy. No ability picks it, and a blow on it lands on the body it walks with. */
    private static final class Likeness extends Mannequin {
        private final Mob body;

        Likeness(ServerLevel sl, Mob body) {
            super(EntityTypes.MANNEQUIN, sl);
            this.body = body;
        }

        @Override
        public boolean shouldBeSaved() {
            return false;
        }

        @Override
        public boolean hurtServer(ServerLevel sl, DamageSource source, float amount) {
            return source.getDirectEntity() instanceof Player && !Spells.isSpellHit(this) && body.hurtServer(sl, source, amount);
        }
    }

    static {
        Spells.addSeparationCheck((caster, other) -> other instanceof Likeness);
        Spells.addUnchoosableCheck((chooser, target) -> target instanceof Likeness);
    }

    private static void follow(ServerLevel sl, Mob body, Mannequin face) {
        if (!body.isAlive() || body.level() != sl || !face.isAlive()) {
            ChaosMistPathwayFx.mist(sl, face.position().add(0, 1, 0), 20, 0.1);
            face.discard();
            return;
        }
        if (body.tickCount % 10 == 0) HiddenBody.hide(body, 20);
        face.setPos(body.getX(), body.getY(), body.getZ());
        face.setYRot(body.getYRot());
        face.setYBodyRot(body.yBodyRot);
        face.setYHeadRot(body.getYHeadRot());
        face.setXRot(body.getXRot());
        if (body.swinging && body.swingTime == 0) face.swing(InteractionHand.MAIN_HAND);
        Later.run(sl, 1, () -> follow(sl, body, face));
    }

    // =========================
    // Counterfeit Exit
    // =========================

    /** Sneak + use remembers a place; use opens a door to it. */
    public static final class CounterfeitExit extends Consumed {
        public CounterfeitExit(Properties properties) {
            super(properties);
        }

        @Override
        boolean use(ServerPlayer player, ServerLevel sl, ItemStack stack) {
            CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
            if (player.isShiftKeyDown()) {
                CustomData.update(DataComponents.CUSTOM_DATA, stack, saved -> {
                    saved.putString("Dimension", sl.dimension().toString());       // as Teleport.levelNamed reads it
                    saved.putDouble("X", player.getX());
                    saved.putDouble("Y", player.getY());
                    saved.putDouble("Z", player.getZ());
                });
                Spells.tell(player, Component.literal("The exit remembers this place."));
                Spells.sound(sl, player.position(), SoundEvents.WOODEN_DOOR_CLOSE, 0.7f, 0.7f);
                return false;                                   // nothing used up
            }
            ServerLevel to = tag.contains("Dimension") ? Teleport.levelNamed(sl.getServer(), tag.getStringOr("Dimension", "")) : null;
            if (to == null) {
                Spells.tell(player, Component.literal("It leads nowhere yet. Sneak and use it where the door should lead."));
                return false;
            }
            Vec3 feet = Spells.freeSpotNear(player, sl, player.position(), Spells.flatLook(player), 2);
            if (feet == null) {
                Spells.tell(player, Component.literal("There is no room for a door here."));
                return false;
            }
            open(sl, feet, player.getYRot() + 180, to, new Vec3(tag.getDoubleOr("X", 0), tag.getDoubleOr("Y", 0), tag.getDoubleOr("Z", 0)));
            return true;
        }
    }

    /** A door that takes anyone who walks into it, friend or enemy, for 30 seconds. Each goes through once. */
    static void open(ServerLevel sl, Vec3 feet, float yaw, ServerLevel to, Vec3 there) {
        ChaosMistPathwayFx.door(sl, feet, yaw, DOOR_TICKS);
        ChaosMistPathwayFx.door(to, there, yaw, DOOR_TICKS);
        Set<UUID> gone = new HashSet<>();
        Later.repeat(sl, 2, DOOR_TICKS, beat -> {
            for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, new AABB(feet, feet).inflate(0.7, 0, 0.7).expandTowards(0, 2, 0),
                    e -> e.isAlive() && !e.isSpectator() && !(e instanceof Mannequin))) {
                if (!gone.add(one.getUUID())) continue;
                ChaosMistPathwayFx.mist(sl, feet.add(0, 1, 0), 12, 0.1);
                if (Teleport.of(one).fallGuard(40).goTo(to, there)) ChaosMistPathwayFx.mist(to, there.add(0, 1, 0), 12, 0.1);
            }
            return true;
        });
    }
}
