package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hanged_man;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.FollowerSummon;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.status.Betrayal;
import net.lukario.circleofinevitability.status.EmpoweredHit;
import net.lukario.circleofinevitability.status.Flight;
import net.lukario.circleofinevitability.status.KeptSouls;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Phase;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.SinBond;
import net.lukario.circleofinevitability.status.Taunt;
import net.lukario.circleofinevitability.status.Vulnerable;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.profane_presbyter.ProfanePresbyterGrazing;
import java.util.function.Consumer;

/** The Hanged Man's wheels (docs/pathways/hanged_man/HANGED_MAN.md). Run: ./gradlew runGameTestServer -PhangedManPathwayTests */
public final class HangedManPathwayGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("dark_angel_language", () -> HangedManPathwayGameTests::language);
        FUNCTIONS.register("dark_angel_shadow", () -> HangedManPathwayGameTests::shadow);
        FUNCTIONS.register("dark_angel_degeneration", () -> HangedManPathwayGameTests::degeneration);
        FUNCTIONS.register("dark_angel_sin", () -> HangedManPathwayGameTests::sin);
        FUNCTIONS.register("dark_angel_descriptions", () -> HangedManPathwayGameTests::descriptions);
        FUNCTIONS.register("dark_angel_dependents", () -> HangedManPathwayGameTests::dependents);
        FUNCTIONS.register("dark_angel_ocean", () -> HangedManPathwayGameTests::ocean);
        FUNCTIONS.register("dark_angel_fallen", () -> HangedManPathwayGameTests::fallen);
        FUNCTIONS.register("dark_angel_presbyter", () -> HangedManPathwayGameTests::presbyter);
        FUNCTIONS.register("dark_angel_grazing", () -> HangedManPathwayGameTests::grazing);
        FUNCTIONS.register("dark_angel_servant", () -> HangedManPathwayGameTests::servant);
    }

    private HangedManPathwayGameTests() {}

    static ServerPlayer player(GameTestHelper h, int sequence) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1, 0.5));
        p.setPos(at.x, at.y, at.z);
        net.minecraft.world.scores.Scoreboard board = h.getLevel().getScoreboard();
        net.minecraft.world.scores.PlayerTeam team = board.getPlayerTeam("dark_angel_tests");
        if (team == null) team = board.addPlayerTeam("dark_angel_tests");
        board.addPlayerToTeam(p.getScoreboardName(), team);
        SoulCore.setPathway(p, HangedManPathway.PATHWAY);
        SoulCore.setSequence(p, sequence);
        full(p);
        h.addCleanup(ok -> {
            HangedManPathwayLanguage.clearState(p);
            HangedManPathwayShadow.clearState(p);
            HangedManPathwayDegeneration.clearState(p);
            HangedManPathwaySin.clearState(p);
            HangedManPathwayOcean.clearState(p);
            HangedManPathwayFallen.clearState(p);
            KeptSouls.clear(p, HangedManPathwayDependents.STORE);
            for (Mob mob : h.getLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(32),
                    m -> m.getPersistentData().contains(HangedManPathwayFallen.MONSTER_OF) || HangedManPathwayDependents.isDependent(m))) mob.discard();
            if (Phase.isPhased(p)) Phase.leave(p);
            FollowerSummon.dismiss(p, HangedManPathwayShadow.SERVANT);
            p.discard();
        });
        return p;
    }

    private static void full(ServerPlayer p) {
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
    }

    private static void face(ServerPlayer p, Vec3 at) {
        p.lookAt(EntityAnchorArgument.Anchor.EYES, at);
    }

    private static Husk husk(GameTestHelper h, double x, double z) {
        return h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(x, 1, z));
    }

    private static AbilityWheel.Result cast(ServerPlayer p, AbilityWheel wheel, String key) {
        full(p);
        return wheel.cast(p, wheel.entry(key), true);
    }

    /** Profane Language: binding roots, rot makes it frail, silence takes its voice, and the name grows with every cast. */
    private static void language(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Husk husk = husk(h, 1.5, 2.5);
        face(p, husk.getEyePosition());
        h.assertTrue(cast(p, HangedManPathway.LANGUAGE, "word_of_binding") == AbilityWheel.Result.DONE && Root.isRooted(husk), "Word of Binding roots it");
        h.assertTrue(cast(p, HangedManPathway.LANGUAGE, "word_of_rot") == AbilityWheel.Result.DONE && Vulnerable.extra(husk) > 0f, "Word of Rot");
        h.assertTrue(cast(p, HangedManPathway.LANGUAGE, "word_of_silence") == AbilityWheel.Result.DONE && Silence.isSilenced(husk), "Word of Silence");
        h.assertTrue(cast(p, HangedManPathway.LANGUAGE, "speak_my_name") == AbilityWheel.Result.DONE, "Speak My Name");
        cast(p, HangedManPathway.LANGUAGE, "word_of_rot");
        cast(p, HangedManPathway.LANGUAGE, "word_of_binding");
        int stacks = p.getPersistentData().getIntOr(HangedManPathwayLanguage.NAME_STACKS, 0);
        h.assertTrue(stacks == 2, "Two casts after the name: 2 stacks, not " + stacks);
        face(p, h.absoluteVec(new Vec3(1.5, 1, -8)));
        h.assertTrue(cast(p, HangedManPathway.LANGUAGE, "word_of_binding") == AbilityWheel.Result.REFUSED, "No one to hear: refused");
        h.succeed();
    }

    /** Shadow: a step behind it, a torn shadow, the Shadow World and its ambush, and the Shadow of the Sun. */
    private static void shadow(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Husk husk = husk(h, 0.5, 2.5);
        face(p, husk.getEyePosition());
        double before = p.distanceTo(husk);
        h.assertTrue(cast(p, HangedManPathway.SHADOW, "shadow_step") == AbilityWheel.Result.DONE && p.distanceTo(husk) < before,
                "Shadow Step: out of its shadow");
        face(p, husk.getEyePosition());
        h.assertTrue(cast(p, HangedManPathway.SHADOW, "shadow_theft") == AbilityWheel.Result.DONE && Vulnerable.extra(husk) > 0f
                && husk.hasEffect(MobEffects.WEAKNESS), "Shadow Theft");
        h.assertTrue(cast(p, HangedManPathway.SHADOW, "shadow_servant") == AbilityWheel.Result.DONE
                && FollowerSummon.isActive(p, HangedManPathwayShadow.SERVANT), "The shadow servant is out");
        h.assertTrue(cast(p, HangedManPathway.SHADOW, "enter_the_shadow_world") == AbilityWheel.Result.DONE && Phase.isPhased(p), "Into the Shadow World");
        h.assertTrue(cast(p, HangedManPathway.SHADOW, "enter_the_shadow_world") == AbilityWheel.Result.FREE && !Phase.isPhased(p)
                && EmpoweredHit.isArmed(p, HangedManPathwayShadow.AMBUSH), "Out again, free, the ambush armed");
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 100));
        h.assertTrue(cast(p, HangedManPathway.SHADOW, "shadow_of_the_sun") == AbilityWheel.Result.DONE && !p.hasEffect(MobEffects.POISON), "Cleansed");
        p.addEffect(new MobEffectInstance(MobEffects.WITHER, 100));
        h.assertTrue(!p.hasEffect(MobEffects.WITHER), "Nothing harmful takes while the Shadow of the Sun lasts");
        h.succeed();
    }

    /** Degeneration: a servant turns on its master, a weapon on its wielder, a hit on its dealer, a crowd on itself. */
    private static void degeneration(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Husk other = husk(h, 0.5, 2.5);                         // a master who is not on your side
        Mob skeleton = Marionette.spawnSummon(EntityTypes.SKELETON, other, h.getLevel(), h.absoluteVec(new Vec3(1.5, 1, 2.5)), 0f, 400);
        h.assertTrue(skeleton != null && Betrayal.ownerOf(skeleton) == other, "A summon knows its master");
        face(p, skeleton.getEyePosition());
        AbilityWheel.Result turncoat = cast(p, HangedManPathway.DEGENERATION, "turncoat_servants");
        h.assertTrue(turncoat == AbilityWheel.Result.DONE && Marionette.isTurned(skeleton),
                "Turncoat Servants: it turns on its master (" + turncoat + ", friend " + net.lukario.circleofinevitability.combat.Spells.isFriend(p, other)
                        + ", servants " + Betrayal.servantsAround(h.getLevel(), skeleton.position(), 14) + ", legion " + net.lukario.circleofinevitability.status.Legion.isServant(skeleton) + ")");
        skeleton.discard();
        Husk husk = husk(h, 1.5, 2.5);
        face(p, husk.getEyePosition());
        h.assertTrue(cast(p, HangedManPathway.DEGENERATION, "traitor_weapon") == AbilityWheel.Result.DONE && Betrayal.weaponCharges(husk) == 3, "Traitor Weapon");
        float health = p.getHealth();
        p.invulnerableTime = 0;
        p.hurtServer(h.getLevel(), husk.damageSources().mobAttack(husk), 4f);
        h.assertTrue(p.getHealth() == health && Betrayal.weaponCharges(husk) == 2, "Its blow hurts itself, not you");
        h.assertTrue(cast(p, HangedManPathway.DEGENERATION, "backlash") == AbilityWheel.Result.DONE, "Backlash");
        Husk second = husk(h, 0.5, 2.5);
        float huskBefore = second.getHealth();
        p.invulnerableTime = 0;
        p.hurtServer(h.getLevel(), second.damageSources().mobAttack(second), 4f);
        h.assertTrue(p.getHealth() == health && second.getHealth() < huskBefore, "Backlash: the hit lands on its dealer");
        h.assertTrue(cast(p, HangedManPathway.DEGENERATION, "mass_degeneration") == AbilityWheel.Result.DONE
                && Taunt.isTaunted(husk) && Taunt.isTaunted(second), "Mass Degeneration: they fight each other");
        h.succeed();
    }

    /** Sin and Sacrifice: bearing an ally's hits, returning them, a scapegoat, blood, and the last sacrifice. */
    private static void sin(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        ServerPlayer ally = h.makeMockServerPlayerInLevel();
        ally.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        ally.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 there = h.absoluteVec(new Vec3(1.5, 1, 2.5));
        ally.setPos(there.x, there.y, there.z);
        h.getLevel().getScoreboard().addPlayerToTeam(ally.getScoreboardName(), h.getLevel().getScoreboard().getPlayerTeam("dark_angel_tests"));
        h.addCleanup(ok -> ally.discard());
        face(p, ally.getEyePosition());
        h.assertTrue(cast(p, HangedManPathway.SIN, "bear_the_sin") == AbilityWheel.Result.DONE && SinBond.isBearing(p), "Bear the Sin");
        Husk husk = husk(h, 2.5, 2.5);
        float allyHealth = ally.getHealth();
        ally.invulnerableTime = 0;
        ally.hurtServer(h.getLevel(), husk.damageSources().mobAttack(husk), 6f);
        h.assertTrue(ally.getHealth() == allyHealth && SinBond.borne(p) > 0f, "The ally's hit lands on you, and counts as sin ("
                + allyHealth + " -> " + ally.getHealth() + ", borne " + SinBond.borne(p) + ", you " + p.getHealth() + ")");
        h.assertTrue(cast(p, HangedManPathway.SIN, "sin_returned") == AbilityWheel.Result.DONE && SinBond.borne(p) == 0f
                && (!husk.isAlive() || husk.getHealth() < husk.getMaxHealth()), "Sin Returned");
        h.assertTrue(cast(p, HangedManPathway.SIN, "sin_returned") == AbilityWheel.Result.REFUSED, "No sin left: refused");
        p.setHealth(p.getMaxHealth());
        Husk goat = husk(h, 0.5, 2.5);
        face(p, goat.getEyePosition());
        h.assertTrue(cast(p, HangedManPathway.SIN, "scapegoat") == AbilityWheel.Result.DONE, "Scapegoat");
        p.invulnerableTime = 0;
        p.hurtServer(h.getLevel(), h.getLevel().damageSources().magic(), 1000f);
        h.assertTrue(p.isAlive() && !goat.isAlive(), "The killing blow lands on the scapegoat");
        p.setHealth(p.getMaxHealth());
        h.assertTrue(cast(p, HangedManPathway.SIN, "blood_sacrifice") == AbilityWheel.Result.DONE && p.getHealth() < p.getMaxHealth()
                && p.hasEffect(MobEffects.STRENGTH), "Blood Sacrifice");
        ally.setHealth(5f);
        h.assertTrue(cast(p, HangedManPathway.SIN, "sacrifice_for_hope") == AbilityWheel.Result.DONE && p.getHealth() == HangedManPathwaySin.HOPE_LEFT
                && ally.getHealth() == ally.getMaxHealth(), "Sacrifice for Hope");
        h.succeed();
    }

    /** Profane Presbyter's abilities cast from the Hanged Man's wheels: each pays its own cost once, sneak forms included. */
    private static void presbyter(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        h.assertTrue(net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.profane_presbyter.ProfanePresbyter.holdsPowers(p),
                "A Hanged Man holds the Profane Presbyter's powers (Soul Harvest)");
        paysOnce(h, p, HangedManPathway.LANGUAGE, "presbyter_divination", ProfanePresbyterCosts.DIVINATION);
        paysOnce(h, p, HangedManPathway.SIN, "presbyter_flesh_cloak", ProfanePresbyterCosts.CLOAK);
        h.assertTrue(!p.isShiftKeyDown(), "The sneak form leaves the player standing as they were");
        paysOnce(h, p, HangedManPathway.OCEAN, "presbyter_black_armor", ProfanePresbyterCosts.ARMOR);
        paysOnce(h, p, HangedManPathway.FALLEN, "presbyter_trinity_body", ProfanePresbyterCosts.TRINITY);
        SoulCore.setSpiritualityQuietly(p, 50000f);
        h.assertTrue(HangedManPathway.FALLEN.cast(p, HangedManPathway.FALLEN.entry("presbyter_trinity_refrain"), true) == AbilityWheel.Result.DONE,
                "Trinity Refrain, a combo, goes off from the wheel");
        h.succeed();
    }

    private static final class ProfanePresbyterCosts {
        static final int DIVINATION = net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.profane_presbyter.ProfanePresbyter.DIVINATION_COST;
        static final int CLOAK = net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.profane_presbyter.ProfanePresbyter.CLOAK_COST;
        static final int ARMOR = net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.profane_presbyter.ProfanePresbyter.ARMOR_COST;
        static final int TRINITY = net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.profane_presbyter.ProfanePresbyter.TRINITY_COST;
    }

    private static void paysOnce(GameTestHelper h, ServerPlayer p, AbilityWheel wheel, String key, int cost) {
        SoulCore.setSpiritualityQuietly(p, 50000f);
        wheel.cast(p, wheel.entry(key), true);
        float left = SoulCore.getSpirituality(p);
        h.assertTrue(left == 50000f - cost, key + " costs " + cost + " once, but left " + left);
    }

    /** Grazing: a kill grazes the whole soul, souls are kept by Sequence, ready slots grow at 3, passives work while ready. */
    private static void grazing(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        Husk mob = husk(h, 1.5, 2.5);
        h.assertTrue(net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs.make(mob, "Death", 5), "A Beyonder mob");
        ProfanePresbyterGrazing.Soul soul = ProfanePresbyterGrazing.soulOf(mob);
        h.assertTrue(soul.abilities().stream().filter(id -> !id.startsWith("passive/")).count() > 1, "The soul holds all its abilities: " + soul.abilities());
        String passive = soul.abilities().stream().filter(id -> id.startsWith("passive/")).findFirst().orElse(null);
        h.assertTrue(passive != null, "...and its Pathway's passives: " + soul.abilities());
        h.assertTrue(ProfanePresbyterGrazing.capacity(p) == 7 && ProfanePresbyterGrazing.readyMost(p) == 1, "Shepherd: 7 souls, 1 ready");
        h.assertTrue(ProfanePresbyterGrazing.keep(p, soul), "The soul is kept");
        h.assertTrue(ProfanePresbyterGrazing.ready(p).size() == 1, "The first soul's first power is ready at once");
        for (int i = 1; i < 7; i++) h.assertTrue(ProfanePresbyterGrazing.keep(p, ProfanePresbyterGrazing.soulOf(mob)), "Room for soul " + (i + 1));
        h.assertTrue(!ProfanePresbyterGrazing.keep(p, ProfanePresbyterGrazing.soulOf(mob)), "No eighth soul at Sequence 5");
        SoulCore.setSequence(p, 3);
        h.assertTrue(ProfanePresbyterGrazing.capacity(p) == 13 && ProfanePresbyterGrazing.readyMost(p) == 3, "Trinity Templar: 13 souls, 3 ready");
        String ref = soul.ref(passive);
        ProfanePresbyterGrazing.toggleFavorite(p, ref);
        h.assertTrue(ProfanePresbyterGrazing.favorites(p).contains(ref), "A favorite");
        p.removeAllEffects();
        ProfanePresbyterGrazing.setReady(p, List.of(ref));
        p.tickCount = 40;
        ProfanePresbyterGrazing.passivesTick(p);
        h.assertTrue(!p.getActiveEffects().isEmpty(), "A ready grazed passive works");
        ProfanePresbyterGrazing.toggleReady(p, ref);
        h.assertTrue(ProfanePresbyterGrazing.ready(p).isEmpty(), "Clicking a ready favorite unreadies it");
        p.removeAllEffects();
        p.tickCount = 60;
        ProfanePresbyterGrazing.passivesTick(p);
        h.assertTrue(p.getActiveEffects().isEmpty(), "An unready passive does not work");
        h.assertTrue(!ProfanePresbyterGrazing.unleash(p, h.getLevel()), "Nothing ready: nothing goes off");
        ProfanePresbyterGrazing.setReady(p, List.of(ref));
        int before = ProfanePresbyterGrazing.souls(p).size();
        h.assertTrue(ProfanePresbyterGrazing.discard(p, soul.uid()) && ProfanePresbyterGrazing.souls(p).size() == before - 1
                && ProfanePresbyterGrazing.ready(p).isEmpty() && ProfanePresbyterGrazing.favorites(p).isEmpty(),
                "Discarding a soul forgets its ready powers and favorites");
        h.succeed();
    }

    /** The Shadow Servant flies to an enemy and claws it up close. */
    private static void servant(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        Husk husk = husk(h, 0.5, 2.5);
        float before = husk.getHealth();
        h.assertTrue(cast(p, HangedManPathway.SHADOW, "shadow_servant") == AbilityWheel.Result.DONE, "The servant is out");
        h.runAfterDelay(20, () -> {
            h.assertTrue(husk.getHealth() < before, "It flew over and struck");
            h.succeed();
        });
    }

    /** Every entry has its hover text and an icon on disk, and the /sequence guide has a card for each. */
    private static void descriptions(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        var guide = net.lukario.circleofinevitability.menu.AbilityGuide.PATHWAYS.get(HangedManPathway.PATHWAY).get();
        long wheelCards = guide.cards().stream().filter(c -> c.gesture() == net.lukario.circleofinevitability.menu.AbilityGuide.Gesture.SNEAK_WHEEL).count();
        h.assertTrue(wheelCards == 55, "A guide card for each of the 55 entries, not " + wheelCards);
        for (AbilityWheel wheel : java.util.List.of(HangedManPathway.LANGUAGE, HangedManPathway.SHADOW, HangedManPathway.DEGENERATION, HangedManPathway.SIN,
                HangedManPathway.DEPENDENTS, HangedManPathway.OCEAN, HangedManPathway.FALLEN)) {
            h.assertTrue(wheel.noCooldowns(p), wheel.id() + " has no cooldowns");
            h.assertTrue(wheel.entries().stream().anyMatch(e -> e.key().startsWith(HangedManPathwayPresbyter.PREFIX)),
                    wheel.id() + " holds its Profane Presbyter key");
            for (AbilityWheel.Entry entry : wheel.entries()) {
                h.assertTrue(entry.described() && !entry.description(p).isBlank(), entry.key() + " has hover text");
                String path = "/assets/circle_of_inevitability/textures/gui/" + entry.icon() + ".png";
                h.assertTrue(HangedManPathwayGameTests.class.getResource(path) != null, entry.key() + " has an icon: " + path);
            }
        }
        h.succeed();
    }
    /** Depraved Dependents: a kill keeps a soul, which comes out, goes back in, and can be eaten. */
    private static void dependents(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Husk husk = husk(h, 1.5, 2.5);
        husk.hurtServer(h.getLevel(), p.damageSources().playerAttack(p), 1000f);
        h.assertTrue(KeptSouls.count(p, HangedManPathwayDependents.STORE) == 1, "A kill leaves its soul");
        face(p, h.absoluteVec(new Vec3(1.5, 1, 2.5)));
        String soul = KeptSouls.souls(p, HangedManPathwayDependents.STORE).get(0);
        AbilityWheel.Result released = cast(p, HangedManPathway.DEPENDENTS, "release_dependent");
        h.assertTrue(released == AbilityWheel.Result.DONE
                && HangedManPathwayDependents.dependentsOf(p, h.getLevel()).size() == 1 && KeptSouls.count(p, HangedManPathwayDependents.STORE) == 0,
                "The soul comes out as a Dependent (" + released + ", " + soul + ", type " + KeptSouls.typeOf(soul) + ", out "
                        + HangedManPathwayDependents.dependentsOf(p, h.getLevel()).size() + ", kept " + KeptSouls.count(p, HangedManPathwayDependents.STORE) + ")");
        Mob dependent = HangedManPathwayDependents.dependentsOf(p, h.getLevel()).get(0);
        h.assertTrue(Marionette.isMarionetteOf(dependent, p), "It obeys you");
        h.assertTrue(cast(p, HangedManPathway.DEPENDENTS, "recall") == AbilityWheel.Result.DONE
                && HangedManPathwayDependents.dependentsOf(p, h.getLevel()).isEmpty() && KeptSouls.count(p, HangedManPathwayDependents.STORE) == 1,
                "Recalled: its soul is kept again");
        h.assertTrue(cast(p, HangedManPathway.DEPENDENTS, "release_all") == AbilityWheel.Result.DONE
                && HangedManPathwayDependents.dependentsOf(p, h.getLevel()).size() == 1, "Release All");
        p.setHealth(5f);
        h.assertTrue(cast(p, HangedManPathway.DEPENDENTS, "devour_dependent") == AbilityWheel.Result.DONE && p.getHealth() > 5f
                && HangedManPathwayDependents.dependentsOf(p, h.getLevel()).isEmpty(), "Devoured: you heal and it is gone");
        h.assertTrue(cast(p, HangedManPathway.DEPENDENTS, "release_dependent") == AbilityWheel.Result.REFUSED, "No souls: refused");
        h.succeed();
    }

    /** Ocean of Darkness: the sea, the drowning, and what it swallowed sent back. */
    private static void ocean(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Husk husk = husk(h, 0.5, 2.5);
        face(p, husk.position());
        h.assertTrue(cast(p, HangedManPathway.OCEAN, "drowning_dark") == AbilityWheel.Result.REFUSED, "No sea: no drowning");
        h.assertTrue(cast(p, HangedManPathway.OCEAN, "return_the_swallowed") == AbilityWheel.Result.REFUSED, "Nothing swallowed yet");
        h.assertTrue(cast(p, HangedManPathway.OCEAN, "sea_of_darkness") == AbilityWheel.Result.DONE
                && net.lukario.circleofinevitability.combat.Zone.isOpen(p, HangedManPathwayOcean.SEA), "The sea is raised");
        h.assertTrue(cast(p, HangedManPathway.OCEAN, "drowning_dark") == AbilityWheel.Result.DONE && husk.getHealth() < husk.getMaxHealth(),
                "Drowning Dark hurts who is in it");
        p.getPersistentData().putInt(HangedManPathwayOcean.SWALLOWED, 2);
        h.assertTrue(cast(p, HangedManPathway.OCEAN, "return_the_swallowed") == AbilityWheel.Result.DONE
                && HangedManPathwayOcean.swallowed(p) == 0, "Returned");
        h.succeed();
    }

    /** Fallen Angel: the form, depravity, the monsters, and a grazed power. */
    private static void fallen(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        h.assertTrue(cast(p, HangedManPathway.FALLEN, "dark_angel_form") == AbilityWheel.Result.DONE && Flight.has(p)
                && HangedManPathwayFallen.inForm(p), "Dark Angel Form: wings and flight");
        h.assertTrue(cast(p, HangedManPathway.FALLEN, "dark_angel_form") == AbilityWheel.Result.FREE && !HangedManPathwayFallen.inForm(p), "Ended, free");
        Husk one = husk(h, 0.5, 2.5);
        Husk two = husk(h, 2.5, 2.5);
        h.assertTrue(cast(p, HangedManPathway.FALLEN, "awaken_depravity") == AbilityWheel.Result.DONE && Taunt.isTaunted(one) && Taunt.isTaunted(two),
                "Awaken Depravity: they turn on each other");
        h.assertTrue(cast(p, HangedManPathway.FALLEN, "monsters_of_darkness") == AbilityWheel.Result.DONE, "Monsters of Darkness");
        int monsters = h.getLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(8),
                m -> m.getPersistentData().contains(HangedManPathwayFallen.MONSTER_OF)).size();
        h.assertTrue(monsters == HangedManPathwayFallen.MONSTERS_COUNT, "Four monsters, not " + monsters);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs.make(one, "Death", 7);
        face(p, one.getEyePosition());
        h.assertTrue(cast(p, HangedManPathway.FALLEN, "grazed_power") == AbilityWheel.Result.REFUSED, "Nothing grazed yet");
        h.assertTrue(cast(p, HangedManPathway.FALLEN, "divine_grazing") == AbilityWheel.Result.DONE && HangedManPathwayFallen.grazed(p) != null
                && HangedManPathwayFallen.grazed(p).pathway().equals("Death"), "Divine Grazing takes one of its abilities");
        h.succeed();
    }
}
