package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.BeyonderCharacteristic;
import net.lukario.circleofinevitability.item.ModDataComponents;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.Crimes;
import net.lukario.circleofinevitability.status.Traits;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * The signature dishes: ten recipes of their own that change whoever eats them for good, each with something that is less good, for
 * good as well. One block each:
 *
 *   dish("clear_broth", "Clear Broth", 0xD8C8F0)
 *           .of(item("Amethyst", 1, Items.AMETHYST_SHARD), characteristic("Visionary"))   // what goes into the pan
 *           .gives(Traits.trait(...))  .leaves(Traits.trait(...));                         // one trait each (status/Traits)
 *
 * The kitchen, the cookbook and the tooltips read the list. The picture is item/tail_devourer_dish_ID.
 */
final class Signatures {

    // =========================
    // Numbers
    // =========================
    private static final double BOSS_SEES = 48;
    private static final float CLOSES = 1, BRIGHT_CUT = 0.05f;
    private static final float NIGHT_BLOW = 0.1f, NIGHT_HEALS = 1;
    private static final int NIGHT_HEALS_EVERY = 4;
    static final float BOLT_DAMAGE = 12;
    static final double BOLT_RANGE = 24;
    static final int BOLT_COST = 900;
    private static final int PARALYSES_ONE_IN = 5, PARALYSED = 40;
    private static final float CLEAR_MIND = 0.15f, DAYDREAM = 0.25f;
    /** So long without a blow, and the next one begins a new fight (ticks). */
    private static final int NEW_FIGHT = 300;
    private static final double JUDGES = 24;
    private static final float JUDGEMENT = 0.1f;
    private static final double FOLLOWS = 12, CLOSE_ENOUGH = 3;
    private static final float DRAGON_HIDE = 0.5f;

    // =========================
    // What goes into the pan
    // =========================

    /** One thing a recipe asks for. 'left': what stays in the kitchen (a bottle, a bowl). */
    record Need(String name, int count, Predicate<ItemStack> fits) {

        int has(Player player) {
            int count = 0;
            Inventory bag = player.getInventory();
            for (int slot = 0; slot < bag.getContainerSize(); slot++) if (fits.test(bag.getItem(slot))) count += bag.getItem(slot).getCount();
            return count;
        }

        boolean enough(Player player) {
            return has(player) >= count;
        }

        void take(Player player) {
            if (player.hasInfiniteMaterials()) return;
            Inventory bag = player.getInventory();
            for (int left = count; left > 0; ) {
                ItemStack next = weakest(bag);
                if (next == null) return;
                int taken = Math.min(left, next.getCount());
                Item empty = emptied(next.getItem());
                next.shrink(taken);
                left -= taken;
                if (empty != null) bag.placeItemBackInInventory(new ItemStack(empty, taken));
            }
        }

        /** Of several characteristics the weakest goes into the pan. */
        private @Nullable ItemStack weakest(Inventory bag) {
            ItemStack best = null;
            for (int slot = 0; slot < bag.getContainerSize(); slot++) {
                ItemStack stack = bag.getItem(slot);
                if (!stack.isEmpty() && fits.test(stack) && (best == null || sequence(stack) > sequence(best))) best = stack;
            }
            return best;
        }

        private static int sequence(ItemStack stack) {
            BeyonderCharacteristic characteristic = stack.get(ModDataComponents.CHARACTERISTIC.get());
            return characteristic == null ? 0 : characteristic.sequence();
        }

        /** "Salmon", "4 Silverfish Cuts" */
        String text() {
            return count == 1 ? name : count + " " + name;
        }
    }

    /** What is left of it when it has gone into the pan, null for nothing. */
    private static @Nullable Item emptied(Item item) {
        if (item == Items.HONEY_BOTTLE || item == Items.DRAGON_BREATH) return Items.GLASS_BOTTLE;
        return item == Items.BEETROOT_SOUP || item == Items.MUSHROOM_STEW || item == Items.RABBIT_STEW ? Items.BOWL : null;
    }

    static Need item(String name, int count, Item item) {
        return new Need(name, count, stack -> stack.is(item));
    }

    static Need cut(String id, String name, int count) {
        return new Need(name, count, stack -> Cuts.idOf(stack).equals(id));
    }

    static Need characteristic(String pathway) {
        return new Need(oneOf(pathway), 1, stack -> isCharacteristicOf(stack, pathway));
    }

    /** "an Error characteristic", "a Sun characteristic". */
    static String oneOf(String pathway) {
        return ("AEIOU".indexOf(pathway.charAt(0)) >= 0 ? "an " : "a ") + pathway + " characteristic";
    }

