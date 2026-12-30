package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist;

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
import net.lukario.circleofinevitability.status.Marionette;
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

/** Keys 1 to 3 of the Chaos Mist Pathway, Shade, Crimes and soul contracts. Run: ./gradlew runGameTestServer -PchaosMistPathwayTests */
public final class ChaosMistPathwayGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("truth_brokering", () -> ChaosMistPathwayGameTests::brokering);
        FUNCTIONS.register("truth_contacts", () -> ChaosMistPathwayGameTests::contacts);
        FUNCTIONS.register("truth_shadows", () -> ChaosMistPathwayGameTests::shadows);
        FUNCTIONS.register("truth_contract", () -> ChaosMistPathwayGameTests::contract);
        FUNCTIONS.register("truth_crimes", () -> ChaosMistPathwayGameTests::crimes);
        FUNCTIONS.register("truth_punishments", () -> ChaosMistPathwayGameTests::punishments);
        FUNCTIONS.register("truth_goods", () -> ChaosMistPathwayGameTests::goods);
        FUNCTIONS.register("truth_sentence", () -> ChaosMistPathwayGameTests::sentence);
        FUNCTIONS.register("truth_descriptions", () -> ChaosMistPathwayGameTests::descriptions);
    }

    private ChaosMistPathwayGameTests() {}

    static ServerPlayer player(GameTestHelper h, int sequence) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1, 0.5));
        p.setPos(at.x, at.y, at.z);
        SoulCore.setPathway(p, ChaosMistPathway.PATHWAY);
        SoulCore.setSequence(p, sequence);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        h.addCleanup(ok -> {
            ChaosMistPathway.clearState(p);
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
        h.assertTrue(cast(p, ChaosMistPathway.BROKERING, "size_up") == AbilityWheel.Result.DONE, "Size Up");
        a.setTarget(b);                                         // (the test world is peaceful: nothing can hunt a player)
        h.assertTrue(ChaosMistPathwayBrokering.mood(p, a).startsWith("angry at"), "Angry, not " + ChaosMistPathwayBrokering.mood(p, a));
        h.assertTrue(cast(p, ChaosMistPathway.BROKERING, "silver_word") == AbilityWheel.Result.DONE && a.getTarget() == null
                && Root.has(a, RootRestriction.ATTACK), "Talked down");
        h.assertTrue(cast(p, ChaosMistPathway.BROKERING, "silver_word") == AbilityWheel.Result.REFUSED, "It listens once a minute");
        a.setTarget(b);
        int owed = Favours.total(p);
        h.assertTrue(ChaosMistPathwayBrokering.introduce(p, h.getLevel(), a, b, true) && a.getTarget() != b, "Peace");
        h.assertTrue(Favours.total(p) == owed + 2, "Both owe the broker: " + Favours.total(p));
        double dear = Contracts.price(b, p);
        Shade.raise(b, 60);
        h.assertTrue(Contracts.price(b, p) < dear, "A gray creature is cheaper: " + dear + " to " + Contracts.price(b, p));
        ItemStack wanted = new ItemStack(Wants.of(b));
        h.assertTrue(Wants.is(b, wanted), "It wants " + wanted);
        h.assertTrue(Contracts.worthTo(p, b, wanted) > Contracts.worthTo(null, b, wanted), "Worth more to it");
        SoulCore.setSequence(p, 8);
        h.assertTrue(cast(p, ChaosMistPathway.BROKERING, "call_in_a_favour") == AbilityWheel.Result.DONE && Favours.total(p) == owed, "They come and are quits");
        a.discard();
        b.discard();
        Husk far = husk(h, 1.5, 2.5);
        Favours.owe(p, far, 1);
        far.discard();                                          // as if its land were not loaded
        h.assertTrue(cast(p, ChaosMistPathway.BROKERING, "call_in_a_favour") == AbilityWheel.Result.DONE, "One from far away is called too");
        var came = h.getLevel().getEntitiesOfClass(Husk.class, p.getBoundingBox().inflate(4), Marionette::isSummoned);
        h.assertTrue(came.size() == 1, "And really stands there: " + came.size());
        h.assertTrue(ChaosMistPathwayShadows.refusal(p, came.getFirst()) != null, "It has no soul to sign a contract with");
        came.getFirst().discard();
        h.succeed();
    }

    /** Orders are paid up front, wait, and arrive. */
    private static void contacts(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        ChaosMistPathwayContacts.Good first = ChaosMistPathwayContacts.GOODS.stream().filter(g -> g.sequence() == 9 && !g.key().equals("characteristic")).findFirst().orElseThrow();
        h.assertTrue(!ChaosMistPathwayContacts.order(p, first, ""), "No coins, no order");
        p.getInventory().add(new ItemStack(Items.EMERALD, 64));
        h.assertTrue(ChaosMistPathwayContacts.order(p, first, "") && ChaosMistPathwayContacts.orders(p).size() == 1, "Ordered");
        h.assertTrue(p.getInventory().countItem(Items.EMERALD) < 64, "Paid up front");
        h.assertTrue(!ChaosMistPathwayContacts.goodsOf(p, h.getLevel(), ChaosMistPathwayContacts.orders(p).getCompoundOrEmpty(0)).isEmpty(), "Something is in the parcel");
        ChaosMistPathwayContacts.secondTick(p, h.getLevel());
        h.assertTrue(ChaosMistPathwayContacts.orders(p).size() == 1, "Not before its time");
        var list = ChaosMistPathwayContacts.orders(p);
        list.getCompoundOrEmpty(0).putLong("Due", 0);
        ChaosMistPathwayContacts.save(p, list);
        ChaosMistPathwayContacts.secondTick(p, h.getLevel());
        h.assertTrue(ChaosMistPathwayContacts.orders(p).size() == 1, "The courier is on the way, and nothing is lost if its customer goes");
        ChaosMistPathwayContacts.secondTick(p, h.getLevel());                  // no second courier for the same order
        var failed = ChaosMistPathwayContacts.orders(p).getCompoundOrEmpty(0).copy();
        failed.putBoolean("Failed", true);
        h.assertTrue(ChaosMistPathwayContacts.goodsOf(p, h.getLevel(), failed).stream().mapToInt(ItemStack::getCount).sum() == first.price(), "What fails is paid back");
        h.runAfterDelay(70, () -> {
            h.assertTrue(ChaosMistPathwayContacts.orders(p).isEmpty(), "The order is done once its parcel is open");
            var lying = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(5));
            h.assertTrue(!lying.isEmpty() && lying.size() <= 5, "The goods lie there, once: " + lying.size());
            lying.forEach(net.minecraft.world.entity.Entity::discard);
            h.succeed();
        });
    }

    /** Shadow Form lets blows pass, a false shadow swaps places, and small creatures leave a Merchant alone. */
    private static void shadows(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        ServerLevel sl = h.getLevel();
        Husk husk = husk(h, 1.5, 2.5);
        h.assertTrue(cast(p, ChaosMistPathway.SHADOWS, "shadow_form") == AbilityWheel.Result.DONE && ChaosMistPathwayShadows.inForm(p), "A shadow");
        float health = p.getHealth();
        p.invulnerableTime = 0;
        p.hurtServer(sl, p.damageSources().mobAttack(husk), 6);
        h.assertTrue(p.getHealth() == health, "Blows pass over it");
        p.hurtServer(sl, p.damageSources().magic(), 2);
        h.assertTrue(p.getHealth() < health, "Magic does not");
        p.setHealth(health);
        p.invulnerableTime = 0;
        p.hurtServer(sl, p.damageSources().fall(), 6);
        h.assertTrue(p.getHealth() == health, "A shadow does not fall hard");
        var arrow = new net.minecraft.world.entity.projectile.arrow.Arrow(EntityTypes.ARROW, sl);
        float its = husk.getHealth();
        husk.hurtServer(sl, p.damageSources().arrow(arrow, p), 6);
        h.assertTrue(husk.getHealth() == its, "And it shoots nobody");
        h.setBlock(1, 1, 1, net.minecraft.world.level.block.Blocks.STONE);
        h.setBlock(1, 2, 1, net.minecraft.world.level.block.Blocks.STONE);
        Vec3 wall = h.absoluteVec(new Vec3(1.5, 1, 1.5)), edge = h.absoluteVec(new Vec3(1.5, 1, 0.69));
        p.setPos(edge.x, edge.y, edge.z);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, wall.add(0, 1.6, 0));
        h.assertTrue(ChaosMistPathwayShadows.wallAhead(p, sl) == null, "It stands still");
        p.setLastClientInput(new net.minecraft.world.entity.player.Input(true, false, false, false, false, false, false));
        h.assertTrue(ChaosMistPathwayShadows.wallAhead(p, sl) != null, "It walks into the wall");
        ChaosMistPathwayShadows.tick(p, sl);
        h.assertTrue(p.getDeltaMovement().y > 0.3, "And climbs it: " + p.getDeltaMovement());
        p.setLastClientInput(net.minecraft.world.entity.player.Input.EMPTY);
        p.setDeltaMovement(Vec3.ZERO);
        h.setBlock(1, 1, 1, net.minecraft.world.level.block.Blocks.AIR);
        h.setBlock(1, 2, 1, net.minecraft.world.level.block.Blocks.AIR);
        h.assertTrue(cast(p, ChaosMistPathway.SHADOWS, "shadow_form") == AbilityWheel.Result.FREE && !ChaosMistPathwayShadows.inForm(p), "And up again");
        h.assertTrue(cast(p, ChaosMistPathway.SHADOWS, "fake_shadow") == AbilityWheel.Result.DONE && ChaosMistPathwayShadows.canSwap(p), "A false shadow");
        Vec3 before = p.position();
        h.assertTrue(cast(p, ChaosMistPathway.SHADOWS, "fake_shadow") == AbilityWheel.Result.FREE && !ChaosMistPathwayShadows.canSwap(p), "Swapped, once");
        h.assertTrue(p.position().distanceTo(before) > 0.4, "It stands where the shadow stood");
        var silverfish = h.spawnWithNoFreeWill(EntityTypes.SILVERFISH, new Vec3(1.5, 1, 1.5));
        h.assertTrue(ChaosMistPathway.leavesAlone(silverfish, p), "The weak leave it alone");
        Provoked.by(silverfish, p);
        h.assertTrue(!ChaosMistPathway.leavesAlone(silverfish, p), "Unless it is struck");
        husk.invulnerableTime = 0;
        its = husk.getHealth();
        net.lukario.circleofinevitability.combat.Spells.strike(p, husk, 2);
        float plain = its - husk.getHealth();
        ChaosMistPathwayShadows.hide(p, sl);
        husk.invulnerableTime = 0;
        its = husk.getHealth();
        net.lukario.circleofinevitability.combat.Spells.strike(p, husk, 2);
        h.assertTrue(its - husk.getHealth() > plain * 1.4f && !ChaosMistPathwayShadows.isConcealed(p),
                "A spell out of hiding hits harder and gives it away: " + plain + " and " + (its - husk.getHealth()));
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
        h.assertTrue(ChaosMistPathwayProsecution.look(p, sl) >= 1 && ChaosMistPathwayProsecution.knows(p, husk), "Discerned");
        h.assertTrue(ChaosMistPathwayProsecution.charge(p, husk, Crimes.Crime.MURDER), "Guilty");
        float health = p.getHealth();
        h.assertTrue(!ChaosMistPathwayProsecution.charge(p, husk, Crimes.Crime.MURDER) && p.getHealth() == health, "Not twice, and no lie");
        var cow = h.spawnWithNoFreeWill(EntityTypes.COW, new Vec3(2.5, 1, 0.5));
        h.assertTrue(!ChaosMistPathwayProsecution.charge(p, cow, Crimes.Crime.ARSON) && p.getHealth() < health, "A false witness is hurt");
        h.assertTrue(Crimes.open(p, null).contains(Crimes.Crime.FRAUD), "And is a fraud");
        husk.discard();                                         // out of the line of sight
        Husk striker = husk(h, 0.5, 2.5);
        striker.swinging = true;
        face(p, striker);
        AbilityWheel.Result caught = cast(p, ChaosMistPathway.PROSECUTION, "caught_in_the_act");
        h.assertTrue(caught == AbilityWheel.Result.DONE && Root.has(striker, RootRestriction.ABILITIES) && Root.has(striker, RootRestriction.MOVE),
                "Caught in the act: " + caught + ", in the act " + ChaosMistPathwayProsecution.inTheAct(striker));
        SoulCore.setSequence(p, 4);
        Crimes.commit(striker, Crimes.Crime.ASSAULT);
        h.assertTrue(cast(p, ChaosMistPathway.PROSECUTION, "turn_the_charge") == AbilityWheel.Result.DONE, "Turn the Charge");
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
        for (var pool : ChaosMistPathwayPunishments.POOLS.entrySet()) {
            h.assertTrue(pool.getValue().size() >= 3, pool.getKey() + " has three punishments");
            for (var one : pool.getValue()) {
                Husk husk = husk(h, 1.5, 2.5);
                husk.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
                ChaosMistPathwayPunishments.punish(p, husk, h.getLevel(), pool.getKey(), one);
                other.setHealth(other.getMaxHealth());
                ChaosMistPathwayPunishments.punish(p, other, h.getLevel(), pool.getKey(), one);
                h.assertTrue(!ChaosMistPathwayPunishments.isSentenced(husk), "No sentence before Overseer");
                husk.discard();
            }
        }
        Husk husk = husk(h, 1.5, 2.5);
        SoulCore.setSequence(p, 4);
        ChaosMistPathwayPunishments.punish(p, husk, h.getLevel(), Crimes.Crime.FRAUD, ChaosMistPathwayPunishments.byId(Crimes.Crime.FRAUD, "silenced"));
        h.assertTrue(ChaosMistPathwayPunishments.isSentenced(husk), "An Overseer's verdict goes on");
        ChaosMistPathwayPunishments.pardon(husk, null);
        h.assertTrue(!ChaosMistPathwayPunishments.isSentenced(husk), "Pardoned");
        h.runAfterDelay(50, h::succeed);
    }

    /** What a verdict does later: the grave takes it to the waist, the best item is lost once, and who can end a sentence. */
    private static void sentence(GameTestHelper h) {
        ServerPlayer p = player(h, 7), other = player(h, 6);
        ServerLevel sl = h.getLevel();
        Husk buried = husk(h, 2.5, 2.5);
        double ground = buried.getY();
        ChaosMistPathwayPunishments.punish(p, buried, sl, Crimes.Crime.DESECRATION, ChaosMistPathwayPunishments.byId(Crimes.Crime.DESECRATION, "grave"));
        other.getInventory().setItem(3, new ItemStack(Items.DIAMOND));
        other.getInventory().setItem(4, new ItemStack(Items.DIAMOND));
        for (int i = 0; i < 2; i++) ChaosMistPathwayPunishments.punish(p, other, sl, Crimes.Crime.THEFT, ChaosMistPathwayPunishments.byId(Crimes.Crime.THEFT, "best_item"));
        h.assertTrue(other.getInventory().countItem(Items.DIAMOND) == 1, "Only one is lost: " + other.getInventory().countItem(Items.DIAMOND));
        Husk judge = husk(h, 0.5, 2.5);
        BeyonderMobs.make(judge, ChaosMistPathway.PATHWAY, 4);
        ChaosMistPathwayPunishments.punish(judge, other, sl, Crimes.Crime.FRAUD, ChaosMistPathwayPunishments.byId(Crimes.Crime.FRAUD, "silenced"));
        net.lukario.circleofinevitability.status.Cleansing.cleanseStatuses(other);
        h.assertTrue(ChaosMistPathwayPunishments.isSentenced(other), "Someone lower cannot wash off an Overseer's sentence");
        SoulCore.setSequence(other, 2);
        net.lukario.circleofinevitability.status.Cleansing.cleanseStatuses(other);
        h.assertTrue(!ChaosMistPathwayPunishments.isSentenced(other), "Someone higher can");
        ChaosMistPathwayPunishments.punish(judge, other, sl, Crimes.Crime.FRAUD, ChaosMistPathwayPunishments.byId(Crimes.Crime.FRAUD, "silenced"));
        h.assertTrue(ChaosMistPathwayPunishments.isSentenced(other), "Sentenced again");
        h.runAfterDelay(15, () -> {
            double deep = ground - buried.getY();
            h.assertTrue(deep > 0.5 && deep < buried.getBbHeight() * 0.6, "To the waist, not under: " + deep);
            h.assertTrue(ChaosMistPathwayPunishments.isSentenced(other), "Its judge lives");
            judge.discard();
            h.runAfterDelay(3, () -> {
                h.assertTrue(!ChaosMistPathwayPunishments.isSentenced(other), "With its judge the sentence ends");
                h.succeed();
            });
        });
    }

    /** The bullets bite, the figurine is a copy, and the Mist Sphere never sleeps on a Beyonder of its Pathway. */
    private static void goods(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        Husk husk = husk(h, 1.5, 2.5);
        p.setHealth(10);
        ChaosMistPathwayBullets.drink(p, h.getLevel(), husk.position(), husk);
        h.assertTrue(husk.getHealth() < husk.getMaxHealth() && p.getHealth() > 10, "It drinks");
        var copy = ChaosMistPathwayGoods.copy(p, h.getLevel());
        h.assertTrue(copy != null && copy.isAlive(), "The figurine stands up");
        h.assertTrue(net.lukario.circleofinevitability.combat.Spells.enemiesAround(husk, h.getLevel(), copy.position(), 3).stream()
                .noneMatch(e -> e instanceof net.minecraft.world.entity.decoration.Mannequin), "Its likeness is no target of its own");
        copy.discard();
        var exit = (ChaosMistPathwayGoods.CounterfeitExit) ModItems.COUNTERFEIT_EXIT.get();
        ItemStack door = new ItemStack(exit);
        h.assertTrue(!exit.use(p, h.getLevel(), door), "A door to nowhere does not open");
        p.setShiftKeyDown(true);
        h.assertTrue(!exit.use(p, h.getLevel(), door), "Remembering a place uses nothing up");
        p.setShiftKeyDown(false);
        h.assertTrue(exit.use(p, h.getLevel(), door), "Then the door opens");
        p.getInventory().setItem(20, new ItemStack(ModItems.CHAOS_MIST.get()));
        h.assertTrue(ChaosMist.awake(p) && ChaosMist.power(p) == 1f, "Awake in the bag of a Chaos Mist Beyonder");
        SoulCore.setPathway(p, "Hanged Man");
        h.assertTrue(!ChaosMist.awake(p) && ChaosMist.onPlayer(p), "Asleep on anyone else");
        h.succeed();
    }

    /** Every entry says what it does and has its picture. */
    private static void descriptions(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        for (AbilityWheel wheel : ChaosMistPathway.WHEELS) {
            h.assertTrue(wheel.noCooldowns(p), wheel.id() + " has no cooldowns");
            for (AbilityWheel.Entry entry : wheel.entries()) {
                h.assertTrue(entry.described() && !entry.description(p).isBlank(), entry.key() + " has hover text");
                String path = "/assets/circle_of_inevitability/textures/gui/" + entry.icon() + ".png";
                h.assertTrue(ChaosMistPathwayGameTests.class.getResource(path) != null, entry.key() + " has an icon: " + path);
            }
        }
        h.succeed();
    }
}
