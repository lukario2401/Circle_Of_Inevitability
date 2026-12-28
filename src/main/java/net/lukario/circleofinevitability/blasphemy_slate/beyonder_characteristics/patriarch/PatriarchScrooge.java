package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.lukario.circleofinevitability.combat.MobLoot;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.status.Disarm;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Key 1, Scrooge (Sequence 9): throw something away, and somebody runs after it. */
final class PatriarchScrooge {

    static final double THROW = 16, FIND = 128, TAKE_BACK = 24;
    private static final String PAID = "patriarch_paid_loot";
    static final Map<UUID, Long> FIST = new HashMap<>();

    private PatriarchScrooge() {}

    static AbilityWheel.Result tossACoin(ServerPlayer player, ServerLevel sl) {
        ItemStack held = player.getOffhandItem();
        int worth = Bait.value(held);
        ItemStack thrown = worth > 0 ? held.copyWithCount(1) : ItemStack.EMPTY;
        toss(player, sl, Desire.GREED, thrown, worth > 0 ? worth : 35);
        if (!thrown.isEmpty()) {
            if (!player.getAbilities().instabuild) held.shrink(1);
        }
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result tableScraps(ServerPlayer player, ServerLevel sl) {
        ItemStack held = player.getOffhandItem();
        boolean food = held.has(DataComponents.FOOD);
        toss(player, sl, Desire.GLUTTONY, food ? held.copyWithCount(1) : ItemStack.EMPTY, 35);
        if (food && !player.getAbilities().instabuild) held.shrink(1);
        return AbilityWheel.Result.DONE;
    }

    private static void toss(ServerPlayer player, ServerLevel sl, Desire desire, ItemStack stack, int craving) {
        Vec3 spot = Spells.aimGround(player, sl, THROW);
        Bait.throwOut(player, sl, desire, stack, spot);
        player.swing(InteractionHand.MAIN_HAND, true);
        LivingEntity nearest = Spells.nearest(Spells.enemiesAround(player, sl, spot, 12).stream()
                .filter(one -> Craving.canWant(player, one, desire)).toList(), spot);
        if (nearest != null) Craving.add(player, nearest, desire, craving, Patriarch.SCROOGE);
    }

    static AbilityWheel.Result thatIsMine(ServerPlayer player, ServerLevel sl) {
        LivingEntity carrier = Spells.aimEnemy(player, sl, TAKE_BACK);
        if (carrier != null && (Debts.owes(carrier, player.getUUID()) || carrier instanceof ServerPlayer && hasLost(player, carrier, sl))) {
            if (carrier instanceof ServerPlayer other && PatriarchScrooge.holdsTight(other)) return Patriarch.refuse(player, "A tight fist. It gives nothing away.");
            takeBack(player, carrier, sl);
            return AbilityWheel.Result.DONE;
        }
        List<Vec3> found = whereIsIt(player, sl);
        if (found.isEmpty()) return Patriarch.refuse(player, "Nothing of yours is out there.");
        for (Vec3 at : found)
            ParticleShapes.modelFor(player, PatriarchModels.of("glint").glow().seeThrough().lifetime(200).fade(4, 10), at, 0f, 0f, 0f);
        Spells.tell(player, Component.literal(found.size() + " of yours."));
        Spells.sound(sl, player.position(), net.lukario.circleofinevitability.sounds.ModSounds.patriarch("coin"), 1f, 1.8f);
        return AbilityWheel.Result.DONE;
    }

    private static boolean hasLost(ServerPlayer owner, LivingEntity holder, ServerLevel sl) {
        return Debts.of(owner.getUUID(), sl).stream().anyMatch(one -> one.holder.equals(holder.getUUID()) && !one.stack.isEmpty());
    }

    private static List<Vec3> whereIsIt(ServerPlayer player, ServerLevel sl) {
        Set<Vec3> found = new LinkedHashSet<>();
        for (Debts.Lost lost : Debts.of(player.getUUID(), sl)) {
            if (lost.holder.equals(player.getUUID())) continue;
            Entity holder = sl.getEntity(lost.holder);
            if (holder == null || holder.distanceToSqr(player) > FIND * FIND) continue;
            if (holder instanceof LivingEntity living && !Debts.owes(living, player.getUUID()) && !(living instanceof ServerPlayer)) continue;
            found.add(holder.position().add(0, holder.getBbHeight() / 2, 0));
        }
        return new ArrayList<>(found);
    }

    /** It flies back into your hand with interest: 6 damage and one thing they had on them. */
    private static void takeBack(ServerPlayer player, LivingEntity carrier, ServerLevel sl) {
        List<ItemStack> back = new ArrayList<>(Debts.collect(carrier, player.getUUID(), sl));
        if (carrier instanceof ServerPlayer other) {
            for (Debts.Lost lost : Debts.of(player.getUUID(), sl)) {
                if (!lost.holder.equals(other.getUUID()) || lost.stack.isEmpty()) continue;
                for (ItemStack slot : other.getInventory().getNonEquipmentItems()) {
                    if (!ItemStack.isSameItemSameComponents(slot, lost.stack)) continue;
                    back.add(slot.split(lost.stack.getCount()));
                    break;
                }
            }
        }
        Debts.of(player.getUUID(), sl).removeIf(lost -> lost.holder.equals(carrier.getUUID()));
        // a player who only picked up your coin loses nothing of their own
        ItemStack interest = carrier instanceof ServerPlayer && back.isEmpty() ? ItemStack.EMPTY : interest(player, carrier, sl);
        if (!interest.isEmpty()) back.add(interest);
        for (ItemStack stack : back) {
            PatriarchFx.at(sl, "coin", carrier.position().add(0, carrier.getBbHeight() * 0.6, 0), player.getYRot(), 10);
            if (!player.getInventory().add(stack) || !stack.isEmpty()) player.drop(stack, false);
        }
        Spells.strike(player, carrier, 6f * Patriarch.growth(player, Patriarch.SCROOGE));
        OwnDesire.feed(player, Patriarch.SCROOGE, 20);
        Spells.sound(sl, player.position(), net.lukario.circleofinevitability.sounds.ModSounds.patriarch("coin"), 1f, 0.8f);
    }

    private static ItemStack interest(ServerPlayer player, LivingEntity carrier, ServerLevel sl) {
        if (carrier instanceof ServerPlayer other) {
            List<ItemStack> slots = other.getInventory().getNonEquipmentItems().stream().filter(stack -> !stack.isEmpty()).toList();
            return slots.isEmpty() ? ItemStack.EMPTY : slots.get(sl.getRandom().nextInt(slots.size())).split(1);
        }
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack held = carrier.getItemInHand(hand);
            if (held.isEmpty()) continue;
            carrier.setItemInHand(hand, ItemStack.EMPTY);
            return held;
        }
        return carrier instanceof Mob mob ? MobLoot.one(mob, sl, player) : ItemStack.EMPTY;
    }

