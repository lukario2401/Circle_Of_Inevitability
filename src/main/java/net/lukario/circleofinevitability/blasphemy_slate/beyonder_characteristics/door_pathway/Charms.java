package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.Echo;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.ModItems;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.ReplicationFx.Page;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Star Charm: a page of your book in what is left of two Worms of Star, for anybody to use once (StarCharmItem, StarArrowItem). */
public final class Charms {

    static final float HEALTH = 4;
    private static final String CHOSEN = "charm", ARROW = "arrow", POWERS = "door_powers", SHOT = "door_star_arrow";

    private Charms() {}

    /** Which pages go into one: white and yellow, brown from Sequence 3 on, black from 1 on. */
    static boolean fits(int sequence, Page page) {
        return switch (page) {
            case WHITE, YELLOW -> true;
            case BROWN -> sequence <= 3;
            case BLACK -> sequence <= 1;
        };
    }

    private static List<String> pages(ServerPlayer player) {
        Map<String, Integer> all = new LinkedHashMap<>();
        for (Book.Leaf leaf : Book.leaves(player)) if (Book.what(leaf.what()) instanceof Book.What what && !leaf.what().startsWith(Book.STATE) && fits(DoorPathway.sequenceOf(player), what.colour())) all.merge(leaf.what(), 1, Integer::sum);
        return new ArrayList<>(all.keySet());
    }

    static void choose(ServerPlayer player) {
        List<String> all = pages(player);
        if (all.isEmpty()) {
            Spells.tell(player, Component.literal("There is no page in your book that goes into a charm."));
            return;
        }
        List<String> now = Kept.chosenAll(player, CHOSEN);
        boolean two = DoorPathway.isDoor(player, 2), arrow = Kept.chosen(player, "charm_as").equals(ARROW);
        AbilityList list = AbilityList.create("door_charm").title("What goes into the charm?").maxPicks(two ? 2 : 1).side("It becomes");
        for (String id : all) list.row(Book.what(id).icon(), Book.what(id).name(), Book.what(id).colour().name().toLowerCase(java.util.Locale.ROOT) + " page").marked(now.contains(id));
        list.sideRow(DoorPathway.icon("star_charm"), "A charm", "").sideDescription("Whoever holds it uses it once.").sideMarked(!arrow);
        list.sideRow(DoorPathway.icon("star_charm"), "An arrow", "").sideDescription("It lets the power loose where it lands.").sideMarked(arrow);
        list.onPick((you, picks) -> { if (!picks.isEmpty()) Kept.chooseAll(you, CHOSEN, picks.stream().map(all::get).toList()); })
                .onSidePick((you, which) -> {
                    Kept.choose(you, "charm_as", which == 1 ? ARROW : "");
                    choose(you);
                }).open(player);
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        int sequence = DoorPathway.sequenceOf(player);
        List<String> have = pages(player);
        List<Book.Leaf> leaves = new ArrayList<>();
        for (String id : Kept.chosenAll(player, CHOSEN)) if (have.contains(id) && leaves.size() < (sequence <= 2 ? 2 : 1) && Book.next(player, id) instanceof Book.Leaf leaf) leaves.add(leaf);
        if (leaves.isEmpty()) {
            choose(player);
            return AbilityWheel.Result.FREE;
        }
        if (sequence > 0) {
            if (player.getHealth() <= HEALTH) return DoorPathway.refuse(player, "You have not enough of yourself left for a charm.");
            player.setHealth(player.getHealth() - HEALTH);
        }
        ItemStack charm = make(leaves, sequence, Kept.chosen(player, "charm_as").equals(ARROW));
        for (Book.Leaf leaf : leaves) Book.tear(player, leaf.what());
        ConcealmentFx.charmMade(Eyes.all(sl), player);
        Later.run(sl, 20, () -> { if (!player.getInventory().add(charm)) player.drop(charm, false); });
        return AbilityWheel.Result.DONE;
    }

    /** 'maker': the Sequence of whoever makes it, for how strong it is. */
    static ItemStack make(List<Book.Leaf> leaves, int maker, boolean arrow) {
        ListTag powers = new ListTag();
        for (Book.Leaf leaf : leaves) {
            CompoundTag one = new CompoundTag();
            one.putString("what", leaf.what());
            one.putInt("as", leaf.as());
            one.putFloat("strength", Book.strength(Book.what(leaf.what()).colour(), maker));
            powers.add(one);
        }
        CompoundTag tag = new CompoundTag();
        tag.put(POWERS, powers);
        ItemStack out = new ItemStack(arrow ? ModItems.STAR_ARROW.get() : ModItems.STAR_CHARM.get());
        out.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return out;
    }

    /** For the creative tab: what creatures do, in a charm and on an arrow. */
    public static List<ItemStack> samples() {
        List<ItemStack> out = new ArrayList<>();
        for (Deeds.Deed one : Deeds.ALL) for (boolean arrow : new boolean[]{false, true}) out.add(make(List.of(new Book.Leaf(one.id(), 0, 0)), 2, arrow));
        return out;
    }

    static List<CompoundTag> powers(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        List<CompoundTag> out = new ArrayList<>();
        if (data != null) for (var one : data.copyTag().getListOrEmpty(POWERS)) if (one instanceof CompoundTag tag) out.add(tag);
        return out;
    }

    static List<String> names(ItemStack stack) { return powers(stack).stream().map(one -> Book.what(one.getStringOr("what", "")) instanceof Book.What what ? what.name() : "a power nobody knows any more").toList(); }

    private static boolean does(ServerPlayer player, CompoundTag power) {
        return Book.what(power.getStringOr("what", "")) instanceof Book.What what && Reading.does(player, what, power.getIntOr("as", 9), power.getFloatOr("strength", .5f));
    }

    /** Anybody can. False: there is nothing in it. */
    static boolean burns(ServerPlayer player, ItemStack stack) {
        List<CompoundTag> powers = powers(stack);
        if (powers.isEmpty()) return false;
        ServerLevel sl = player.level();
        ConcealmentFx.charmBurns(Eyes.all(sl), player);
        for (int i = 0; i < powers.size(); i++) {
            CompoundTag power = powers.get(i);
            Later.run(sl, 6 + i * 10, () -> { if (Spells.casterStillHere(player, sl)) does(player, power); });
        }
        return true;
    }

    // ---------- the arrow ----------

    static void loads(Projectile arrow, ItemStack stack) {
        ListTag powers = new ListTag();
        powers.addAll(powers(stack));
        arrow.getPersistentData().put(SHOT, powers);
    }

    /** It lands: the power is let loose there, by whoever shot it. */
    static void lands(Projectile arrow, Vec3 at) {
        if (!(arrow.level() instanceof ServerLevel sl) || !arrow.getPersistentData().contains(SHOT)) return;
        ListTag powers = arrow.getPersistentData().getListOrEmpty(SHOT);
        arrow.getPersistentData().remove(SHOT);
        if (!(arrow.getOwner() instanceof ServerPlayer player) || player.level() != sl) return;
        Vec3 way = Vec3.directionFromRotation(-arrow.getXRot(), -arrow.getYRot()), stands = at.subtract(way.scale(.6));
        LivingEntity near = Spells.nearest(Spells.enemiesAround(player, sl, at, 6), at);
        Vec3 look = near == null ? way : near.getBoundingBox().getCenter().subtract(stands).normalize();
        ConcealmentFx.flownThroughAt(Eyes.all(sl), at);
        for (var one : powers) if (one instanceof CompoundTag power) Echo.standing(player, stands.subtract(0, player.getEyeHeight(), 0), look, () -> does(player, power));
        arrow.discard();
    }
}
