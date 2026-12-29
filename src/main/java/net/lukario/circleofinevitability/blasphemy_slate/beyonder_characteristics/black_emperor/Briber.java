package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.PassedOn;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ItemWorth;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Key 3, Briber (Sequence 7): throw what is in your other hand. It cannot be refused, because nobody ever asked whether they accept. */
final class Briber {

    static final double THROWS = 24, NEAR_ENOUGH = 3, HAND_TO_HAND = 6, STANDS_IN_WITHIN = 16;
    static final int FLIES = 8, WORTHLESS = 160, WORTH_SOMETHING = 300, PRECIOUS = 600, WASHES = 200, OUTBID_TICKS = 160;
    /** From here on a gift is worth something, and from here on it is precious (ItemWorth: a loaf 3, an emerald 6.5, a diamond 18.5). */
    static final double SOMETHING = 3, MUCH = 15;
    private static final String GIFTS = "black_emperor_gifts", LAST = "black_emperor_last_bribe";

    /** You, until when others take your blows. */
    private static final Map<UUID, Long> WASHING = new HashMap<>();
    /** Who has taken one already since their last gift: "<you>|<them>". */
    private static final Set<String> TOOK_ONE = new HashSet<>();
    /** Bought in turn: "<you>|<them>" until when you hold back against them. */
    private static final Map<String, Long> OUTBID = new HashMap<>();

    private Briber() {}

    // ---------- the gift ----------

    static Bribes.Kind last(Player player) {
        String id = player.getPersistentData().getStringOr(LAST, "");
        for (Bribes.Kind kind : Bribes.KINDS) if (kind.id().equals(id)) return kind;
        return Bribes.KINDS.getFirst();
    }

    static AbilityWheel.Result give(ServerPlayer player, ServerLevel sl, Bribes.Kind kind) {
        LivingEntity target = receiver(player, sl);
        if (target == null) return BlackEmperorPathway.refuse(player, "There is nobody to give it to.");
        player.getPersistentData().putString(LAST, kind.id());
        ItemStack gift = offer(player);
        boolean quakes = Magnify.take(player, "a gift");
        thrown(player, sl, player.getEyePosition().add(0, -.3, 0), target, gift, () -> {
            lands(player, sl, target, kind, gift, 1, true);
            if (quakes) Magnify.quake(player, sl, target, kind, gift);
        });
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result everyoneHasAPrice(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = receiver(player, sl);
        if (target == null) return BlackEmperorPathway.refuse(player, "There is nobody to give it to.");
        Bribes.Kind kind = last(player);
        ItemStack gift = offer(player);
        thrown(player, sl, player.getEyePosition().add(0, -.3, 0), target, gift, () -> {
            List<LivingEntity> hands = Spells.enemiesAround(player, sl, target.position(), HAND_TO_HAND).stream().filter(one -> one != target).toList();
            lands(player, sl, target, kind, gift, .5, hands.isEmpty());
            BlackEmperorFx.on(sl, BlackEmperorFx.run("price_tag", 24), target, .5, player);
            for (int i = 0; i < hands.size(); i++) {
                LivingEntity one = hands.get(i);
                boolean keeps = i == hands.size() - 1;                          // it stays with the last
                Later.run(sl, 3 * (i + 1), () -> {
                    lands(player, sl, one, kind, gift, .5, keeps);
                    BlackEmperorFx.on(sl, BlackEmperorFx.run("price_tag", 24), one, .5, player);
                });
            }
        });
        return AbilityWheel.Result.DONE;
    }

    /** Whoever you look at, or whoever stands within 3 blocks of where it comes down. */
    private static @Nullable LivingEntity receiver(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, THROWS);
        if (target != null) return target;
        Vec3 spot = Spells.aimPoint(player, sl, THROWS);
        return Spells.nearest(Spells.enemiesAround(player, sl, spot, NEAR_ENOUGH).stream().filter(one -> Spells.canBeChosen(player, one)).toList(), spot);
    }

    /** One of what is in the other hand. Nothing, or something nobody may be paid with: a symbol is thrown instead (an empty stack). */
    private static ItemStack offer(ServerPlayer player) {
        ItemStack held = player.getOffhandItem();
        if (!ItemWorth.tradeable(held)) return ItemStack.EMPTY;
        ItemStack gift = held.copyWithCount(1);
        if (!player.getAbilities().instabuild) held.shrink(1);
        return gift;
    }

