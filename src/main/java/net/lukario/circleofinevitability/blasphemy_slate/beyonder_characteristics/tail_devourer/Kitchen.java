package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Stomach;
import net.lukario.circleofinevitability.item.BeyonderCharacteristic;
import net.lukario.circleofinevitability.item.ModDataComponents;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/**
 * The Field Kitchen: a stove that stands somewhere for 10 minutes. No block is placed: it is a look (TailDevourerFx) with an unseen box
 * to right-click. Whoever put it down and their friends cook on it, with what they carry: a cut and up to two seasonings for a field
 * dish, a characteristic for a Beyonder dish, or everything a signature dish asks for (Signatures).
 */
final class Kitchen {

    static final int LASTS = 12000;
    /** How far from the stove somebody may stand and still cook. */
    static final double REACH = 8;
    private static final float WIDTH = 1.2f, HEIGHT = 1.3f;
    private static final int WORKS_EVERY = 40;
    private static final String COOK = "tail_devourer_kitchen", SEASON = "tail_devourer_seasoning";

    /** One stove. Each cook has one at a time. */
    static final class Stove {
        final UUID id = UUID.randomUUID();
        final LivingEntity owner;
        final ServerLevel sl;
        final Vec3 at;
        private Entity box;

        private Stove(LivingEntity owner, ServerLevel sl, Vec3 at) {
            this.owner = owner;
            this.sl = sl;
            this.at = at;
        }

        boolean stands() {
            return STOVES.get(owner.getUUID()) == this;
        }
    }

    private static final Map<UUID, Stove> STOVES = new HashMap<>();

    /** What somebody can cook now. locked: why not, "" when they can. */
    private record Choice(String icon, String name, String detail, String text, String locked, boolean marked, Runnable cook) {}

    private Kitchen() {}

    // =========================
    // The stove
    // =========================

    /** Sets one down; the one this cook had before is gone. */
    static Stove put(LivingEntity owner, ServerLevel sl, Vec3 at) {
        remove(owner.getUUID());
        Stove stove = new Stove(owner, sl, at);
        STOVES.put(owner.getUUID(), stove);
        stove.box = box(stove);
        TailDevourerFx.stoveBegins(sl, at, LASTS, stove.id);
        Later.repeat(sl, WORKS_EVERY, LASTS, tick -> {
            if (!stove.stands()) return false;
            if (sl.isLoaded(BlockPos.containing(at))) {
                if (stove.box.isRemoved()) stove.box = box(stove);          // the chunk was away for a while
                TailDevourerFx.stoveWorks(sl, at);
            }
            return true;
        }, () -> { if (stove.stands()) remove(owner.getUUID()); });
        return stove;
    }

    static @Nullable Stove of(LivingEntity owner) {
        return STOVES.get(owner.getUUID());
    }

    static void remove(UUID owner) {
        Stove stove = STOVES.remove(owner);
        if (stove == null) return;
        stove.box.discard();
        TailDevourerFx.stoveEnds(stove.sl, stove.at, stove.id);
    }

    static void removeAll() {
        for (UUID owner : List.copyOf(STOVES.keySet())) remove(owner);
    }

    private static Entity box(Stove stove) {
        Box box = new Box(stove);
        stove.sl.addFreshEntity(box);
        return box;
    }

    /** What a right-click finds. Players see an ordinary interaction box, so nothing has to be known on their side. */
    private static final class Box extends Interaction {
        private final Stove stove;

        Box(Stove stove) {
            super(EntityTypes.INTERACTION, stove.sl);
            this.stove = stove;
            CompoundTag size = new CompoundTag();
            size.putFloat("width", WIDTH);
            size.putFloat("height", HEIGHT);
            readAdditionalSaveData(TagValueInput.create(ProblemReporter.DISCARDING, stove.sl.registryAccess(), size));
            setPos(stove.at.x, stove.at.y, stove.at.z);
        }

