package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.item.BeyonderCharacteristicItem;
import net.lukario.circleofinevitability.item.ModItems;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Real-server checks for the Mist Sphere's deals (part 2: Contracts, Under the Table, ItemWorth, Breach, Swindlers):
 * worth and prices, every branch of an offer, the store, truce / hire / bribe on a real mob, renewals, keeping to term,
 * the Ledger's cancel, a breach and its price, swindles both ways, bosses, stubbornness and trust. Named
 * chaos_mist_contract_*, run with -PonlyTests=chaos_mist_contract (or chaos_mist for every part).
 */
public final class ChaosMistContractGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("chaos_mist_contract_item_worth", () -> ChaosMistContractGameTests::itemWorth);
        FUNCTIONS.register("chaos_mist_contract_price", () -> ChaosMistContractGameTests::price);
        FUNCTIONS.register("chaos_mist_contract_decide", () -> ChaosMistContractGameTests::decide);
        FUNCTIONS.register("chaos_mist_contract_saved", () -> ChaosMistContractGameTests::saved);
        FUNCTIONS.register("chaos_mist_contract_truce", () -> ChaosMistContractGameTests::truce);
        FUNCTIONS.register("chaos_mist_contract_hire", () -> ChaosMistContractGameTests::hire);
        FUNCTIONS.register("chaos_mist_contract_bribe", () -> ChaosMistContractGameTests::bribe);
        FUNCTIONS.register("chaos_mist_contract_renew", () -> ChaosMistContractGameTests::renew);
        FUNCTIONS.register("chaos_mist_contract_kept", () -> ChaosMistContractGameTests::kept);
        FUNCTIONS.register("chaos_mist_contract_breach", () -> ChaosMistContractGameTests::breach);
        FUNCTIONS.register("chaos_mist_contract_swindle", () -> ChaosMistContractGameTests::swindle);
        FUNCTIONS.register("chaos_mist_contract_refusals", () -> ChaosMistContractGameTests::refusals);
        FUNCTIONS.register("chaos_mist_contract_boss", () -> ChaosMistContractGameTests::boss);
        FUNCTIONS.register("chaos_mist_contract_taken", () -> ChaosMistContractGameTests::taken);
        FUNCTIONS.register("chaos_mist_contract_listeners", () -> ChaosMistContractGameTests::listeners);
        FUNCTIONS.register("chaos_mist_contract_hook", () -> ChaosMistContractGameTests::hook);
    }
    private ChaosMistContractGameTests() {}

    private static final double EPS = 1e-6;
    private static final Contracts.Rolls FAIR = Contracts.Rolls.FAIR;
    /** A mob one Sequence above the player: only such a mob can still swindle (round 2). Price as at a level gap. */
    private static final Contracts.Standing ABOVE = new Contracts.Standing(0, true);

    /** A test player holding the sphere in the main hand, Gray at 0, nothing in the other hand. */
    private static ServerPlayer bearer(GameTestHelper h, String name) {
        ServerPlayer p = UniquenessTestKit.bearer(h, ChaosMist.UNIQUENESS, Hold.HAND, name);
        GrayBar.set(p, 0);
        ContractStore.wipe(p);
        return p;
    }

    private static Zombie zombie(GameTestHelper h) {
        return TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, 2));
    }

    /** Diamonds in the player's other hand worth about 'ratio' times the mob's price (rounded up to a whole diamond). */
    private static ItemStack diamondsFor(ServerPlayer p, double price, double ratio) {
        return payFor(p, Items.DIAMOND, price, ratio);
    }

    /** Emeralds the same way: smaller coins, so the ratio lands closer to the one asked for. */
    private static ItemStack emeraldsFor(ServerPlayer p, double price, double ratio) {
        return payFor(p, Items.EMERALD, price, ratio);
    }

    private static ItemStack payFor(ServerPlayer p, net.minecraft.world.item.Item item, double price, double ratio) {
        double per = ItemWorth.perItem(new ItemStack(item));
        ItemStack stack = new ItemStack(item, Math.clamp((int) Math.ceil(ratio * price / per), 1, 64));
        p.setItemInHand(InteractionHand.OFF_HAND, stack);
        return p.getItemInHand(InteractionHand.OFF_HAND);
    }

    // =========================
    // Pure parts
    // =========================

    private static void itemWorth(GameTestHelper h) {
        ItemStack emerald = new ItemStack(Items.EMERALD), diamond = new ItemStack(Items.DIAMOND);
        h.assertTrue(ItemWorth.perItem(emerald) >= ChaosMistTuning.WORTH_PER_COIN, "An emerald is worth at least a coin's worth");
        h.assertTrue(ItemWorth.perItem(diamond) >= 3 * ChaosMistTuning.WORTH_PER_COIN, "A diamond is three coins");
        h.assertTrue(Math.abs(ItemWorth.worth(new ItemStack(Items.DIAMOND, 5)) - 5 * ItemWorth.perItem(diamond)) < EPS,
                "A stack is its items added up");
        h.assertTrue(ItemWorth.perItem(ItemStack.EMPTY) == 0 && !ItemWorth.tradeable(ItemStack.EMPTY), "An empty hand is worth nothing");
        h.assertTrue(!ItemWorth.tradeable(new ItemStack(ModItems.CHAOS_MIST.get()))
                && ItemWorth.perItem(new ItemStack(ModItems.CHAOS_MIST.get())) == 0, "A sealed artifact is never sold");
        ItemStack strong = BeyonderCharacteristicItem.of("Wanderer", 5), weak = BeyonderCharacteristicItem.of("Wanderer", 9);
        h.assertTrue(ItemWorth.perItem(strong) >= ItemWorth.characteristicWorth(5)
                && ItemWorth.perItem(strong) > ItemWorth.perItem(weak) && ItemWorth.perItem(weak) > ItemWorth.perItem(diamond),
                "Beyonder ingredients are worth most, the stronger the more");
        h.assertTrue(Math.abs(ItemWorth.characteristicWorth(0) - 100 * ChaosMistTuning.WORTH_PER_CHARACTERISTIC_STEP) < EPS,
                "A Sequence 0 characteristic is 100 steps");
        h.assertTrue(ItemWorth.perItem(new ItemStack(Items.NETHER_STAR)) > ItemWorth.perItem(new ItemStack(Items.STONE)),
                "A prized thing beats a stone");
        h.assertTrue(ItemWorth.perItem(new ItemStack(Items.BREAD)) > ItemWorth.perItem(new ItemStack(Items.STICK)), "Food is worth its nutrition");
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD), worn = new ItemStack(Items.DIAMOND_SWORD);
        worn.setDamageValue(worn.getMaxDamage() - 1);
        h.assertTrue(ItemWorth.perItem(sword) > ItemWorth.perItem(worn), "A worn tool is worth less than a fresh one");
        h.assertTrue(ItemWorth.countFor(10, 64, 25) == 3 && ItemWorth.countFor(10, 2, 25) == 2
                && ItemWorth.countFor(10, 64, 0) == 1 && ItemWorth.countFor(0, 64, 25) == 0, "countFor: enough, at most the stack");
        h.succeed();
    }

    private static void price(GameTestHelper h) {
        double zombie = Contracts.price(20, true, false, -1, false, 0, 0);
        h.assertTrue(Math.abs(zombie - (ChaosMistTuning.PRICE_BASE + 20 * ChaosMistTuning.PRICE_PER_HEALTH + ChaosMistTuning.PRICE_HOSTILE)) < EPS,
                "A zombie: base, health and hostility");
        h.assertTrue(Contracts.price(20, true, true, -1, false, 0, 0) > zombie, "Dearer while it is hunting you");
        h.assertTrue(Contracts.price(20, false, false, -1, false, 0, 0) < zombie, "A peaceful mob is cheaper");
        h.assertTrue(Contracts.price(20, true, false, 5, false, 0, 0) > Contracts.price(20, true, false, 9, false, 0, 0)
                && Contracts.price(20, true, false, 9, false, 0, 0) > zombie, "A Beyonder asks more, the stronger the more");
        h.assertTrue(Math.abs(Contracts.price(20, true, false, -1, true, 0, 0) - zombie * ChaosMistTuning.PRICE_BOSS_SCALE) < EPS, "A boss asks double");
        h.assertTrue(Contracts.price(20, true, false, -1, false, 2, 0) > Contracts.price(20, true, false, -1, false, 1, 0),
                "Every refusal makes it dearer");
        h.assertTrue(Math.abs(Contracts.price(20, true, false, -1, false, 99, 0)
                - Contracts.price(20, true, false, -1, false, ChaosMistTuning.STUBBORN_MAX_STACKS, 0)) < EPS, "...up to a cap");
        h.assertTrue(Contracts.price(20, true, false, -1, false, 0, 1) < zombie, "A kept deal makes it cheaper (trust)");
        h.succeed();
    }

    private static void decide(GameTestHelper h) {
        double price = 20, per = 10;
        Contracts.Terms t = Contracts.decide(0, 10, price, false, true, true, FAIR);
        h.assertTrue(t.result() == Contracts.Result.REFUSED && t.refusal() == Contracts.Refusal.WORTHLESS && t.taken() == 0, "Worthless");
        t = Contracts.decide(per, 1, price, false, true, true, FAIR);                     // 0.5 of the price
        h.assertTrue(t.refusal() == Contracts.Refusal.TOO_LITTLE, "Below the floor: scoffed at");
        t = Contracts.decide(per, 16, 200, false, true, true, new Contracts.Rolls(.99, 1, 1));   // 0.8 of the price
        h.assertTrue(t.refusal() == Contracts.Refusal.HAGGLED, "Under the price: it may think it over and refuse");
        t = Contracts.decide(per, 16, 200, false, true, true, FAIR);
        h.assertTrue(t.deal() && t.kind() == Contract.Kind.BRIBE && t.ticks() < ChaosMistTuning.BRIBE_SECONDS * 20,
                "...or take it as a short bribe");
        t = Contracts.decide(per, 2, price, false, true, true, FAIR);                     // exactly the price
        h.assertTrue(t.deal() && t.kind() == Contract.Kind.BRIBE && t.ticks() == ChaosMistTuning.BRIBE_SECONDS * 20, "The price: a bribe");
        t = Contracts.decide(per, 3, price, false, true, true, FAIR);                     // 1.5
        h.assertTrue(t.deal() && t.kind() == Contract.Kind.TRUCE, "Half again: a truce");
        t = Contracts.decide(per, 5, price, false, true, true, FAIR);                     // 2.5
        h.assertTrue(t.deal() && t.kind() == Contract.Kind.HIRE, "Two and a half times: a hire");
        h.assertTrue(Contracts.decide(per, 5, price, false, false, true, FAIR).kind() == Contract.Kind.TRUCE, "Cannot fight: a truce");
        h.assertTrue(Contracts.decide(per, 5, price, false, true, false, FAIR).kind() == Contract.Kind.TRUCE, "No room for a hire: a truce");
        t = Contracts.decide(per, 64, price, false, true, true, FAIR);
        h.assertTrue(t.taken() == (int) Math.ceil(ChaosMistTuning.MAX_USEFUL_RATIO * price / per) && t.taken() < 64,
                "It takes only what it wants: the rest stays in your hand");
        h.assertTrue(Contracts.decide(per, 8, price, false, true, true, FAIR).ticks() > Contracts.decide(per, 5, price, false, true, true, FAIR).ticks(),
                "More paid, a longer term");
        h.assertTrue(Contracts.term(Contract.Kind.TRUCE, 99) == (int) Math.round(ChaosMistTuning.TRUCE_SECONDS * 20 * ChaosMistTuning.TERM_MAX_SCALE),
                "...up to a cap");
        // bosses
        h.assertTrue(Contracts.decide(per, 5, price, true, true, true, FAIR).refusal() == Contracts.Refusal.BOSS, "A boss refuses 2.5x");
        h.assertTrue(Contracts.decide(per, 8, price, true, true, true, new Contracts.Rolls(.9, 1, 1)).refusal() == Contracts.Refusal.BOSS,
                "...and mostly refuses 4x");
        t = Contracts.decide(per, 8, price, true, true, true, new Contracts.Rolls(0, 1, 1));
        h.assertTrue(t.deal() && t.kind() != Contract.Kind.HIRE, "A boss that takes it is never hired");
        // swindlers
        t = Contracts.decide(per, 3, price, false, true, true, new Contracts.Rolls(0, 0, 0));
        h.assertTrue(t.result() == Contracts.Result.SWINDLED && t.taken() == 3 && t.kind() == null, "A swindle that takes everything");
        t = Contracts.decide(per, 3, price, false, true, true, new Contracts.Rolls(0, 0, .99));
        h.assertTrue(t.deal() && t.hiddenCost(), "A swindle with a hidden cost");
        h.assertTrue(!Contracts.decide(per, 3, price, false, true, true, new Contracts.Rolls(0, ChaosMistTuning.SWINDLE_CHANCE, 0)).hiddenCost()
                && Contracts.decide(per, 3, price, false, true, true, new Contracts.Rolls(0, ChaosMistTuning.SWINDLE_CHANCE, 0)).deal(),
                "At the swindle chance it is an honest deal");
        h.succeed();
    }

    private static void saved(GameTestHelper h) {
        ServerPlayer p = bearer(h, "cm-saved");
        long now = h.getLevel().getGameTime();
        Contract c = Contract.open(p.getUUID(), java.util.UUID.randomUUID(), "Zombie", Contract.Kind.HIRE, 30, 18, now, 200, true);
        Contract back = Contract.load(c.save());
        h.assertTrue(c.equals(back), "A contract reads back as it was saved");
        h.assertTrue(Contract.load(new net.minecraft.nbt.CompoundTag()) == null, "A tag that is no contract reads as none");
        h.assertTrue(c.ticksLeft(now) == 200 && !c.due(now) && c.due(now + 200) && Math.abs(c.surplus() - 12) < EPS, "Term and surplus");
        ContractStore.put(p, c);
        h.assertTrue(ContractStore.open(p).size() == 1 && ContractStore.with(p, c.mob()) != null && ContractStore.find(p, c.id()) != null, "Stored");
        ContractStore.update(p, c.id(), one -> one.as(Contract.Kind.TRUCE));
        h.assertTrue(ContractStore.find(p, c.id()).kind() == Contract.Kind.TRUCE, "Updated in place");
        for (int i = 0; i < ChaosMistTuning.CONTRACT_HISTORY + 4; i++) {
            Contract one = Contract.open(p.getUUID(), java.util.UUID.randomUUID(), "Cow", Contract.Kind.TRUCE, 1, 1, now, 20, false);
            ContractStore.put(p, one);
            ContractStore.close(p, one.closed(Contract.State.KEPT, now));
        }
        h.assertTrue(ContractStore.open(p).size() == 1, "Closing moves a deal out of the open list");
        h.assertTrue(ContractStore.history(p).size() == ChaosMistTuning.CONTRACT_HISTORY, "The history keeps the last few");
        h.assertTrue(p.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG).contains(ContractStore.TAG),
                "Kept in the part of the player's data that outlives death");
        h.succeed();
    }

    // =========================
    // On a real mob
    // =========================

    private static void truce(GameTestHelper h) {
        ServerPlayer p = bearer(h, "cm-truce");
        Zombie z = zombie(h);
        double price = Contracts.price(z, p);
        ItemStack stack = emeraldsFor(p, price, 1.8);
        int before = stack.getCount();
        Contracts.Offer o = Contracts.offer(p, z, stack, FAIR);
        h.assertTrue(o.deal() && o.contract().kind() == Contract.Kind.TRUCE, "1.8x its price: a truce");
        h.assertTrue(stack.getCount() == before - o.terms().taken() && o.terms().taken() > 0, "The diamonds were taken from the hand");
        h.assertTrue(Contracts.isBound(p, z) && Contracts.with(p, z) != null && Contracts.kindOf(z) == Contract.Kind.TRUCE, "Bound on both sides");
        h.assertTrue(Contracts.spares(z, p), "It spares its party");
        z.setTarget(p);
        h.assertTrue(z.getTarget() != p, "It cannot pick its party as a target");
        h.assertTrue(!ChaosMistKeys.Hooks.isEnemy.test(p, z), "A mob under a truce is no enemy for sneak + R");
        h.assertTrue(GrayBar.get(p) > 0, "A deal made pays Gray");
        h.succeed();
    }

    private static void hire(GameTestHelper h) {
        ServerPlayer p = bearer(h, "cm-hire");
        Zombie z = zombie(h);
        Contracts.Offer o = Contracts.offer(p, z, emeraldsFor(p, Contracts.price(z, p), 3), FAIR);
        h.assertTrue(o.deal() && o.contract().kind() == Contract.Kind.HIRE, "3x its price: a hire");
        h.assertTrue(Marionette.isMarionetteOf(z, p) && Contracts.HIRE_GROUP.equals(Marionette.groupOf(z)), "It fights for you, in its own group");
        h.assertTrue(Contracts.hired(p) == 1 && !Contracts.spares(z, p), "Counted as hired (a hire is no truce)");
        h.assertTrue(Contracts.cancel(p, o.contract().id()), "The Ledger can end it early");
        h.assertTrue(!Marionette.isMarionette(z) && !Contracts.isBound(p, z) && Contracts.open(p).isEmpty(), "...the strings are cut and it is unbound");
        h.assertTrue(Contracts.history(p).getLast().state() == Contract.State.CANCELLED, "...a fair end, in the history");
        h.succeed();
    }

    private static void bribe(GameTestHelper h) {
        ServerPlayer p = bearer(h, "cm-bribe");
        Zombie z = zombie(h);
        Contracts.Offer o = Contracts.offer(p, z, emeraldsFor(p, Contracts.price(z, p), 1.05), FAIR);
        h.assertTrue(o.deal() && o.contract().kind() == Contract.Kind.BRIBE, "About its price: a bribe to leave");
        h.assertTrue(net.lukario.circleofinevitability.status.Fear.isAfraid(z), "It walks away from you");
        h.assertTrue(Contracts.spares(z, p), "...and leaves you alone");
        h.succeed();
    }

    private static void renew(GameTestHelper h) {
        ServerPlayer p = bearer(h, "cm-renew");
        Zombie z = zombie(h);
        Contracts.Offer first = Contracts.offer(p, z, emeraldsFor(p, Contracts.price(z, p), 1.6), FAIR);
        long now = h.getLevel().getGameTime();
        int left = first.contract().ticksLeft(now);
        Contracts.Offer again = Contracts.offer(p, z, emeraldsFor(p, Contracts.price(z, p), 1.6), FAIR);
        h.assertTrue(again.renewed() && again.contract().id().equals(first.contract().id()), "Paying again renews the same deal");
        h.assertTrue(again.contract().ticksLeft(now) > left && Contracts.open(p).size() == 1, "...with a longer term, still one deal");
        Contracts.Offer up = Contracts.offer(p, z, emeraldsFor(p, Contracts.price(z, p), 3), FAIR);
        h.assertTrue(up.contract().kind() == Contract.Kind.HIRE && Marionette.isMarionetteOf(z, p), "Paid up to the hire price, the truce becomes a hire");
        h.assertTrue(up.contract().ticksLeft(now) <= ChaosMistTuning.TERM_MAX_TICKS, "Never past the longest term");
        h.succeed();
    }

    private static void kept(GameTestHelper h) {
        ServerPlayer p = bearer(h, "cm-kept");
        Zombie z = zombie(h);
        List<Contract> kept = new ArrayList<>();
        Contracts.onKept((player, c) -> { if (player == p) kept.add(c); });
        Contracts.Offer o = Contracts.offer(p, z, emeraldsFor(p, Contracts.price(z, p), 1.6), FAIR);
        double priceBefore = Contracts.price(z, p);
        double gray = GrayBar.get(p);
        long now = h.getLevel().getGameTime();
        ContractStore.update(p, o.contract().id(), c -> c.renewed(now, 0, c.price()));   // its term is over now
        Contracts.checkTerms(p);
        h.assertTrue(Contracts.open(p).isEmpty() && Contracts.history(p).getLast().state() == Contract.State.KEPT, "A deal at its term is kept");
        h.assertTrue(!Contracts.isBound(p, z), "...and the mob is free");
        h.assertTrue(GrayBar.get(p) > gray, "Keeping a deal pays Gray");
        h.assertTrue(kept.size() == 1, "onKept heard it");
        h.assertTrue(Contracts.price(z, p) < priceBefore, "It trusts you now: cheaper next time");
        h.succeed();
    }

    private static void breach(GameTestHelper h) {
        ServerPlayer p = bearer(h, "cm-breach");
        Zombie z = zombie(h);
        ServerLevel sl = h.getLevel();
        Contracts.offer(p, z, emeraldsFor(p, Contracts.price(z, p), 1.6), FAIR);
        GrayBar.set(p, 50);
        float health = p.getHealth();
        z.hurtServer(sl, sl.damageSources().playerAttack(p), 1f);
        h.assertTrue(!Contracts.isBound(p, z) && Contracts.open(p).isEmpty(), "Hitting it breaks the deal");
        h.assertTrue(Contracts.history(p).getLast().state() == Contract.State.BROKEN, "...broken, in the history");
        float expected = ContractBreach.damage(p.getMaxHealth());
        h.assertTrue(health - p.getHealth() >= expected - .01f, "The shadows take " + expected + " through armour");
        h.assertTrue(p.hasEffect(MobEffects.WITHER), "...and wither you");
        h.assertTrue(GrayBar.get(p) <= 50 - ChaosMistTuning.BREACH_GRAY_LOSS + EPS, "...and the bar loses Gray");
        h.assertTrue(ContractStore.burned(z, p.getUUID()), "It will not deal with you again for a while");
        ItemStack more = emeraldsFor(p, Contracts.price(z, p), 3);
        int count = more.getCount();
        Contracts.Offer o = Contracts.offer(p, z, more, FAIR);
        h.assertTrue(!o.deal() && o.terms().refusal() == Contracts.Refusal.BURNED && more.getCount() == count, "...and takes nothing");
        h.succeed();
    }

    private static void swindle(GameTestHelper h) {
        ServerPlayer p = bearer(h, "cm-swindle");
        Zombie z = zombie(h);
        FortuneBars.set(p, FortuneBars.Bar.HEX, 0);
        ItemStack stack = emeraldsFor(p, Contracts.price(z, p), 1.6);
        int count = stack.getCount();
        Contracts.Offer o = Contracts.offer(p, z, stack, new Contracts.Rolls(0, 0, 0), ABOVE);
        h.assertTrue(o.terms().result() == Contracts.Result.SWINDLED && !o.deal() && stack.getCount() < count, "A swindler takes it and gives nothing");
        h.assertTrue(!Contracts.isBound(p, z) && Guilt.isGuilty(z, p), "No deal, and the swindler is guilty");
        Zombie other = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(0, 1, 2));
        o = Contracts.offer(p, other, emeraldsFor(p, Contracts.price(other, p), 1.6), new Contracts.Rolls(0, 0, .99), ABOVE);
        h.assertTrue(o.deal() && o.contract().hiddenCost(), "Another makes the deal, with a hidden cost");
        h.assertTrue(FortuneBars.get(p, FortuneBars.Bar.HEX) >= ChaosMistTuning.SWINDLE_HEX - EPS, "...paid in Hex");
        h.succeed();
    }

    private static void refusals(GameTestHelper h) {
        ServerPlayer p = bearer(h, "cm-refuse");
        Zombie z = zombie(h);
        double price = Contracts.price(z, p);
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.STICK));
        ItemStack stick = p.getOffhandItem();
        Contracts.Offer o = Contracts.offer(p, z, stick, FAIR);
        h.assertTrue(!o.deal() && o.terms().refusal() == Contracts.Refusal.TOO_LITTLE && stick.getCount() == 1, "A stick is scoffed at, and kept");
        h.assertTrue(ContractStore.refusals(z, p.getUUID()) == 1 && Contracts.price(z, p) > price, "It remembers, and asks more");
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.CHAOS_MIST.get()));
        h.assertTrue(Contracts.offer(p, z, p.getOffhandItem(), FAIR).terms().refusal() == Contracts.Refusal.NOT_FOR_SALE,
                "The mist will not broker a sealed artifact");
        Contracts.offer(p, z, emeraldsFor(p, Contracts.price(z, p), 1.6), FAIR);
        h.assertTrue(ContractStore.refusals(z, p.getUUID()) == 0, "A deal made forgets the refusals");
        h.succeed();
    }

    private static void boss(GameTestHelper h) {
        ServerPlayer p = bearer(h, "cm-boss");
        Zombie z = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, 2), 400f, 400f);
        h.assertTrue(Contracts.isBoss(z) && !Contracts.canFight(z), "A 400-health mob is a boss, never for hire");
        ItemStack stack = diamondsFor(p, Contracts.price(z, p), 2);
        int count = stack.getCount();
        Contracts.Offer o = Contracts.offer(p, z, stack, FAIR);
        h.assertTrue(!o.deal() && o.terms().refusal() == Contracts.Refusal.BOSS && stack.getCount() == count, "It will not be bought for twice its price");
        h.succeed();
    }

    private static void taken(GameTestHelper h) {
        ServerPlayer p = bearer(h, "cm-taken-a");
        ServerPlayer q = bearer(h, "cm-taken-b");
        Zombie z = zombie(h);
        Contracts.offer(p, z, emeraldsFor(p, Contracts.price(z, p), 1.6), FAIR);
        ItemStack stack = emeraldsFor(q, Contracts.price(z, q), 3);
        int count = stack.getCount();
        Contracts.Offer o = Contracts.offer(q, z, stack, FAIR);
        h.assertTrue(!o.deal() && o.terms().refusal() == Contracts.Refusal.TAKEN && stack.getCount() == count, "A mob bound to someone else refuses");
        h.assertTrue(!Contracts.spares(z, q), "...and spares only its own party");
        h.succeed();
    }

    private static void listeners(GameTestHelper h) {
        ServerPlayer p = bearer(h, "cm-listen");
        Zombie z = zombie(h);
        List<String> heard = new ArrayList<>();
        Contracts.onMade((player, c) -> { if (player == p) heard.add("made"); });
        Contracts.onBroken((player, c) -> { if (player == p) heard.add("broken"); });
        Contracts.onEnded((player, c) -> { if (player == p) heard.add("ended " + c.state()); });
        Contracts.onSwindled((player, mob, all) -> { if (player == p) heard.add("swindled"); });
        Contracts.offer(p, z, emeraldsFor(p, Contracts.price(z, p), 1.6), FAIR);
        Contracts.breach(p, z);
        h.assertTrue(heard.equals(List.of("made", "ended BROKEN", "broken")), "Made, ended, broken in that order: " + heard);
        h.succeed();
    }

    /** The R tap reaches Under the Table through the wiring. */
    private static void hook(GameTestHelper h) {
        ChaosMistWiring.connect();
        h.assertTrue(ChaosMistWiring.connected(), "The parts are joined");
        ServerPlayer p = bearer(h, "cm-hook");
        Zombie z = zombie(h);
        ItemStack stack = emeraldsFor(p, Contracts.price(z, p), 1.6);
        h.assertTrue(ChaosMistKeys.Hooks.underTheTable.offer(p, z, stack), "Something changed hands (a deal, or a swindle)");
        h.assertTrue(!ChaosMistKeys.Hooks.underTheTable.offer(p, z, ItemStack.EMPTY), "An empty hand offers nothing");
        h.succeed();
    }
}