    private static void thrown(ServerPlayer player, ServerLevel sl, Vec3 from, LivingEntity target, ItemStack gift, Runnable arrives) {
        player.swing(InteractionHand.OFF_HAND, true);
        Spells.sound(sl, from, SoundEvents.SNOWBALL_THROW, .7f, .8f);
        String tag = "black_emperor_gift_" + player.getId() + "_" + sl.getGameTime();
        ParticleShapes.model(sl, BlackEmperorModels.of(picture(gift, sl)).glow().lifetime(FLIES + 3).fade(0, 2).tag(tag), from, player.getYRot(), 0f, 0f);
        Later.times(sl, 1, 1, FLIES, i -> {
            double way = (i + 1.0) / FLIES;
            Vec3 at = from.lerp(target.getBoundingBox().getCenter(), way).add(0, Math.sin(way * Math.PI) * 1.2, 0);
            ParticleShapes.moveModel(sl, tag, at, player.getYRot() + 40 * i, 0f, 0f);
        });
        Later.run(sl, FLIES + 1, () -> {
            if (target.isAlive() && target.level() == sl && Spells.casterStillHere(player, sl)) arrives.run();
            else drop(sl, target.position(), gift);
        });
    }

    private static String picture(ItemStack gift, ServerLevel sl) {
        if (gift.isEmpty()) return List.of("gift_flower", "gift_grass", "gift_compliment").get(sl.getRandom().nextInt(3));
        if (gift.is(ItemTags.BEE_FOOD)) return "gift_flower";
        if (gift.is(Items.SHORT_GRASS) || gift.is(Items.TALL_GRASS) || gift.is(Items.FERN)) return "gift_grass";
        return gift.is(ItemTags.BEACON_PAYMENT_ITEMS) || gift.is(ItemTags.PIGLIN_LOVED) ? "gift_coin" : "gift_box";
    }

    /** How long a bribe holds with this one for this gift. */
    static int holds(LivingEntity target, ItemStack gift) {
        double worth = ItemWorth.perItem(gift);
        int ticks = worth >= MUCH || Wishes.isGrantedBy(target, gift) ? PRECIOUS 
                : worth >= SOMETHING || gift.is(ItemTags.BEACON_PAYMENT_ITEMS) ? WORTH_SOMETHING : WORTHLESS;
        return target instanceof Player ? ticks / 3 : Spells.isBoss(target) ? ticks / 2 : ticks;
    }

    /** It has arrived: they are bought. */
    static void lands(ServerPlayer player, ServerLevel sl, LivingEntity target, Bribes.Kind kind, ItemStack gift, double share, boolean keeps) {
        if (!target.isAlive() || target.level() != sl) {
            if (keeps) drop(sl, target.position(), gift);
            return;
        }
        if (keeps && !gift.isEmpty()) {
            if (target instanceof Player) drop(sl, target.position().add(Spells.flatLook(target).scale(.8)), gift);
            else carries(target, gift, sl);
        }
        BlackEmperorFx.at(sl, BlackEmperorFx.run("gift_lands", 14), target.position().add(0, .05, 0), 0);
        BlackEmperorFx.on(sl, BlackEmperorFx.still("open_palm", 0, 16), target, -target.getBbHeight() * .4, player);
        if (BlackEmperorModels.entry(kind.id()) != null) BlackEmperorFx.on(sl, BlackEmperorFx.run(kind.id(), 24), target, .6, player);
        BlackEmperorSounds.play(sl, target.position(), BlackEmperorSounds.COIN, .9f, 1f);
        int ticks = (int) Math.round(holds(target, gift) * share) * (BlackEmperorPassives.isGreedy(target, player) ? 2 : 1);
        Bribes.take(player, target, kind, ticks, ItemWorth.perItem(gift), sl);
        TOOK_ONE.remove(player.getUUID() + "|" + target.getUUID());
        DisorderMeter.seed(player, target);
        player.sendOverlayMessage(Component.literal(target.getName().getString() + ": " + kind.name() + ", " + ticks / 20 + " seconds."));
    }

    // ---------- where the gift goes ----------

    private static void drop(ServerLevel sl, Vec3 at, ItemStack gift) {
        if (gift.isEmpty()) return;
        ItemEntity item = new ItemEntity(sl, at.x, at.y + .2, at.z, gift.copy(), 0, 0, 0);
        item.setDefaultPickUpDelay();
        sl.addFreshEntity(item);
    }

    private static void carries(LivingEntity target, ItemStack gift, ServerLevel sl) {
        ListTag gifts = target.getPersistentData().getListOrEmpty(GIFTS);
        CompoundTag tag = new CompoundTag();
        tag.store("item", ItemStack.CODEC, sl.registryAccess().createSerializationContext(NbtOps.INSTANCE), gift);
        gifts.add(tag);
        target.getPersistentData().put(GIFTS, gifts);
    }

