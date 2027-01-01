package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.advancing.RitualCondition;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tyrant.Tyrant;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.animal.dolphin.Dolphin;
import net.minecraft.world.entity.animal.sniffer.Sniffer;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * What the rituals of this Pathway ask for that the files cannot say by themselves, each one line in init(). The files: data/.../advancement_ritual/fool_&lt;n&gt;.json.
 * The last one leaves something behind: whichever of time, history and fate you have fooled costs you half from then on and lasts half as long again (chosen).
 */
final class FoolRituals {

    static final int DAY = 24000, OLD = 10 * DAY, PERFORMED = 12000, AUDIENCE = 8, TOWN = 12, SONG = 400, DOLPHINS = 3;
    static final double NEAR = 16, STAGE = 32, BESIDE = 8, VILLAGE = 48;
    static final float LONGER = 1.5f;
    private static final String SHOW = "fool_performance", BOOK = "fool_signed_book", DUG = "fool_dug_up", EGGS = "fool_eggs", BACK = "fool_brought_back", CHOSEN = "fool_the_one";

    private static final Map<UUID, Long> SINGS = new HashMap<>();
    /** Who holds an egg that they have dug up themselves, at this moment. */
    private static final Set<UUID> LAYS = new HashSet<>();

    private FoolRituals() {}

    static void init() {
        Casts.addAnyCasterListener((caster, sl, cast) -> { if (cast.wheel() == Tyrant.VOICE) SINGS.put(caster.getUUID(), sl.getGameTime() + SONG); });
        RitualCondition.Now.register("singer", (player, table) -> sings(player), () -> Component.literal("By the sea, with three dolphins within 16 blocks, or with somebody of the Tyrant Pathway who sings"));
        RitualCondition.Now.register("performance", (player, table) -> performed(player), () -> Component.literal("In the last ten minutes a puppet or a Lie of yours has killed a boss or a Beyonder of Sequence 4 or above, and at least 8 villagers or players were watching"));
        RitualCondition.Now.register("signed_long_ago", (player, table) -> book(player) >= 0, () -> Component.literal("Offer a book that you signed yourself and that has lain somewhere for at least ten Minecraft days, without anybody touching it"),
                player -> player.getInventory().removeItem(book(player), 1));
        RitualCondition.Now.register("brought_back", (player, table) -> broughtBack(player), () -> Component.literal("Beside you stands a Sniffer that you dug up as an egg and hatched yourself"));
        RitualCondition.Now.register("puppet_town", (player, table) -> town(player, table == null ? player.blockPosition() : table), () -> Component.literal("In a village where nobody lives but your puppets: at least twelve that live and work there, each with a name and a bed"));
        RitualCondition.Now.register("fooled_once", (player, table) -> !chosen(player).isEmpty(), () -> Component.literal("Since your last potion you have fooled time (Skip the Middle of something that takes a whole day), history (somebody kills the you of an hour ago and believes it was you) or fate (a blow that would have killed you kills somebody else)"));
    }

    // ---------- 5: a voice ----------

    static boolean sings(ServerPlayer you) {
        ServerLevel sl = you.level();
        long now = sl.getGameTime();
        if (!sl.getEntitiesOfClass(LivingEntity.class, you.getBoundingBox().inflate(NEAR), one -> one.isAlive() && SINGS.getOrDefault(one.getUUID(), 0L) > now).isEmpty()) return true;
        return bySea(sl, you.blockPosition()) && sl.getEntitiesOfClass(Dolphin.class, you.getBoundingBox().inflate(NEAR), LivingEntity::isAlive).size() >= DOLPHINS;
    }

    private static boolean bySea(ServerLevel sl, BlockPos pos) {
        for (BlockPos at : List.of(pos, pos.north(16), pos.south(16), pos.east(16), pos.west(16))) if (sl.getBiome(at).is(BiomeTags.IS_OCEAN) || sl.getBiome(at).is(BiomeTags.IS_BEACH)) return true;
        return false;
    }

    // ---------- 4: a performance ----------

    private static @Nullable ServerPlayer director(@Nullable LivingEntity killer) {
        if (killer == null) return null;
        LivingEntity you = Puppets.is(killer) ? Puppets.master(killer) : Lies.is(killer) instanceof Lies.Lie lie && lie.body != lie.you ? lie.you : null;
        return you instanceof ServerPlayer player ? player : null;
    }

    static void died(LivingEntity victim, @Nullable LivingEntity killer, ServerLevel sl) {
        ServerPlayer you = director(killer);
        if (you == null || !FoolPathway.isFool(you, 9) || Puppets.is(victim) || CallItUp.is(victim) || !Spells.isBoss(victim) && !(Beyonders.isBeyonder(victim) && SequenceGap.sequenceOf(victim) <= 4)) return;
        int watch = sl.getEntitiesOfClass(LivingEntity.class, victim.getBoundingBox().inflate(STAGE), one -> one != you && one != victim && one.isAlive() && (one instanceof AbstractVillager || one instanceof Player player && !player.isSpectator()) && one.hasLineOfSight(victim)).size();
        if (watch >= AUDIENCE) Kept.of(you).putLong(SHOW, sl.getServer().overworld().getGameTime());
    }

    static boolean performed(ServerPlayer you) { return Kept.of(you).contains(SHOW) && you.level().getServer().overworld().getGameTime() - Kept.of(you).getLongOr(SHOW, 0) <= PERFORMED; }

    // ---------- 3: signed long ago ----------