    static boolean isCharacteristicOf(ItemStack stack, String pathway) {
        BeyonderCharacteristic characteristic = stack.get(ModDataComponents.CHARACTERISTIC.get());
        return characteristic != null && characteristic.pathway().equals(pathway);
    }

    // =========================
    // A signature dish
    // =========================

    static final class Signature {
        final String id, name;
        final int rgb;
        List<Need> needs = List.of();
        Traits.Trait gift, aftertaste;

        private Signature(String id, String name, int rgb) {
            this.id = id;
            this.name = name;
            this.rgb = 0xFF000000 | rgb;
        }

        private Signature of(Need... needs) { this.needs = List.of(needs); return this; }
        private Signature gives(Traits.Trait gift) { this.gift = gift.good(); return this; }
        private Signature leaves(Traits.Trait aftertaste) { this.aftertaste = aftertaste; return this; }

        List<Need> needs() { return needs; }

        String madeOf() {
            return needs.stream().map(Need::text).collect(Collectors.joining(", "));
        }

        boolean canCook(Player player) {
            return needs.stream().allMatch(need -> need.enough(player));
        }

        int missingCount(Player player) {
            return (int) needs.stream().filter(need -> !need.enough(player)).count();
        }

        String missing(Player player) {
            return needs.stream().filter(need -> !need.enough(player)).map(Need::text).collect(Collectors.joining(", "));
        }
    }

    private static final List<Signature> ALL = new ArrayList<>();

    private static Signature dish(String id, String name, int rgb) {
        Signature signature = new Signature(id, name, rgb);
        ALL.add(signature);
        return signature;
    }

    private static Traits.Trait trait(String id, String text) {
        return Traits.trait("dish_" + id, text);
    }

    // =========================
    // The ten
    // =========================

    /** Asked for by DishRules and the kitchen. */
    static final Traits.Trait OF_THE_WILD = trait("of_the_wild", "Wild creatures take you for a child of the Great Mother: neutral mobs never turn on you."),
            NIGHTMARES = trait("nightmares", "Nightmares. No bed lets you skip the night."),
            TWINS = trait("twins", "Whatever you breed has twins."),
            SMOKES = trait("smokes", "You smoke, so sneaking and hiding work half as well."),
            LEARNED = trait("learned", "Enchanting costs a third less experience."),
            DARK_BOLT = trait("moonlit", "At night your blows do 10% more and you heal slowly, and key 4 gains a dark bolt.")
                    .strikes((one, event, strength) -> { if (isNight(one)) more(event, NIGHT_BLOW * strength); })
                    .second((one, strength) -> { if (isNight(one) && every(one, NIGHT_HEALS_EVERY)) mend(one, NIGHT_HEALS * strength); });

    /** When each player was struck last. */
    private static final Map<UUID, Long> STRUCK = PlayerMap.untilLogout();

