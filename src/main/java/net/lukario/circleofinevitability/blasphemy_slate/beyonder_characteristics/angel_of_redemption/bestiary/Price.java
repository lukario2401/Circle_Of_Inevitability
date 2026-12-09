package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.bestiary;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.BeyonderCharacteristic;
import net.lukario.circleofinevitability.item.ModDataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * What a Contract costs, paid once when it is signed. Made of parts, each with its own words, so a creature's price
 * reads like the book's ("2 ender pearls, 3 hearts"):
 *
 *   Price.items(Items.ENDER_PEARL, 2).and(Price.blood(3))
 *   Price.maxHearts(1)                 // given back if the Contract is annulled
 *   Price.levels(10)   Price.characteristic(5, null)   Price.noLove()   Price.meat(13)
 *
 * Negotiating scales every countable part (scaled(0.5) is a step cheaper, scaled(1.5) a step dearer); a part that
 * cannot be counted (love) stays as it is. To add a kind of price: one more Part.
 */
public final class Price {

    /** One thing paid. */
    public interface Part {
        String describe();
        boolean canPay(ServerPlayer player);
        /** Takes it. Called only after canPay said yes for every part. 'contract' names a max-heart modifier. */
        void pay(ServerPlayer player, String contract);
        Part scaled(double factor);
    }

    private final List<Part> parts;

    private Price(List<Part> parts) {
        this.parts = List.copyOf(parts);
    }

    public static Price of(Part... parts) {
        return new Price(List.of(parts));
    }

    public Price and(Price other) {
        List<Part> all = new ArrayList<>(parts);
        all.addAll(other.parts);
        return new Price(all);
    }

    public List<Part> parts() { return parts; }

    public String describe() {
        if (parts.isEmpty()) return "nothing";
        List<String> words = new ArrayList<>();
        for (Part part : parts) words.add(part.describe());
        return String.join(", ", words);
    }

    public boolean canPay(ServerPlayer player) {
        for (Part part : parts) if (!part.canPay(player)) return false;
        return true;
    }

    /** The first part this player cannot pay, or null. */
    public Part missing(ServerPlayer player) {
        for (Part part : parts) if (!part.canPay(player)) return part;
        return null;
    }

    public void pay(ServerPlayer player, String contract) {
        for (Part part : parts) part.pay(player, contract);
    }

    public Price scaled(double factor) {
        List<Part> all = new ArrayList<>();
        for (Part part : parts) all.add(part.scaled(factor));
        return new Price(all);
    }

    /** The Ghast's price: animals never breed for you while the Contract holds. */
    public boolean takesLove() {
        for (Part part : parts) if (part instanceof NoLove) return true;
        return false;
    }

    public boolean takesMaxHearts() {
        for (Part part : parts) if (part instanceof MaxHearts) return true;
        return false;
    }

    static int scale(int count, double factor) {
        return Math.max(1, (int) Math.round(count * factor));
    }

    // =========================
    // The parts
    // =========================

    public static Price items(Item item, int count) {
        return of(new Items_(item, count));
    }

    public static Price blood(int hearts) {
        return of(new Blood(hearts));
    }

    public static Price maxHearts(int hearts) {
        return of(new MaxHearts(hearts));
    }

    public static Price levels(int levels) {
        return of(new Levels(levels));
    }

    /** A Beyonder Characteristic of Sequence 'atLeast' or stronger, of 'pathway' (null = any Pathway). */
    public static Price characteristic(int atLeast, String pathway) {
        return of(new Characteristic(atLeast, pathway));
    }

    /** The Ghast's price: the ability to love. Animals never breed for you again (while the Contract holds). */
    public static Price noLove() {
        return of(new NoLove());
    }

    /** The Witch's price: portions of prepared (cooked) meat. */
    public static Price meat(int portions) {
        return of(new Matching("portions of cooked meat", portions, stack -> MEATS.contains(stack.getItem())));
    }

    private static final Set<Item> MEATS = Set.of(Items.COOKED_BEEF, Items.COOKED_PORKCHOP, Items.COOKED_CHICKEN,
            Items.COOKED_MUTTON, Items.COOKED_RABBIT, Items.COOKED_COD, Items.COOKED_SALMON);

