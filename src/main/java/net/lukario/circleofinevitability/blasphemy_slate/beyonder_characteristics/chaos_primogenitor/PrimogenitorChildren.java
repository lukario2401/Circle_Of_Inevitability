package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.Offspring;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Reserve;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Chaos Primogenitor: the children (combat/Offspring). A child takes after whoever carried it, small at first, and fights for its
 * parent. A Beyonder's child has the same Pathway two Sequences weaker, a player's is a small figure of leaves and bark with their
 * face, and a boss has no other boss but three Thornlings, which count as one child together. In a fight they eat: Life, and when
 * there is none, their parent's blood. Whoever kills one is seen by the parent through every wall for ten seconds.
 */
final class PrimogenitorChildren implements PrimogenitorPart {

    // =========================
    // Numbers (lists by Sequence, 0 to 6)
    // =========================

    private static final int[] AT_ONCE = {16, 12, 8, 6, 4, 3, 2};
    private static final int[] IN_CRADLE = {8, 6, 4, 3, 2, 1, 1};
    private static final int[] MOST_HEALTH = {400, 300, 200, 140, 100, 60, 40};

    /** Born at this share of its size, health and strength; grown after so long; then it has this much of its host's health and damage. */
    static final float SMALL = 0.4f, GROWN_SHARE = 0.75f;
    static final int GROWS = 1200, WEAKER = 2;

    /** In a fight one takes 1 Life in so many seconds, a small one in so many. */
    static final int EATS_IN = 10, SMALL_EATS_IN = 5;
    /** With an empty pool: every so many seconds, 1 health for so many of them. */
    static final int BLOOD_IN = 5, BLOOD_FEEDS = 3;

    /** One falls: this much Life comes back, and the killer is seen for so long. */
    static final int LIFE_BACK = 10, KILLER_SEEN = 200;

    /** Thornlings: how many a boss leaves, and each one's health and damage when it is grown, and how much quicker than a wolf. */
    static final int THORNLINGS = 3;
    static final float THORNLING_HEALTH = 20, THORNLING_DAMAGE = 5;
    static final double THORNLING_QUICK = 0.4;
    static final String THORNLING = "Thornling";
    private static final Identifier QUICK = Identifier.fromNamespaceAndPath("circle_of_inevitability", "thornling_quick");

    /** The looks are sent again every so often, and last a little longer. */
    private static final int SHOWN_EVERY = 100, SHOWN = 110;
    private static final int BARK = 0x6B4A2E;

    private static final Offspring.Kind CHILD = Offspring.kind("chaos_primogenitor_child")
            .born(SMALL, GROWS).takes(GROWN_SHARE, GROWN_SHARE).weaker(WEAKER)
            .most(parent -> bySequence(MOST_HEALTH, parent))
            .belongs(parent -> room(parent) > 0)
            .figure(EntityTypes.PIGLIN_BRUTE, (child, face) -> barkClothes(face))
            .every(SHOWN_EVERY, PrimogenitorChildren::shown)
            .onStand(PrimogenitorChildren::stands)
            .onGrown((child, sl) -> PrimogenitorFx.grownUp(child.body(), sl))
            .onFall(PrimogenitorChildren::falls)
            .onStruck(PrimogenitorChildren::struck)
            .register();

    // =========================
    // Being born
    // =========================

    /** A child of 'parent' that takes after 'host' (alive or just dead) stands at that place; null if there is no room or no place. Its look is included. */
    static @Nullable Mob born(LivingEntity parent, LivingEntity host, ServerLevel sl, Vec3 at) {
        if (taken(parent) >= room(parent)) return null;
        Mob child = isBoss(host) ? thornlings(parent, sl, at) : Offspring.born(parent, host, sl, at, CHILD);
        if (child != null) PrimogenitorFx.born(child, sl, at);
        return child;
    }

    /** One of the great ones, or an ordinary creature with a boss's health. A Beyonder has that much by its Sequence and is none for that. */
    private static boolean isBoss(LivingEntity host) {
        return Spells.isNaturalBoss(host) || !(host instanceof Player) && Offspring.natureOf(host) == null && Spells.isBoss(host);
    }

