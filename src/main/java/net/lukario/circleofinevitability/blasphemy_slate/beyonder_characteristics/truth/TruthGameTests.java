package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.truth;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Provoked;
import net.lukario.circleofinevitability.combat.Wants;
import net.lukario.circleofinevitability.item.ModItems;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMist;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.Contracts;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.Favours;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Crimes;
import net.lukario.circleofinevitability.status.Shade;
import net.lukario.circleofinevitability.status.SoulPact;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.Set;
import java.util.function.Consumer;

/** Keys 1 to 3 of the Truth Pathway, Shade, Crimes and soul contracts. Run: ./gradlew runGameTestServer -PtruthTests */
public final class TruthGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("truth_brokering", () -> TruthGameTests::brokering);
        FUNCTIONS.register("truth_contacts", () -> TruthGameTests::contacts);
        FUNCTIONS.register("truth_shadows", () -> TruthGameTests::shadows);
        FUNCTIONS.register("truth_contract", () -> TruthGameTests::contract);
        FUNCTIONS.register("truth_crimes", () -> TruthGameTests::crimes);
        FUNCTIONS.register("truth_punishments", () -> TruthGameTests::punishments);
        FUNCTIONS.register("truth_goods", () -> TruthGameTests::goods);
        FUNCTIONS.register("truth_descriptions", () -> TruthGameTests::descriptions);
    }

    private TruthGameTests() {}

    static ServerPlayer player(GameTestHelper h, int sequence) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1, 0.5));
        p.setPos(at.x, at.y, at.z);
        SoulCore.setPathway(p, Truth.PATHWAY);
        SoulCore.setSequence(p, sequence);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        h.addCleanup(ok -> {
            Truth.clearState(p);
            SoulCore.setPathway(p, "none");                     // saved with the test player: the next test starts clean
            p.discard();
        });
        return p;
    }

    static Husk husk(GameTestHelper h, double x, double z) {
        Husk husk = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(x, 1, z));
        BeyonderMobs.clear(husk);                               // it may have rolled a Pathway of its own
        return husk;
    }

    static AbilityWheel.Result cast(ServerPlayer p, AbilityWheel wheel, String key) {
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        return wheel.cast(p, wheel.entry(key), true);
    }

    static void face(ServerPlayer p, LivingEntity at) {
        p.lookAt(EntityAnchorArgument.Anchor.EYES, at.getEyePosition());
    }

    /** Reading, calming, ending a quarrel and being owed for it; prices follow Shade and wishes. */
    private static void brokering(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Husk a = husk(h, 1.5, 2.5), b = husk(h, 0.5, 2.5);
        face(p, a);
        h.assertTrue(cast(p, Truth.BROKERING, "size_up") == AbilityWheel.Result.DONE, "Size Up");
        a.setTarget(b);                                         // (the test world is peaceful: nothing can hunt a player)
        h.assertTrue(TruthBrokering.mood(p, a).startsWith("angry at"), "Angry, not " + TruthBrokering.mood(p, a));
        h.assertTrue(cast(p, Truth.BROKERING, "silver_word") == AbilityWheel.Result.DONE && a.getTarget() == null
                && Root.has(a, RootRestriction.ATTACK), "Talked down");
        h.assertTrue(cast(p, Truth.BROKERING, "silver_word") == AbilityWheel.Result.REFUSED, "It listens once a minute");
        a.setTarget(b);
        int owed = Favours.total(p);
        h.assertTrue(TruthBrokering.introduce(p, h.getLevel(), a, b, true) && a.getTarget() != b, "Peace");
        h.assertTrue(Favours.total(p) == owed + 2, "Both owe the broker: " + Favours.total(p));
        double dear = Contracts.price(b, p);
        Shade.raise(b, 60);
        h.assertTrue(Contracts.price(b, p) < dear, "A gray creature is cheaper: " + dear + " to " + Contracts.price(b, p));
        ItemStack wanted = new ItemStack(Wants.of(b));
        h.assertTrue(Wants.is(b, wanted), "It wants " + wanted);
        h.assertTrue(Contracts.worthTo(p, b, wanted) > Contracts.worthTo(null, b, wanted), "Worth more to it");
        SoulCore.setSequence(p, 8);
        h.assertTrue(cast(p, Truth.BROKERING, "call_in_a_favour") == AbilityWheel.Result.DONE && Favours.total(p) == owed, "They come and are quits");
        h.succeed();
    }

    /** Orders are paid up front, wait, and arrive. */
    private static void contacts(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        TruthContacts.Good first = TruthContacts.GOODS.stream().filter(g -> g.sequence() == 9 && !g.key().equals("characteristic")).findFirst().orElseThrow();
        h.assertTrue(!TruthContacts.order(p, first, ""), "No coins, no order");
        p.getInventory().add(new ItemStack(Items.EMERALD, 64));
        h.assertTrue(TruthContacts.order(p, first, "") && TruthContacts.orders(p).size() == 1, "Ordered");
        h.assertTrue(p.getInventory().countItem(Items.EMERALD) < 64, "Paid up front");
        h.assertTrue(!TruthContacts.goodsOf(p, h.getLevel(), TruthContacts.orders(p).getCompoundOrEmpty(0)).isEmpty(), "Something is in the parcel");
        TruthContacts.secondTick(p, h.getLevel());
        h.assertTrue(TruthContacts.orders(p).size() == 1, "Not before its time");
        var list = TruthContacts.orders(p);
        list.getCompoundOrEmpty(0).putLong("Due", 0);
        TruthContacts.save(p, list);
        TruthContacts.secondTick(p, h.getLevel());
        h.assertTrue(TruthContacts.orders(p).isEmpty(), "The courier is here");
        h.succeedWhen(() -> h.assertTrue(!h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                p.getBoundingBox().inflate(5)).isEmpty(), "The goods lie there"));
    }

    /** Shadow Form lets blows pass, a false shadow swaps places, and small creatures leave a Merchant alone. */
    private static void shadows(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        ServerLevel sl = h.getLevel();
        Husk husk = husk(h, 1.5, 2.5);
        h.assertTrue(cast(p, Truth.SHADOWS, "shadow_form") == AbilityWheel.Result.DONE && TruthShadows.inForm(p), "A shadow");
        float health = p.getHealth();
        p.invulnerableTime = 0;
        p.hurtServer(sl, p.damageSources().mobAttack(husk), 6);
        h.assertTrue(p.getHealth() == health, "Blows pass over it");
        p.hurtServer(sl, p.damageSources().magic(), 2);
        h.assertTrue(p.getHealth() < health, "Magic does not");
        h.assertTrue(cast(p, Truth.SHADOWS, "shadow_form") == AbilityWheel.Result.FREE && !TruthShadows.inForm(p), "And up again");
        h.assertTrue(cast(p, Truth.SHADOWS, "fake_shadow") == AbilityWheel.Result.DONE && TruthShadows.canSwap(p), "A false shadow");
        Vec3 before = p.position();
        h.assertTrue(cast(p, Truth.SHADOWS, "fake_shadow") == AbilityWheel.Result.FREE && !TruthShadows.canSwap(p), "Swapped, once");
        h.assertTrue(p.position().distanceTo(before) > 0.4, "It stands where the shadow stood");
        var silverfish = h.spawnWithNoFreeWill(EntityTypes.SILVERFISH, new Vec3(1.5, 1, 1.5));
        h.assertTrue(Truth.leavesAlone(silverfish, p), "The weak leave it alone");
        Provoked.by(silverfish, p);
        h.assertTrue(!Truth.leavesAlone(silverfish, p), "Unless it is struck");
        h.succeed();
    }

    /** A soul contract holds both, shares damage, and punishes whoever breaks it. */
    private static void contract(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        Husk husk = husk(h, 1.5, 2.5);
        SoulPact.Pact pact = SoulPact.make(p, husk, SoulPact.Term.NO_HARM, SoulPact.Twist.NONE, null);
        h.assertTrue(SoulPact.between(p, husk) != null && pact.forbidsHarmBy(husk), "Signed on both souls");
        float health = husk.getHealth();
        SoulPact.breach(h.getLevel(), pact, husk);
        h.assertTrue(husk.getHealth() < health && SoulPact.between(p, husk) == null, "Whoever breaks it pays");
        h.assertTrue(Shade.of(p) >= Shade.PER_DEAL, "Dealing makes one grayer");
        h.succeed();
    }

    /** Deeds are remembered, each is punished once, and a lie comes back. */
    private static void crimes(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        ServerLevel sl = h.getLevel();
        Husk husk = husk(h, 1.5, 2.5);
        for (Crimes.Crime crime : Crimes.Crime.values()) Crimes.charge(husk, crime, p);       // it has answered for whatever it is
        Crimes.commit(husk, Crimes.Crime.MURDER);
        h.assertTrue(Crimes.open(husk, p).equals(Set.of(Crimes.Crime.MURDER)), "Only the murder is open: " + Crimes.open(husk, p));
        h.assertTrue(TruthProsecution.look(p, sl) >= 1 && TruthProsecution.knows(p, husk), "Discerned");
        h.assertTrue(TruthProsecution.charge(p, husk, Crimes.Crime.MURDER), "Guilty");
        float health = p.getHealth();
        h.assertTrue(!TruthProsecution.charge(p, husk, Crimes.Crime.MURDER) && p.getHealth() == health, "Not twice, and no lie");
        var cow = h.spawnWithNoFreeWill(EntityTypes.COW, new Vec3(2.5, 1, 0.5));
        h.assertTrue(!TruthProsecution.charge(p, cow, Crimes.Crime.ARSON) && p.getHealth() < health, "A false witness is hurt");
        h.assertTrue(Crimes.open(p, null).contains(Crimes.Crime.FRAUD), "And is a fraud");
        husk.discard();                                         // out of the line of sight
        Husk striker = husk(h, 0.5, 2.5);
        striker.swinging = true;
        face(p, striker);
        AbilityWheel.Result caught = cast(p, Truth.PROSECUTION, "caught_in_the_act");
        h.assertTrue(caught == AbilityWheel.Result.DONE && Root.has(striker, RootRestriction.ABILITIES) && Root.has(striker, RootRestriction.MOVE),
                "Caught in the act: " + caught + ", in the act " + TruthProsecution.inTheAct(striker));
        SoulCore.setSequence(p, 4);
        Crimes.commit(striker, Crimes.Crime.ASSAULT);
        h.assertTrue(cast(p, Truth.PROSECUTION, "turn_the_charge") == AbilityWheel.Result.DONE, "Turn the Charge");
        float own = p.getHealth(), its = striker.getHealth();
        p.invulnerableTime = 0;
        striker.invulnerableTime = 0;
        p.hurtServer(sl, p.damageSources().mobAttack(striker), 5);
        h.assertTrue(p.getHealth() == own && striker.getHealth() < its, "Its blow goes back to it");
        h.succeed();
    }

    /** Every punishment of every crime can fall, on a mob and on a player. */
    private static void punishments(GameTestHelper h) {
        ServerPlayer p = player(h, 7), other = player(h, 7);
        for (var pool : TruthPunishments.POOLS.entrySet()) {
            h.assertTrue(pool.getValue().size() >= 3, pool.getKey() + " has three punishments");
            for (var one : pool.getValue()) {
                Husk husk = husk(h, 1.5, 2.5);
                husk.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
                TruthPunishments.punish(p, husk, h.getLevel(), pool.getKey(), one);
                other.setHealth(other.getMaxHealth());
                TruthPunishments.punish(p, other, h.getLevel(), pool.getKey(), one);
                h.assertTrue(!TruthPunishments.isSentenced(husk), "No sentence before Overseer");
                husk.discard();
            }
        }
        Husk husk = husk(h, 1.5, 2.5);
        SoulCore.setSequence(p, 4);
        TruthPunishments.punish(p, husk, h.getLevel(), Crimes.Crime.FRAUD, TruthPunishments.byId(Crimes.Crime.FRAUD, "silenced"));
        h.assertTrue(TruthPunishments.isSentenced(husk), "An Overseer's verdict goes on");
        TruthPunishments.pardon(husk, null);
        h.assertTrue(!TruthPunishments.isSentenced(husk), "Pardoned");
        h.runAfterDelay(50, h::succeed);
    }

    /** The bullets bite, the figurine is a copy, and the Mist Sphere never sleeps on a Beyonder of its Pathway. */
    private static void goods(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        Husk husk = husk(h, 1.5, 2.5);
        p.setHealth(10);
        TruthGoods.drink(p, h.getLevel(), husk);
        h.assertTrue(husk.getHealth() < husk.getMaxHealth() && p.getHealth() > 10, "It drinks");
        var copy = TruthGoods.copy(p, h.getLevel());
        h.assertTrue(copy != null && copy.isAlive(), "The figurine stands up");
        copy.discard();
        p.getInventory().setItem(20, new ItemStack(ModItems.CHAOS_MIST.get()));
        h.assertTrue(ChaosMist.awake(p) && ChaosMist.power(p) == 1f, "Awake in the bag of a Truth Beyonder");
        SoulCore.setPathway(p, "Dark Angel");
        h.assertTrue(!ChaosMist.awake(p) && ChaosMist.onPlayer(p), "Asleep on anyone else");
        h.succeed();
    }

    /** Every entry says what it does and has its picture. */
    private static void descriptions(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        for (AbilityWheel wheel : Truth.WHEELS) {
            h.assertTrue(wheel.noCooldowns(p), wheel.id() + " has no cooldowns");
            for (AbilityWheel.Entry entry : wheel.entries()) {
                h.assertTrue(entry.described() && !entry.description(p).isBlank(), entry.key() + " has hover text");
                String path = "/assets/circle_of_inevitability/textures/gui/" + entry.icon() + ".png";
                h.assertTrue(TruthGameTests.class.getResource(path) != null, entry.key() + " has an icon: " + path);
            }
        }
        h.succeed();
    }
}
