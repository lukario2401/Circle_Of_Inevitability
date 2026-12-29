package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * LateImage: everybody sees and hears a player where they were a while ago. Their own body is hidden (they see it as always), and a picture of
 * them walks where they walked. Blows and shots go for the picture: they do nothing to the player as long as the two are more than two
 * blocks apart. Whoever stands still is caught up by their own picture.
 *
 *   LateImage.show(player, 40, 900)      // two seconds behind, for 45 seconds
 *   LateImage.isShown(player)   LateImage.end(player)
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class LateImage {

    private static final double APART = 2;
    private static final Map<UUID, Picture> SHOWN = new HashMap<>();

    static {
        Spells.addSeparationCheck((caster, other) -> other instanceof Picture);
        Spells.addUnchoosableCheck((chooser, target) -> target instanceof Picture);
    }

    private LateImage() {}

    public static void show(ServerPlayer player, int behind, int ticks) {
        end(player);
        if (!(player.level() instanceof ServerLevel sl)) return;
        Picture picture = new Picture(sl, player, behind, sl.getGameTime() + ticks);
        picture.follow();
        if (sl.addFreshEntity(picture)) SHOWN.put(player.getUUID(), picture);
    }

    public static boolean isShown(LivingEntity player) { return picture(player) != null; }

    public static @Nullable LivingEntity picture(LivingEntity player) {
        Picture one = SHOWN.isEmpty() ? null : SHOWN.get(player.getUUID());
        return one == null || one.isRemoved() ? null : one;
    }

    public static void end(LivingEntity player) {
        Picture one = SHOWN.remove(player.getUUID());
        if (one == null) return;
        one.discard();
        HiddenBody.show(player);
    }

    private static final class Picture extends Mannequin {
        final ServerPlayer player;
        final int behind;
        final long until;

        Picture(ServerLevel sl, ServerPlayer player, int behind, long until) {
            super(EntityTypes.MANNEQUIN, sl);
            this.player = player;
            this.behind = behind;
            this.until = until;
            CompoundTag plain = new CompoundTag();
            plain.putBoolean("hide_description", true);
            readAdditionalSaveData(TagValueInput.create(ProblemReporter.DISCARDING, sl.registryAccess(), plain));
            setComponent(DataComponents.PROFILE, ResolvableProfile.createResolved(player.getGameProfile()));
            getEntityData().set(DATA_PLAYER_MODE_CUSTOMISATION, player.getEntityData().get(DATA_PLAYER_MODE_CUSTOMISATION));
            setMainArm(player.getMainArm());
            setCustomName(player.getName());
            setNoGravity(true);
            noPhysics = true;
        }

        void follow() {
            History.Moment then = History.asFarAs(player, behind);
            if (then == null) snapTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
            else snapTo(then.position().x, then.position().y, then.position().z, then.yRot(), then.xRot());
            setYBodyRot(getYRot());
            setYHeadRot(getYRot());
            for (EquipmentSlot slot : EquipmentSlot.values()) if (!net.minecraft.world.item.ItemStack.matches(getItemBySlot(slot), player.getItemBySlot(slot))) setItemSlot(slot, player.getItemBySlot(slot).copy());
        }

        @Override public void tick() {
            if (!player.isAlive() || player.isRemoved() || player.level() != level() || level().getGameTime() >= until || SHOWN.get(player.getUUID()) != this) {
                if (SHOWN.get(player.getUUID()) == this) end(player);
                discard();
                return;
            }
            super.tick();
            follow();
            if (tickCount % 10 == 1) HiddenBody.hide(player, 30);
        }

        @Override public boolean hurtServer(ServerLevel sl, DamageSource source, float amount) { return false; }
        @Override public boolean shouldBeSaved() { return false; }
        /** They see themselves as always: a picture of them where they stand would only be in their own way. */
        @Override public boolean broadcastToPlayer(ServerPlayer watcher) { return watcher != player; }
        @Override public boolean canBeHitByProjectile() { return false; }
        @Override public boolean isPushable() { return false; }
        @Override public void push(double x, double y, double z) {}
        @Override protected void pushEntities() {}
    }

    /** A blow or a shot goes for what is seen, and that is somewhere else. */
    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onLateImageAttacked(LivingAttackEvent event) {
        LivingEntity picture = event.getEntity().level().isClientSide() ? null : picture(event.getEntity());
        Entity by = event.getSource().getDirectEntity();
        return picture != null && by != null && event.getSource().getEntity() != event.getEntity() && !Spells.isSpellHit(event.getEntity()) && picture.position().distanceTo(event.getEntity().position()) > APART;
    }
}
