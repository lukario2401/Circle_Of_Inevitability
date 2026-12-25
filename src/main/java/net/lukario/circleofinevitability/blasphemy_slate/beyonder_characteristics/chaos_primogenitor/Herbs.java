package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Support;
import net.lukario.circleofinevitability.item.ModDataComponents;
import net.lukario.circleofinevitability.item.ModItems;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Bleeding;
import net.lukario.circleofinevitability.status.Traits;
import net.lukario.circleofinevitability.status.Traits.Trait;
import net.lukario.circleofinevitability.status.WeaponCoat;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * The herbs of a Garden Bed and the bottles they become: one entry in a list each. A herb is one line in HERBS, a bottle one block in
 * BOTTLES; each needs its picture (item/primogenitor_herb_ID or primogenitor_bottle_ID, small herb_ID or bottle_ID) and a case in
 * items/primogenitor_herb.json or primogenitor_bottle.json. The beds, the concocting, the items and the creative tab read the lists.
 *
 * A bottle is drunk, or thrown (sneak + use): within RADIUS of where it breaks friends of the thrower get a good one, enemies the poison.
 */
final class Herbs {

    // =========================
    // Numbers
    // =========================

    static final double RADIUS = 3;

    // Scorpion Poison
    static final int POISONED_BLOWS = 5, POISON_ON_THE_BLADE = 6000, POISON_TICKS = 80, BREATHLESS = 40;
    static final float LAST_BLOW = 10;
    /** Out of a broken bottle: twice as strong and twice as long as from a blow, and it stops nobody's breath. */
    static final int CLOUD_TICKS = 160, CLOUD_LEVEL = 1;
    private static final String COAT = "chaos_primogenitor_scorpion";

    // Healing Agent
    static final float HEALS = 12;
    static final int HEAL_BEATS = 6, HEAL_EVERY = 10;

    // Bark Agent
    static final int BARK_TICKS = 1200;
    static final float BARK_BLOWS = 0.7f, BARK_FIRE = 1.25f;

    // Berserk Agent
    static final int BERSERK_TICKS = 600, WEAK_TICKS = 160;
    static final float BERSERK_BLOWS = 1.3f;
    static final double BERSERK_SPEED = 0.2;

    // Nest Tonic, and a nest as it is
    static final float TONIC_HEALS = 20;
    static final int TONIC_LIFE = 40, TONIC_TICKS = 6000, NEST_LIFE = 20;
    static final double TONIC_PRICES = 0.2;

    static final String NEST = "nest";
    private static final String SOURCE = "chaos_primogenitor_bottle";

    // =========================
    // What a bottle leaves on somebody for a while
    // =========================

