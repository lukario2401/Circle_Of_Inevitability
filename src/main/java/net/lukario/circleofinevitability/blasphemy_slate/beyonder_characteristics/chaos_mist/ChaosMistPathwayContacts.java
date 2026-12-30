package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.LowSequenceCosts;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SequenceCommands;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.BeyonderCharacteristicItem;
import net.lukario.circleofinevitability.item.ModItems;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Valuables;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.GrayLedger;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.tags.StructureTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Contacts (key 1 of the Chaos Mist Pathway): order goods through people who know people. The price is paid up front in
 * coins (chaos_mist's Valuables: an emerald or a gold ingot is 1, a diamond 3), and a courier brings the goods after a
 * wait, wherever the buyer is by then. Orders are kept with the player through death, relogs and restarts.
 *
 * To sell something new: one line in GOODS. key, icon (textures/gui/truth), name, Sequence, coins, wait in ticks, what
 * the buyer reads, and what the parcel holds. A maker that returns nothing gives the price back.
 */
public final class ChaosMistPathwayContacts {

    static final int COST = LowSequenceCosts.SEQ9_NORMAL;
    /** How many orders may be on their way at once. */
    static final int MOST = 5;
    private static final int MINUTE = 1200;
    /** A Merchant's order of Overseer goods: a long wait, a small chance, the price back when it fails. */
    static final int GAMBLE_WAIT = 60 * MINUTE;
    static final float GAMBLE_CHANCE = 0.25f;
    static final int GAMBLE_SEQUENCE = 8;
    /** A courier who finds nobody (they died, left or went far away while the parcel was being set down) comes again after this. */
    static final int COMES_AGAIN = 100;
    private static final double PARCEL_REACH = 24;

    @FunctionalInterface
    public interface Maker {
        List<ItemStack> make(ServerPlayer buyer, ServerLevel sl);
    }

    public record Good(String key, String icon, String name, int sequence, int price, int delay, String description, Maker maker) {}

    /** Everything that can be ordered, weakest first. */
    public static final List<Good> GOODS = new ArrayList<>(List.of(
            new Good("common_goods", "common_goods", "Common goods", 9, 4, 5 * MINUTE,
                    "8 iron, 16 coal, 32 logs, 32 torches and 16 leather: what a workshop needs.",
                    (buyer, sl) -> List.of(new ItemStack(Items.IRON_INGOT, 8), new ItemStack(Items.COAL, 16), new ItemStack(Items.OAK_LOG, 32),
                            new ItemStack(Items.TORCH, 32), new ItemStack(Items.LEATHER, 16))),
            new Good("provisions", "provisions", "Provisions", 9, 3, 5 * MINUTE,
                    "24 cooked beef, 16 bread and 8 golden carrots.",
                    (buyer, sl) -> List.of(new ItemStack(Items.COOKED_BEEF, 24), new ItemStack(Items.BREAD, 16), new ItemStack(Items.GOLDEN_CARROT, 8))),
            new Good("enchanted_book", "enchanted_book", "Enchanted book", 9, 12, 5 * MINUTE,
                    "One book, enchanted as well as a table can do it. Which one, nobody asks.",
                    (buyer, sl) -> List.of(EnchantmentHelper.enchantItem(buyer.getRandom(), new ItemStack(Items.BOOK), 30, sl.registryAccess(),
                            sl.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).get(EnchantmentTags.IN_ENCHANTING_TABLE)))),
            new Good("map", "map", "Map to a structure", 9, 10, 5 * MINUTE,
                    "A map to a mansion, a monument, trial chambers or a buried treasure near where you stand when it arrives.",
                    ChaosMistPathwayContacts::map),
            bullets("life_drinking_bullet", "Life-Drinking Bullets", 15, "It takes 20% of the target's health (at most 100) and gives it to you.", ModItems.LIFE_DRINKING_BULLET),
            bullets("implosion_bullet", "Implosion Bullets", 15, "Where it hits, enemies are dragged together, then it bursts.", ModItems.IMPLOSION_BULLET),
            bullets("poison_bullet", "Poison Bullets", 12, "Strong poison for 10 seconds.", ModItems.POISON_BULLET),
            bullets("weakening_bullet", "Weakening Bullets", 12, "For 12 seconds it does 40% less damage and takes 20% more.", ModItems.WEAKENING_BULLET),
            bullets("putrid_bullet", "Putrid Bullets", 15, "Acid eats its armour, and for 10 seconds it rots: no healing, 20% less maximum health.", ModItems.PUTRID_BULLET),
            bullets("deprivation_bullet", "Deprivation Bullets", 25, "Whoever it hits loses one power for 15 minutes. Nobody can say which.", ModItems.DEPRIVATION_BULLET),
            bullets("impregnating_bullet", "Impregnating Bullets", 25, "A life grows in whatever it hits, out of its strength and spirituality, and is born 8 seconds later. A creature's young serves you for a minute.", ModItems.IMPREGNATING_BULLET),
            new Good("ingredients", "ingredients", "Beyonder ingredients", 8, 20, 10 * MINUTE,
                    "4 vials of mob blood, and a handful of something rarer.",
                    (buyer, sl) -> List.of(new ItemStack(ModItems.MOB_BLOOD_VIAL.get(), 4), rare(buyer))),
            new Good("characteristic", "characteristic", "Characteristic", 6, 0, 20 * MINUTE,
                    "A Beyonder Characteristic of a Pathway you name, of your own Sequence. The stronger, the dearer.",
                    (buyer, sl) -> List.of()),                                            // ordered by orderCharacteristic
            new Good("substitute_figurine", "substitute_figurine", "Substitute Figurine", 4, 80, 20 * MINUTE,
                    "Use it: a copy of you steps out and fights with your abilities for 30 seconds.",
                    (buyer, sl) -> List.of(new ItemStack(ModItems.SUBSTITUTE_FIGURINE.get()))),
            new Good("counterfeit_exit", "counterfeit_exit", "Counterfeit Exit", 4, 60, 20 * MINUTE,
                    "Sneak + use: it remembers this place. Use: a door opens for 30 seconds that leads there, for anyone who walks through.",
                    (buyer, sl) -> List.of(new ItemStack(ModItems.COUNTERFEIT_EXIT.get())))));

    /** Three special bullets (ChaosMistPathwayBullets). A Merchant's connections reach that far. */
    private static Good bullets(String key, String name, int price, String description, Supplier<Item> bullet) {
        return new Good(key, key, name, 8, price, 10 * MINUTE, "3 bullets, for a revolver or thrown by hand. " + description, (buyer, sl) -> List.of(new ItemStack(bullet.get(), 3)));
    }

    private static final String ORDERS = "truth_orders";

    private ChaosMistPathwayContacts() {}

    static String description(@Nullable ServerPlayer player) {
        int open = player == null ? 0 : orders(player).size();
        return "Order goods through your connections: supplies, bullets, characteristics and stranger things as you rise. You pay up front in emeralds, gold or diamonds, and a courier brings them to you after a wait."
                + (open == 0 ? "" : " You have " + open + (open == 1 ? " order" : " orders") + " on the way.");
    }

    // =========================
    // Ordering
    // =========================

    static AbilityWheel.Result contacts(ServerPlayer player, ServerLevel sl) {
        int coins = Valuables.carried(player), waiting = orders(player).size();
        AbilityList list = AbilityList.create("truth_contacts").title("Contacts")
                .hint("You carry " + coins + " coins. " + waiting + " of " + MOST + " orders on the way.");
        list.row(ChaosMistPathwayFx.SMALL + "keep_a_secret", "The Gray Ledger", "free").description("Your open deals, who owes you, and what you owe.");
        for (Good good : GOODS) {
            boolean gamble = isGamble(player, good), open = Beyonder.hasSequence(player, good.sequence) || gamble;
            int price = priceOf(player, good);
            list.row(ChaosMistPathwayFx.SMALL + good.icon, good.name, open ? price + " coins, " + time(gamble ? GAMBLE_WAIT : good.delay) : "Sequence " + good.sequence)
                    .description(good.description + (gamble ? " Above your station: it takes an hour and works one time in four. If it fails, you get your coins back." : ""))
                    .locked(!open || coins < price || waiting >= MOST);
        }
        list.onPick((p, picks) -> {
            if (picks.isEmpty()) return;
            if (picks.getFirst() == 0) GrayLedger.open(p);
            else if (picks.getFirst() <= GOODS.size()) pick(p, GOODS.get(picks.getFirst() - 1));
        }).open(player);
        return AbilityWheel.Result.FREE;
    }

    private static void pick(ServerPlayer player, Good good) {
        if (good.key.equals("characteristic")) pickPathway(player, good);
        else order(player, good, "");
    }

    private static void pickPathway(ServerPlayer player, Good good) {
        AbilityList list = AbilityList.create("truth_contacts_characteristic").title("Whose Characteristic?")
                .hint("Sequence " + sequenceOf(player) + ", " + priceOf(player, good) + " coins");
        for (String pathway : SequenceCommands.PATHWAYS)
            list.row(ChaosMistPathwayFx.SMALL + "characteristic", pathway, "Sequence " + sequenceOf(player)).description("A Characteristic of the " + pathway + " Pathway.");
        list.onPick((p, picks) -> {
            if (!picks.isEmpty()) order(p, good, SequenceCommands.PATHWAYS.get(picks.getFirst()));
        }).open(player);
    }

    private static int sequenceOf(ServerPlayer player) {
        return Math.clamp(SoulCore.getSequence(player), 0, 9);
    }

    /** Coins. A Characteristic: 64 at Sequence 6, 400 at Sequence 0. */
    static int priceOf(ServerPlayer player, Good good) {
        if (!good.key.equals("characteristic")) return good.price;
        int step = 10 - sequenceOf(player);
        return 4 * step * step;
    }

    /** A Merchant asking for goods meant for an Overseer. */
    static boolean isGamble(ServerPlayer player, Good good) {
        return good.sequence == ChaosMistPathway.OVERSEER && Beyonder.hasSequence(player, GAMBLE_SEQUENCE) && !Beyonder.hasSequence(player, good.sequence);
    }

    /** Pays and orders. 'detail': the Pathway of a Characteristic. False when it could not be ordered. */
    static boolean order(ServerPlayer player, Good good, String detail) {
        boolean gamble = isGamble(player, good);
        if (!gamble && !Beyonder.hasSequence(player, good.sequence) || orders(player).size() >= MOST) return false;
        int price = priceOf(player, good);
        if (Valuables.carried(player) < price) {
            ChaosMistPathway.refuse(player, "Your contacts want " + price + " coins up front.");
            return false;
        }
        if (!Spells.paySpirituality(player, COST)) return false;
        Valuables.take(player, price);
        int wait = gamble ? GAMBLE_WAIT : good.delay;
        CompoundTag order = new CompoundTag();
        order.putString("Good", good.key);
        order.putString("Detail", detail);
        order.putInt("Sequence", sequenceOf(player));
        order.putInt("Paid", price);
        order.putBoolean("Failed", gamble && player.getRandom().nextFloat() >= GAMBLE_CHANCE);      // settled now, so asking again changes nothing
        order.putLong("Due", player.level().getGameTime() + wait);
        ListTag list = orders(player);
        list.add(order);
        save(player, list);
        ChaosMistPathwayFx.ordered((ServerLevel) player.level(), player);
        Spells.tell(player, Component.literal(good.name + " ordered for " + price + " coins. The courier comes in " + time(wait) + "."));
        return true;
    }

    // =========================
    // Delivering
    // =========================

    static ListTag orders(ServerPlayer player) {
        return player.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG).getListOrEmpty(ORDERS);
    }

    static void save(ServerPlayer player, ListTag list) {
        CompoundTag kept = player.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG);
        kept.put(ORDERS, list);
        player.getPersistentData().put(ServerPlayer.PERSISTED_NBT_TAG, kept);
    }

    /** One order that is due is brought (one courier at a time). */
    static void secondTick(ServerPlayer player, ServerLevel sl) {
        if (!player.isAlive() || player.isSpectator()) return;
        ListTag list = orders(player);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag order = list.getCompoundOrEmpty(i);
            if (order.getLongOr("Due", 0L) > sl.getGameTime()) continue;
            UUID courier = UUID.randomUUID();
            order.store("Courier", UUIDUtil.CODEC, courier);
            order.putLong("Due", sl.getGameTime() + COMES_AGAIN);
            save(player, list);
            deliver(player, sl, courier);
            return;
        }
    }

    /** The order leaves the list only when its parcel opens: nothing paid for is lost to a logout, a death or a portal. */
    private static void deliver(ServerPlayer player, ServerLevel sl, UUID courier) {
        Vec3 free = Spells.freeSpotNear(player, sl, player.position(), Spells.flatLook(player), 2);
        Vec3 feet = free == null ? player.position() : free;
        int opens = ChaosMistPathwayFx.courier(sl, feet, player.getYRot() + 180);
        Later.run(sl, opens, () -> {
            CompoundTag order = !Spells.casterStillHere(player, sl) || player.position().distanceTo(feet) > PARCEL_REACH ? null : take(player, courier);
            if (order == null) return;
            for (ItemStack stack : goodsOf(player, sl, order)) {
                var item = new net.minecraft.world.entity.item.ItemEntity(sl, feet.x, feet.y + 0.3, feet.z, stack);
                item.setTarget(player.getUUID());                   // nobody else picks it up
                sl.addFreshEntity(item);
            }
            ChaosMistPathwayFx.delivered(sl, feet);
        });
    }

    /** The order this courier carries, off the list now; null when it is not there. */
    private static @Nullable CompoundTag take(ServerPlayer player, UUID courier) {
        ListTag list = orders(player);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag order = list.getCompoundOrEmpty(i);
            if (!courier.equals(order.read("Courier", UUIDUtil.CODEC).orElse(null))) continue;
            list.remove(i);
            save(player, list);
            return order;
        }
        return null;
    }

    /** What the parcel holds: the goods, or the coins back when it could not be had. */
    static List<ItemStack> goodsOf(ServerPlayer player, ServerLevel sl, CompoundTag order) {
        Good good = GOODS.stream().filter(g -> g.key.equals(order.getStringOr("Good", ""))).findFirst().orElse(null);
        List<ItemStack> goods = List.of();
        if (good != null && !order.getBooleanOr("Failed", false)) {
            goods = good.key.equals("characteristic")
                    ? List.of(BeyonderCharacteristicItem.of(order.getStringOr("Detail", ""), order.getIntOr("Sequence", 9)))
                    : good.maker.make(player, sl);
        }
        if (!goods.isEmpty()) {
            player.sendSystemMessage(Component.literal("The courier brings your " + good.name.toLowerCase(java.util.Locale.ROOT) + ".").withStyle(ChatFormatting.GRAY));
            return goods;
        }
        player.sendSystemMessage(Component.literal("Your contacts could not get it. The courier brings your money back.").withStyle(ChatFormatting.GRAY));
        return refund(order.getIntOr("Paid", 0));
    }

    private static List<ItemStack> refund(int coins) {
        List<ItemStack> out = new ArrayList<>();
        for (int left = coins; left > 0; left -= 64) out.add(new ItemStack(Items.EMERALD, Math.min(64, left)));
        return out;
    }

    // =========================
    // Goods that need making
    // =========================

    private static ItemStack rare(ServerPlayer buyer) {
        List<ItemStack> any = List.of(new ItemStack(Items.ECHO_SHARD, 2), new ItemStack(Items.GHAST_TEAR, 2), new ItemStack(Items.BLAZE_ROD, 4),
                new ItemStack(Items.PHANTOM_MEMBRANE, 4), new ItemStack(Items.ENDER_PEARL, 6), new ItemStack(Items.AMETHYST_SHARD, 16));
        return any.get(buyer.getRandom().nextInt(any.size())).copy();
    }

    private record Place(TagKey<Structure> where, String name) {}

    private static final List<Place> PLACES = List.of(new Place(StructureTags.ON_TRIAL_CHAMBERS_MAPS, "Map to trial chambers"),
            new Place(StructureTags.ON_WOODLAND_EXPLORER_MAPS, "Map to a mansion"), new Place(StructureTags.ON_OCEAN_EXPLORER_MAPS, "Map to a monument"),
            new Place(StructureTags.ON_TREASURE_MAPS, "Map to a buried treasure"));

    private static List<ItemStack> map(ServerPlayer buyer, ServerLevel sl) {
        int first = buyer.getRandom().nextInt(PLACES.size());
        for (int i = 0; i < PLACES.size(); i++) {
            Place place = PLACES.get((first + i) % PLACES.size());
            BlockPos at = sl.findNearestMapStructure(place.where, buyer.blockPosition(), 50, true);
            if (at == null) continue;
            ItemStack map = MapItem.create(sl, at.getX(), at.getZ(), (byte) 2, true, true);
            MapItem.renderBiomePreviewMap(sl, map);
            MapItemSavedData.addTargetDecoration(map, at, "+", MapDecorationTypes.RED_X);
            map.set(net.minecraft.core.component.DataComponents.ITEM_NAME, Component.literal(place.name));
            return List.of(map);
        }
        return List.of();
    }

    static String time(int ticks) {
        int minutes = ticks / MINUTE;
        return minutes >= 60 ? "1 hour" : minutes + " min";
    }
}