    static AbilityWheel.Result payUp(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, 4);
        if (target == null) return Patriarch.refuse(player, "Nobody is within reach.");
        boolean owes = Debts.owes(target, player.getUUID());
        player.swing(InteractionHand.MAIN_HAND, true);
        Spells.strike(player, target, (owes ? 10f : 5f) * Patriarch.growth(player, Patriarch.SCROOGE));
        PatriarchFx.on(sl, "coin", target, 0.6, 10);
        if (owes && target instanceof Mob mob && !mob.getPersistentData().getBooleanOr(PAID, false)) {
            ItemStack piece = MobLoot.one(mob, sl, player);
            if (!piece.isEmpty()) {
                mob.getPersistentData().putBoolean(PAID, true);
                sl.addFreshEntity(new ItemEntity(sl, mob.getX(), mob.getY() + 0.8, mob.getZ(), piece));
            }
        }
        Spells.sound(sl, target.position(), SoundEvents.PLAYER_ATTACK_STRONG, 1f, 1f);
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result tightFist(ServerPlayer player, ServerLevel sl) {
        FIST.put(player.getUUID(), sl.getGameTime() + 80);
        Disarm.lift(player);
        PatriarchFx.on(sl, "tight_fist", player, 0, 80);
        Spells.sound(sl, player.position(), SoundEvents.ARMOR_EQUIP_CHAIN.value(), 1f, 0.7f);
        return AbilityWheel.Result.DONE;
    }

    static boolean holdsTight(LivingEntity one) {
        Long until = FIST.get(one.getUUID());
        return until != null && until > one.level().getGameTime();
    }
}