    record Items_(Item item, int count) implements Part {
        public String describe() {
            return count + " " + new ItemStack(item).getHoverName().getString().toLowerCase(java.util.Locale.ROOT)
                    + (count > 1 && !new ItemStack(item).getHoverName().getString().endsWith("s") ? "s" : "");
        }
        public boolean canPay(ServerPlayer p) { return p.isCreative() || countIn(p, s -> s.is(item)) >= count; }
        public void pay(ServerPlayer p, String contract) { if (!p.isCreative()) takeFrom(p, s -> s.is(item), count); }
        public Part scaled(double f) { return new Items_(item, scale(count, f)); }
    }

    record Matching(String words, int count, Predicate<ItemStack> which) implements Part {
        public String describe() { return count + " " + words; }
        public boolean canPay(ServerPlayer p) { return p.isCreative() || countIn(p, which) >= count; }
        public void pay(ServerPlayer p, String contract) { if (!p.isCreative()) takeFrom(p, which, count); }
        public Part scaled(double f) { return new Matching(words, scale(count, f), which); }
    }

    record Blood(int hearts) implements Part {
        public String describe() { return hearts + (hearts == 1 ? " heart" : " hearts") + " of blood"; }
        public boolean canPay(ServerPlayer p) { return p.getHealth() - hearts * 2f >= 1f; }
        public void pay(ServerPlayer p, String contract) { Spells.payBlood(p, hearts * 2f, 0f); }
        public Part scaled(double f) { return new Blood(scale(hearts, f)); }
    }

    record MaxHearts(int hearts) implements Part {
        public String describe() { return hearts + " max " + (hearts == 1 ? "heart" : "hearts") + " (back if annulled)"; }
        public boolean canPay(ServerPlayer p) { return p.getMaxHealth() - hearts * 2f >= 6f; }
        public void pay(ServerPlayer p, String contract) {
            Physique.keep(p, Attributes.MAX_HEALTH, heartId(contract), -2.0 * hearts, AttributeModifier.Operation.ADD_VALUE, true);
        }
        public Part scaled(double f) { return new MaxHearts(scale(hearts, f)); }
    }

    record Levels(int levels) implements Part {
        public String describe() { return levels + " levels"; }
        public boolean canPay(ServerPlayer p) { return p.isCreative() || p.experienceLevel >= levels; }
        public void pay(ServerPlayer p, String contract) { if (!p.isCreative()) p.giveExperienceLevels(-levels); }
        public Part scaled(double f) { return new Levels(scale(levels, f)); }
    }

    record Characteristic(int atLeast, String pathway) implements Part {
        public String describe() {
            return "a Beyonder Characteristic of Sequence " + atLeast + " or stronger" + (pathway == null ? "" : " (" + pathway + ")");
        }
        private boolean fits(ItemStack stack) {
            BeyonderCharacteristic c = stack.get(ModDataComponents.CHARACTERISTIC.get());
            return c != null && c.sequence() <= atLeast && (pathway == null || pathway.equals(c.pathway()));
        }
        public boolean canPay(ServerPlayer p) { return p.isCreative() || countIn(p, this::fits) >= 1; }
        public void pay(ServerPlayer p, String contract) { if (!p.isCreative()) takeFrom(p, this::fits, 1); }
        public Part scaled(double f) { return this; }                 // a Characteristic cannot be haggled down
    }

    record NoLove() implements Part {
        public String describe() { return "your ability to love: animals never breed for you again"; }
        public boolean canPay(ServerPlayer p) { return true; }
        public void pay(ServerPlayer p, String contract) {}            // the Contract itself is the loss (ContractBurden.LOVELESS)
        public Part scaled(double f) { return this; }
    }

    /** The max-heart modifier of one Contract. */
    public static net.minecraft.resources.Identifier heartId(String contract) {
        return Physique.id("eternal_aeon_contract_heart_" + contract.replaceAll("[^a-z0-9_]", "_"));
    }

    // =========================
    // Inventory helpers
    // =========================

    static int countIn(ServerPlayer player, Predicate<ItemStack> which) {
        int found = 0;
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty() && which.test(stack)) found += stack.getCount();
        }
        return found;
    }

    static void takeFrom(ServerPlayer player, Predicate<ItemStack> which, int count) {
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize() && count > 0; i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty() || !which.test(stack)) continue;
            int taken = Math.min(count, stack.getCount());
            stack.shrink(taken);
            count -= taken;
        }
        inventory.setChanged();
    }
}