    private static @Nullable Mob thornlings(LivingEntity parent, ServerLevel sl, Vec3 at) {
        float growth = ChaosPrimogenitor.growth(parent, ChaosPrimogenitor.SOWER);
        Mob first = null;
        for (int i = 0; i < THORNLINGS; i++) {
            Vec3 spot = i == 0 ? at : Spells.freeSpotNear(parent, sl, at, Vec3.directionFromRotation(0, 360f / THORNLINGS * i), 1);
            Mob one = Offspring.born(parent, EntityTypes.WOLF, THORNLING_HEALTH * growth, THORNLING_DAMAGE * growth, THORNLING, sl, spot == null ? at : spot, CHILD);
            if (first == null) first = one;
        }
        return first;
    }

    /** A creature that already stands there becomes their child as it is, grown up (Another Self, Original Sin, an egg). */
    static boolean adopt(LivingEntity parent, Mob one, ServerLevel sl) {
        return taken(parent) < room(parent) && Offspring.adopt(parent, one, CHILD);
    }

    // =========================
    // Whose they are
    // =========================

    /** Those that are in the world now. */
    static List<Mob> of(LivingEntity parent) {
        return family(parent).stream().map(Offspring.Child::body).filter(Objects::nonNull).filter(LivingEntity::isAlive).toList();
    }

    /** All of them, also those on their way to their parent. */
    static List<Offspring.Child> family(LivingEntity parent) { return Offspring.of(parent, CHILD); }

    static boolean isChild(@Nullable Entity one) {
        Offspring.Child child = Offspring.get(one);
        return child != null && child.kind() == CHILD;
    }

    static boolean isChildOf(@Nullable Entity one, LivingEntity parent) { return isChild(one) && Offspring.isChildOf(one, parent); }

    static void growUp(Mob child, ServerLevel sl) {
        if (isChild(child)) Offspring.growUp(Offspring.get(child));
    }

    /** How many children they can have at this Sequence. */
    static int room(LivingEntity parent) {
        return ChaosPrimogenitor.isPrimogenitor(parent, ChaosPrimogenitor.SOWER) ? bySequence(AT_ONCE, parent) : 0;
    }

    /** How many places are taken: the Thornlings of one boss are one child. */
    static int taken(LivingEntity parent) { return places(family(parent)); }

    /** How many places the Cradle has at this Sequence, and how many of them are taken. */
    static int cradle(LivingEntity parent) { return room(parent) == 0 ? 0 : bySequence(IN_CRADLE, parent); }

    static int inCradle(LivingEntity parent) { return places(family(parent).stream().filter(Offspring.Child::isKept).toList()); }

    private static int places(List<Offspring.Child> family) {
        int thornlings = (int) family.stream().filter(PrimogenitorChildren::isThornling).count();
        return family.size() - thornlings + (thornlings + THORNLINGS - 1) / THORNLINGS;
    }

    static boolean isThornling(Offspring.Child child) { return child.mark().equals(THORNLING); }

    private static int bySequence(int[] list, LivingEntity parent) {
        return list[Math.min(list.length - 1, ChaosPrimogenitor.sequenceOf(parent))];
    }

    // =========================
    // How they look
    // =========================

