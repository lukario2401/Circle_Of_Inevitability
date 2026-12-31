package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

/**
 * Likeness: a mob that everyone sees as a player. The mob's own body is hidden, and a likeness of the player (skin, armour,
 * what they hold, their name) walks where it walks, looks where it looks and swings when it swings. For a double, an avatar,
 * a clone, someone who wears another's face.
 *
 *   LivingEntity face = Likeness.wear(mob, player);     // from now on; null if it could not be placed. Again: the new face replaces the old
 *   Likeness.faceOf(mob)                                // the likeness it wears now, or null
 *   Likeness.bodyOf(entity)                             // the mob behind a likeness, or null when this is none
 *   Likeness.addListener((mob, player) -> ...)         // once: somebody is being copied
 *   Likeness.takeOff(mob)                               // its own body is seen again
 *
 * The likeness is only a look (a vanilla Mannequin): no ability picks it or counts it as an enemy, arrows pass it by, and a
 * player's blow at it lands on the mob, enchantments and all. What it holds and wears is a copy that cannot be taken and has no
 * effect: give the mob its own health, armour and damage. It goes when the mob dies, vanishes or leaves the dimension. Not
 * saved: after a restart the mob, if it is saved, is seen as what it is.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class Likeness {

    /** How often the mob's own body is hidden again, and for how long (ticks). */
    private static final int HIDE_EVERY = 10, HIDE_TICKS = 30;
    /** On the mob: the id of the face it wears. */
    private static final String FACE = "circle_of_inevitability_likeness";

    static {
        Spells.addSeparationCheck((caster, other) -> other instanceof Face);
        Spells.addUnchoosableCheck((chooser, target) -> target instanceof Face);
        Support.addBlocker((provider, receiver) -> receiver instanceof Face);
    }

    private Likeness() {}

    // =========================
    // API
    // =========================

    private static final java.util.List<java.util.function.BiConsumer<Mob, ServerPlayer>> WORN = new java.util.concurrent.CopyOnWriteArrayList<>();

    /** Once, in a static block: hears that a mob begins to look like a player: (mob, whose face it is). */
    public static void addListener(java.util.function.BiConsumer<Mob, ServerPlayer> listener) { WORN.add(listener); }

    /** From now on everyone sees this player where the mob is. */
    public static @Nullable LivingEntity wear(Mob mob, ServerPlayer player) {
        if (!mob.isAlive() || !(mob.level() instanceof ServerLevel sl)) return null;
        takeOff(mob);
        Face face = new Face(sl, mob, player);
        face.follow();
        if (!sl.addFreshEntity(face)) return null;
        mob.getPersistentData().putInt(FACE, face.getId());
        HiddenBody.hide(mob, HIDE_TICKS);
        for (var listener : WORN) listener.accept(mob, player);
        return face;
    }

    public static @Nullable LivingEntity faceOf(@Nullable Entity mob) {
        if (mob == null || !mob.getPersistentData().contains(FACE)) return null;
        return mob.level().getEntity(mob.getPersistentData().getIntOr(FACE, -1)) instanceof Face face && face.body == mob ? face : null;
    }

    public static @Nullable Mob bodyOf(@Nullable Entity entity) {
        return entity instanceof Face face ? face.body : null;
    }

    public static void takeOff(Mob mob) {
        LivingEntity face = faceOf(mob);
        mob.getPersistentData().remove(FACE);
        if (face == null) return;
        face.discard();
        HiddenBody.show(mob);
    }

    // =========================
    // The likeness
    // =========================

    private static final class Face extends Mannequin {
        final Mob body;
        private int hurt;                                                       // the body's red flash, a tick ago

        Face(ServerLevel sl, Mob body, ServerPlayer player) {
            super(EntityTypes.MANNEQUIN, sl);
            this.body = body;
            CompoundTag plain = new CompoundTag();
            plain.putBoolean("hide_description", true);                         // no "NPC" under its name
            readAdditionalSaveData(TagValueInput.create(ProblemReporter.DISCARDING, sl.registryAccess(), plain));
            setComponent(DataComponents.PROFILE, ResolvableProfile.createResolved(player.getGameProfile()));
            getEntityData().set(DATA_PLAYER_MODE_CUSTOMISATION, player.getEntityData().get(DATA_PLAYER_MODE_CUSTOMISATION));
            setMainArm(player.getMainArm());
            setCustomName(player.getName());
            for (EquipmentSlot slot : EquipmentSlot.values()) setItemSlot(slot, player.getItemBySlot(slot).copy());
            setInvulnerable(true);
            setNoGravity(true);
            noPhysics = true;
        }

        void follow() {
            snapTo(body.getX(), body.getY(), body.getZ(), body.getYRot(), body.getXRot());
            setYBodyRot(body.yBodyRot);
            setYHeadRot(body.getYHeadRot());
        }

        @Override public void tick() {
            if (!body.isAlive() || body.level() != level()) {
                discard();
                return;
            }
            super.tick();
            follow();
            if (tickCount % HIDE_EVERY == 0) HiddenBody.hide(body, HIDE_TICKS);
            if (body.swinging && body.swingTime == 0) swing(InteractionHand.MAIN_HAND);
            if (body.hurtTime > hurt) level().broadcastDamageEvent(this, damageSources().generic());
            hurt = body.hurtTime;
        }

        @Override public boolean hurtServer(ServerLevel sl, DamageSource source, float amount) {
            return false;                                                       // the body is where it stands: that is what is hurt
        }

        @Override public boolean shouldBeSaved() { return false; }
        @Override public boolean canBeHitByProjectile() { return false; }
        @Override public boolean isPushable() { return false; }
        @Override public void push(double x, double y, double z) {}
        @Override protected void pushEntities() {}
    }

    /** A player struck what they see: the blow lands on the body behind it. */
    @SubscribeEvent
    public static boolean onLikenessStruck(AttackEntityEvent event) {
        if (!(event.getTarget() instanceof Face face) || event.getEntity().level().isClientSide()) return false;
        if (face.body.isAlive()) event.getEntity().attack(face.body);
        return true;
    }
}
