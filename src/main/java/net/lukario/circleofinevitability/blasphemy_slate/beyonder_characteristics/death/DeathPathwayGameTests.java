package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.death;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Gate;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.ConjuredArmor;
import net.lukario.circleofinevitability.status.ConjuredWeapon;
import net.lukario.circleofinevitability.status.DeathWard;
import net.lukario.circleofinevitability.status.Exile;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Form;
import net.lukario.circleofinevitability.status.Legion;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Pallor;
import net.lukario.circleofinevitability.status.Seal;
import net.lukario.circleofinevitability.status.Slumber;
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
import java.util.function.Consumer;

/** The Death Pathway's rules and wheels (docs/pathways/death/DEATH.md). Run: ./gradlew runGameTestServer -PdeathPathwayTests */
public final class DeathPathwayGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("pale_emperor_legion", () -> DeathPathwayGameTests::legion);
        FUNCTIONS.register("pale_emperor_stow", () -> DeathPathwayGameTests::stow);
        FUNCTIONS.register("pale_emperor_gate", () -> DeathPathwayGameTests::gate);
        FUNCTIONS.register("pale_emperor_language", () -> DeathPathwayGameTests::language);
        FUNCTIONS.register("pale_emperor_wheels", () -> DeathPathwayGameTests::wheels);
        FUNCTIONS.register("pale_emperor_bodies", () -> DeathPathwayGameTests::bodies);
        FUNCTIONS.register("pale_emperor_passives", () -> DeathPathwayGameTests::passives);
        FUNCTIONS.register("pale_emperor_pallor", () -> DeathPathwayGameTests::pallor);
        FUNCTIONS.register("pale_emperor_hands", () -> DeathPathwayGameTests::hands);
        FUNCTIONS.register("pale_emperor_death_wheel", () -> DeathPathwayGameTests::deathWheel);
        FUNCTIONS.register("pale_emperor_sovereign", () -> DeathPathwayGameTests::sovereign);
        FUNCTIONS.register("pale_emperor_high_passives", () -> DeathPathwayGameTests::highPassives);
        FUNCTIONS.register("pale_emperor_guide", () -> DeathPathwayGameTests::guide);
    }

    private DeathPathwayGameTests() {}

    static ServerPlayer player(GameTestHelper h, int sequence) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1, 1.5));
        p.setPos(at.x, at.y, at.z);
        // the tests run side by side: one test's flame must not burn the next test's player
        net.minecraft.world.scores.Scoreboard board = h.getLevel().getScoreboard();
        net.minecraft.world.scores.PlayerTeam team = board.getPlayerTeam("pale_emperor_tests");
        if (team == null) team = board.addPlayerTeam("pale_emperor_tests");
        board.addPlayerToTeam(p.getScoreboardName(), team);
        SoulCore.setPathway(p, DeathPathway.PATHWAY);
        SoulCore.setSequence(p, sequence);
        full(p);
        h.addCleanup(ok -> {
            for (Mob servant : Legion.members(p)) servant.discard();
            Legion.emptyStowed(p);
            Legion.forget(p);
            if (Form.current(p) != null) Form.end(p);
            DeathWard.disarm(p);
            Zone.close(p, DeathPathwaySpirits.FROST_ZONE);
            Zone.close(p, DeathPathwaySpirits.EYE_ZONE);
            Zone.close(p, DeathPathwaySpirits.LAKE_ZONE);
            Zone.close(p, DeathPathwaySpirits.EARTH_ZONE);
            DeathPathwaySight.clearState(p);
            DeathPathwayDead.clearState(p);
            DeathPathwayDeath.clearState(p);
            Zone.close(p, DeathPathwayDeath.NATION);
            Zone.close(p, DeathPathwayDeath.ABSOLUTE + "_zone");
            Zone.close(p, DeathPathwayDeath.PALE_FIRE);
            Zone.close(p, DeathPathwaySovereign.PALE_WORLD);
            Zone.close(p, DeathPathwaySovereign.ENDPOINT);
            net.lukario.circleofinevitability.status.Decree.close(p, DeathPathwayDeath.ABSOLUTE);
            net.lukario.circleofinevitability.status.Decree.close(p, DeathPathwaySovereign.ENDPOINT + "_decree");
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

    private static Mob servant(GameTestHelper h, ServerPlayer p, double x, int ticks) {
        Mob mob = Marionette.spawnSummon(EntityTypes.SKELETON, p, h.getLevel(), h.absoluteVec(new Vec3(x, 1, 0.5)), 0f, ticks);
        h.assertTrue(mob != null, "A summon could be made");
        return mob;
    }

    /** The cap follows the Sequence; over it, the one with the least time goes; a Death Knight takes two slots. */
    private static void legion(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        h.assertTrue(Legion.cap(p) == 3, "Spirit Guide: a Legion of 3, not " + Legion.cap(p));
        SoulCore.setSequence(p, 7);
        h.assertTrue(Legion.cap(p) == 0, "Spirit Medium: no Legion yet");
        SoulCore.setSequence(p, 6);
        Mob shortest = servant(h, p, 0.5, 100);
        Legion.join(p, shortest, 1);
        Legion.join(p, servant(h, p, 1.5, 400), 1);
        Legion.join(p, servant(h, p, 2.5, 400), 1);
        h.assertTrue(Legion.count(p) == 3 && Legion.free(p) == 0, "Three in, the Legion full");
        Mob fourth = servant(h, p, 1.5, 400);
        Legion.join(p, fourth, 1);
        h.assertTrue(Legion.count(p) == 3 && !Legion.isServantOf(shortest, p) && Legion.isServantOf(fourth, p),
                "A fourth lets the one with the least time go");
        Mob knight = DeathPathwayUnderworld.deathKnight(p, h.getLevel(), h.absoluteVec(new Vec3(1.5, 1, 2.5)), 0f, 400);
        h.assertTrue(knight != null && knight.getMaxHealth() == DeathPathwayUnderworld.KNIGHT_HEALTH, "A Death Knight has its own body");
        Legion.join(p, knight, DeathPathwayUnderworld.KNIGHT_SLOTS, DeathPathwayUnderworld.KNIGHT);
        h.assertTrue(Legion.count(p) == 3 && Legion.members(p).size() == 2, "Two slots for the knight: " + Legion.members(p).size());
        h.assertTrue(Legion.rebel(fourth, 20) && Marionette.isTurned(fourth), "A servant can turn on its master");
        h.succeed();
    }

    /** Internal Underworld: servants stowed (gone, time kept), and out again where you aim, as many as fit. */
    private static void stow(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        Mob one = servant(h, p, 0.5, 300);
        Mob two = servant(h, p, 2.5, 300);
        Legion.join(p, one, 1);
        Legion.join(p, two, 1);
        p.setXRot(90f);
        h.assertTrue(DeathPathway.UNDERWORLD.cast(p, DeathPathway.UNDERWORLD.entry("internal_underworld")) == AbilityWheel.Result.DONE,
                "Drawn in");
        h.assertTrue(!one.isAlive() && !two.isAlive() && Legion.stowedSlots(p) == 2 && Legion.count(p) == 0, "Both inside");
        h.assertTrue(Legion.stowed(p).get(0).ticks() >= 290, "Their time is kept: " + Legion.stowed(p).get(0).ticks());
        h.assertTrue(DeathPathway.UNDERWORLD.cast(p, DeathPathway.UNDERWORLD.entry("internal_underworld")) == AbilityWheel.Result.REFUSED,
                "Cast again: nothing near to seal, nobody comes out");
        h.assertTrue(Legion.stowedSlots(p) == 2, "Still inside");
        h.assertTrue(DeathPathway.UNDERWORLD.cast(p, DeathPathway.UNDERWORLD.entry("unleash_the_dead")) == AbilityWheel.Result.FREE,
                "Unleash the Dead: out, free");
        h.assertTrue(Legion.count(p) == 2 && Legion.stowedSlots(p) == 0, "Both out and in the Legion again: " + Legion.count(p));
        h.succeed();
    }

    /** The Gate keeps a weak mob and spits a strong one back with its toll. */
    private static void gate(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        Husk weak = husk(h, 1.5, 1.5);
        Mob strong = h.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new Vec3(1.5, 1, 1.5));
        Vec3 ground = weak.position();
        Gate gate = Gate.at(ground, 10).lasts(10).behind(10).toll(0.35f).keeps(60f).takesWithin(3);
        h.assertTrue(gate.wouldKeep(weak) && !gate.wouldKeep(strong) && !gate.wouldKeep(p), "Who stays behind it");
        gate.open(p, h.getLevel());
        h.runAfterDelay(2, () -> h.assertTrue(Exile.isExiled(weak) && Exile.isExiled(strong), "Both taken behind the Gate"));
        h.runAfterDelay(20, () -> {
            h.assertTrue(!weak.isAlive(), "The weak one does not come back");
            h.assertTrue(strong.isAlive() && strong.getHealth() <= strong.getMaxHealth() * 0.66f, "The strong one paid: " + strong.getHealth());
            h.succeed();
        });
    }

    /** The Language of the Dead takes a weak mob into the Legion; a strong one is held, hurt and silenced. */
    private static void language(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        Husk husk = husk(h, 1.5, 2.5);
        DeathPathwayDead.spoken(p, h.getLevel(), husk);
        h.assertTrue(Legion.isServantOf(husk, p) && Marionette.isMarionetteOf(husk, p), "The husk's spirit is yours");
        Mob golem = h.spawnWithNoFreeWill(EntityTypes.RAVAGER, new Vec3(1.5, 1, 0.5));
        golem.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200.0);   // over 150
        golem.setHealth(200f);
        float before = golem.getHealth();
        DeathPathwayDead.spoken(p, h.getLevel(), golem);
        h.runAfterDelay(12, () -> {
            h.assertTrue(!Legion.isServantOf(golem, p), "Too strong to take");
            h.assertTrue(golem.getHealth() < before && Root.has(golem, RootRestriction.MOVE), "Torn at and held");
            h.succeed();
        });
    }

    /** Entries with a target or none go off; toggles end free. */
    private static void wheels(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        Husk husk = husk(h, 1.5, 2.5);
        face(p, husk.getEyePosition());
        h.assertTrue(DeathPathway.SPIRITS.cast(p, DeathPathway.SPIRITS.entry("grasping_spirits")) == AbilityWheel.Result.DONE, "Grasping Spirits");
        full(p);
        h.assertTrue(DeathPathway.SPIRITS.cast(p, DeathPathway.SPIRITS.entry("frost_shadow")) == AbilityWheel.Result.DONE
                && ConjuredArmor.isWorn(p, DeathPathwaySpirits.FROST_ARMOR) && ConjuredWeapon.isDrawn(p, DeathPathwaySpirits.FROST_SCYTHE),
                "Frost Shadow: the shell and the scythe");
        full(p);
        h.assertTrue(DeathPathway.SPIRITS.cast(p, DeathPathway.SPIRITS.entry("pale_girl")) == AbilityWheel.Result.DONE
                && DeathPathwaySpirits.hasGirl(p), "The Pale Girl clings to you");
        h.assertTrue(!Slumber.put(p, 100, Slumber.Kind.SLEEP) && !Fear.apply(p, husk, 100), "No sleep, no fear while she is there");
        p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100));
        h.assertTrue(!p.hasEffect(MobEffects.BLINDNESS), "No blindness either");
        full(p);
        h.assertTrue(DeathPathway.UNDERWORLD.cast(p, DeathPathway.UNDERWORLD.entry("sealing")) == AbilityWheel.Result.DONE
                && Seal.isSealed(husk), "Sealed");
        full(p);
        h.assertTrue(DeathPathway.DEAD.cast(p, DeathPathway.DEAD.entry("spirit_swap")) == AbilityWheel.Result.REFUSED,
                "No servant: Spirit Swap costs nothing");
        h.succeed();
    }

    /** The /beyonder guide: a card for every wheel entry, each with its hover text and its numbers. */
    private static void guide(GameTestHelper h) {
        var guide = net.lukario.circleofinevitability.menu.AbilityGuide.PATHWAYS.get(DeathPathway.PATHWAY).get();
        int entries = 0;
        for (AbilityWheel wheel : List.of(DeathPathway.SPIRITS, DeathPathway.DEAD, DeathPathway.UNDERWORLD, DeathPathway.BODY,
                DeathPathway.DEATH_WHEEL, DeathPathway.SOVEREIGN)) entries += wheel.entries().size();
        long wheelCards = guide.cards().stream().filter(c -> c.gesture() == net.lukario.circleofinevitability.menu.AbilityGuide.Gesture.SNEAK_WHEEL).count();
        h.assertTrue(wheelCards == entries, "A card for each of the " + entries + " wheel entries (got " + wheelCards + ")");
        for (var card : guide.cards()) {
            h.assertTrue(!card.summary().isBlank() && !card.details().isBlank(), card.name() + " has a summary and details");
            h.assertTrue(!card.details().contains(".0 ") && !card.details().contains(".0s"), card.name() + ": no stray .0 in the numbers");
        }
        h.succeed();
    }

    /** One body at a time; each ends free on a second press; Reincarnation refuses once the imprints are too many. */
    private static void bodies(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        h.assertTrue(DeathPathway.BODY.cast(p, DeathPathway.BODY.entry("zombie_disguise")) == AbilityWheel.Result.DONE
                && DeathPathwayBody.inForm(p, DeathPathwayBody.ZOMBIE_FORM), "In the zombie's guise");
        full(p);
        h.assertTrue(DeathPathway.BODY.cast(p, DeathPathway.BODY.entry("spirit_body")) == AbilityWheel.Result.DONE
                && DeathPathwayBody.inForm(p, DeathPathwayBody.SPIRIT_FORM) && !DeathPathwayBody.inForm(p, DeathPathwayBody.ZOMBIE_FORM),
                "The spirit body replaces it");
        h.assertTrue(DeathPathway.BODY.cast(p, DeathPathway.BODY.entry("spirit_body")) == AbilityWheel.Result.FREE
                && Form.current(p) == null, "Pressed again: back, free");
        full(p);
        h.assertTrue(DeathPathway.BODY.cast(p, DeathPathway.BODY.entry("reincarnation")) == AbilityWheel.Result.DONE
                && DeathWard.isArmed(p), "The second life waits");
        for (int i = 0; i < DeathPathwayBody.REBIRTH_IMPRINTS; i++) net.lukario.circleofinevitability.combat.Tellings.tell(p, DeathPathwayBody.REBIRTH_IMPRINT);
        full(p);
        h.assertTrue(DeathPathway.BODY.cast(p, DeathPathway.BODY.entry("reincarnation")) == AbilityWheel.Result.REFUSED,
                "Too many imprints: refused");
        net.lukario.circleofinevitability.combat.Tellings.forget(p, DeathPathwayBody.REBIRTH_IMPRINT);
        h.succeed();
    }

    /** Gloom, Aversion to Light (as undead), Undying's one heart. */
    private static void passives(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        h.assertTrue(Spells.isEvil(p), "Counts as undead for powers that burn the evil");
        p.addEffect(new MobEffectInstance(MobEffects.WITHER, 100));
        h.assertTrue(!p.hasEffect(MobEffects.WITHER), "Wither cannot take");
        Husk husk = husk(h, 1.5, 2.5);
        float before = SoulCore.getSpirituality(p);
        p.hurtServer(h.getLevel(), h.getLevel().damageSources().mobAttack(husk), 500f);
        h.assertTrue(p.isAlive() && p.getHealth() <= DeathPathway.ONE_HEART + 0.01f, "Undying: one heart left, not " + p.getHealth());
        h.assertTrue(SoulCore.getSpirituality(p) < before, "...for a price");
        List<Mob> none = Legion.members(p);
        h.assertTrue(none.isEmpty(), "No servants yet");
        h.succeed();
    }

    /** Pallor: levels slow and weaken, dead color holds and falls back, and casts cost more. */
    private static void pallor(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        Husk husk = husk(h, 1.5, 2.5);
        double speed = husk.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        Pallor.apply(husk, 2, 100);
        h.assertTrue(Pallor.level(husk) == 2, "Pallor 2");
        h.assertTrue(husk.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED) < speed, "Slowed");
        h.assertTrue(net.lukario.circleofinevitability.status.Enfeebled.cut(husk) > 0.15f, "Weakened");
        Pallor.apply(husk, 1, 100);
        h.assertTrue(Pallor.level(husk) == 2, "Never lowered");
        h.assertTrue(Pallor.gather(husk, 1, 3, 100) == 3 && Pallor.gather(husk, 1, 3, 100) == 3, "Gathers up to its limit");
        float plain = Spells.costFor(p, 100f);
        Pallor.apply(p, 3, 100);
        h.assertTrue(Spells.costFor(p, 100f) > plain * 1.25f, "A pale caster pays more: " + Spells.costFor(p, 100f));
        Pallor.end(p);
        Pallor.apply(husk, 5, 100);
        h.assertTrue(Pallor.isDeadColor(husk) && Root.has(husk, RootRestriction.MOVE), "Dead color holds it");
        h.runAfterDelay(Pallor.DEAD_TICKS + 10, () -> {
            h.assertTrue(Pallor.level(husk) == Pallor.AFTER_DEAD && !Root.has(husk, RootRestriction.MOVE), "...then falls back to 2");
            Pallor.end(husk);
            h.assertTrue(!Pallor.isPale(husk), "Ended");
            h.succeed();
        });
    }

    /** Hands of the Ferryman: the third touch claims; the right hand heals and stands a fallen servant up again. */
    private static void hands(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        Husk husk = husk(h, 1.5, 2.5);
        for (int i = 0; i < 2; i++) DeathPathwayDeath.leftHand(p, h.getLevel(), husk, 1);
        h.assertTrue(husk.isAlive() && net.lukario.circleofinevitability.status.Decay.isDecaying(husk), "Two touches: rotting, alive");
        DeathPathwayDeath.leftHand(p, h.getLevel(), husk, 1);
        h.assertTrue(!husk.isAlive(), "The third touch claims it");
        Mob fallen = servant(h, p, 2.5, 400);
        Legion.join(p, fallen, 1);
        fallen.kill(h.getLevel());
        h.assertTrue(Legion.fallen(p, 200).size() == 1, "The fallen servant is remembered");
        p.setHealth(4f);
        DeathPathwayDeath.rightHand(p, h.getLevel(), p);
        h.assertTrue(p.getHealth() > 10f, "Half the missing health back: " + p.getHealth());
        h.assertTrue(Legion.count(p) == 1 && Legion.members(p).get(0).getHealth() == Legion.members(p).get(0).getMaxHealth(),
                "The servant stands up whole");
        h.succeed();
    }

    /** Key 6: the Gaze opens, Absolute Death holds a Decree, the Nation doubles the cap and ends free, the King raises knights. */
    private static void deathWheel(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Husk husk = husk(h, 1.5, 4.5);
        face(p, husk.getEyePosition());
        AbilityWheel w = DeathPathway.DEATH_WHEEL;
        h.assertTrue(w.cast(p, w.entry("ferrymans_gaze")) == AbilityWheel.Result.DONE
                && DeathPathway.isActive(p, DeathPathwayDeath.GAZE_UNTIL), "Ferryman's Gaze");
        full(p);
        h.assertTrue(w.cast(p, w.entry("absolute_death")) == AbilityWheel.Result.DONE
                && net.lukario.circleofinevitability.status.Decree.isWritten(p, DeathPathwayDeath.ABSOLUTE), "Absolute Death");
        full(p);
        int cap = Legion.cap(p);
        h.assertTrue(w.cast(p, w.entry("nation_of_the_dead")) == AbilityWheel.Result.DONE && Legion.cap(p) == cap * 2,
                "The Nation doubles the cap: " + Legion.cap(p));
        h.assertTrue(w.cast(p, w.entry("nation_of_the_dead")) == AbilityWheel.Result.FREE && Legion.cap(p) == cap,
                "Cast again: it ends, free");
        full(p);
        h.assertTrue(w.cast(p, w.entry("pale_white_flame")) == AbilityWheel.Result.DONE, "Pale-White Flame");
        full(p);
        h.assertTrue(w.cast(p, w.entry("king_of_the_dead")) == AbilityWheel.Result.DONE && DeathPathwayDeath.isKing(p), "King of the Dead");
        h.runAfterDelay(DeathPathwayFx.KNIGHT_RISES + 5, () -> {
            h.assertTrue(Legion.members(p).size() >= 2, "Two Death Knights (and the husk the Nation took): " + Legion.members(p).size());
            h.assertTrue(!husk.isAlive() || Pallor.isPale(husk), "The flame left the husk pale, or dead");
            h.succeed();
        });
    }

    /** Key 7: the Decree kills along the line, Soul Control takes a mob, Eternal Sleep, Pale World and Endpoint. */
    private static void sovereign(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        AbilityWheel w = DeathPathway.SOVEREIGN;
        Husk first = husk(h, 1.5, 2.5);
        face(p, first.getEyePosition());
        h.assertTrue(w.cast(p, w.entry("death_decree")) == AbilityWheel.Result.DONE, "Death Decree");
        h.runAfterDelay(DeathPathwayFx.DECREE_WARN + 3, () -> {
            h.assertTrue(!first.isAlive(), "Decreed dead");
            full(p);
            Mob golem = h.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new Vec3(1.5, 1, 2.5));
            face(p, golem.getEyePosition());
            h.assertTrue(w.cast(p, w.entry("soul_control")) == AbilityWheel.Result.DONE, "Soul Control");
            Mob ravager = h.spawnWithNoFreeWill(EntityTypes.RAVAGER, new Vec3(2.5, 1, 0.5));
            ravager.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(500.0);
            ravager.setHealth(500f);
            h.runAfterDelay(DeathPathwayFx.SOUL_TAKEN + 3, () -> {
                h.assertTrue(Legion.isServantOf(golem, p), "The golem's spirit is yours");
                full(p);
                face(p, ravager.getEyePosition());
                AbilityWheel.Result slept = w.cast(p, w.entry("eternal_sleep"));
                h.assertTrue(slept == AbilityWheel.Result.DONE && Slumber.isAsleep(ravager) && Seal.isSealed(ravager),
                        "Too strong to die: eternal sleep, sealed (" + slept + ", alive " + ravager.isAlive() + ", asleep "
                                + Slumber.isAsleep(ravager) + ", sealed " + Seal.isSealed(ravager) + ", aim " + Spells.aimEnemy(p, h.getLevel(), 40) + ")");
                full(p);
                h.assertTrue(w.cast(p, w.entry("pale_world")) == AbilityWheel.Result.DONE && DeathPathwaySovereign.hasPaleWorld(p), "Pale World");
                h.assertTrue(w.cast(p, w.entry("pale_world")) == AbilityWheel.Result.FREE, "...ends free");
                full(p);
                h.assertTrue(w.cast(p, w.entry("endpoint")) == AbilityWheel.Result.DONE && DeathPathwaySovereign.hasEndpoint(p), "Endpoint");
                full(p);
                h.assertTrue(w.cast(p, w.entry("cycle_of_reincarnation")) == AbilityWheel.Result.DONE
                        && DeathWard.isArmed(golem), "The Cycle wards the servant");
                h.succeed();
            });
        });
    }

    /** Dead Man Walking (3), Enslavement (2), the undead's peace. */
    private static void highPassives(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        h.assertTrue(!Spells.isEvil(p), "From Ferryman the Light no longer counts you as undead");
        Husk husk = husk(h, 1.5, 2.5);
        float before = p.getHealth();
        p.hurtServer(h.getLevel(), h.getLevel().damageSources().mobAttack(husk), 10f);
        h.assertTrue(before - p.getHealth() < 7f, "Physical blows hurt less: " + (before - p.getHealth()));
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 100));
        h.assertTrue(!p.hasEffect(MobEffects.POISON), "Poison cannot take");
        float b2 = p.getHealth();
        p.hurtServer(h.getLevel(), h.getLevel().damageSources().drown(), 5f);
        h.assertTrue(p.getHealth() == b2, "No drowning");
        h.assertTrue(Legion.cap(p) == 12, "Death Consul: a Legion of 12, not " + Legion.cap(p));
        h.succeed();
    }
}
