package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Phase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/** Spirit Vision: ghosts, how everybody is, their mood, and later what is magical, who hides, and where they will be a second from now. Everything is only on your own screen. */
final class SpiritVision {

    static final int TICKS = 1200, EVERY = 10, AHEAD = 20;
    static final double REACH = 32;
    private static final Until ON = new Until();

    static { Phase.addSeer((viewer, phased) -> isOn(viewer)); }

    private SpiritVision() {}

    static boolean isOn(LivingEntity who) { return ON.is(who); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        if (isOn(player)) {
            ON.end(player.getUUID());
            player.sendOverlayMessage(Component.literal("You see what everybody sees"));
            return AbilityWheel.Result.FREE;
        }
        ON.set(player, FoolPathway.sequenceOf(player) <= 4 ? 1_000_000_000 : FoolPathway.grownTime(player, 9, TICKS));
        FateFx.spiritVision(Eyes.all(sl), player);
        return AbilityWheel.Result.DONE;
    }

    static void tick(ServerPlayer you, ServerLevel sl, long time) {
        if (time % EVERY != 0 || !isOn(you)) return;
        int sequence = FoolPathway.sequenceOf(you);
        double reach = FoolPathway.grownReach(you, 9, REACH);
        for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, you.getBoundingBox().inflate(reach), one -> one != you && one.isAlive())) {
            if (Information.blocked(you, one)) continue;
            boolean hides = one.isInvisible() || Phase.isPhased(one);
            if (hides && sequence > 5 && !Phase.isPhased(one)) continue;
            FateFx.aura(you, one, one.isInvertedHealAndHarm() ? FateFx.Aura.DEAD : FateFx.Aura.of(one.getHealth() / one.getMaxHealth()), EVERY + 4, FoolPathway.tag("aura", one));
            FateFx.mood(you, one, mood(one), EVERY + 4, FoolPathway.tag("mood", one));
            if (sequence <= 5 && hides) EntitySight.show(you, one, EVERY + 4);
            if (sequence <= 2 && one.getDeltaMovement().horizontalDistanceSqr() > .001) FateFx.momentAhead(you, one, one.position().add(ahead(one)), one.getYRot(), EVERY);
        }
        if (sequence <= 7 && time % (4 * EVERY) == 0) magical(you, sl);
        if (sl.getMaxLocalRawBrightness(you.blockPosition()) <= 1) FateFx.spiritGround(Eyes.only(you), Spells.groundAt(you, sl, you.position().add(Spells.flatLook(you))), 1, EVERY + 2, "fool_step");
    }

    /** Where they will be a second from now, as they are walking. */
    static Vec3 ahead(LivingEntity one) {
        Vec3 way = one.getDeltaMovement().multiply(1, 0, 1).scale(AHEAD);
        return one instanceof Mob mob && mob.isNoAi() ? Vec3.ZERO : way;
    }

    static FateFx.Mood mood(LivingEntity one) {
        if (Fear.isAfraid(one) || one instanceof Animal && one.getLastHurtByMob() != null) return FateFx.Mood.AFRAID;
        return one instanceof Mob mob && mob.getTarget() != null || one instanceof Player && one.getLastHurtMob() != null && one.tickCount - one.getLastHurtMobTimestamp() < 200 ? FateFx.Mood.ANGRY : FateFx.Mood.CALM;
    }

    /** Enchanted things and sealed artifacts, on the ground and through the lid of a chest. */
    private static void magical(ServerPlayer you, ServerLevel sl) {
        for (ItemEntity item : sl.getEntitiesOfClass(ItemEntity.class, you.getBoundingBox().inflate(16), item -> isMagical(item.getItem()))) FateFx.rodFound(you, item.position().add(0, .2, 0), .4f, 4 * EVERY + 4, FoolPathway.tag("magic", item));
        for (BlockPos at : BlockPos.betweenClosed(you.blockPosition().offset(-8, -4, -8), you.blockPosition().offset(8, 4, 8)))
            if (sl.getBlockEntity(at) instanceof Container chest && holdsMagic(chest)) FateFx.rodFound(you, Vec3.atCenterOf(at), .9f, 4 * EVERY + 4, "fool_magic_" + at.asLong());
    }

    static boolean holdsMagic(Container chest) {
        for (int i = 0; i < chest.getContainerSize(); i++) if (isMagical(chest.getItem(i))) return true;
        return false;
    }

    /** Whatever is enchanted, brewed, or comes out of a stranger world than this one. */
    static boolean isMagical(ItemStack stack) {
        if (stack.isEmpty()) return false;
        return stack.hasFoil() || stack.isEnchanted() || stack.has(DataComponents.POTION_CONTENTS) || CircleOfInevitability.MOD_ID.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace());
    }

    static void forget(UUID who) { ON.end(who); }

    static void stops() { ON.clear(); }
}