        @Override
        public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
            if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer cook) open(cook, stove);
            return InteractionResult.CONSUME;
        }

        @Override
        public boolean skipAttackInteraction(Entity source) {
            return true;
        }

        @Override
        public boolean shouldBeSaved() {
            return false;
        }
    }

    // =========================
    // What shall it be
    // =========================

    static boolean mayCook(ServerPlayer cook, Stove stove) {
        return cook == stove.owner || Spells.isFriend(stove.owner, cook);
    }

    static void open(ServerPlayer cook, Stove stove) {
        if (!mayCook(cook, stove)) {
            say(cook, "This is not your kitchen.");
            return;
        }
        List<Choice> choices = choices(cook, stove);
        AbilityList list = AbilityList.create(COOK).title("Field Kitchen").hint("Dishes last 5 minutes, or for good. Grey: something is missing.");
        for (Choice choice : choices)
            list.row(choice.icon, choice.name, choice.locked.isEmpty() ? choice.detail : choice.locked).description(choice.text).locked(!choice.locked.isEmpty()).marked(choice.marked);
        list.onPick((player, picks) -> { if (atTheStove(player, stove)) choices.get(picks.getFirst()).cook.run(); }).open(cook);
    }

    private static List<Choice> choices(ServerPlayer cook, Stove stove) {
        List<Choice> choices = new ArrayList<>();
        for (Tastes.Taste taste : Tastes.all()) {
            int cuts = Cuts.count(cook, taste.id());
            if (cuts > 0) choices.add(new Choice(TailDevourerFx.SMALL + "taste_" + taste.id(), "Dish of " + taste.name(), cuts == 1 ? "1 cut" : cuts + " cuts",
                    about(Dishes.fieldDish(taste.id(), List.of())), "", false, () -> season(cook, stove, taste)));
        }
        for (String pathway : characteristics(cook)) {
            Dishes.Dish dish = Dishes.beyonderDish(pathway);
            boolean eaten = Dishes.hasEaten(cook, dish.key());
            choices.add(new Choice(TailDevourerFx.SMALL + "dish_beyonder", dish.name(), eaten ? "for good, eaten already" : "for good, uses up the characteristic", about(dish), "", eaten,
                    () -> cookBeyonder(cook, stove, pathway)));
        }
        List<Choice> notYet = new ArrayList<>();
        for (Signatures.Signature signature : Signatures.all()) {
            Dishes.Dish dish = Dishes.signatureDish(signature);
            boolean ready = signature.canCook(cook), eaten = Dishes.hasEaten(cook, dish.key());
            (ready ? choices : notYet).add(new Choice(TailDevourerFx.SMALL + "dish_" + signature.id, signature.name, eaten ? "for good, eaten already" : "for good",
                    "Made of: " + signature.madeOf() + (ready ? "" : ".\nStill missing: " + signature.missing(cook)) + ".\n" + about(dish), ready ? "" : "missing: " + signature.missingCount(cook) + " of " + signature.needs().size(), eaten, () -> cookSignature(cook, stove, signature)));
        }
        choices.addAll(notYet);
        return choices;
    }

    /** What a dish does, for a hover text. */
    static String about(Dishes.Dish dish) {
        StringBuilder text = new StringBuilder();
        for (var good : dish.good()) text.append(text.isEmpty() ? "" : "\n").append(good.text);
        if (dish.bad() != null) text.append("\nAftertaste: ").append(dish.bad().text);
        return text.toString();
    }

    /** The Pathways whose characteristics this one carries and somebody knows how to cook. */
    private static Set<String> characteristics(Player cook) {
        Set<String> pathways = new TreeSet<>();
        Inventory bag = cook.getInventory();
        for (int slot = 0; slot < bag.getContainerSize(); slot++) {
            BeyonderCharacteristic characteristic = bag.getItem(slot).get(ModDataComponents.CHARACTERISTIC.get());
            if (characteristic != null && BeyonderDishes.of(characteristic.pathway()) != null) pathways.add(characteristic.pathway());
        }
        return pathways;
    }

    private static boolean atTheStove(ServerPlayer cook, Stove stove) {
        if (stove.stands() && cook.isAlive() && cook.level() == stove.sl && cook.position().distanceTo(stove.at) <= REACH && mayCook(cook, stove)) return true;
        say(cook, "You are too far from the stove.");
        return false;
    }

    // =========================
    // Seasoning
    // =========================

    private static void season(ServerPlayer cook, Stove stove, Tastes.Taste taste) {
        AbilityList list = AbilityList.create(SEASON).title("Dish of " + taste.name() + ": seasoning").hint("Up to two, or none at all.").maxPicks(Dishes.SPICES_MOST).keepPicks(true).confirmLabel("Cook");
        for (Dishes.Spice spice : Dishes.SPICES) {
            int has = has(cook, spice);
            list.row(spice.icon(), spice.name(), has == 0 ? "you have none" : "you have " + has).description(spice.text()).locked(has == 0);
        }
        list.onPick((player, picks) -> {
            if (!atTheStove(player, stove)) return;
            List<String> spices = picks.stream().map(pick -> Dishes.SPICES.get(pick).id()).toList();
            String why = cookField(player, stove, taste.id(), spices);
            if (why.isEmpty()) return;
            say(player, why);
            if (Cuts.count(player, taste.id()) > 0) season(player, stove, taste);
        }).open(cook);
    }

    private static int has(Player cook, Dishes.Spice spice) {
        return spice.item() == null ? (int) Stomach.of(cook).stream().filter(morsel -> Dishes.seasoningOf(morsel).equals(spice.id())).count()
                : Signatures.item(spice.name(), 1, spice.item()).has(cook);
    }

    private static void use(Player cook, Dishes.Spice spice) {
        if (spice.item() != null) Signatures.item(spice.name(), 1, spice.item()).take(cook);
        else Stomach.of(cook).stream().filter(morsel -> Dishes.seasoningOf(morsel).equals(spice.id())).findFirst().ifPresent(morsel -> Stomach.remove(cook, morsel));
    }

    // =========================
    // Cooking
    // =========================

    /** Takes what goes into it and hands over the dish. Why not, or "" when it is done. */
    static String cookField(ServerPlayer cook, Stove stove, String taste, List<String> spices) {
        String clash = Dishes.clash(taste, spices);
        if (!clash.isEmpty()) return clash;
        Signatures.Need cut = Signatures.cut(taste, "a cut", 1);
        if (!cut.enough(cook)) return "You have no cut of that left.";
        for (String id : spices) if (has(cook, Dishes.spice(id)) == 0) return "You have none of that left.";
        cut.take(cook);
        for (String id : spices) use(cook, Dishes.spice(id));
        serveUp(cook, stove, Dishes.field(taste, spices));
        return "";
    }

    static boolean cookBeyonder(ServerPlayer cook, Stove stove, String pathway) {
        Signatures.Need need = Signatures.characteristic(pathway);
        if (BeyonderDishes.of(pathway) == null || !need.enough(cook)) return false;
        need.take(cook);
        serveUp(cook, stove, Dishes.beyonder(pathway));
        return true;
    }

    static boolean cookSignature(ServerPlayer cook, Stove stove, Signatures.Signature signature) {
        if (!signature.canCook(cook)) return false;
        for (Signatures.Need need : signature.needs) need.take(cook);
        serveUp(cook, stove, Dishes.signature(signature));
        return true;
    }

    private static void serveUp(ServerPlayer cook, Stove stove, ItemStack stack) {
        Dishes.Dish dish = Dishes.of(stack);
        TailDevourerFx.cooked(stove.sl, stove.at, dish.rgb(), dish.forGood());
        say(cook, dish.name() + " is ready." + (dish.forGood() ? " What it does to you stays for good." : ""));
        cook.getInventory().placeItemBackInInventory(stack);
    }

    private static void say(ServerPlayer cook, String text) {
        Spells.tell(cook, Component.literal(text));
    }
}
