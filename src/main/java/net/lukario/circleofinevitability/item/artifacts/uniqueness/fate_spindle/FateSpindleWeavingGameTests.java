package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.PathwayAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdict;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictPast;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.FateWeave;
import net.lukario.circleofinevitability.combat.FiledDamage;
import net.lukario.circleofinevitability.combat.Flank;
import net.lukario.circleofinevitability.combat.PassedOn;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.DamageLink;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Real-server checks for part 3 of The Fate Spindle: SpindleWeaves, Fate Weaving, Web of Fate, Tangle and Scar the Past, and that
 * nothing of it runs in circles. A test's player never ticks. The rooms stand side by side, so whatever reaches 24 blocks is made
 * small (SMALL) for the one moment in which it looks round.
 * Run with -PonlyTests=fate_spindle_weaving.
 */
public final class FateSpindleWeavingGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("fate_spindle_weaving_moment", () -> FateSpindleWeavingGameTests::moment);
        FUNCTIONS.register("fate_spindle_weaving_comes_once", () -> FateSpindleWeavingGameTests::comesOnce);
        FUNCTIONS.register("fate_spindle_weaving_paid", () -> FateSpindleWeavingGameTests::paid);
        FUNCTIONS.register("fate_spindle_weaving_whole_web", () -> FateSpindleWeavingGameTests::wholeWeb);
        FUNCTIONS.register("fate_spindle_weaving_sewn", () -> FateSpindleWeavingGameTests::sewn);
        FUNCTIONS.register("fate_spindle_weaving_told", () -> FateSpindleWeavingGameTests::told);
        FUNCTIONS.register("fate_spindle_weaving_sky_and_lightning", () -> FateSpindleWeavingGameTests::skyAndLightning);
        FUNCTIONS.register("fate_spindle_weaving_fire", () -> FateSpindleWeavingGameTests::fire);
        FUNCTIONS.register("fate_spindle_weaving_web", () -> FateSpindleWeavingGameTests::web);
        FUNCTIONS.register("fate_spindle_weaving_web_choice", () -> FateSpindleWeavingGameTests::webChoice);
        FUNCTIONS.register("fate_spindle_weaving_web_of_two", () -> FateSpindleWeavingGameTests::webOfTwo);
        FUNCTIONS.register("fate_spindle_weaving_no_circles", () -> FateSpindleWeavingGameTests::noCircles);
        FUNCTIONS.register("fate_spindle_weaving_tangle", () -> FateSpindleWeavingGameTests::tangle);
        FUNCTIONS.register("fate_spindle_weaving_tangle_filed", () -> FateSpindleWeavingGameTests::tangleFiled);
        FUNCTIONS.register("fate_spindle_weaving_tangle_list", () -> FateSpindleWeavingGameTests::tangleList);
        FUNCTIONS.register("fate_spindle_weaving_next_death", () -> FateSpindleWeavingGameTests::nextDeath);
        FUNCTIONS.register("fate_spindle_weaving_next_death_least", () -> FateSpindleWeavingGameTests::nextDeathLeast);
        FUNCTIONS.register("fate_spindle_weaving_scar", () -> FateSpindleWeavingGameTests::scar);
        FUNCTIONS.register("fate_spindle_weaving_flank", () -> FateSpindleWeavingGameTests::flank);
        FUNCTIONS.register("fate_spindle_weaving_ends", () -> FateSpindleWeavingGameTests::ends);
    }
    private FateSpindleWeavingGameTests() {}

    private static final Uniqueness U = FateSpindle.UNIQUENESS;
    private static final int SEALED = FateSpindle.SEALED, UNSEALED = FateSpindle.UNSEALED;
    /** Reaches everything in a test and nothing next door. */
    private static final double SMALL = 3.5;
    private static final double EPS = .02;

    /** The ids of the spindle's weaves that came true. */
    private static final List<UUID> TRUE = new ArrayList<>();
    private static boolean listening;

    // =========================
    // Set-up
    // =========================

    private static ServerPlayer bearer(GameTestHelper h, int mode) {
        if (!listening) {
            listening = true;
            SpindleWeaves.onCameTrue((player, foe, weave) -> TRUE.add(weave.id()));
        }
        ServerPlayer p = UniquenessTestKit.bearer(h, U, Hold.HAND, mode, "weaving-test");
        h.addCleanup(ok -> {
            Tangle.end(p);
            ScarThePast.end(p);
            WebOfFate.end(p);
            FateWeave.byWeaver(p).forEach(FateWeave::unpick);
        });
        return p;
    }

    /** A plain creature that stays what it is, with nothing in its hands. */
    private static <T extends Mob> T mob(GameTestHelper h, EntityType<T> type, double x, double z, float max) {
        T mob = TestKit.dummy(h, type, new BlockPos(1, 1, 1));
        BeyonderMobs.roll(mob);
        BeyonderMobs.clear(mob);
        for (InteractionHand hand : InteractionHand.values()) mob.setItemInHand(hand, ItemStack.EMPTY);
        TestKit.health(mob, max, max);
        Vec3 at = h.absoluteVec(new Vec3(x, 1, z));
        mob.setPos(at.x, at.y, at.z);
        mob.setNoGravity(true);
        return mob;
    }

    /** A foe without armour: what it is struck with is what it loses. */
    private static Mob foe(GameTestHelper h, double x, double z, float max) {
        return mob(h, EntityTypes.PILLAGER, x, z, max);
    }

    /** A blow by one creature on another. */
    private static void strikes(LivingEntity striker, LivingEntity victim, float amount) {
        ServerLevel sl = (ServerLevel) victim.level();
        victim.invulnerableTime = 0;
        victim.hurtServer(sl, sl.damageSources().mobAttack(striker), amount);
    }

    private static boolean has(LivingEntity one, double health) {
        return TestKit.near(one.getHealth(), health, EPS);
    }

    private static void aim(ServerPlayer p, LivingEntity foe) {
        Spells.faceNow(p, foe.getBoundingBox().getCenter());
    }

    /** Its fate comes now: a sentence about its own kill is told. */
    private static FateWeave.Weave comes(ServerPlayer p, LivingEntity foe, FateWeave.Then then) {
        FateWeave.Weave weave = SpindleWeaves.weave(p, foe, FateWeave.when("kills"), then, SpindleTuning.FATE_STRENGTH, 200, false);
        FateWeave.tell(foe, "kills", null);
        return weave;
    }

    // =========================
    // Fate Weaving
    // =========================

    /** 2 to 9.5 seconds, all over that time, and always the same for one weave. */
    private static void moment(GameTestHelper h) {
        int early = 0, late = 0, least = SpindleTuning.FATE_SOONEST, most = SpindleTuning.FATE_LATEST;
        for (int i = 0; i < 600; i++) {
            UUID id = UUID.randomUUID();
            int moment = FateWeaving.moment(id);
            h.assertTrue(moment >= least && moment <= most && moment == FateWeaving.moment(id), "Out of its time: " + moment);
            if (moment < least + (most - least) / 4) early++;
            if (moment > most - (most - least) / 4) late++;
        }
        h.assertTrue(early > 60 && late > 60, "Nobody knows when: " + early + " early, " + late + " late");
        h.assertTrue(most + 2 * FateWeave.CHECK_EVERY <= SpindleTuning.FATE_TICKS, "The last moment still comes before it runs out");
        h.succeed();
    }

    /** It waits at least 2 seconds, comes within 10, and once. */
    private static void comesOnce(GameTestHelper h) {
        ServerPlayer p = bearer(h, SEALED);
        Mob foe = foe(h, 1.5, 2.5, 140);
        h.assertTrue(FateWeaving.weave(p, foe, FateWeave.then("backfire"), 100), "Woven");
        h.assertTrue(FateWeaving.weave(p, foe, FateWeave.then("backfire"), 100) && FateWeave.count(foe) == 1, "The same again takes the older one's place");
        h.assertTrue(SpindleWeaves.sewn(p, foe) == 0, "It is none of those a blow sews");
        UUID id = FateWeave.of(foe).getFirst().id();
        h.runAfterDelay(SpindleTuning.FATE_SOONEST - 5, () -> h.assertTrue(has(foe, 140) && FateWeave.count(foe) == 1, "Not yet: " + foe.getHealth()));
        h.runAfterDelay(SpindleTuning.FATE_TICKS + 5, () -> {
            h.assertTrue(has(foe, 80), "It came, once: " + foe.getHealth());
            h.assertTrue(FateWeave.count(foe) == 0 && TRUE.stream().filter(id::equals).count() == 1, "Told once, and nothing waits any more");
            h.succeed();
        });
    }

    /** The price stands in the list and is paid when it is woven, never otherwise. */
    private static void paid(GameTestHelper h) {
        ServerPlayer p = bearer(h, SEALED);
        ServerLevel sl = p.level();
        Mob foe = foe(h, 1.5, 2.5, 140), boss = foe(h, 0.5, 2.5, 400);
        int[] done = {0};
        float full = p.getHealth();
        Spells.faceNow(p, p.getEyePosition().add(0, 5, 0.01));
        FateWeaving.open(p, sl, () -> done[0]++);
        h.assertTrue(AbilityList.openFor(p) == null, "Nobody looked at: no list");

        aim(p, foe);
        FateWeaving.open(p, sl, () -> done[0]++);
        AbilityList list = AbilityList.openFor(p);
        float price = FateWeaving.price(p, foe, false);
        h.assertTrue(list != null && list.id().equals(FateWeaving.LIST) && list.rows().size() == 3, "Three fates while the eye is closed");
        h.assertTrue(list.rows().stream().allMatch(row -> row.detail().equals("costs " + FateWeaving.number(price) + " health")), "Each says its price: " + list.rows().getFirst().detail());
        h.assertTrue(price == SpindleTuning.BACKLASH_WEAVE && FateWeaving.price(p, boss, false) > price, "A boss costs more");
        AbilityList.handleChoice(p, FateWeaving.LIST, List.of());
        h.assertTrue(p.getHealth() == full && FateWeave.count(foe) == 0, "Closing costs nothing");

        FateWeaving.open(p, sl, () -> done[0]++);
        ItemStack spindle = p.getMainHandItem().copy();
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        AbilityList.handleChoice(p, FateWeaving.LIST, List.of(0));
        h.assertTrue(done[0] == 0 && p.getHealth() == full && FateWeave.count(foe) == 0, "The spindle was put away meanwhile");
        p.setItemInHand(InteractionHand.MAIN_HAND, spindle);

        FateWeaving.open(p, sl, () -> done[0]++);
        Vec3 stood = foe.position();
        foe.setPos(stood.x, stood.y + SpindleTuning.FATE_REACH + 5, stood.z);
        AbilityList.handleChoice(p, FateWeaving.LIST, List.of(0));
        h.assertTrue(done[0] == 0 && p.getHealth() == full && FateWeave.count(foe) == 0, "It was out of reach by then");
        foe.setPos(stood.x, stood.y, stood.z);

        FateWeaving.open(p, sl, () -> done[0]++);
        AbilityList.handleChoice(p, FateWeaving.LIST, List.of(1));
        h.assertTrue(done[0] == 1 && FateWeave.count(foe) == 1 && FateWeave.of(foe).getFirst().then() == FateWeaving.FIRE, "Woven, and it counts as cast");
        h.assertTrue(TestKit.near(p.getHealth(), full - price, EPS) && FateDebt.fraction(p) > 0, "Paid: " + p.getHealth());

        float left = p.getHealth();
        p.setHealth(1);
        h.assertTrue(!FateWeaving.weave(p, foe, FateWeaving.SKY, 100) && FateWeave.count(foe) == 1 && p.getHealth() == 1, "Nothing left to pay with: not woven");
        p.setHealth(left);
        U.setMode(p.getMainHandItem(), UNSEALED);
        FateWeaving.open(p, sl, () -> {});
        h.assertTrue(AbilityList.openFor(p).rows().size() == 6, "Six with the eye open");
        U.setMode(p.getMainHandItem(), SEALED);
        AbilityList.handleChoice(p, FateWeaving.LIST, List.of(5));
        h.assertTrue(FateWeave.count(foe) == 1 && p.getHealth() == left, "What needs the open eye is refused once it is closed");
        h.succeed();
    }

    /** Unsealed, a fate for one in the web is woven into all of it, for one and a half times the price. */
    private static void wholeWeb(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        Mob one = foe(h, 0.5, 2.5, 100), two = foe(h, 1.5, 2.5, 100), alone = foe(h, 2.5, 2.5, 100);
        WebOfFate.lay(p, p.level(), List.of(one, two));
        float full = p.getHealth(), price = FateWeaving.price(p, one, true);
        h.assertTrue(TestKit.near(price, SpindleTuning.BACKLASH_WEAVE * SpindleTuning.FATE_PRICE_WEB, .26), "Half as much again: " + price);
        h.assertTrue(FateWeaving.weave(p, one, FateWeaving.LIGHTNING, 100), "Woven");
        h.assertTrue(FateWeave.count(one) == 1 && FateWeave.count(two) == 1 && FateWeave.count(alone) == 0, "Into both of the web and nobody else");
        h.assertTrue(TestKit.near(p.getHealth(), full - price, EPS), "Paid once: " + p.getHealth());
        U.setMode(p.getMainHandItem(), SEALED);
        SpindleWeaves.clear(p);
        h.assertTrue(FateWeaving.weave(p, one, FateWeaving.LIGHTNING, 100) && FateWeave.count(two) == 0, "Sealed, into the one alone");
        h.succeed();
    }

    // =========================
    // The weaves a blow sews
    // =========================

    /** Three in one foe and no more; no sentence twice; none while only an echo of harm lands. */
    private static void sewn(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        Mob foe = foe(h, 1.5, 2.5, 100), other = foe(h, 0.5, 2.5, 100);
        h.assertTrue(SpindleWeaves.lay(p, foe, "kills", "sky") != null && SpindleWeaves.lay(p, foe, "kills", "fear") != null
                && SpindleWeaves.lay(p, foe, "half", "sky") != null, "Three");
        h.assertTrue(SpindleWeaves.lay(p, foe, "half", "fear") == null && SpindleWeaves.random(p, foe) == null && SpindleWeaves.sewn(p, foe) == 3, "And no fourth");
        h.assertTrue(FateWeaving.weave(p, foe, FateWeaving.SKY, 100) && SpindleWeaves.sewn(p, foe) == 3, "A woven fate does not count among them");
        PassedOn.run(() -> h.assertTrue(SpindleWeaves.random(p, other) == null, "An echo sews nothing"));
        SpindleWeaves.clear(p);
        h.assertTrue(FateWeave.count(foe) == 0 && SpindleWeaves.of(p).isEmpty(), "All of them out");

        int most = SpindleTuning.SEWN_MOST;
        SpindleTuning.SEWN_MOST = 1000;
        try {
            Set<String> said = new HashSet<>();
            for (FateWeave.Weave weave; (weave = SpindleWeaves.random(p, other)) != null; )
                h.assertTrue(said.add(weave.when().id() + " " + weave.then().id()) && SpindleWeaves.fits(weave.when().id(), weave.then().id()) && said.size() < 200,
                        "Twice the same: " + weave.when().id() + ", " + weave.then().id());
            h.assertTrue(said.size() > 40, "It has much to say: " + said.size());
        } finally {
            SpindleTuning.SEWN_MOST = most;
            SpindleWeaves.clear(p);
        }
        h.succeed();
    }

    /** Whoever listens hears of the spindle's weaves, once each, and not of what is woven on the Loom. */
    private static void told(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        Mob foe = foe(h, 1.5, 2.5, 100);
        FateWeave.Weave ours = SpindleWeaves.lay(p, foe, "kills", "disarm"), loom = FateWeave.on(foe).by(p).when("kills").then("backfire").lay();
        FateWeave.tell(foe, "kills", null);
        FateWeave.tell(foe, "kills", null);
        h.assertTrue(ours != null && ours.isOver() && TRUE.stream().filter(ours.id()::equals).count() == 1, "Ours: once");
        h.assertTrue(loom != null && loom.isOver() && !TRUE.contains(loom.id()), "The Loom's: not");
        FateWeave.Weave mine = FateWeave.on(foe).by(p).when("kills").then("fear").lay();
        SpindleWeaves.clear(p);
        h.assertTrue(mine != null && !mine.isOver(), "What was woven on the Loom stays when the spindle's come out");
        h.succeed();
    }

    // =========================
    // The fates
    // =========================

    /** The sky lands a second later wherever it is by then; lightning at once, and it is held. */
    private static void skyAndLightning(GameTestHelper h) {
        ServerPlayer p = bearer(h, SEALED);
        Mob under = foe(h, 0.5, 2.5, 140), beside = foe(h, 1.0, 2.5, 140), struck = foe(h, 2.5, 1.5, 149);
        h.assertTrue(comes(p, struck, FateWeaving.LIGHTNING).isOver(), "It came");
        h.assertTrue(has(struck, 149 - SpindleTuning.FATE_LIGHTNING) && has(under, 140 - SpindleTuning.FATE_LIGHTNING_BESIDE), "Struck: " + struck.getHealth() + ", " + under.getHealth());
        h.assertTrue(Root.has(struck, RootRestriction.MOVE) && !Root.has(under, RootRestriction.MOVE), "Held, it alone");
        for (Mob one : List.of(under, beside, struck)) one.setHealth(one.getMaxHealth());
        comes(p, under, FateWeaving.SKY);
        h.assertTrue(has(under, 140), "First the warning");
        Vec3 away = under.position().add(0, 0, -1);
        under.setPos(away.x, away.y, away.z);
        h.runAfterDelay(SpindleTuning.FATE_SKY_TICKS + 3, () -> {
            h.assertTrue(has(under, 140 - SpindleTuning.FATE_SKY), "It found it where it had gone: " + under.getHealth());
            h.assertTrue(has(beside, 140 - SpindleTuning.FATE_SKY_BESIDE), "And whoever stands beside it: " + beside.getHealth());
            h.succeed();
        });
    }

    /** 14 a second for 8 seconds; put away in the middle, it goes out. */
    private static void fire(GameTestHelper h) {
        ServerPlayer p = bearer(h, SEALED), other = bearer(h, SEALED);
        Mob burns = foe(h, 0.5, 2.5, 149), spared = foe(h, 2.5, 2.5, 149);
        comes(p, burns, FateWeaving.FIRE);
        comes(other, spared, FateWeaving.FIRE);
        h.assertTrue(burns.isOnFire() && has(burns, 149 - SpindleTuning.FATE_FIRE), "It burns: " + burns.getHealth());
        h.runAfterDelay(30, () -> other.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY));
        h.runAfterDelay(SpindleTuning.FATE_FIRE_SECONDS * 20 + 5, () -> {
            float lost = 149 - burns.getHealth(), whole = SpindleTuning.FATE_FIRE * SpindleTuning.FATE_FIRE_SECONDS;
            h.assertTrue(lost >= whole - EPS && lost <= whole + 20, "8 times, and what the flames themselves do: " + lost);
            h.assertTrue(149 - spared.getHealth() < SpindleTuning.FATE_FIRE * 2 + 6, "Without the spindle it goes out: " + spared.getHealth());
            h.succeed();
        });
    }

    // =========================
    // Web of Fate
    // =========================

    /** The others take their share of each blow, a boss half of it; nothing of an echo, and never more than the struck one had. */
    private static void web(GameTestHelper h) {
        ServerPlayer p = bearer(h, SEALED);
        Mob a = foe(h, 0.5, 1.5, 100), b = foe(h, 1.5, 2.5, 100), c = foe(h, 2.5, 2.5, 100), boss = foe(h, 2.5, 1.5, 400);
        WebOfFate.lay(p, p.level(), List.of(a, b, c, boss));
        h.assertTrue(WebOfFate.members(p).size() == 4 && WebOfFate.isIn(p, a) && !WebOfFate.isIn(p, p), "Four hang in it");
        float share = SpindleTuning.WEB_SHARE;
        Spells.strike(p, a, 10);
        h.assertTrue(has(a, 90) && has(b, 100 - 10 * share) && has(c, 100 - 10 * share) && has(boss, 400 - 10 * share * SpindleTuning.WEB_BOSS),
                "Shared: " + a.getHealth() + ", " + b.getHealth() + ", " + c.getHealth() + ", " + boss.getHealth());

        for (Mob one : List.of(a, b, c, boss)) one.setHealth(one.getMaxHealth());
        comes(p, b, FateWeave.then("backfire"));
        h.assertTrue(b.getHealth() < 100 && has(a, 100) && has(c, 100) && has(boss, 400), "What a weave does is not shared");
        b.setHealth(100);

        Spells.strike(p, c, 5000);
        h.assertTrue(!c.isAlive() && has(a, 100 - 100 * share) && has(b, 100 - 100 * share), "No more than it had is shared: " + a.getHealth());
        h.assertTrue(WebOfFate.members(p).size() == 3 && !WebOfFate.isIn(p, c), "The dead leave it");

        for (Mob one : List.of(a, b, boss)) one.setHealth(one.getMaxHealth());
        U.setMode(p.getMainHandItem(), UNSEALED);
        WebOfFate.lay(p, p.level(), List.of(a, b));
        Spells.strike(p, a, 10);
        h.assertTrue(has(b, 100 - 10 * SpindleTuning.WEB_SHARE_UNSEALED) && has(boss, 400), "A new one, unsealed, in the old one's place: " + b.getHealth());
        WebOfFate.end(p);
        Spells.strike(p, a, 10);
        h.assertTrue(has(b, 100 - 10 * SpindleTuning.WEB_SHARE_UNSEALED) && WebOfFate.members(p).isEmpty() && !DamageLink.isShared(b), "Ended");
        h.succeed();
    }

    /** The one looked at first, then the nearest foes, six at most; no cow; one alone is refused and nothing is paid. */
    private static void webChoice(GameTestHelper h) {
        ServerPlayer p = bearer(h, SEALED);
        ServerLevel sl = p.level();
        double range = SpindleTuning.WEB_RANGE;
        SpindleTuning.WEB_RANGE = SMALL;
        try {
            Mob far = foe(h, 1.5, 2.8, 100);
            mob(h, EntityTypes.COW, 0.5, 0.5, 100);
            aim(p, far);
            float full = p.getHealth();
            h.assertTrue(!WebOfFate.cast(p, sl) && p.getHealth() == full && WebOfFate.members(p).isEmpty(), "One alone makes no web");
            List<Mob> near = new ArrayList<>();
            for (int i = 0; i < 6; i++) near.add(foe(h, 0.2 + 0.05 * i, 1.2, 100));
            List<LivingEntity> chosen = WebOfFate.choose(p, sl);
            h.assertTrue(chosen.size() == SpindleTuning.WEB_MOST && chosen.getFirst() == far, "Six, and the one looked at first");
            h.assertTrue(near.containsAll(chosen.subList(1, chosen.size())), "Then the nearest foes");
            h.assertTrue(WebOfFate.cast(p, sl) && WebOfFate.members(p).size() == 6, "Cast");
            h.assertTrue(TestKit.near(p.getHealth(), full - SpindleTuning.BACKLASH_WEB, EPS), "And paid: " + p.getHealth());
        } finally {
            SpindleTuning.WEB_RANGE = range;
        }
        h.succeed();
    }

    /** With fewer than two in it, it is over. */
    private static void webOfTwo(GameTestHelper h) {
        ServerPlayer p = bearer(h, SEALED);
        Mob a = foe(h, 0.5, 2.5, 100), b = foe(h, 1.5, 2.5, 100), c = foe(h, 2.5, 2.5, 100);
        WebOfFate.lay(p, p.level(), List.of(a, b, c));
        DamageLink.unshare(c);
        h.assertTrue(!WebOfFate.isIn(p, c) && WebOfFate.isIn(p, a), "Untied by something else");
        b.discard();
        h.runAfterDelay(WebOfFate.LOOK + 3, () -> {
            h.assertTrue(WebOfFate.members(p).isEmpty() && !DamageLink.isShared(a), "One is no web");
            h.succeed();
        });
    }

    /** A web and a tangle on the same foes: each blow does what it should, once. */
    private static void noCircles(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        Mob a = foe(h, 0.5, 2.5, 100), b = foe(h, 1.5, 2.5, 100), c = foe(h, 2.5, 2.5, 100), cow = mob(h, EntityTypes.COW, 1.5, 1.5, 100);
        WebOfFate.lay(p, p.level(), List.of(a, b, c));
        Tangle.tie(p, a, b);
        strikes(a, cow, 10);
        h.assertTrue(has(cow, 90) && has(b, 90) && has(a, 100) && has(c, 100), "The tangle's harm is not shared: " + a.getHealth() + ", " + b.getHealth() + ", " + c.getHealth());
        Spells.strike(p, a, 10);
        float share = 10 * SpindleTuning.WEB_SHARE_UNSEALED;
        h.assertTrue(has(a, 90) && has(b, 90 - share) && has(c, 100 - share), "Nor does the web's go through the tangle: " + a.getHealth() + ", " + b.getHealth() + ", " + c.getHealth());
        strikes(a, b, 10);
        h.assertTrue(has(b, 80 - share) && has(a, 90 - share) && has(c, 100 - 2 * share), "A blow of one on the other is a blow like any other: " + a.getHealth() + ", " + b.getHealth());
        h.succeed();
    }

    // =========================
    // Tangle
    // =========================

    /** What one does the other suffers: as much, half on a boss, 60 at most, and 20 for a cast, once a second. */
    private static void tangle(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        Mob a = foe(h, 0.5, 2.5, 100), b = foe(h, 1.5, 2.5, 100), boss = foe(h, 2.5, 2.5, 400), cow = mob(h, EntityTypes.COW, 1.5, 1.5, 1000);
        Tangle.tie(p, a, b);
        strikes(a, cow, 10);
        h.assertTrue(has(b, 90) && has(a, 100), "A blow of the one: " + b.getHealth());
        strikes(b, cow, 10);
        h.assertTrue(has(a, 90) && has(b, 90), "And of the other: " + a.getHealth());
        strikes(cow, a, 10);
        h.assertTrue(has(a, 80) && has(b, 90), "What is done to them stays with them");
        Casts.Cast cast = Casts.madeUpFor(a, p.level(), PathwayAbilities.of(EternalEdict.PATHWAY).getFirst(), false);
        Casts.mobCast(a, p.level(), cast);
        Casts.mobCast(a, p.level(), cast);
        h.assertTrue(has(b, 90 - SpindleTuning.TANGLE_CAST_DAMAGE), "A power, once a second: " + b.getHealth());

        Tangle.tie(p, a, boss);
        strikes(a, cow, 10);
        h.assertTrue(has(boss, 400 - 10 * SpindleTuning.TANGLE_BOSS) && has(b, 70), "A new knot, and a boss suffers half: " + boss.getHealth());
        strikes(a, cow, 500);
        h.assertTrue(has(boss, 395 - SpindleTuning.TANGLE_MOST), "Never more than " + SpindleTuning.TANGLE_MOST + ": " + boss.getHealth());
        Tangle.end(p);
        strikes(a, cow, 10);
        h.assertTrue(has(boss, 395 - SpindleTuning.TANGLE_MOST) && !Tangle.isTied(p), "Undone");
        h.succeed();
    }

    /** A blow that is held back and lands later counts when it lands, once. */
    private static void tangleFiled(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        Mob a = foe(h, 0.5, 2.5, 100), b = foe(h, 1.5, 2.5, 100), cow = mob(h, EntityTypes.COW, 1.5, 1.5, 100);
        Tangle.tie(p, a, b);
        FiledDamage filing = FiledDamage.on(a).due(6).start();
        h.addCleanup(ok -> filing.drop());
        strikes(a, cow, 10);
        h.assertTrue(has(cow, 100) && has(b, 100), "It has not landed");
        h.runAfterDelay(10, () -> {
            h.assertTrue(has(cow, 90) && has(b, 90), "Landed: " + cow.getHealth() + ", " + b.getHealth());
            h.succeed();
        });
    }

    /** The list: the next death first, then the other foes near it. */
    private static void tangleList(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        Mob a = foe(h, 1.5, 2.5, 100), b = foe(h, 0.5, 2.5, 100);
        mob(h, EntityTypes.COW, 2.5, 2.5, 100);
        int[] done = {0};
        float full = p.getHealth();
        double near = SpindleTuning.TANGLE_NEAR;
        SpindleTuning.TANGLE_NEAR = SMALL;
        try {
            aim(p, a);
            Tangle.open(p, p.level(), () -> done[0]++);
            h.assertTrue(AbilityList.openFor(p).rows().size() == 2, "The next death, and the one other foe");
            AbilityList.handleChoice(p, Tangle.LIST, List.of(1));
            h.assertTrue(done[0] == 1 && Tangle.isTied(p) && Tangle.tiedToDeath(p) == null, "Tied to each other");
            h.assertTrue(TestKit.near(p.getHealth(), full - SpindleTuning.TANGLE_PRICE, EPS), "Paid: " + p.getHealth());
            Tangle.open(p, p.level(), () -> done[0]++);
            AbilityList.handleChoice(p, Tangle.LIST, List.of(0));
            h.assertTrue(done[0] == 2 && Tangle.isTied(p) && Tangle.tiedToDeath(p) == a, "And to the next death, both at once");
            Tangle.open(p, p.level(), () -> done[0]++);
            float left = p.getHealth();
            b.discard();
            AbilityList.handleChoice(p, Tangle.LIST, List.of(1));
            h.assertTrue(done[0] == 2 && p.getHealth() == left, "Gone meanwhile: nothing is paid");
        } finally {
            SpindleTuning.TANGLE_NEAR = near;
        }
        h.succeed();
    }

    /** One death near three bearers: it takes a foe along that was at most twice as great, a boss loses 12%, and nobody is taken twice. */
    private static void nextDeath(GameTestHelper h) {
        ServerPlayer one = bearer(h, UNSEALED), two = bearer(h, UNSEALED), three = bearer(h, UNSEALED);
        Mob foe = foe(h, 0.5, 2.5, 140), boss = foe(h, 1.5, 2.5, 400), worn = foe(h, 2.5, 2.5, 400), servant = foe(h, 0.5, 1.5, 100);
        Mob cow = mob(h, EntityTypes.COW, 1.5, 1.5, 100), after = mob(h, EntityTypes.COW, 2.5, 1.5, 100);
        worn.setHealth(20);
        Tangle.tieToDeath(one, foe);
        h.assertTrue(Marionette.control(servant, one, 400), "A servant of the first");
        double range = SpindleTuning.NEXT_DEATH_RANGE;
        SpindleTuning.NEXT_DEATH_RANGE = SMALL;
        try {
            servant.kill(h.getLevel());
            h.assertTrue(!servant.isAlive() && Tangle.tiedToDeath(one) == foe, "Their own servant's death does not count");
            Tangle.tieToDeath(two, boss);
            Tangle.tieToDeath(three, worn);
            cow.kill(h.getLevel());
        } finally {
            SpindleTuning.NEXT_DEATH_RANGE = range;
        }
        h.assertTrue(Tangle.tiedToDeath(one) == null && Tangle.tiedToDeath(two) == null && Tangle.tiedToDeath(three) == null, "Used up at once");
        h.assertTrue(foe.isAlive() && has(boss, 400), "Not inside that death");
        after.kill(h.getLevel());
        h.runAfterDelay(SpindleTuning.NEXT_DEATH_DELAY + 3, () -> {
            h.assertTrue(!foe.isAlive(), "It goes along");
            h.assertTrue(has(boss, 400 - 400 * SpindleTuning.NEXT_DEATH_BOSS), "A boss loses 12% and lives: " + boss.getHealth());
            h.assertTrue(worn.isAlive() && has(worn, 1), "Even one that is nearly dead: " + worn.getHealth());
            h.succeed();
        });
    }

    /** What was less than half as great takes only as much as it had. */
    private static void nextDeathLeast(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        Mob foe = foe(h, 1.5, 2.5, 100), cow = mob(h, EntityTypes.COW, 1.5, 1.5, 30);
        double range = SpindleTuning.NEXT_DEATH_RANGE;
        SpindleTuning.NEXT_DEATH_RANGE = SMALL;
        try {
            Tangle.tieToDeath(p, foe);
            cow.kill(h.getLevel());
        } finally {
            SpindleTuning.NEXT_DEATH_RANGE = range;
        }
        h.runAfterDelay(SpindleTuning.NEXT_DEATH_DELAY + 3, () -> {
            h.assertTrue(has(foe, 70), "30, no more: " + foe.getHealth());
            h.succeed();
        });
    }

    // =========================
    // Scar the Past
    // =========================

    /** A quarter of its health (a boss 12%), half as much again from behind, and whole again when it closes. */
    private static void scar(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        ServerLevel sl = p.level();
        Mob foe = foe(h, 1.5, 2.5, 100), boss = foe(h, 0.5, 2.5, 400), barely = foe(h, 2.5, 2.5, 160), cow = mob(h, EntityTypes.COW, 2.5, 0.9, 100);
        aim(p, foe);
        float full = p.getHealth();
        h.assertTrue(ScarThePast.cast(p, sl) && TestKit.near(p.getHealth(), full - SpindleTuning.SCAR_PRICE, EPS), "Cast and paid: " + p.getHealth());
        h.assertTrue(TestKit.near(foe.getMaxHealth(), 75, EPS) && has(foe, 75) && EternalEdictPast.isScarred(foe), "A quarter: " + foe.getHealth() + " of " + foe.getMaxHealth());
        float left = p.getHealth();
        h.assertTrue(!ScarThePast.cast(p, sl) && p.getHealth() == left, "One false memory at a time, and nothing paid");
        h.assertTrue(ScarThePast.scar(p, sl, boss) && TestKit.near(boss.getMaxHealth(), 352, .1), "A boss 12%: " + boss.getMaxHealth());
        h.assertTrue(ScarThePast.scar(p, sl, barely) && Spells.isBoss(barely) && barely.getMaxHealth() < 160, "And it stays a boss: " + barely.getMaxHealth());

        Vec3 beyond = foe.getEyePosition().add(foe.position().subtract(p.position()));
        Spells.faceNow(foe, beyond);                            // its back to the bearer
        Spells.strike(p, foe, 10);
        h.assertTrue(has(foe, 75 - 10 * (1 + SpindleTuning.SCAR_BEHIND)), "From behind: " + foe.getHealth());
        foe.setHealth(75);
        PassedOn.run(() -> Spells.strike(p, foe, 10));
        h.assertTrue(has(foe, 65), "An echo finds no scar: " + foe.getHealth());
        strikes(cow, foe, 10);
        h.assertTrue(has(foe, 55), "Nor does a stranger: " + foe.getHealth());
        Spells.faceNow(foe, p.getEyePosition());
        Spells.strike(p, foe, 10);
        h.assertTrue(has(foe, 45), "From the front: " + foe.getHealth());

        ScarThePast.end(p);
        h.assertTrue(TestKit.near(foe.getMaxHealth(), 100, EPS) && TestKit.near(boss.getMaxHealth(), 400, EPS) && !EternalEdictPast.isScarred(foe), "All closed");
        Spells.faceNow(foe, beyond);
        Spells.strike(p, foe, 10);
        h.assertTrue(has(foe, 35), "And its back is a back again: " + foe.getHealth());
        h.succeed();
    }

    /** Behind goes by the body; a shot by the way it flies. */
    private static void flank(GameTestHelper h) {
        ServerPlayer p = bearer(h, SEALED);
        Mob foe = foe(h, 1.5, 1.5, 100);
        Vec3 at = foe.position(), ahead = new Vec3(0, 0, 1);
        Spells.faceNow(foe, foe.getEyePosition().add(ahead));
        h.assertTrue(Flank.behind(foe, at.add(0, 0, -2)) && !Flank.behind(foe, at.add(0, 0, 2)) && !Flank.behind(foe, at.add(2, 0, 0)), "Behind, before, beside");
        h.assertTrue(!Flank.behind(foe, at.add(2, 0, -0.5)) && Flank.behind(foe, at.add(2, 0, -1.2)), "It begins at 110 degrees");
        h.assertTrue(!Flank.behind(foe, at.add(0, 3, 0)), "Above is not behind");
        foe.setYHeadRot(foe.getYRot() + 180);
        h.assertTrue(Flank.behind(foe, at.add(0, 0, -2)), "It looks over its shoulder: still its back");
        Arrow arrow = new Arrow(p.level(), p, new ItemStack(Items.ARROW), null);
        arrow.setPos(at.x, at.y + 1, at.z + 0.4);
        arrow.setDeltaMovement(0, 0, 2);
        h.assertTrue(Flank.struckFromBehind(foe, p.damageSources().arrow(arrow, p)), "A shot into its back");
        arrow.setDeltaMovement(0, 0, -2);
        h.assertTrue(!Flank.struckFromBehind(foe, p.damageSources().arrow(arrow, p)), "And one into its face");
        h.assertTrue(!Flank.struckFromBehind(foe, p.damageSources().magic()), "What comes from nowhere comes from no side");
        h.succeed();
    }

    // =========================
    // The end of it
    // =========================

    /** Sealed: the knots and the scars. Put away: everything. */
    private static void ends(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        Mob a = foe(h, 0.5, 2.5, 100), b = foe(h, 1.5, 2.5, 100), c = foe(h, 2.5, 2.5, 100);
        SpindleWeaves.lay(p, a, "kills", "sky");
        FateWeaving.weave(p, b, FateWeaving.SKY, 100);
        WebOfFate.lay(p, p.level(), List.of(a, b, c));
        Tangle.tie(p, a, b);
        Tangle.tieToDeath(p, b);
        ScarThePast.scar(p, p.level(), c);
        FateSpindle.end(p, FateSpindle.End.SEALED);
        h.assertTrue(!Tangle.isTied(p) && Tangle.tiedToDeath(p) == null && !EternalEdictPast.isScarred(c) && TestKit.near(c.getMaxHealth(), 100, EPS), "Sealed: the open eye's are gone");
        h.assertTrue(SpindleWeaves.of(p).size() == 2 && WebOfFate.members(p).size() == 3, "The others stay");
        Tangle.tie(p, a, b);
        Tangle.tieToDeath(p, b);
        ScarThePast.scar(p, p.level(), c);
        FateSpindle.end(p, FateSpindle.End.PUT_AWAY);
        h.assertTrue(!Tangle.isTied(p) && Tangle.tiedToDeath(p) == null && !EternalEdictPast.isScarred(c), "Put away: these again");
        h.assertTrue(SpindleWeaves.of(p).isEmpty() && FateWeave.count(a) == 0 && FateWeave.count(b) == 0, "And every weave");
        h.assertTrue(WebOfFate.members(p).isEmpty() && !DamageLink.isShared(a) && !DamageLink.isShared(c), "And the web");
        h.succeed();
    }
}
