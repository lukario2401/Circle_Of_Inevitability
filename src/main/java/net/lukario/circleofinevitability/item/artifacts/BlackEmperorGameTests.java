package net.lukario.circleofinevitability.item.artifacts;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.prince_of_abolition.PrinceOfAbolition;
import net.lukario.circleofinevitability.combat.Abolish;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.FallenCourtier;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquePower;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Valuables;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.HierarchyBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.AvariceDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.DistortedIntentDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.EmperorsMausoleumDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.TributeDrawback;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/** Real-server checks for the Black Emperor uniqueness (and the framework parts it added). Run with -PblackEmperorTests. */
public final class BlackEmperorGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("black_emperor_disorder", () -> BlackEmperorGameTests::disorder);
        FUNCTIONS.register("black_emperor_gates", () -> BlackEmperorGameTests::gates);
        FUNCTIONS.register("black_emperor_scales", () -> BlackEmperorGameTests::scales);
        FUNCTIONS.register("black_emperor_price", () -> BlackEmperorGameTests::price);
        FUNCTIONS.register("black_emperor_court", () -> BlackEmperorGameTests::court);
        FUNCTIONS.register("black_emperor_boons", () -> BlackEmperorGameTests::boons);
        FUNCTIONS.register("black_emperor_downsides", () -> BlackEmperorGameTests::downsides);
        FUNCTIONS.register("black_emperor_law", () -> BlackEmperorGameTests::law);
        FUNCTIONS.register("black_emperor_mausoleum", () -> BlackEmperorGameTests::mausoleum);
        FUNCTIONS.register("black_emperor_abolish", () -> BlackEmperorGameTests::abolish);
        FUNCTIONS.register("black_emperor_write_law", () -> BlackEmperorGameTests::writeLaw);
        FUNCTIONS.register("black_emperor_bribe_death", () -> BlackEmperorGameTests::bribeDeath);
        FUNCTIONS.register("black_emperor_annulment", () -> BlackEmperorGameTests::annulment);
        FUNCTIONS.register("black_emperor_loyal_court", () -> BlackEmperorGameTests::loyalCourt);
        FUNCTIONS.register("black_emperor_usurp", () -> BlackEmperorGameTests::usurp);
        FUNCTIONS.register("black_emperor_redefine", () -> BlackEmperorGameTests::redefine);
        FUNCTIONS.register("black_emperor_pour_out", () -> BlackEmperorGameTests::pourOut);
        FUNCTIONS.register("black_emperor_new_boons", () -> BlackEmperorGameTests::newBoons);
    }
    private BlackEmperorGameTests() {}

    private static final Uniqueness U = BlackEmperor.UNIQUENESS;

    /** A test player, wearing the crown when 'wearing'. */
    private static ServerPlayer player(GameTestHelper h, boolean wearing) {
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "black-emperor-test"), false);
        ServerPlayer p = new ServerPlayer(h.getLevel().getServer(), h.getLevel(), cookie.gameProfile(), cookie.clientInformation()) {
            @Override public boolean isClientAuthoritative() { return false; }
        };
        var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        h.getLevel().getServer().getPlayerList().placeNewPlayer(connection, p, cookie);
        p.setGameMode(GameType.SURVIVAL);
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1, .5));
        p.setPos(at.x, at.y, at.z);
        p.setNoGravity(true);
        if (wearing) p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(U.item()));
        h.addCleanup(ok -> p.discard());
        return p;
    }

    private static void tick(ServerPlayer p) {
        SealedArtifacts.tickCarried(p.level(), p);
    }

    private static Wielder wielder(ServerPlayer p) {
        return U.wielder(p.level(), p, SealedArtifacts.carried(p, U.id()));
    }

    private static <T> T drawback(Class<T> type) {
        return U.drawbacks().stream().filter(type::isInstance).map(type::cast).findFirst().orElseThrow();
    }

    private static void disorder(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        tick(p);
        h.assertTrue(Math.abs(U.corruption(p) - U.gainPerSecond()) < 1e-6, "Worn on the head, it counts as carried");
        h.assertTrue(U.meter().equals("Disorder") && U.isWorn(), "A worn crown with a Disorder meter");
        h.assertTrue(U.level(0).name().equals("Order") && U.levelAt(30) == BlackEmperor.LOOPHOLE
                && U.levelAt(60) == BlackEmperor.CORRUPTION && U.levelAt(80) == BlackEmperor.ANARCHY, "Order, Loophole, Corruption, Anarchy");
        U.setCorruption(p, 30);
        ItemStack crown = p.getItemBySlot(EquipmentSlot.HEAD);
        p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        tick(p);
        h.assertTrue(U.corruption(p) < 30, "Taken off before Anarchy, it fades");
        p.setItemSlot(EquipmentSlot.HEAD, crown);
        U.setCorruption(p, 75 - U.gainPerSecond() / 2);
        tick(p);
        h.assertTrue(U.bound(p), "At Anarchy it binds itself to you");
        U.reset(p);
        h.succeed();
    }

    private static void gates(GameTestHelper h) {
        h.assertTrue(U.requiredLevel(9) == BlackEmperor.ORDER && U.requiredLevel(3) == BlackEmperor.ORDER, "Sequence 3-9 from the start");
        h.assertTrue(U.requiredLevel(2) == BlackEmperor.CORRUPTION && U.requiredLevel(0) == BlackEmperor.ANARCHY, "1-2 need Corruption, 0 Anarchy");
        for (String name : new String[]{"Verdict", "Brute Force", "Distort", "Disorder", "Weaken", "Raise Mausoleum", "Ruin", "Decree"})
            h.assertTrue(U.powers().stream().anyMatch(power -> power.name().endsWith(": " + name)), "It lends " + name);
        h.assertTrue(U.powers().stream().noneMatch(power -> power.name().endsWith(": Bribe") || power.name().endsWith(": Sovereign")),
                "Wheel keys lend their entries, not themselves");
        ServerPlayer p = player(h, true);
        p.getInventory().add(new ItemStack(Items.EMERALD, 32));
        Mob zombie = h.spawn(EntityTypes.ZOMBIE, new BlockPos(1, 1, 3));
        zombie.setNoAi(true);
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, zombie.getEyePosition());
        UniquePower decree = U.powers().stream().filter(power -> power.name().endsWith(": Decree")).findFirst().orElseThrow();
        U.select(p, decree);
        UniquenessItem.castFromKey(p.level(), p, false);
        h.assertTrue(zombie.getHealth() == zombie.getMaxHealth(), "Decree is refused at Order");
        U.setCorruption(p, 80);
        UniquenessItem.castFromKey(p.level(), p, false);
        h.runAfterDelay(5, () -> {
            h.assertTrue(!zombie.isAlive() || zombie.getHealth() < zombie.getMaxHealth(), "At Anarchy the key casts Decree from the worn crown");
            U.reset(p);
            h.succeed();
        });
    }

    private static void scales(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        float before = p.getHealth();
        p.hurtServer(p.level(), p.damageSources().generic(), 10);
        float taken = before - p.getHealth();
        h.assertTrue(taken >= .49f && taken <= 4.01f, "A hit on you is cut to 5-40% (took " + taken + ")");
        p.invulnerableTime = 0;
        before = p.getHealth();
        p.hurtServer(p.level(), U.damage(p.level()), 2);
        h.assertTrue(Math.abs(before - p.getHealth() - 2) < .01f, "Nothing is taken off its own harm");
        Mob zombie = h.spawn(EntityTypes.ZOMBIE, new BlockPos(1, 1, 2));
        zombie.setNoAi(true);
        zombie.getItemBySlot(EquipmentSlot.HEAD).setCount(0);
        float zBefore = zombie.getHealth();
        Spells.strike(p, zombie, 2);
        float dealt = zBefore - zombie.getHealth();
        h.assertTrue(dealt >= .5f && dealt <= 6.5f, "Your blows roll x0.5 to x3 (dealt " + dealt + " of 2)");
        h.assertTrue(PrinceOfAbolition.duration(p, 100) == 200, "Their Order: what you leave standing lasts twice as long");
        U.reset(p);
        h.succeed();
    }

    private static void price(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        TributeDrawback tribute = drawback(TributeDrawback.class);
        p.getInventory().add(new ItemStack(Items.EMERALD, 3));
        UniquePower seqZero = U.powers().getFirst();
        tribute.cast(wielder(p), seqZero);
        h.assertTrue(Valuables.carried(p) == 2, "A Sequence 0 cast takes a coin");
        for (int i = 0; i < 10; i++) tribute.cast(wielder(p), U.powers().getLast());
        h.assertTrue(Valuables.carried(p) == 1, "Ten Sequence 9 casts take one more");
        Valuables.take(p, 1);
        float before = p.getHealth();
        tribute.cast(wielder(p), seqZero);
        h.assertTrue(p.getHealth() < before, "With no money it takes blood");
        U.reset(p);
        h.succeed();
    }

    private static void court(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        p.setNoGravity(false);
        h.assertTrue(BlackEmperor.COURT.wave(wielder(p)) == 1, "At Order one courtier rises");
        var courtiers = p.level().getEntitiesOfClass(FallenCourtier.class, p.getBoundingBox().inflate(16),
                c -> p.getUUID().equals(c.owner()));
        h.assertTrue(courtiers.size() == 1 && courtiers.getFirst().rank() == FallenCourtier.BARBARIAN, "A Barbarian");
        FallenCourtier barbarian = courtiers.getFirst();
        h.assertTrue(barbarian.demanding() && barbarian.price() == BlackEmperor.COURT.price(0), "It demands its tribute");
        ItemStack coins = new ItemStack(Items.EMERALD, 5);
        h.assertTrue(barbarian.pay(p, coins) == 2 && coins.getCount() == 3, "Paid from the hand");
        h.assertTrue(barbarian.mood() == FallenCourtier.PAID, "Paid, it bows");
        U.setCorruption(p, 80);
        BlackEmperor.COURT.wave(wielder(p));
        FallenCourtier other = p.level().getEntitiesOfClass(FallenCourtier.class, p.getBoundingBox().inflate(16),
                c -> c.demanding() && p.getUUID().equals(c.owner())).getFirst();
        other.turn("No.");
        h.assertTrue(other.hostile(), "Unpaid, it turns");
        p.invulnerableTime = 0;
        float before = p.getHealth();
        p.hurtServer(p.level(), p.damageSources().mobAttack(other), 4);
        h.assertTrue(before - p.getHealth() > 3.9f, "A hostile courtier's blows ignore the protection");
        for (FallenCourtier c : p.level().getEntitiesOfClass(FallenCourtier.class, p.getBoundingBox().inflate(16))) c.discard();
        U.reset(p);
        h.succeed();
    }

    private static void boons(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        Mob zombie = h.spawn(EntityTypes.ZOMBIE, new BlockPos(1, 1, 2));
        zombie.setNoAi(true);
        p.getInventory().add(new ItemStack(Items.EMERALD, 2));
        h.assertTrue(BlackEmperor.BRIBERY.price(zombie) == 3, "A zombie costs 3 coins");
        BlackEmperor.BRIBERY.buy(wielder(p), zombie);
        h.assertTrue(!Marionette.isMarionetteOf(zombie, p) && Valuables.carried(p) == 2, "Not enough money: no sale");
        p.getInventory().add(new ItemStack(Items.GOLD_INGOT, 1));
        BlackEmperor.BRIBERY.buy(wielder(p), zombie);
        h.assertTrue(Marionette.isMarionetteOf(zombie, p) && Valuables.carried(p) == 0, "Bought: it serves you");
        Mob silverfish = h.spawn(EntityTypes.SILVERFISH, new BlockPos(1, 1, 1));
        HierarchyBoon hierarchy = U.boons().stream().filter(HierarchyBoon.class::isInstance).map(HierarchyBoon.class::cast).findFirst().orElseThrow();
        h.assertTrue(hierarchy.refusesTarget(wielder(p), silverfish), "A weaker mob cannot target you");
        hierarchy.struck(wielder(p), silverfish);
        h.assertTrue(!hierarchy.refusesTarget(wielder(p), silverfish), "Unless you struck it");
        p.invulnerableTime = 0;
        p.hurtServer(p.level(), p.damageSources().generic(), 10000);
        h.assertTrue(p.isAlive() && p.getHealth() <= 1.01f, "The Loophole: a killing blow leaves you at 1 health");
        h.assertTrue(!BlackEmperor.LOOPHOLE_BOON.ready(wielder(p)), "And then it waits");
        silverfish.discard();
        U.reset(p);
        h.succeed();
    }

    private static void downsides(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        AvariceDrawback avarice = drawback(AvariceDrawback.class);
        h.assertTrue(avarice.refusesToss(wielder(p), new ItemStack(Items.DIAMOND)), "You cannot throw money away");
        h.assertTrue(!avarice.refusesToss(wielder(p), new ItemStack(Items.DIRT)), "Dirt you can");
        U.setCorruption(p, 100);
        DistortedIntentDrawback distorted = drawback(DistortedIntentDrawback.class);
        UniquePower meant = U.powers().getLast();
        int twisted = 0;
        for (int i = 0; i < 200; i++) {
            p.setHealth(p.getMaxHealth());
            if (distorted.distort(wielder(p), meant) != meant) twisted++;
        }
        h.assertTrue(twisted > 20 && twisted < 100, "About a quarter of casts are twisted at Anarchy (" + twisted + "/200)");
        p.setHealth(p.getMaxHealth());
        p.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 0));
        h.runAfterDelay(3, () -> {
            var speed = p.getEffect(MobEffects.SPEED);
            h.assertTrue(speed != null && speed.getDuration() < 100, "Entropy: good effects run out faster");
            U.reset(p);
            h.succeed();
        });
    }

    private static void law(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        float before = p.getHealth();
        BlackEmperor.LAW.verdict(wielder(p));
        h.runAfterDelay(14, () -> {
            h.assertTrue(before - p.getHealth() >= 2.9f, "The gavel falls for damage nothing softens");
            U.reset(p);
            h.succeed();
        });
    }

    private static void mausoleum(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        U.setCorruption(p, Uniqueness.MAX);
        U.state(p).putBoolean(Uniqueness.BOUND, true);
        U.state(p).putInt(EmperorsMausoleumDrawback.CLOCK, BlackEmperor.MAUSOLEUM.seconds() - 1);
        tick(p);
        h.runAfterDelay(40, () -> {
            h.assertTrue(p.isDeadOrDying(), "When the clock runs out the mausoleum seals you in");
            var emperors = p.level().getEntitiesOfClass(FallenCourtier.class, p.getBoundingBox().inflate(8),
                    c -> c.rank() == FallenCourtier.EMPEROR);
            h.assertTrue(emperors.size() == 1 && emperors.getFirst().hostile(), "The Fallen Emperor climbs out");
            h.assertTrue(U.corruption(p) == 0 && !U.bound(p), "And you start over");
            emperors.getFirst().unmake();
            h.succeed();
        });
    }

    /** Abolish a Rule: chosen from its list, it counts as cast only then; each side means what it says. */
    private static void abolish(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        U.setCorruption(p, 60);                                                     // Corruption: Sequence 1 is open
        p.setGameMode(GameType.CREATIVE);                                           // no downside twists the cast
        U.select(p, BlackEmperorPowers.ABOLISH_A_RULE);
        ItemStack crown = p.getItemBySlot(EquipmentSlot.HEAD);
        double before = U.corruption(p);
        ((UniquenessItem) crown.getItem()).useFrom(p.level(), p, crown, false);
        h.assertTrue(U.corruption(p) == before, "Opening the list costs nothing yet");
        int fireForYou = BlackEmperorPowers.ABOLISHABLE.indexOf(Abolish.Rule.FIRE) * 2;
        h.assertTrue(net.lukario.circleofinevitability.menu.AbilityList.handleChoice(p, "black_emperor_abolish",
                java.util.List.of(fireForYou)), "The pick is taken");
        h.assertTrue(U.corruption(p) > before, "Picking a rule casts it (the meter rises)");
        h.assertTrue(Abolish.holds(p, Abolish.Rule.FIRE, Abolish.Side.OURS), "Fire is abolished for the bearer");
        Mob zombie = h.spawn(EntityTypes.ZOMBIE, new BlockPos(1, 1, 3));
        BlackEmperorPowers.abolish(p, Abolish.Rule.HEALING, Abolish.Side.THEIRS);  // a new one replaces the old
        h.runAfterDelay(2, () -> {
            h.assertFalse(Abolish.holds(p, Abolish.Rule.FIRE, Abolish.Side.OURS), "One abolition at a time");
            h.assertTrue(Abolish.holds(zombie, Abolish.Rule.HEALING, Abolish.Side.THEIRS), "Healing is abolished for the enemy");
            h.assertFalse(Abolish.holds(p, Abolish.Rule.HEALING, Abolish.Side.THEIRS), "...not for the bearer");
            zombie.setHealth(10);
            zombie.heal(6);
            h.assertTrue(zombie.getHealth() == 10, "The enemy cannot heal");
            Abolish.close(p, BlackEmperorPowers.ABOLISH);
            zombie.discard();
            U.reset(p);
            h.succeed();
        });
    }

    /** Write the Law: two laws picked from the list; one who breaks them is refused and judged. */
    private static void writeLaw(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        U.setCorruption(p, 80);                                                     // Anarchy: Sequence 0 is open
        U.state(p).putBoolean(Uniqueness.BOUND, true);
        p.setGameMode(GameType.CREATIVE);                                           // no downside twists the cast
        U.select(p, BlackEmperorPowers.WRITE_THE_LAW);
        ItemStack crown = p.getItemBySlot(EquipmentSlot.HEAD);
        ((UniquenessItem) crown.getItem()).useFrom(p.level(), p, crown, false);
        int healing = BlackEmperorPowers.LAWS.indexOf(net.lukario.circleofinevitability.status.Decree.Rule.HEALING);
        int defiance = BlackEmperorPowers.LAWS.indexOf(net.lukario.circleofinevitability.status.Decree.Rule.DEFIANCE);
        h.assertTrue(net.lukario.circleofinevitability.menu.AbilityList.handleChoice(p, "black_emperor_law",
                java.util.List.of(healing, defiance)), "Two laws are picked");
        h.assertTrue(U.state(p).getLongOr("ready_black_emperor/write_law", 0L) > p.level().getGameTime(), "It counts as cast");
        p.setGameMode(GameType.SURVIVAL);
        Mob zombie = h.spawn(EntityTypes.ZOMBIE, new BlockPos(1, 1, 3));
        h.runAfterDelay(BlackEmperorFx.LAW_RISES + 6, () -> {
            var Rule = net.lukario.circleofinevitability.status.Decree.Rule.HEALING;
            h.assertTrue(net.lukario.circleofinevitability.status.Decree.forbids(zombie, Rule), "The law binds the enemy");
            h.assertFalse(net.lukario.circleofinevitability.status.Decree.forbids(p, Rule), "The Emperor is above the law");
            zombie.setHealth(12);
            zombie.heal(6);
            h.assertTrue(zombie.getHealth() == 12, "No healing under the law");
            float bearer = p.getHealth();
            p.invulnerableTime = 0;
            p.hurtServer(h.getLevel(), h.getLevel().damageSources().mobAttack(zombie), 4);
            h.assertTrue(p.getHealth() == bearer, "No hand raised against the Emperor lands");
            h.runAfterDelay(net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.prince_of_abolition.PrinceOfAbolitionFx.VERDICT_LANDS + 2, () -> {
                h.assertTrue(!zombie.isAlive() || zombie.getHealth() < 12, "The breaker is judged");
                net.lukario.circleofinevitability.status.Decree.close(p, BlackEmperorPowers.LAW);
                zombie.discard();
                U.reset(p);
                h.succeed();
            });
        });
    }

    // ---------- the edicts (BlackEmperorEdicts) and the newer boons

    /** A zombie standing still in front of the player, looked at. */
    private static Mob target(GameTestHelper h, ServerPlayer p) {
        Mob zombie = h.spawn(EntityTypes.ZOMBIE, new BlockPos(1, 1, 3));
        zombie.setNoAi(true);
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, zombie.getEyePosition());
        return zombie;
    }

    private static void bribeDeath(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        Mob zombie = target(h, p);
        int price = BlackEmperorEdicts.lifePrice(zombie);
        h.assertTrue(price == 5, "A full zombie (20 health) costs 5 coins (" + price + ")");
        p.getInventory().add(new ItemStack(Items.EMERALD, 4));
        h.assertFalse(BlackEmperorEdicts.BRIBE_DEATH.cast(p, p.level()), "Short of money: nothing happens");
        h.assertTrue(zombie.isAlive() && Valuables.carried(p) == 4, "...and nothing is paid");
        p.getInventory().add(new ItemStack(Items.EMERALD, 2));
        h.assertTrue(BlackEmperorEdicts.BRIBE_DEATH.cast(p, p.level()), "Paid in full, it goes off");
        h.assertTrue(!zombie.isAlive() && Valuables.carried(p) == 1, "Death took its price and the zombie");
        U.reset(p);
        h.succeed();
    }

    private static void annulment(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        h.assertFalse(BlackEmperorEdicts.ANNULMENT.cast(p, p.level()), "Nothing remembered yet: nothing to undo");
        tick(p);                                                                   // the crown remembers this second
        h.runAfterDelay(25, () -> {
            p.setHealth(4);
            p.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 1));
            p.getFoodData().setFoodLevel(3);
            h.assertTrue(BlackEmperorEdicts.ANNULMENT.cast(p, p.level()), "Annulment goes off");
            h.assertTrue(p.getHealth() == p.getMaxHealth(), "Health is back (" + p.getHealth() + ")");
            h.assertTrue(!p.hasEffect(MobEffects.POISON) && p.getFoodData().getFoodLevel() == 20, "The poison and the hunger never happened");
            U.reset(p);
            h.succeed();
        });
    }

    private static void loyalCourt(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        p.setNoGravity(false);
        int price = BlackEmperorEdicts.courtPrice(BlackEmperorEdicts.courtRanks(BlackEmperor.ORDER));
        h.assertTrue(price == 4, "Two Barbarians cost 4 coins at Order (" + price + ")");
        p.getInventory().add(new ItemStack(Items.EMERALD, 4));
        h.assertTrue(BlackEmperorEdicts.LOYAL_COURT.cast(p, p.level()), "The Court is paid");
        var court = BlackEmperorEdicts.loyalCourtiers(p, p.level());
        h.assertTrue(court.size() == 2 && court.stream().allMatch(c -> c.loyal() && !c.hostile()), "Two loyal courtiers rise");
        h.assertTrue(Spells.isFriend(p, court.getFirst()), "They are on your side");
        h.assertTrue(BlackEmperor.COURT.wave(wielder(p)) >= 0 && net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks
                .FallenCourtDrawback.alive(wielder(p)) <= 1, "Loyal ones do not fill the demanding Court's places");
        Mob zombie = h.spawn(EntityTypes.ZOMBIE, new BlockPos(1, 1, 2));
        Spells.strike(p, zombie, 1);
        h.runAfterDelay(50, () -> {
            h.assertTrue(court.stream().anyMatch(c -> c.getTarget() == zombie), "They fight whoever you fight");
            for (FallenCourtier c : p.level().getEntitiesOfClass(FallenCourtier.class, p.getBoundingBox().inflate(16))) c.discard();
            zombie.discard();
            U.reset(p);
            h.succeed();
        });
    }

    private static void usurp(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        Mob zombie = target(h, p);
        zombie.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        zombie.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 400, 1));
        var ARMOR = net.minecraft.world.entity.ai.attributes.Attributes.ARMOR;
        double armorBefore = zombie.getAttributeValue(ARMOR), ourArmor = p.getAttributeValue(ARMOR);
        h.assertTrue(BlackEmperorEdicts.USURP.cast(p, p.level()), "Usurp goes off");
        h.assertTrue(!zombie.hasEffect(MobEffects.STRENGTH), "It lost its Strength");
        h.assertTrue(zombie.getAttributeValue(ARMOR) < armorBefore * .6, "It lost half its armor");
        h.assertTrue(p.getAttributeValue(ARMOR) > ourArmor, "...and you have it");
        h.runAfterDelay(3, () -> {                       // the crown's Entropy shortens a good effect, a tick later
            h.assertTrue(p.hasEffect(MobEffects.STRENGTH), "Its Strength is yours now");
            U.reset(p);
            h.succeed();
        });
    }

    private static void redefine(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        Mob zombie = target(h, p);
        zombie.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        h.assertTrue(BlackEmperorEdicts.REDEFINE.cast(p, p.level()), "Redefine goes off");
        h.assertTrue(zombie.getMainHandItem().isEmpty(), "It dropped its sword");
        h.assertTrue(net.lukario.circleofinevitability.status.Disarm.isDisarmed(zombie) && !zombie.canPickUpLoot(), "It cannot pick up");
        h.assertTrue(net.lukario.circleofinevitability.status.AbilityLock.isLocked(zombie), "Its abilities are locked");
        U.reset(p);
        h.succeed();
    }

    private static void pourOut(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        Mob zombie = target(h, p);
        U.setCorruption(p, 80);
        h.assertTrue(BlackEmperorEdicts.POUR_OUT_DISORDER.cast(p, p.level()), "It goes off");
        h.assertTrue(Math.abs(U.corruption(p) - 40) < 1e-6, "The Disorder halves (" + U.corruption(p) + ")");
        h.assertTrue(!zombie.isAlive() || zombie.getHealth() < zombie.getMaxHealth(), "The zombie took the burst");
        U.reset(p);
        h.succeed();
    }

    private static void newBoons(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        h.assertTrue(U.powers().stream().filter(power -> power.id().startsWith("black_emperor/")).count() == 8,
                "The crown has its 8 own powers in the picker");
        Mob zombie = target(h, p);
        h.assertTrue(BlackEmperor.TAX.owed(zombie) == 2f && net.lukario.circleofinevitability.item.artifacts.uniqueness.boons
                .ImperialTaxBoon.taxable(wielder(p), zombie), "A zombie owes 2 coins");
        Mob cow = h.spawn(EntityTypes.COW, new BlockPos(1, 1, 1));
        h.assertFalse(net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.ImperialTaxBoon.taxable(wielder(p), cow), "A cow owes nothing");
        BlackEmperor.TAX.killed(wielder(p), zombie);
        h.assertTrue(!p.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, zombie.getBoundingBox().inflate(3),
                item -> Valuables.is(item.getItem())).isEmpty(), "Its tax drops as coins");
        zombie.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        var swing = p.damageSources().playerAttack(p);
        float through = net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.ArmorLoopholeBoon.throughArmor(zombie, swing, 6);
        h.assertTrue(through > 6, "Through armor, a blow is raised to make up for it (" + through + ")");
        float last = 0;
        for (int i = 0; i < 5; i++) last = BlackEmperor.ARMOR_LOOPHOLE.dealt(wielder(p), zombie, swing, 6);
        h.assertTrue(last > 6, "The 5th blow ignores armor");
        h.assertTrue(BlackEmperor.ARMOR_LOOPHOLE.dealt(wielder(p), zombie, swing, 6) == 6, "The 6th does not");
        Mob pillager = h.spawn(EntityTypes.PILLAGER, new BlockPos(1, 1, 1));
        h.assertTrue(BlackEmperor.KNEEL.refusesTarget(wielder(p), pillager), "An illager will not target you");
        BlackEmperor.KNEEL.second(wielder(p));
        h.assertTrue(net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.prince_of_abolition.PrinceOfAbolitionMarks
                .has(pillager, net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.prince_of_abolition.PrinceOfAbolitionMarks.Kind.KNEELING),
                "It kneels");
        BlackEmperor.KNEEL.struck(wielder(p), pillager);
        h.assertFalse(BlackEmperor.KNEEL.refusesTarget(wielder(p), pillager), "Unless you strike it");
        U.setCorruption(p, 80);
        h.assertFalse(BlackEmperor.KNEEL.worksFor(wielder(p)), "At Anarchy they revolt");
        cow.discard();
        pillager.discard();
        U.reset(p);
        h.succeed();
    }
}