    private static final Trait BARK = Traits.trait("primogenitor_bark", "Your skin is bark: 30% less from blows and shots, a quarter more from fire.").good()
            .hurt((one, event, strength) -> {
                if (event.getSource().is(DamageTypeTags.IS_FIRE)) event.setAmount(event.getAmount() * BARK_FIRE);
                else if (isBlow(event) || event.getSource().is(DamageTypeTags.IS_PROJECTILE)) event.setAmount(event.getAmount() * BARK_BLOWS);
            });
    private static final Trait BERSERK = Traits.trait("primogenitor_berserk", "Your blows do 30% more, and you are faster. You will be weak after it.").good()
            .attribute(Attributes.MOVEMENT_SPEED, BERSERK_SPEED, Operation.ADD_MULTIPLIED_BASE)
            .strikes((one, event, strength) -> {
                if (isBlow(event)) event.setAmount(event.getAmount() * BERSERK_BLOWS);
            })
            .ends((one, strength) -> one.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, WEAK_TICKS)));
    private static final Trait WELL = Traits.trait("primogenitor_well", "You look so well that villagers ask a fifth less.").good();

    /** A swing of the arm, not an ability. */
    private static boolean isBlow(LivingHurtEvent event) {
        return Spells.isMelee(event.getSource(), event.getEntity()) && !Spells.isSpellHit(event.getEntity());
    }

    // =========================
    // The lists
    // =========================

    /** What grows in a bed. */
    record Herb(String id, String name) {}

    static final List<Herb> HERBS = List.of(
            new Herb("scorpionwort", "Scorpionwort"),
            new Herb("motherwort", "Motherwort"),
            new Herb("ironbark", "Ironbark"),
            new Herb("red_poppy", "Red Poppy"));

    /**
     * A bottle. herb: what it is made of (a herb's id, or NEST), needs: how many. from: the Sequence that knows how. good: for friends when it
     * is thrown, else for enemies. drunk: what it does to whoever drinks it (or is a friend in reach). thrown: what it does to an enemy in
     * reach (whose, whom), null for a good one.
     */
    record Bottle(String id, String name, String herb, int needs, int from, String text, BiConsumer<LivingEntity, ServerLevel> drunk,
                  @Nullable BiConsumer<LivingEntity, LivingEntity> thrown) {
        boolean isGood() {
            return thrown == null;
        }
    }

    static final List<Bottle> BOTTLES = List.of(
            new Bottle("scorpion_poison", "Scorpion Poison", "scorpionwort", 2, ChaosPrimogenitor.GARDENER,
                    "On your weapon, for 5 blows. Each poisons for 4 seconds, the fifth stops the breath: 10 damage, and for 2 seconds it can do nothing. Thrown, it poisons enemies.",
                    Herbs::coat, Herbs::poison),
            new Bottle("healing_agent", "Healing Agent", "motherwort", 2, ChaosPrimogenitor.GARDENER,
                    "6 hearts over 3 seconds. Poison, wither, bleeding and broken bones are gone.",
                    Herbs::mend, null),
            new Bottle("bark_agent", "Bark Agent", "ironbark", 2, ChaosPrimogenitor.GARDENER,
                    "For a minute your skin is bark: 30% less from blows and shots, but fire hurts you a quarter more.",
                    (one, sl) -> lend(one, BARK, "Bark", BARK_TICKS, 0x8A6A44), null),
            new Bottle("berserk_agent", "Berserk Agent", "red_poppy", 2, ChaosPrimogenitor.GARDENER,
                    "For 30 seconds your blows do 30% more and you are faster. Then 8 seconds of weakness.",
                    (one, sl) -> lend(one, BERSERK, "Berserk", BERSERK_TICKS, 0xD8402E), null),
            new Bottle("nest_tonic", "Nest Tonic", NEST, 1, ChaosPrimogenitor.SOWER,
                    "10 hearts at once and 40 Life, and for 5 minutes you look so well that villagers ask a fifth less.",
                    Herbs::tonic, null));

    static @Nullable Herb herb(String id) {
        for (Herb herb : HERBS) if (herb.id.equals(id)) return herb;
        return null;
    }

    static @Nullable Bottle bottle(String id) {
        for (Bottle bottle : BOTTLES) if (bottle.id.equals(id)) return bottle;
        return null;
    }

    /** "Scorpionwort", or "a nest": what a bottle is made of, by its id. */
    static String nameOf(String ingredient) {
        Herb herb = herb(ingredient);
        return herb == null ? "Nest" : herb.name;
    }

    // =========================
    // Drunk, thrown
    // =========================

    /** Someone drinks a bottle: scorpion_poison, healing_agent, bark_agent, berserk_agent, nest_tonic. */
    static void drink(LivingEntity one, String bottle, ServerLevel sl) {
        Bottle what = bottle(bottle);
        if (what == null || !one.isAlive()) return;
        PrimogenitorFx.bottleDrunk(one, sl, what.id);
        what.drunk.accept(one, sl);
    }

    /** A thrown bottle breaks there: friends of the thrower get the good ones, enemies the poison. */
    static void breaks(LivingEntity thrower, Vec3 at, String bottle, ServerLevel sl) {
        Bottle what = bottle(bottle);
        if (what == null) return;
        PrimogenitorFx.bottleBreaks(sl, at, what.id, RADIUS);
        if (what.thrown != null) {
            for (LivingEntity one : Spells.enemiesAround(thrower, sl, at, RADIUS)) what.thrown.accept(thrower, one);
            return;
        }
        List<LivingEntity> friends = new ArrayList<>(Spells.alliesAround(thrower, sl, at, RADIUS));
        if (thrower.isAlive() && thrower.level() == sl && Spells.distanceToBody(thrower, at) <= RADIUS) friends.add(thrower);
        for (LivingEntity one : friends) if (!Support.blocked(thrower, one)) what.drunk.accept(one, sl);
    }

    /** It flies like a snowball and breaks where it lands. For anyone. */
    static void toss(LivingEntity thrower, String bottle, ServerLevel sl) {
        Thrown flying = new Thrown(sl, thrower, bottleOf(bottle, 1), bottle);
        flying.shootFromRotation(thrower, thrower.getXRot(), thrower.getYRot(), -10, 0.9f, 0.5f);
        sl.addFreshEntity(flying);
    }

    /** To everyone's eyes it is the bottle, tumbling. Not saved as one: a bottle still in the air when the world closes is lost. */
    private static final class Thrown extends Snowball {
        private final String bottle;

        private Thrown(ServerLevel sl, LivingEntity thrower, ItemStack looks, String bottle) {
            super(sl, thrower, looks);
            this.bottle = bottle;
        }

        @Override
        protected void onHit(HitResult hit) {
            if (level() instanceof ServerLevel sl && !isRemoved() && getOwner() instanceof LivingEntity thrower) breaks(thrower, hit.getLocation(), bottle, sl);
            super.onHit(hit);
        }
    }

    // =========================
    // What each does
    // =========================

    /** On the weapon of whoever drinks it: the next 5 blows. */
    private static void coat(LivingEntity one, ServerLevel sl) {
        WeaponCoat.armAny(one, COAT, POISONED_BLOWS, POISON_ON_THE_BLADE, (attacker, target, amount, level) -> {
            target.addEffect(new MobEffectInstance(MobEffects.POISON, POISON_TICKS), attacker);
            if (WeaponCoat.charges(attacker, COAT) > 0) return amount;
            PrimogenitorFx.breathStops(target, level);
            Root.apply(target, Spells.holdLength(target, BREATHLESS), RootRestriction.EVERYTHING);
            return amount + LAST_BLOW * strengthOf(attacker);
        });
    }

    /** How many blows the poison on their weapon is still good for. */
    static int poisonedBlows(LivingEntity one) {
        return WeaponCoat.charges(one, COAT);
    }

    private static void poison(LivingEntity thrower, LivingEntity target) {
        target.addEffect(new MobEffectInstance(MobEffects.POISON, CLOUD_TICKS, CLOUD_LEVEL), thrower);
    }

    /** Anyone can drink one, but only a Gardener of a higher Sequence gets more out of it. */
    private static float strengthOf(LivingEntity one) {
        return ChaosPrimogenitor.isPrimogenitor(one, ChaosPrimogenitor.GARDENER) ? ChaosPrimogenitor.might(one, ChaosPrimogenitor.GARDENER) : 1;
    }

    /** Nothing in this mod breaks a bone for real: what a broken leg does (slowness) is taken off. */
    private static void mend(LivingEntity one, ServerLevel sl) {
        one.removeEffect(MobEffects.POISON);
        one.removeEffect(MobEffects.WITHER);
        one.removeEffect(MobEffects.SLOWNESS);
        Bleeding.remove(one);
        PrimogenitorBlood.close(one);
        Later.times(sl, 0, HEAL_EVERY, HEAL_BEATS, beat -> {
            if (one.isAlive()) Healing.apply(one, HEALS / HEAL_BEATS);
        });
    }

    private static void tonic(LivingEntity one, ServerLevel sl) {
        Healing.apply(one, TONIC_HEALS);
        PrimogenitorLife.give(one, TONIC_LIFE);
        lend(one, WELL, "Radiant", TONIC_TICKS, 0xD9EE7A);
    }

    private static void lend(LivingEntity one, Trait trait, String name, int ticks, int rgb) {
        Traits.give(one, trait, SOURCE, ticks, 1);
        if (one instanceof Player player) HudTimer.show(player, SOURCE + "_" + trait.id, name, ticks, rgb);
    }

    static boolean isBark(LivingEntity one) {
        return Traits.has(one, BARK);
    }

    static boolean isBerserk(LivingEntity one) {
        return Traits.has(one, BERSERK);
    }

    /** What villagers ask them less for how well they look (0.2 = a fifth). */
    static double pricesOf(LivingEntity one) {
        return Traits.has(one, WELL) ? TONIC_PRICES : 0;
    }

    /** Everything a bottle left on them ends now. */
    static void sober(LivingEntity one) {
        Traits.takeAll(one, SOURCE);
        WeaponCoat.disarm(one, COAT);
    }

    // =========================
    // The items
    // =========================

    static ItemStack herbOf(String id, int count) {
        ItemStack stack = new ItemStack(ModItems.PRIMOGENITOR_HERB.get(), count);
        stack.set(ModDataComponents.PRIMOGENITOR_HERB.get(), id);
        return stack;
    }

    static ItemStack bottleOf(String id, int count) {
        ItemStack stack = new ItemStack(ModItems.PRIMOGENITOR_BOTTLE.get(), count);
        stack.set(ModDataComponents.PRIMOGENITOR_BOTTLE.get(), id);
        return stack;
    }

    /** Which herb this is (its id), "nest" for a nest, "" for anything else. */
    static String ingredientIn(ItemStack stack) {
        if (stack.is(ModItems.PRIMOGENITOR_NEST.get())) return NEST;
        return stack.is(ModItems.PRIMOGENITOR_HERB.get()) ? stack.getOrDefault(ModDataComponents.PRIMOGENITOR_HERB.get(), "") : "";
    }

    static @Nullable Bottle bottleIn(ItemStack stack) {
        return stack.is(ModItems.PRIMOGENITOR_BOTTLE.get()) ? bottle(stack.getOrDefault(ModDataComponents.PRIMOGENITOR_BOTTLE.get(), "")) : null;
    }

    static int count(Player player, String ingredient) {
        int count = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (ingredientIn(stack).equals(ingredient)) count += stack.getCount();
        }
        return count;
    }

    /** Takes so many out of the inventory, as far as there are any. */
    static void take(Player player, String ingredient, int amount) {
        for (int slot = 0; slot < player.getInventory().getContainerSize() && amount > 0; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!ingredientIn(stack).equals(ingredient)) continue;
            int taken = Math.min(amount, stack.getCount());
            stack.shrink(taken);
            amount -= taken;
        }
        player.inventoryMenu.broadcastChanges();
    }

    private Herbs() {}
}