    static {
        dish("ice_lemon_fish", "Ice Lemon Fish", 0xA8DCE8)
                .of(item("Salmon", 1, Items.SALMON), item("Ice", 1, Items.ICE), item("Glow Berries", 1, Items.GLOW_BERRIES), characteristic("Red Priest"))
                .gives(OF_THE_WILD)
                .leaves(trait("boss_bait", "Bosses notice you too, and always pick you first.").second((one, strength) -> drawBosses(one)));

        dish("vampires_consomme", "Vampire's Consomm\u00e9", 0xB0283C)
                .of(item("Ghast Tear", 1, Items.GHAST_TEAR), item("Beetroot Soup", 1, Items.BEETROOT_SOUP), characteristic("Moon"))
                .gives(trait("closing_wounds", "Under half your health your wounds close, half a heart a second.")
                        .second((one, strength) -> { if (one.getHealth() < one.getMaxHealth() / 2) mend(one, CLOSES * strength); }))
                .leaves(trait("dim_by_day", "You do 5% less in bright daylight.").strikes((one, event, strength) -> { if (inTheSun(one)) more(event, -BRIGHT_CUT * strength); }));

        dish("moonlit_steak", "Moonlit Steak", 0x6A5A90)
                .of(item("Rotten Flesh", 1, Items.ROTTEN_FLESH), item("Fermented Spider Eye", 1, Items.FERMENTED_SPIDER_EYE), characteristic("Chained"))
                .gives(DARK_BOLT)
                .leaves(NIGHTMARES);

        dish("black_insect_cordial", "Black Insect Cordial", 0x2A2430)
                .of(cut("silverfish", "Silverfish Cuts", 4), item("Slime Ball", 1, Items.SLIME_BALL), item("Glass Bottle", 1, Items.GLASS_BOTTLE))
                .gives(trait("numb_hands", "One bare-handed blow in five paralyses anything shaped like a person for 2 seconds.")
                        .strikes((one, event, strength) -> { if (event.getSource().getDirectEntity() == one && !Spells.isSpellHit(event.getEntity())) paralyse(one, event.getEntity(), one.getRandom().nextInt(PARALYSES_ONE_IN) == 0); }))
                .leaves(trait("shaking_hands", "Your own hands shake: you attack 5% slower.").attribute(Attributes.ATTACK_SPEED, -0.05, Operation.ADD_MULTIPLIED_TOTAL));

        dish("clear_broth", "Clear Broth", 0xD8C8F0)
                .of(item("Amethyst Shard", 1, Items.AMETHYST_SHARD), item("Mushroom Stew", 1, Items.MUSHROOM_STEW), characteristic("Visionary"))
                .gives(trait("clear_mind", "Spirituality comes back 15% faster.").second((one, strength) -> inspire(one, CLEAR_MIND * strength)))
                .leaves(trait("daydreams", "You daydream. The first blow of each fight hurts you 25% more.").hurt((one, event, strength) -> { if (startsAFight(one)) more(event, DAYDREAM * strength); }));

        dish("the_judges_roast", "The Judge's Roast", 0x8C6A4A)
                .of(item("Cooked Beef", 1, Items.COOKED_BEEF), item("Wither Rose", 1, Items.WITHER_ROSE), characteristic("Chaos Mist"))
                .gives(trait("judges", "You see who deserves to die, and do 10% more to them.")
                        .strikes((one, event, strength) -> { if (deserves(event.getEntity())) more(event, JUDGEMENT * strength); }).second((one, strength) -> seeTheGuilty(one)))
                .leaves(trait("scruples", "You do 10% less to the innocent.").strikes((one, event, strength) -> { if (!deserves(event.getEntity())) more(event, -JUDGEMENT * strength); }));

        dish("twins_stew", "Twins' Stew", 0xD8A860)
                .of(item("Rabbit Stew", 1, Items.RABBIT_STEW), item("Egg", 1, Items.EGG), item("Golden Carrot", 1, Items.GOLDEN_CARROT))
                .gives(TWINS)
                .leaves(trait("foster_parent", "Baby animals follow you everywhere.").second((one, strength) -> callTheYoung(one)));

        dish("heart_of_the_deep", "Heart of the Deep", 0x1E5A68)
                .of(cut("warden", "Warden Cut", 1), item("Echo Shard", 1, Items.ECHO_SHARD), item("Golden Apple", 1, Items.GOLDEN_APPLE))
                .gives(trait("deep_heart", "4 more hearts.").attribute(Attributes.MAX_HEALTH, 8, Operation.ADD_VALUE))
                .leaves(DishRules.noticed(trait("loud_heart", "Mobs hear that heart from twice as far."), 2, mob -> true));

        dish("dragon_ragout", "Dragon Ragout", 0x9A3CB0)
                .of(item("Dragon's Breath", 1, Items.DRAGON_BREATH), cut("blaze", "Blaze Cut", 1), item("Chorus Fruit", 1, Items.CHORUS_FRUIT))
                .gives(trait("dragon_hide", "Fire and blasts hurt you half as much.").hurt((one, event, strength) -> {
                    if (event.getSource().is(DamageTypeTags.IS_FIRE) || event.getSource().is(DamageTypeTags.IS_EXPLOSION)) more(event, -DRAGON_HIDE);
                }))
                .leaves(SMOKES);

        dish("teachers_pot_roast", "Teacher's Pot Roast", 0x7A5230)
                .of(cut("evoker", "Evoker Cut", 1), item("Enchanted Book", 1, Items.ENCHANTED_BOOK), item("Potatoes", 3, Items.POTATO))
                .gives(LEARNED)
                .leaves(DishRules.prices(trait("lectures", "You lecture. Villagers charge you 10% more."), 0.1));
    }

    private Signatures() {}

    static List<Signature> all() {
        return List.copyOf(ALL);
    }

    static @Nullable Signature byId(String id) {
        for (Signature signature : ALL) if (signature.id.equals(id)) return signature;
        return null;
    }

    /** Which signature dishes a cut goes into: "Dragon Ragout", "" for none. */
    static String dishesWith(String cut) {
        if (cut.isEmpty()) return "";
        ItemStack stack = Cuts.ofId(cut, 1);
        return ALL.stream().filter(dish -> dish.needs.stream().anyMatch(need -> need.fits.test(stack))).map(dish -> dish.name).collect(Collectors.joining(", "));
    }

    // =========================
    // What they do
    // =========================