    /** Every five seconds: a signed book in somebody's hands has been touched. The one that lay somewhere long enough, and is in the hands of whoever signed it, is old from now on. */
    static void books(ServerPlayer who) {
        long now = who.level().getServer().overworld().getGameTime();
        for (ItemStack stack : who.getInventory()) {
            if (!stack.is(Items.WRITTEN_BOOK) || !(stack.get(DataComponents.WRITTEN_BOOK_CONTENT) instanceof WrittenBookContent book) || book.generation() > 0) continue;
            CompoundTag kept = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag(), mine = kept.getCompoundOrEmpty(BOOK);
            boolean signer = book.author().equals(who.getGameProfile().name());
            if (signer && mine.getBooleanOr("old", false)) continue;
            if (signer && mine.contains("last") && now - mine.getLongOr("last", now) >= OLD) mine.putBoolean("old", true);
            else mine.remove("old");
            mine.putLong("last", now);
            kept.put(BOOK, mine);
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(kept));
        }
    }

    /** Where it is in their inventory, or -1. */
    static int book(ServerPlayer you) {
        Inventory all = you.getInventory();
        for (int i = 0; i < all.getContainerSize(); i++) {
            ItemStack stack = all.getItem(i);
            if (stack.is(Items.WRITTEN_BOOK) && stack.get(DataComponents.WRITTEN_BOOK_CONTENT) instanceof WrittenBookContent book && book.author().equals(you.getGameProfile().name())
                    && stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompoundOrEmpty(BOOK).getBooleanOr("old", false)) return i;
        }
        return -1;
    }

    // ---------- 2: brought back ----------

    static ItemStack dugUp(ItemStack egg, ServerPlayer by) {
        CompoundTag kept = egg.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        kept.putString(DUG, by.getStringUUID());
        egg.set(DataComponents.CUSTOM_DATA, CustomData.of(kept));
        return egg;
    }

    /** They are about to put something down. */
    static void holds(ServerPlayer you, ItemStack held) {
        if (held.is(Items.SNIFFER_EGG) && held.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getStringOr(DUG, "").equals(you.getStringUUID())) LAYS.add(you.getUUID());
        else LAYS.remove(you.getUUID());
    }

    static void lays(ServerPlayer you, ServerLevel sl, BlockPos pos) {
        if (!LAYS.remove(you.getUUID())) return;
        CompoundTag eggs = Kept.of(you).getCompoundOrEmpty(EGGS);
        eggs.putBoolean(sl.dimension().identifier() + "/" + pos.asLong(), true);
        Kept.of(you).put(EGGS, eggs);
    }

    static void hatches(Sniffer sniffer, ServerLevel sl) {
        if (sniffer.tickCount > 1 || !sniffer.isBaby() || sniffer.getPersistentData().contains(BACK)) return;
        String key = sl.dimension().identifier() + "/" + sniffer.blockPosition().asLong();
        for (ServerPlayer one : sl.getServer().getPlayerList().getPlayers()) {
            CompoundTag eggs = Kept.of(one).getCompoundOrEmpty(EGGS);
            if (!eggs.contains(key)) continue;
            eggs.remove(key);
            Kept.of(one).put(EGGS, eggs);
            sniffer.getPersistentData().putString(BACK, one.getStringUUID());
            return;
        }
    }

    static boolean broughtBack(ServerPlayer you) { return !you.level().getEntitiesOfClass(Sniffer.class, you.getBoundingBox().inflate(BESIDE), one -> one.isAlive() && one.getPersistentData().getStringOr(BACK, "").equals(you.getStringUUID())).isEmpty(); }

    // ---------- 1: a town ----------

    static boolean town(ServerPlayer you, BlockPos pos) {
        ServerLevel sl = you.level();
        if (!sl.isVillage(pos) && !sl.structureManager().getStructureWithPieceAt(pos, StructureTags.VILLAGE).isValid()) return false;
        AABB all = new AABB(pos).inflate(VILLAGE);
        if (!sl.getEntitiesOfClass(AbstractVillager.class, all, one -> one.isAlive() && !Puppets.isOf(one, you)).isEmpty()) return false;
        if (sl.getEntitiesOfClass(Mob.class, all, one -> one.isAlive() && Puppets.isOf(one, you) && Orders.of(one) == ThreadsFx.Order.WORK && one.hasCustomName()).size() < TOWN) return false;
        return sl.getPoiManager().getCountInRange(type -> type.is(PoiTypes.HOME), pos, (int) VILLAGE, PoiManager.Occupancy.ANY) >= TOWN;
    }

    // ---------- 0: fooled once ----------

    /** An Attendant of Mysteries has fooled "time", "history" or "fate". The last one they fooled is the one they have chosen. */
    static void fooled(LivingEntity who, String what) {
        if (!(who instanceof ServerPlayer you) || !FoolPathway.PATHWAY.equals(FoolPathway.pathwayOf(you)) || FoolPathway.sequenceOf(you) != 1 || chosen(you).equals(what)) return;
        Kept.of(you).putString(CHOSEN, what);
        you.sendSystemMessage(Component.literal("You have fooled " + what + "."));
    }

    static String chosen(Player you) { return Kept.of(you).getStringOr(CHOSEN, ""); }

    private static boolean isChosen(Player you, String what) { return FoolPathway.isFool(you, 0) && chosen(you).equals(what); }

    /** Fool Time, Fool History and Fool Fate: what the one you chose costs you. */
    static double price(Player you, String id) { return id.startsWith("fool_") && isChosen(you, id.substring(5)) ? .5 : 1; }

    static int lasts(LivingEntity you, String what, int ticks) { return you instanceof Player player && isChosen(player, what) ? Math.round(ticks * LONGER) : ticks; }

    /** Would this blow have killed them? */
    static boolean deadly(LivingEntity who, float amount) { return amount >= who.getHealth() + who.getAbsorptionAmount(); }

    static void forget(UUID who) { LAYS.remove(who); }

    static void stops() {
        SINGS.clear();
        LAYS.clear();
    }
}
