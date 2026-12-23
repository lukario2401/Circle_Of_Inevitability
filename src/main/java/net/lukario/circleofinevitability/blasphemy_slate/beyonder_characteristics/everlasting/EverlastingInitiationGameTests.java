package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.network.LadderPacket;
import net.lukario.circleofinevitability.status.Bleeding;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.Deafened;
import net.lukario.circleofinevitability.status.EmpoweredHit;
import net.lukario.circleofinevitability.status.Forgotten;
import net.lukario.circleofinevitability.status.Madness;
import net.lukario.circleofinevitability.status.Resonance;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Weight;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

/** Key 1 (the ladder, the Words) and the insights of the gates. Run: ./gradlew runGameTestServer -PonlyTests=everlasting_* */
public final class EverlastingInitiationGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("everlasting_ladder", () -> EverlastingInitiationGameTests::ladder);
        FUNCTIONS.register("everlasting_worship", () -> EverlastingInitiationGameTests::worship);
        FUNCTIONS.register("everlasting_words_to_one", () -> EverlastingInitiationGameTests::wordsToOne);
        FUNCTIONS.register("everlasting_words_to_many", () -> EverlastingInitiationGameTests::wordsToMany);
        FUNCTIONS.register("everlasting_word_unspoken", () -> EverlastingInitiationGameTests::unspoken);
        FUNCTIONS.register("everlasting_insights", () -> EverlastingInitiationGameTests::insights);
        FUNCTIONS.register("everlasting_insight_shared", () -> EverlastingInitiationGameTests::shared);
    }

    private EverlastingInitiationGameTests() {}

    // =========================
    // Who is in them (EverlastingCommentaryGameTests too)
    // =========================

    /** An Initiator of this Sequence without an open gate; 10: no Pathway at all. */
    static ServerPlayer player(GameTestHelper h, int sequence, double x, double z) {
        ServerPlayer p = TestKit.player(h).namePrefix("gates-").at(x, 1, z).spawn();
        SoulCore.setPathway(p, sequence > Everlasting.INITIATOR ? "none" : Everlasting.PATHWAY);
        SoulCore.setSequence(p, Math.min(sequence, Everlasting.INITIATOR));
        clean(p);
        h.addCleanup(ok -> {
            clean(p);
            SoulCore.setPathway(p, "none");
        });
        return p;
    }

    private static void clean(ServerPlayer p) {
        Everlasting.clearState(p);
        Gates.forgetLent(p);
        for (Heaven heaven : Heaven.all()) Gates.close(p, heaven);
        Resonance.forgetAll(p);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        p.removeAllEffects();
        p.setHealth(p.getMaxHealth());
    }

    /** A creature with nothing on its mind, nothing in its hands and no armour. */
    static <T extends Mob> T mob(GameTestHelper h, EntityType<T> type, double x, double z, float health) {
        T mob = h.spawnWithNoFreeWill(type, new Vec3(x, 1, z));
        BeyonderMobs.roll(mob);                                 // now, not on its first tick: then it stays what it is
        BeyonderMobs.clear(mob);
        for (InteractionHand hand : InteractionHand.values()) mob.setItemInHand(hand, ItemStack.EMPTY);
        if (mob.getAttribute(Attributes.ARMOR) != null) mob.getAttribute(Attributes.ARMOR).setBaseValue(0);
        TestKit.health(mob, health, health);
        mob.setNoGravity(true);
        h.addCleanup(ok -> mob.discard());
        return mob;
    }

    static AbilityWheel.Result cast(ServerPlayer p, AbilityWheel wheel, String key) {
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        return wheel.cast(p, wheel.entry(key), true);
    }

    static void lookAt(ServerPlayer p, LivingEntity one) {
        p.lookAt(EntityAnchorArgument.Anchor.EYES, one.getBoundingBox().getCenter());
    }

    static float loses(LivingEntity one, Runnable blow) {
        one.invulnerableTime = 0;
        float before = one.getHealth();
        blow.run();
        return before - one.getHealth();
    }

    private static boolean said(ServerPlayer p, Heaven heaven) {
        return cast(p, Everlasting.INITIATION, "word_" + heaven.id) == AbilityWheel.Result.DONE;
    }

    // =========================
    // The ladder
    // =========================

    private static void ladder(GameTestHelper h) {
        ServerPlayer p = player(h, 9, 1.5, 0.5);
        h.assertTrue(EverlastingLadder.change(p, "lead", "") != null, "Nobody opens a gate from the ground");
        EverlastingLadder.climb(p, h.getLevel());
        List<Heaven> offered = Gates.offered(p);
        h.assertTrue(offered.size() == Gates.OFFERED && EverlastingLadder.isClimbing(p), "Three answer: " + offered);
        Heaven hidden = Heaven.all().stream().filter(heaven -> heaven != Heaven.FORMLESS && !offered.contains(heaven)).findFirst().orElseThrow();
        h.assertTrue(EverlastingLadder.change(p, hidden.id, "") != null && EverlastingLadder.change(p, "formless", "") != null && EverlastingLadder.change(p, "cheese", "") != null, "The others do not");
        h.assertTrue(EverlastingLadder.change(p, "", offered.get(0).id) != null, "What is closed cannot be closed");
        h.assertTrue(EverlastingLadder.change(p, offered.get(0).id, "") == null && Gates.isOpen(p, offered.get(0)), "It opens");
        h.assertTrue(EverlastingLadder.change(p, offered.get(1).id, offered.get(0).id) != null && !Gates.isOpen(p, offered.get(1)), "Nothing closes while there is room");
        h.assertTrue(EverlastingLadder.change(p, offered.get(1).id, "") == null && Gates.roomLeft(p) == 0, "And the next");
        h.assertTrue(EverlastingLadder.change(p, offered.get(2).id, "") != null && !Gates.isOpen(p, offered.get(2)), "There is room for two");
        h.assertTrue(EverlastingLadder.change(p, offered.get(2).id, offered.get(0).id) == null && Gates.isOpen(p, offered.get(2)) && !Gates.isOpen(p, offered.get(0)), "One for another");
        LadderPacket shown = EverlastingLadder.shown(p, "", "");
        h.assertTrue(shown.gates().stream().filter(gate -> gate.state() == LadderPacket.OPEN).count() == 2 && shown.gates().stream().anyMatch(gate -> gate.id().equals(offered.get(0).id) && gate.state() == LadderPacket.OFFERED),
                "The screen is told, and the closed one still glimmers");
        EverlastingLadder.leave(p);
        h.assertTrue(!EverlastingLadder.isClimbing(p) && EverlastingLadder.contemplates(p), "With nothing left to open they contemplate");
        h.assertTrue(EverlastingLadder.description(p).contains(offered.get(1).name) || EverlastingLadder.description(p).contains("All you can hold"), "The wheel says so");
        h.succeed();
    }

    private static void worship(GameTestHelper h) {
        ServerPlayer p = player(h, 9, 1.5, 0.5);
        Mob pig = mob(h, EntityTypes.PIG, 1.5, 2.5, 100);
        p.setLastHurtMob(pig);
        h.assertTrue(cast(p, Everlasting.INITIATION, "midoros_worship") == AbilityWheel.Result.REFUSED, "Not in a fight");
        p.setLastHurtMob(null);
        h.assertTrue(cast(p, Everlasting.INITIATION, "midoros_worship") == AbilityWheel.Result.DONE && !EverlastingLadder.isClimbing(p), "They kneel first");
        h.runAfterDelay(EverlastingLadder.KNEEL + 5, () -> {
            h.assertTrue(EverlastingLadder.isClimbing(p), "Then the ladder stands there");
            loses(p, () -> p.hurt(h.getLevel().damageSources().generic(), 1));
            h.assertTrue(!EverlastingLadder.isClimbing(p) && !EverlastingLadder.contemplates(p), "A blow throws them off it");
            h.succeed();
        });
    }

    // =========================
    // The Words
    // =========================

    private static void wordsToOne(GameTestHelper h) {
        ServerPlayer p = player(h, 9, 1.5, 0.5);
        Mob pig = mob(h, EntityTypes.PIG, 1.5, 2.5, 100);
        lookAt(p, pig);
        h.assertTrue(!said(p, Heaven.LEAD), "Its gate is closed");
        Gates.open(p, Heaven.LEAD);
        Gates.open(p, Heaven.MIXED);
        float lost = loses(pig, () -> h.assertTrue(said(p, Heaven.LEAD), "Leaden Word"));
        h.assertTrue(TestKit.near(lost, 3, 0.01) && Weight.isHeavy(pig) && TestKit.near(Resonance.of(p, pig), 10, 0.01), "Heavy, and it listens: " + lost + ", " + Resonance.of(p, pig));
        lost = loses(pig, () -> h.assertTrue(said(p, Heaven.MIXED), "Cutting Word"));
        h.assertTrue(TestKit.near(lost, 5.25, 0.01) && Bleeding.isBleeding(pig), "Deeper for the Resonance: " + lost);
        Bleeding.remove(pig);

        Gates.close(p, Heaven.LEAD);
        Gates.close(p, Heaven.MIXED);
        Gates.open(p, Heaven.SILVER);
        Gates.open(p, Heaven.TIN);
        h.assertTrue(said(p, Heaven.SILVER) && Silence.isSilenced(pig) && Blind.isBlind(pig) && Silence.ticksLeft(pig) <= EverlastingWords.HUSHED_SILENCE, "Hushed Word");
        h.assertTrue(said(p, Heaven.TIN) && Forgotten.isForgotten(pig, p), "Sweet Word: it forgets them");
        p.setXRot(-90);
        p.setHealth(10);
        h.assertTrue(said(p, Heaven.TIN) && p.getHealth() >= 14, "Nobody in sight: it heals them: " + p.getHealth());
        p.setHealth(p.getMaxHealth());
        h.assertTrue(!said(p, Heaven.TIN), "Nothing hurts");

        lookAt(p, pig);
        Deafened.apply(pig, 100);
        h.assertTrue(!said(p, Heaven.SILVER), "The deaf hear nothing");
        h.succeed();
    }

    private static void wordsToMany(GameTestHelper h) {
        ServerPlayer p = player(h, 9, 1.5, 0.5);
        ServerLevel sl = h.getLevel();
        Mob pig = mob(h, EntityTypes.PIG, 1.5, 2.5, 100), husk = mob(h, EntityTypes.HUSK, 0.7, 2.5, 100);
        Gates.open(p, Heaven.BRONZE);
        Gates.open(p, Heaven.GOLD);
        husk.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOW));
        husk.startUsingItem(InteractionHand.MAIN_HAND);
        lookAt(p, pig);
        h.assertTrue(said(p, Heaven.BRONZE), "Thunderous Word");
        h.assertTrue(TestKit.near(pig.getHealth(), 97, 0.01) && TestKit.near(husk.getHealth(), 97, 0.01), "It reaches both: " + pig.getHealth() + ", " + husk.getHealth());
        h.assertTrue(!husk.isUsingItem() && pig.getDeltaMovement().z > 0.3, "Broken off, thrown back");
        pig.setDeltaMovement(Vec3.ZERO);
        husk.setDeltaMovement(Vec3.ZERO);
        Resonance.forgetAll(p);
        h.assertTrue(said(p, Heaven.GOLD), "Radiant Word");
        h.assertTrue(TestKit.near(pig.getHealth(), 94, 0.01) && TestKit.near(husk.getHealth(), 91, 0.01) && Blind.isBlind(pig), "Twice for the undead: " + pig.getHealth() + ", " + husk.getHealth());

        Gates.close(p, Heaven.GOLD);
        Gates.open(p, Heaven.IRON);
        p.setXRot(0);
        Vec3 from = p.position();
        h.assertTrue(said(p, Heaven.IRON) && p.position().distanceTo(from) > 0.4 && EmpoweredHit.isArmed(p, "everlasting_quicksilver"), "Quicksilver Word: " + p.position().distanceTo(from));

        Mob speaker = mob(h, EntityTypes.HUSK, 0.7, 2.5, 100);          // the first one is still hushed by the thunder
        BeyonderMobs.make(speaker, Everlasting.PATHWAY, 9);
        speaker.setLastHurtByMob(pig);
        float lost = loses(pig, () -> h.assertTrue(EverlastingWords.word(speaker, sl, Heaven.MIXED), "A mob says them too"));
        h.assertTrue(lost > 4, "And it hurts: " + lost);
        h.succeed();
    }

    private static void unspoken(GameTestHelper h) {
        ServerPlayer p = player(h, 3, 1.5, 0.5);
        Mob pig = mob(h, EntityTypes.PIG, 1.5, 2.5, 140), deaf = mob(h, EntityTypes.PIG, 0.7, 2.5, 140);
        Deafened.apply(deaf, 200);
        lookAt(p, pig);
        h.assertTrue(!said(p, Heaven.FORMLESS) && Gates.open(p, Heaven.FORMLESS) && said(p, Heaven.FORMLESS), "The door opens");
        h.assertTrue(pig.getHealth() == 140, "For a moment there is no sound at all");
        h.runAfterDelay(EverlastingWords.UNSPOKEN_SILENCE + 3, () -> {
            h.assertTrue(TestKit.near(140 - pig.getHealth(), 40, 0.5) && Resonance.of(p, pig) > 30, "Then it hears: " + pig.getHealth() + ", " + Resonance.of(p, pig));
            h.assertTrue(deaf.getHealth() == 140, "The deaf do not");
            h.succeed();
        });
    }

    // =========================
    // The insights
    // =========================

    private static void insights(GameTestHelper h) {
        ServerPlayer p = player(h, 9, 1.5, 0.5);
        ServerLevel sl = h.getLevel();
        Mob pig = mob(h, EntityTypes.PIG, 1.5, 2.5, 100), wolf = mob(h, EntityTypes.WOLF, 0.7, 2.5, 100);
        Gates.open(p, Heaven.LEAD);
        Gates.open(p, Heaven.IRON);
        double speed = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
        EverlastingInsights.keep(p, sl);
        h.assertTrue(p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 0.5 && p.getAttributeValue(Attributes.ARMOR_TOUGHNESS) >= 2 && p.getAttributeValue(Attributes.MOVEMENT_SPEED) > speed, "Lead and iron");
        Gates.close(p, Heaven.LEAD);
        Gates.close(p, Heaven.IRON);
        EverlastingInsights.keep(p, sl);
        h.assertTrue(p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) < 0.5 && TestKit.near(p.getAttributeValue(Attributes.MOVEMENT_SPEED), speed), "Closed again");

        Gates.open(p, Heaven.TIN);
        Gates.open(p, Heaven.BRONZE);
        float lost = loses(p, () -> p.hurt(sl.damageSources().generic(), 10));
        h.assertTrue(TestKit.near(lost, 9.2, 0.01), "Bronze shelters: " + lost);
        p.setHealth(5);
        p.heal(4);
        h.assertTrue(TestKit.near(p.getHealth(), 9.6, 0.01), "Tin heals: " + p.getHealth());
        h.assertTrue(EverlastingInsights.staysCalm(wolf, p) && !EverlastingInsights.staysCalm(pig, p), "A wolf stays calm");
        wolf.hurt(sl.damageSources().playerAttack(p), 1);
        h.assertTrue(!EverlastingInsights.staysCalm(wolf, p), "Until they strike it");
        Gates.close(p, Heaven.TIN);
        Gates.close(p, Heaven.BRONZE);

        Gates.open(p, Heaven.MIXED);
        Gates.open(p, Heaven.SILVER);
        lost = loses(pig, () -> pig.hurt(sl.damageSources().playerAttack(p), 10));
        float spell = loses(pig, () -> Spells.strike(p, pig, 10));
        h.assertTrue(TestKit.near(lost, 11.2, 0.01) && TestKit.near(spell, 10, 0.01), "Only plain blows: " + lost + ", " + spell);
        h.assertTrue(!Slumber.put(p, 100, Slumber.Kind.SLEEP), "No sleep takes them");
        Gates.close(p, Heaven.SILVER);

        Gates.open(p, Heaven.GOLD);
        p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
        Blind.apply(p, 100);
        h.assertTrue(!p.hasEffect(MobEffects.BLINDNESS) && !Blind.isBlind(p), "Nothing blinds them");

        SoulCore.setSequence(p, 3);
        Gates.open(p, Heaven.FORMLESS);
        h.assertTrue(Madness.add(pig, p, 3) == 0, "Knowledge cannot hurt them");
        pig.setInvisible(true);
        h.assertTrue(EverlastingInsights.hiding(p, sl).contains(pig) && !EverlastingInsights.hiding(p, sl).contains(wolf), "And they see what hides");
        h.succeed();
    }

    private static void shared(GameTestHelper h) {
        ServerPlayer p = player(h, 9, 1.5, 0.5), friend = player(h, 10, 0.5, 0.5);
        h.assertTrue(EverlastingLadder.share(p, friend, h.getLevel()) == null, "Nothing is open yet");
        Gates.open(p, Heaven.TIN);
        Gates.open(p, Heaven.LEAD);
        Heaven first = EverlastingLadder.share(p, friend, h.getLevel()), second = EverlastingLadder.share(p, friend, h.getLevel());
        h.assertTrue(first != null && second != null && first != second, "Each time one they do not have: " + first + ", " + second);
        h.assertTrue(Gates.hasInsight(friend, Heaven.TIN) && Gates.hasInsight(friend, Heaven.LEAD) && !Gates.hasInsight(friend, Heaven.GOLD), "Those, and no others");
        EverlastingInsights.keep(friend, h.getLevel());
        h.assertTrue(friend.getAttributeValue(Attributes.ARMOR_TOUGHNESS) >= 2, "It works for them");
        Gates.forgetLent(friend);
        EverlastingInsights.keep(friend, h.getLevel());
        h.assertTrue(friend.getAttributeValue(Attributes.ARMOR_TOUGHNESS) < 2, "And leaves them again");
        h.succeed();
    }
}
