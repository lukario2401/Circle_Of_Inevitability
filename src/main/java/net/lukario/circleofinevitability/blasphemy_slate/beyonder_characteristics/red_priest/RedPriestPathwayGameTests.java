package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.red_priest;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.WeaponCoat;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

/** The Red Priest's wheels (RedPriestPathwayWheels). Run: ./gradlew runGameTestServer -PredPriestPathwayTests */
public final class RedPriestPathwayGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("conqueror_wheels", () -> RedPriestPathwayGameTests::wheels);
        FUNCTIONS.register("conqueror_wheel_pays_once", () -> RedPriestPathwayGameTests::paysOnce);
        FUNCTIONS.register("conqueror_hunt", () -> RedPriestPathwayGameTests::hunt);
        FUNCTIONS.register("conqueror_pyromancy", () -> RedPriestPathwayGameTests::pyromancy);
        FUNCTIONS.register("conqueror_guide", () -> RedPriestPathwayGameTests::guide);
        FUNCTIONS.register("conqueror_conspiracy", () -> RedPriestPathwayGameTests::conspiracy);
        FUNCTIONS.register("conqueror_iron_war", () -> RedPriestPathwayGameTests::ironWar);
        FUNCTIONS.register("conqueror_weather", () -> RedPriestPathwayGameTests::weather);
        FUNCTIONS.register("conqueror_conquest", () -> RedPriestPathwayGameTests::conquest);
        FUNCTIONS.register("conqueror_helpers", () -> RedPriestPathwayGameTests::helpers);
    }

    private RedPriestPathwayGameTests() {}

    static ServerPlayer player(GameTestHelper h, int sequence) {
        @SuppressWarnings("removal")
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1, 1.5));
        p.setPos(at.x, at.y, at.z);
        net.minecraft.world.scores.Scoreboard board = h.getLevel().getScoreboard();
        net.minecraft.world.scores.PlayerTeam team = board.getPlayerTeam("conqueror_tests");
        if (team == null) team = board.addPlayerTeam("conqueror_tests");
        board.addPlayerToTeam(p.getScoreboardName(), team);
        SoulCore.setPathway(p, RedPriestPathway.PATHWAY);
        SoulCore.setSequence(p, sequence);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        h.addCleanup(ok -> {
            WeaponCoat.disarm(p, RedPriestPathwayHunt.POISON_COAT);
            WeaponCoat.disarm(p, RedPriestPathwayPyromancy.ENCHANT_COAT);
            WeaponCoat.disarm(p, RedPriestPathwayPyromancy.INFUSION_COAT);
            p.getPersistentData().remove(RedPriestPathwayPyromancy.COMPRESS_SINCE);
            p.getPersistentData().remove(RedPriestPathwayPyromancy.INFUSION_UNTIL);
            Zone.close(p, RedPriestPathwayPyromancy.WALL_ZONE);
            p.getPersistentData().remove(RedPriestPathwayConspiracy.PARRY_UNTIL);
            p.getPersistentData().remove(RedPriestPathwayWar.SACRIFICE_UNTIL);
            p.getPersistentData().remove(RedPriestPathwayWar.SACRIFICE_READY);
            p.getPersistentData().remove(RedPriestPathwayConquest.SELF_UNTIL);
            p.getPersistentData().remove(RedPriestPathwayConquest.SELF_READY);
            net.lukario.circleofinevitability.item.artifacts.Conquered.end(p);
            for (var soldier : h.getLevel().getEntitiesOfClass(net.lukario.circleofinevitability.item.artifacts.uniqueness.ShadowSoldier.class,
                    p.getBoundingBox().inflate(32))) if (p.getUUID().equals(soldier.owner())) soldier.discard();   // only this test's
            p.discard();
        });
        return p;
    }

    /** Seven wheels, every entry described, with an icon that exists and a unique key; Sequences never above the key's. */
    private static void wheels(GameTestHelper h) {
        h.assertTrue(RedPriestPathwayWheels.KEYS.length == 7, "Seven keys, seven wheels");
        Set<String> keys = new HashSet<>();
        for (AbilityWheel wheel : RedPriestPathwayWheels.KEYS) {
            h.assertTrue(AbilityWheel.find(wheel.id()) == wheel, wheel.id() + " is registered");
            h.assertTrue(wheel.pathway().equals(RedPriestPathway.PATHWAY), wheel.id() + " belongs to the Red Priest");
            for (var entry : wheel.entries()) {
                h.assertTrue(keys.add(entry.key()), "Entry key " + entry.key() + " is used once");
                h.assertTrue(entry.described(), entry.key() + " has hover text");
                String png = "/assets/circle_of_inevitability/textures/gui/" + entry.icon() + ".png";
                h.assertTrue(RedPriestPathwayGameTests.class.getResource(png) != null, entry.key() + " has its icon " + png);
            }
        }
        h.succeed();
    }

    /** An old ability cast from a wheel pays its cost once (viaWheel), and nothing when it does not go off. */
    private static void paysOnce(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        float start = 1000f;
        SoulCore.setSpiritualityQuietly(p, start);
        var fireball = RedPriestPathwayWheels.PYROMANCY.entry("fireball");
        h.assertTrue(RedPriestPathwayWheels.PYROMANCY.cast(p, fireball) == AbilityWheel.Result.DONE, "The fireball goes off");
        float paid = start - SoulCore.getSpirituality(p);
        h.assertTrue(Math.abs(paid - Spells.costFor(p, RedPriestPathway.FIREBALL_COST)) < 0.01f,
                "Paid the fireball's cost once (paid " + paid + ")");
        SoulCore.setSpiritualityQuietly(p, start);
        h.assertTrue(RedPriestPathwayWheels.HUNT.cast(p, RedPriestPathwayWheels.HUNT.entry("provocation")) == AbilityWheel.Result.REFUSED,
                "Provocation with no one in sight is refused");
        h.assertTrue(SoulCore.getSpirituality(p) == start, "...and costs nothing");
        h.succeed();
    }

    /** Poisoned Edge coats the weapon with more hits at a lower Sequence; Field Dressing heals more as the pathway goes. */
    private static void hunt(GameTestHelper h) {
        ServerPlayer low = player(h, 9);
        h.assertTrue(RedPriestPathwayWheels.HUNT.cast(low, RedPriestPathwayWheels.HUNT.entry("poisoned_edge")) == AbilityWheel.Result.DONE
                && WeaponCoat.charges(low, RedPriestPathwayHunt.POISON_COAT) == RedPriestPathwayHunt.POISON_HITS[9], "Seq 9 coat");
        h.assertTrue(RedPriestPathwayWheels.HUNT.cast(low, RedPriestPathwayWheels.HUNT.entry("field_dressing")) == AbilityWheel.Result.REFUSED,
                "Nothing to dress at full health");
        low.setHealth(4f);
        SoulCore.setSpiritualityQuietly(low, Float.MAX_VALUE);
        low.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 0));
        var dressed = RedPriestPathwayWheels.HUNT.cast(low, RedPriestPathwayWheels.HUNT.entry("field_dressing"));
        h.assertTrue(dressed == AbilityWheel.Result.DONE, "Dressed (" + dressed + ")");
        h.assertTrue(!low.hasEffect(MobEffects.POISON), "The poison is gone");
        float healedLow = low.getHealth() - 4f;

        ServerPlayer high = player(h, 3);
        h.assertTrue(RedPriestPathwayWheels.HUNT.cast(high, RedPriestPathwayWheels.HUNT.entry("poisoned_edge")) == AbilityWheel.Result.DONE
                && WeaponCoat.charges(high, RedPriestPathwayHunt.POISON_COAT) == RedPriestPathwayHunt.POISON_HITS[3], "Seq 3 coat lasts longer");
        high.setHealth(4f);
        SoulCore.setSpiritualityQuietly(high, Float.MAX_VALUE);
        RedPriestPathwayWheels.HUNT.cast(high, RedPriestPathwayWheels.HUNT.entry("field_dressing"));
        float healedHigh = high.getHealth() - 4f;
        h.assertTrue(healedHigh > healedLow, "Field Dressing heals more at Seq 3 (" + healedHigh + ") than at Seq 9 (" + healedLow + ")");
        h.succeed();
    }

    /** The two-press spells: the first press pays, the second is free and ends them. */
    private static void pyromancy(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        AbilityWheel w = RedPriestPathwayWheels.PYROMANCY;
        h.assertTrue(w.cast(p, w.entry("compressed_fireball")) == AbilityWheel.Result.DONE
                && RedPriestPathwayPyromancy.isCompressing(p), "Compressing");
        float before = SoulCore.getSpirituality(p);
        h.assertTrue(w.cast(p, w.entry("compressed_fireball")) == AbilityWheel.Result.FREE
                && !RedPriestPathwayPyromancy.isCompressing(p) && SoulCore.getSpirituality(p) == before, "Thrown for free");
        h.assertTrue(w.cast(p, w.entry("fire_infusion")) == AbilityWheel.Result.DONE && RedPriestPathwayPyromancy.isInfusing(p)
                && WeaponCoat.isArmed(p, RedPriestPathwayPyromancy.INFUSION_COAT), "Infusing");
        h.assertTrue(w.cast(p, w.entry("fire_infusion")) == AbilityWheel.Result.FREE && !RedPriestPathwayPyromancy.isInfusing(p),
                "The second press sets them off and ends it");
        h.assertTrue(w.cast(p, w.entry("fire_enchant")) == AbilityWheel.Result.DONE
                && WeaponCoat.charges(p, RedPriestPathwayPyromancy.ENCHANT_COAT) == RedPriestPathwayPyromancy.ENCHANT_HITS, "Weapon alight");
        for (String key : new String[]{"blazing_spear", "giant_fireball", "flame_bomb"}) {
            SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
            h.assertTrue(w.cast(p, w.entry(key)) == AbilityWheel.Result.DONE, key + " goes off");
        }
        h.succeed();
    }

    /** /sequence: a card for every wheel entry, each with a summary and its numbers. */
    private static void guide(GameTestHelper h) {
        var guide = AbilityGuide.PATHWAYS.get(RedPriestPathway.PATHWAY).get();
        int entries = 0;
        for (AbilityWheel wheel : RedPriestPathwayWheels.KEYS) entries += wheel.entries().size();
        long wheelCards = guide.cards().stream().filter(c -> c.gesture() == AbilityGuide.Gesture.SNEAK_WHEEL).count();
        h.assertTrue(wheelCards == entries, "A card for each of the " + entries + " wheel entries (got " + wheelCards + ")");
        for (var card : guide.cards()) {
            h.assertTrue(!card.summary().isBlank() && !card.details().isBlank(), card.name() + " has a summary and details");
            h.assertTrue(!card.details().contains(".0 ") && !card.details().contains(".0s"), card.name() + ": no stray .0 in the numbers");
        }
        h.succeed();
    }

    /** Flame Parry catches one blow; a found weak point takes more from you; the fireball splits. */
    private static void conspiracy(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        AbilityWheel w = RedPriestPathwayWheels.CONSPIRACY;
        h.assertTrue(w.cast(p, w.entry("weakness_investigation")) == AbilityWheel.Result.REFUSED, "No one in sight to read");
        h.assertTrue(w.cast(p, w.entry("flame_parry")) == AbilityWheel.Result.DONE && RedPriestPathwayConspiracy.isParrying(p), "Guard up");
        h.assertTrue(w.cast(p, w.entry("flame_parry")) == AbilityWheel.Result.REFUSED, "Only one guard at a time");
        var zombie = h.spawn(net.minecraft.world.entity.EntityTypes.ZOMBIE, new net.minecraft.core.BlockPos(1, 1, 2));
        float health = p.getHealth();
        p.hurtServer(h.getLevel(), h.getLevel().damageSources().mobAttack(zombie), 6f);
        h.assertTrue(p.getHealth() == health && !RedPriestPathwayConspiracy.isParrying(p), "The blow was parried and the guard spent");

        var plain = h.spawn(net.minecraft.world.entity.EntityTypes.PIG, new net.minecraft.core.BlockPos(0, 1, 0));
        var read = h.spawn(net.minecraft.world.entity.EntityTypes.PIG, new net.minecraft.core.BlockPos(2, 1, 0));
        net.lukario.circleofinevitability.status.Marks.add(read, p, RedPriestPathwayConspiracy.WEAK_MARK, 1, 200);
        h.assertTrue(RedPriestPathwayConspiracy.investigated(read, p) && !RedPriestPathwayConspiracy.investigated(plain, p), "One pig is read");
        float a = plain.getHealth(), b = read.getHealth();
        Spells.strike(p, plain, 4f);
        Spells.strike(p, read, 4f);
        float lostPlain = a - plain.getHealth(), lostRead = b - read.getHealth();
        float want = lostPlain * (1f + RedPriestPathwayConspiracy.WEAK_BONUS[5]);
        h.assertTrue(Math.abs(lostRead - want) < 0.05f, "The read pig took " + lostRead + ", wanted " + want);

        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        h.assertTrue(w.cast(p, w.entry("splitting_fireball")) == AbilityWheel.Result.DONE, "The splitting fireball goes off");
        h.assertTrue(RedPriestPathwayConspiracy.shards(p) == RedPriestPathwayConspiracy.SPLIT_SHARDS[5], "Seq 5 shards");
        h.succeed();
    }

    /** The Knight's bombardment and sword go off; the Bishop's sacrifice wants experience and opens the Weather wheel. */
    private static void ironWar(GameTestHelper h) {
        ServerPlayer knight = player(h, 4);
        knight.setXRot(90f);                                         // looking at the floor
        AbilityWheel iron = RedPriestPathwayWheels.IRON;
        h.assertTrue(iron.cast(knight, iron.entry("remote_bombardment")) == AbilityWheel.Result.DONE, "Bombardment called");
        SoulCore.setSpiritualityQuietly(knight, Float.MAX_VALUE);
        h.assertTrue(iron.cast(knight, iron.entry("flame_sword")) == AbilityWheel.Result.DONE, "The sword goes in");

        ServerPlayer bishop = player(h, 3);
        AbilityWheel war = RedPriestPathwayWheels.WAR, weather = RedPriestPathwayWheels.WEATHER;
        var storm = weather.entry("storm_of_war");
        h.assertTrue(!weather.unlocked(bishop, storm), "Weather is closed to a War Bishop");
        bishop.setExperienceLevels(0);
        h.assertTrue(war.cast(bishop, war.entry("sacrifice_of_war")) == AbilityWheel.Result.REFUSED, "No offering, no sacrifice");
        bishop.setExperienceLevels(RedPriestPathwayWar.SACRIFICE_LEVELS + 2);
        h.assertTrue(war.cast(bishop, war.entry("sacrifice_of_war")) == AbilityWheel.Result.DONE, "The sacrifice is accepted");
        h.assertTrue(bishop.experienceLevel == 2, "Ten levels offered (" + bishop.experienceLevel + " left)");
        h.assertTrue(RedPriestPathwayWar.sacrificing(bishop) && weather.unlocked(bishop, storm), "Weather opens during the sacrifice");
        bishop.setExperienceLevels(RedPriestPathwayWar.SACRIFICE_LEVELS);
        h.assertTrue(war.cast(bishop, war.entry("sacrifice_of_war")) == AbilityWheel.Result.REFUSED, "War waits before the next one");
        h.succeed();
    }

    /** The Weather Warlock's three new storms go off. */
    private static void weather(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        p.setXRot(90f);
        AbilityWheel w = RedPriestPathwayWheels.WEATHER;
        for (String key : new String[]{"lightning_tree", "meteor_shower", "tidal_hurricane"}) {
            SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
            h.assertTrue(w.cast(p, w.entry(key)) == AbilityWheel.Result.DONE, key + " goes off");
        }
        h.succeed();
    }

    /** The shared helpers built from the Red Priest's abilities (combat/FireRing, SkyStrike, FlameRings...) hurt enemies. */
    private static void helpers(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        var sl = h.getLevel();
        var ringed = h.spawn(net.minecraft.world.entity.EntityTypes.ZOMBIE, new net.minecraft.core.BlockPos(0, 1, 2));
        net.lukario.circleofinevitability.combat.FlameRings.at(ringed.position()).radii(1.0).damage(5f).spread(p, sl);
        h.assertTrue(ringed.getHealth() < ringed.getMaxHealth(), "FlameRings burns an enemy in the ring");
        var struck = h.spawn(net.minecraft.world.entity.EntityTypes.ZOMBIE, new net.minecraft.core.BlockPos(2, 1, 2));
        int lands = net.lukario.circleofinevitability.combat.SkyStrike.at(struck.position()).radius(1.5).damage(5f).height(6).speed(3)
                .call(p, sl);
        h.assertTrue(lands > 0 && lands < 10, "SkyStrike lands in a few ticks (" + lands + ")");
        float struckBefore = struck.getHealth();
        h.runAfterDelay(lands + 2, () -> {
            h.assertTrue(!struck.isAlive() || struck.getHealth() < struckBefore, "SkyStrike bursts on the enemy");
            var walled = h.spawn(net.minecraft.world.entity.EntityTypes.ZOMBIE, new net.minecraft.core.BlockPos(1, 1, 0));
            float before = walled.getHealth();
            net.lukario.circleofinevitability.combat.FireRing.at(walled.position().add(1.5, 0, 0), 1.5).ticks(20).damage(3f)
                    .open(p, sl, "conqueror_helper_test_ring");
            h.runAfterDelay(8, () -> {
                h.assertTrue(!walled.isAlive() || walled.getHealth() < before, "FireRing burns an enemy in its flames");
                Zone.close(p, "conqueror_helper_test_ring");
                var shocked = h.spawn(net.minecraft.world.entity.EntityTypes.ZOMBIE, new net.minecraft.core.BlockPos(2, 1, 0));
                var chained = net.lukario.circleofinevitability.combat.ChainLightning.around(p.position(), 5).damage(3f).strike(p, sl);
                h.assertTrue(chained.contains(shocked), "ChainLightning branches to the enemy near");
                var swept = h.spawn(net.minecraft.world.entity.EntityTypes.ZOMBIE, new net.minecraft.core.BlockPos(1, 1, 2));
                float sweptBefore = swept.getHealth();
                net.lukario.circleofinevitability.combat.TidalWave.from(p.position(), new Vec3(0, 0, 1)).length(3).halfWidth(1.5)
                        .damage(3f).second(false).roll(p, sl);
                h.runAfterDelay(6, () -> {
                    h.assertTrue(!swept.isAlive() || swept.getHealth() < sweptBefore, "TidalWave catches the enemy in front");
                    h.assertTrue(!shocked.isAlive() || shocked.getHealth() < shocked.getMaxHealth(), "The branch struck");
                    h.succeed();
                });
            });
        });
    }

    /** Objects rise as soldiers; the spear and the sword go off; Self-Sacrifice costs blood once; the Sealed are conquered. */
    private static void conquest(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        p.setXRot(90f);
        AbilityWheel w = RedPriestPathwayWheels.CONQUEST;
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1.2, 2.5));
        var ingot = new net.minecraft.world.entity.item.ItemEntity(h.getLevel(), at.x, at.y, at.z,
                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_INGOT, 2));
        h.getLevel().addFreshEntity(ingot);
        h.assertTrue(w.cast(p, w.entry("puppets_into_soldiers")) == AbilityWheel.Result.DONE, "Soldiers raised");
        h.assertTrue(!ingot.isAlive(), "Both ingots became soldiers");
        int soldiers = h.getLevel().getEntitiesOfClass(net.lukario.circleofinevitability.item.artifacts.uniqueness.ShadowSoldier.class,
                p.getBoundingBox().inflate(16)).size();
        h.assertTrue(soldiers >= RedPriestPathwayConquest.PUPPETS_LEAST, "At least " + RedPriestPathwayConquest.PUPPETS_LEAST + " soldiers (" + soldiers + ")");

        for (String key : new String[]{"spear_of_destruction", "heaven_piercing_sword"}) {
            SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
            h.assertTrue(w.cast(p, w.entry(key)) == AbilityWheel.Result.DONE, key + " goes off");
        }
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        float health = p.getHealth();
        h.assertTrue(w.cast(p, w.entry("self_sacrifice")) == AbilityWheel.Result.DONE && RedPriestPathwayConquest.selfSacrificing(p), "Sacrificed");
        h.assertTrue(p.getHealth() < health, "It cost blood");
        h.assertTrue(w.cast(p, w.entry("self_sacrifice")) == AbilityWheel.Result.REFUSED, "Only once in a while");

        ServerPlayer priest = player(h, 0);
        h.assertTrue(w.cast(priest, w.entry("conquer_the_sealed")) == AbilityWheel.Result.REFUSED, "Nothing sealed to conquer");
        priest.getInventory().add(new net.minecraft.world.item.ItemStack(net.lukario.circleofinevitability.item.ModItems.MONOCLE.get()));
        h.assertTrue(w.cast(priest, w.entry("conquer_the_sealed")) == AbilityWheel.Result.DONE
                && net.lukario.circleofinevitability.item.artifacts.Conquered.isConquered(priest), "The monocle is conquered");
        priest.getInventory().clearContent();
        h.succeed();
    }
}