    private static void stands(Offspring.Child child, ServerLevel sl) {
        if (!isThornling(child)) return;
        child.body().setSilent(true);
        var speed = child.body().getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.addOrReplacePermanentModifier(new AttributeModifier(QUICK, THORNLING_QUICK, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }

    private static void shown(Offspring.Child child, ServerLevel sl) {
        if (isThornling(child)) {
            HiddenBody.hide(child.body(), SHOWN + 20);
            PrimogenitorFx.thornling(child.body(), sl, SHOWN);
        } else PrimogenitorFx.sprig(child.body(), sl);
    }

    /** What the figure with a player's face wears. */
    private static void barkClothes(LivingEntity face) {
        face.setItemSlot(EquipmentSlot.CHEST, bark(Items.LEATHER_CHESTPLATE));
        face.setItemSlot(EquipmentSlot.LEGS, bark(Items.LEATHER_LEGGINGS));
        face.setItemSlot(EquipmentSlot.FEET, bark(Items.LEATHER_BOOTS));
    }

    private static ItemStack bark(Item piece) {
        ItemStack stack = new ItemStack(piece);
        stack.set(DataComponents.DYED_COLOR, new DyedItemColor(BARK));
        return stack;
    }

    // =========================
    // They eat
    // =========================

    /** The part of a Life their children have eaten and not been given yet, and for how long the pool has been empty. */
    private static final class Meal {
        double due;
        int hungry;
    }

    private static final Map<UUID, Meal> MEALS = PlayerMap.untilLogout();

    @Override public void second(ServerPlayer player, ServerLevel sl) {
        if (room(player) == 0 || player.getAbilities().instabuild || !player.isAlive() || !PrimogenitorLife.inFight(player)) return;
        List<Offspring.Child> out = family(player).stream().filter(child -> child.body() != null).toList();
        if (out.isEmpty()) return;
        Meal meal = MEALS.computeIfAbsent(player.getUUID(), id -> new Meal());
        for (Offspring.Child child : out) meal.due += portion(child) / (child.isGrown() ? EATS_IN : SMALL_EATS_IN);
        int life = (int) (meal.due + 1.0E-6);
        if (life >= 1 && PrimogenitorLife.feed(player, life)) meal.due -= life;
        if (PrimogenitorLife.amount(player) >= 1 || life < 1 && meal.hungry == 0) {
            meal.hungry = 0;
            return;
        }
        meal.due = Math.min(meal.due, 1);
        if (++meal.hungry % BLOOD_IN == 0) eatFrom(player, sl, out);
    }

    /** The pool is empty: they eat from their parent, but never the last two hearts. */
    private static void eatFrom(ServerPlayer player, ServerLevel sl, List<Offspring.Child> out) {
        float blood = 0;
        for (Offspring.Child child : out) blood += (float) portion(child) / BLOOD_FEEDS;
        if (player.getHealth() - blood < PrimogenitorLife.BLOOD_LEAVES) return;
        player.setHealth(player.getHealth() - blood);
        PrimogenitorFx.bloodPays(player, sl);
    }

    private static double portion(Offspring.Child child) { return isThornling(child) ? 1.0 / THORNLINGS : 1; }

    // =========================
    // They are struck, and fall
    // =========================

    @FunctionalInterface
    interface ChildHurt {
        /** 'by' is the one behind the blow; the parent is alive. */
        void struck(Mob child, LivingEntity parent, LivingEntity by, ServerLevel sl);
    }

    private static final List<ChildHurt> HURT = new ArrayList<>();

    /** Whenever somebody strikes a child (not its parent, nor nobody at all): once, in setUp or register. */
    static void addHurtListener(ChildHurt listener) { HURT.add(listener); }

    private static void struck(Offspring.Child child, @Nullable LivingEntity by, ServerLevel sl) {
        LivingEntity parent = child.parent();
        if (by == null || by == child.body() || !parent.isAlive() || child.isChildOf(by) || isChildOf(by, parent)) return;
        Reserve.fights(parent);
        for (ChildHurt listener : HURT) listener.struck(child.body(), parent, by, sl);
    }

    /** A blow of a child's is a fight of its parent's. */
    @Override public void hurt(LivingHurtEvent event) {
        Entity by = event.getSource().getEntity();
        if (isChild(by) && Offspring.get(by).parent() instanceof ServerPlayer parent && Spells.isFoe(parent, event.getEntity())) Reserve.fights(parent);
    }

    private static void falls(Offspring.Child child, @Nullable LivingEntity by, ServerLevel sl) {
        LivingEntity parent = child.parent();
        if (!parent.isAlive()) return;
        PrimogenitorFx.childFalls(child.body(), parent, sl);
        PrimogenitorLife.give(parent, isThornling(child) ? Math.round((float) LIFE_BACK / THORNLINGS) : LIFE_BACK);
        if (!(parent instanceof ServerPlayer player)) return;
        boolean killed = by != null && by != player;
        Spells.tell(player, Component.literal("Your child " + child.label() + " has fallen" + (killed ? " to " + by.getName().getString() : "") + "."));
        if (killed && by.isAlive() && by.level() == player.level()) EntitySight.show(player, by, KILLER_SEEN);
    }

    @Override public void tick(ServerPlayer player, ServerLevel sl) {
        EntitySight.tick(player);
    }

    @Override public void stops() { MEALS.clear(); }
}