    /** This much more of the blow (a minus: less). */
    static void more(LivingHurtEvent event, float share) {
        event.setAmount(event.getAmount() * Math.max(0, 1 + share));
    }

    static void mend(LivingEntity one, float health) {
        if (one.isAlive() && one.getHealth() < one.getMaxHealth()) one.heal(health);
    }

    /** One second in so many. */
    static boolean every(LivingEntity one, int seconds) {
        return one.level().getGameTime() / 20 % seconds == 0;
    }

    static boolean isNight(LivingEntity one) {
        return net.lukario.circleofinevitability.status.Nocturnality.isNight(one);
    }

    static boolean inTheSun(LivingEntity one) {
        return one.level() instanceof ServerLevel sl && Spells.inDaylight(sl, one.blockPosition());
    }

    /** A second's worth of what comes back by itself, times 'share'. */
    static void inspire(LivingEntity one, float share) {
        if (one instanceof Player) Spells.giveSpirituality(one, Spells.spiritualityRegenOf(one) * 20 * share);
    }

    private static void drawBosses(LivingEntity one) {
        if (!(one.level() instanceof ServerLevel sl) || one instanceof Player player && (player.isCreative() || player.isSpectator())) return;
        for (Mob boss : sl.getEntitiesOfClass(Mob.class, one.getBoundingBox().inflate(BOSS_SEES), mob -> mob.isAlive() && Spells.isBoss(mob) && !Spells.isFriend(one, mob)))
            if (boss.getTarget() != one && boss.canAttack(one)) boss.setTarget(one);
    }

    /** With an empty hand. 'lucky': whether this is the one in five. */
    static void paralyse(LivingEntity one, LivingEntity struck, boolean lucky) {
        if (lucky && one.getMainHandItem().isEmpty() && isPersonShaped(struck))
            Root.apply(struck, Spells.holdLength(struck, PARALYSED), RootRestriction.MOVE, RootRestriction.ATTACK, RootRestriction.ABILITIES);
    }

    /** Upright and slender: people, villagers, illagers, the undead that were people once. */
    static boolean isPersonShaped(LivingEntity one) {
        if (one instanceof Player) return true;
        return !(one instanceof Animal) && !(one instanceof Creeper) && BodyKind.of(one) != BodyKind.SPIRIT && one.getBbHeight() >= 0.9f && one.getBbHeight() <= 3.2f && one.getBbHeight() >= one.getBbWidth() * 2.8f;
    }

    private static boolean startsAFight(LivingEntity one) {
        long now = one.level().getGameTime();
        Long last = one instanceof Player ? STRUCK.put(one.getUUID(), now) : Long.valueOf(now);
        return last == null || now - last > NEW_FIGHT;
    }

    /** It has done something it has not answered for, or it is evil through and through. */
    static boolean deserves(LivingEntity one) {
        return Spells.isEvil(one) || Crimes.isGuilty(one);
    }

    private static void seeTheGuilty(LivingEntity one) {
        if (!(one instanceof ServerPlayer player) || !(one.level() instanceof ServerLevel sl)) return;
        for (LivingEntity other : Spells.livingAround(player, sl, player.position(), JUDGES))
            if (deserves(other) && !Spells.isFriend(player, other) && player.hasLineOfSight(other)) EntitySight.show(player, other, 30);
    }

    private static void callTheYoung(LivingEntity one) {
        for (Animal young : one.level().getEntitiesOfClass(Animal.class, one.getBoundingBox().inflate(FOLLOWS), AgeableMob::isBaby))
            if (young.distanceTo(one) > CLOSE_ENOUGH) young.getNavigation().moveTo(one, 1.2);
    }

    // =========================
    // Moonlit Steak: the dark bolt
    // =========================

    static boolean hasDarkBolt(LivingEntity one) {
        return Traits.has(one, DARK_BOLT);
    }

    /** For the wheel on key 4 of whoever has eaten a Moonlit Steak. */
    static AbilityWheel.Result darkBolt(ServerPlayer player, ServerLevel sl) {
        if (!hasDarkBolt(player)) return TailDevourer.refuse(player, "That belongs to whoever has eaten a Moonlit Steak.");
        LivingEntity target = Spells.aimEnemy(player, sl, BOLT_RANGE);
        if (target == null) return TailDevourer.refuse(player, "Look at the enemy the bolt should strike.");
        darkBolt(player, target, sl);
        return AbilityWheel.Result.DONE;
    }

    static void darkBolt(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        TailDevourerFxHigher.darkBolt(caster, target, sl);
        Spells.strike(caster, target, BOLT_DAMAGE);
    }
}