    /** It dies, and what it was given lies there. */
    static void dies(LivingEntity dead, ServerLevel sl) {
        if (!dead.getPersistentData().contains(GIFTS)) return;
        ListTag gifts = dead.getPersistentData().getListOrEmpty(GIFTS);
        dead.getPersistentData().remove(GIFTS);
        for (int i = 0; i < gifts.size(); i++)
            gifts.getCompoundOrEmpty(i).read("item", ItemStack.CODEC, sl.registryAccess().createSerializationContext(NbtOps.INSTANCE)).ifPresent(gift -> drop(sl, dead.position(), gift));
    }

    // ---------- One Hand Washes the Other ----------

    static AbilityWheel.Result oneHandWashesTheOther(ServerPlayer player, ServerLevel sl) {
        if (Bribes.boughtBy(player, sl, STANDS_IN_WITHIN).stream().noneMatch(one -> !TOOK_ONE.contains(player.getUUID() + "|" + one.getUUID())))
            return BlackEmperorPathway.refuse(player, "Nobody near owes you anything.");
        WASHING.put(player.getUUID(), sl.getGameTime() + WASHES);
        BlackEmperorFx.on(sl, BlackEmperorFx.run("hand_washes_hand", 30), player, .5, null);
        BlackEmperorSounds.play(sl, player.position(), BlackEmperorSounds.COIN, 1f, .8f);
        return AbilityWheel.Result.DONE;
    }

    /** Somebody you have bought takes this blow for you. True: it does not reach you. */
    static boolean washes(LivingEntity you, LivingEntity attacker, DamageSource source, float amount, ServerLevel sl) {
        if (WASHING.isEmpty() || WASHING.getOrDefault(you.getUUID(), 0L) <= sl.getGameTime() || PassedOn.now() || amount <= 0) return false;
        LivingEntity one = null;
        for (LivingEntity bought : Bribes.boughtBy(you, sl, STANDS_IN_WITHIN)) {
            if (TOOK_ONE.contains(you.getUUID() + "|" + bought.getUUID())) continue;
            one = bought;
            if (bought != attacker) break;                                       // the attacker only when there is nobody else
        }
        if (one == null) return false;
        TOOK_ONE.add(you.getUUID() + "|" + one.getUUID());
        LivingEntity stands = one;
        BlackEmperorFx.on(sl, BlackEmperorFx.run("hand_washes_hand", 16), stands, .5, you);
        PassedOn.run(() -> Misfires.quietly(() -> {
            stands.invulnerableTime = 0;
            stands.hurt(source, amount);
        }));
        return true;
    }

    // ---------- Outbid ----------

    /** A player bought by you has thrown something down: worth more than your gift, and at your feet, it turns the bribe around. */
    static void tossed(ServerPlayer them, ItemEntity item, ServerLevel sl) {
        List<Bribes.Bribe> bribes = Bribes.on(them);
        if (bribes.isEmpty()) return;
        double worth = ItemWorth.worth(item.getItem());
        Later.run(sl, 15, () -> {
            for (Bribes.Bribe one : bribes) {
                LivingEntity you = one.by;
                double near = you instanceof ServerPlayer ? 3 : 6;                  // a Beyonder mob does not stand still for it
                if (you.level() != sl || item.level() != sl || item.position().distanceToSqr(you.position()) > near * near
                        || worth <= Bribes.worth(them, you) || !Bribes.endAll(them, you, sl)) continue;
                OUTBID.put(you.getUUID() + "|" + them.getUUID(), sl.getGameTime() + OUTBID_TICKS);
                ModelFx heap = BlackEmperorFx.run("outbid", 40);
                BlackEmperorFx.at(sl, heap, you.position(), them.getYRot());
                Spells.sound(sl, you.position(), SoundEvents.PLAYER_LEVELUP, 1f, .6f);
                if (you instanceof ServerPlayer player) player.sendOverlayMessage(Component.literal(them.getName().getString() + " has outbid you."));
                else item.discard();                                                // it keeps what you threw
                them.sendOverlayMessage(Component.literal("You have outbid them."));
            }
        });
    }

    /** What is left of your blows on somebody who has outbid you. */
    static float holdsBack(LivingEntity you, LivingEntity them) {
        return !OUTBID.isEmpty() && OUTBID.getOrDefault(you.getUUID() + "|" + them.getUUID(), 0L) > you.level().getGameTime() ? .65f : 1;
    }

    // ---------- keeping house ----------

    static void sweep(long now) {
        WASHING.values().removeIf(until -> until <= now);
        OUTBID.values().removeIf(until -> until <= now);
        TOOK_ONE.removeIf(pair -> TOOK_ONE.size() > 500);
    }

    static void stops() {
        WASHING.clear();
        TOOK_ONE.clear();
        OUTBID.clear();
    }
}
