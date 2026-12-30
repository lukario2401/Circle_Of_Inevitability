package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.DoorKeysGameTests.*;
import net.lukario.circleofinevitability.advancing.Acting;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.DoorSecretsGameTests.TestKitHealth;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Permissions;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.item.artifacts.Suppression;
import net.lukario.circleofinevitability.ritual.RitualAltar;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Marks;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Tempo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/** The Permissions, the last passives, acting and becoming the Door, and what creatures of this Pathway have from Sequence 4 on. */
public final class DoorPermissionGameTests {

    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        test("held", DoorPermissionGameTests::held);
        test("switch", DoorPermissionGameTests::switched);
        test("same_sequence", DoorPermissionGameTests::sameSequence);
        test("space_teleport", DoorPermissionGameTests::teleport);
        test("space_moved", DoorPermissionGameTests::moved);
        test("space_reach", DoorPermissionGameTests::handReach);
        test("space_shots", DoorPermissionGameTests::shots);
        test("space_creature", DoorPermissionGameTests::creature);
        test("replication", DoorPermissionGameTests::replication);
        test("position", DoorPermissionGameTests::position);
        test("position_god", DoorPermissionGameTests::positionGod);
        test("seals", DoorPermissionGameTests::seals);
        test("seals_friend", DoorPermissionGameTests::sealsFriend);
        test("seals_god", DoorPermissionGameTests::sealsGod);
        test("door_shut", DoorPermissionGameTests::doorShut);
        test("door_opens", DoorPermissionGameTests::doorOpens);
        test("door_spawner", DoorPermissionGameTests::spawner);
        test("concealment", DoorPermissionGameTests::concealment);
        test("concept", DoorPermissionGameTests::concept);
        test("home", DoorPermissionGameTests::home);
        test("home_still", DoorPermissionGameTests::homeStill);
        test("prayers", DoorPermissionGameTests::prayers);
        test("ritual", DoorPermissionGameTests::ritual);
        test("deeds", DoorPermissionGameTests::deeds);
        test("becomes", DoorPermissionGameTests::becomes);
        test("mob_shut", DoorPermissionGameTests::mobShut);
        test("mob_bows", DoorPermissionGameTests::mobBows);
        test("mob_powers", DoorPermissionGameTests::mobPowers);
        test("guide", DoorPermissionGameTests::guide);
    }

    private static void test(String name, Consumer<GameTestHelper> what) { FUNCTIONS.register("door_pathway_permission_" + name, () -> what); }

    private DoorPermissionGameTests() {}

    private static Vec3 at(GameTestHelper h, double x, double y, double z) { return h.absoluteVec(new Vec3(x, y, z)); }

    /** An enemy player of another Pathway. */
    private static ServerPlayer enemy(GameTestHelper h, double x, double z, int sequence) {
        ServerPlayer other = someone(h, x, z);
        SoulCore.setPathway(other, "Sun");
        SoulCore.setSequence(other, sequence);
        h.onEachTick(() -> { if (other.isAlive() && !other.isRemoved()) other.doTick(); });
        return other;
    }

    private static ServerPlayer friend(GameTestHelper h, ServerPlayer p, double x, double z) {
        ServerPlayer other = someone(h, x, z);
        var teams = h.getLevel().getScoreboard();
        var team = teams.addPlayerTeam("doorp" + p.getId());
        teams.addPlayerToTeam(p.getScoreboardName(), team);
        teams.addPlayerToTeam(other.getScoreboardName(), team);
        h.addCleanup(ok -> teams.removePlayerTeam(team));
        h.onEachTick(() -> { if (other.isAlive() && !other.isRemoved()) other.doTick(); });
        return other;
    }

    private static float hit(LivingEntity who, DamageSource source, float amount) {
        float before = who.getHealth();
        who.invulnerableTime = 0;
        who.hurtServer((ServerLevel) who.level(), source, amount);
        return before - who.getHealth();
    }

    // ---------- all of them ----------

    private static void held(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        h.assertTrue(Permissions.of(p).isEmpty(), "none at Sequence 3");
        SoulCore.setSequence(p, 2);
        int two = Permissions.of(p).size();
        SoulCore.setSequence(p, 1);
        int one = Permissions.of(p).size();
        SoulCore.setSequence(p, 0);
        h.assertTrue(two > 0 && one > two && Permissions.of(p).size() == 7, "more with each Sequence, all seven at 0: " + two + ", " + one);
        near(h, DoorPermissions.SPACE.reach(p), 128, "at 0");
        SoulCore.setPathway(p, "Sun");
        h.assertTrue(Permissions.of(p).isEmpty(), "nobody else has them");
        h.succeed();
    }

    private static void switched(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        h.assertTrue(DoorPermissions.SPACE.holds(p), "on");
        Permissions.turn(p, DoorPermissions.SPACE, false);
        h.assertTrue(!DoorPermissions.SPACE.holds(p) && DoorPermissions.SPACE.isTheirs(p), "off, but still theirs");
        Permissions.turn(p, DoorPermissions.SPACE, true);
        Authority.SPACE.allowed = false;
        boolean off = !DoorPermissions.SPACE.holds(p);
        Authority.SPACE.allowed = true;
        h.assertTrue(off && DoorPermissions.SPACE.holds(p), "the server's switch counts as well");
        h.succeed();
    }

    private static void sameSequence(GameTestHelper h) {
        ServerPlayer p = player(h, 2), other = enemy(h, 5.5, 5.5, 2), strong = enemy(h, 3.5, 7.5, 1);
        h.assertTrue(DoorPermissions.SPACE.binds(p, other) && !DoorPermissions.SPACE.binds(p, strong), "as strong as you: bound. Stronger: not");
        SoulCore.setPathway(other, DoorPathway.PATHWAY);
        h.assertTrue(!DoorPermissions.SPACE.binds(p, other) && !DoorPermissions.SPACE.binds(other, p), "two of the same authority and Sequence do not bind each other");
        h.succeed();
    }

    // ---------- Space ----------

    private static void teleport(GameTestHelper h) {
        ServerPlayer p = player(h, 2), other = enemy(h, 7.5, 7.5, 6);
        h.assertTrue(Teleport.of(other).go(h.getLevel(), at(h, -5.5, 1, -5.5)), "it teleports");
        h.assertTrue(other.position().distanceTo(p.position().add(0, 0, 3)) < 1.5, "and comes out in front of you: " + h.relativeVec(other.position()));
        h.runAfterDelay(3, () -> {
            h.assertTrue(DoorLocks.isOpen(p, other, Authority.SPACE), "with its Space lock open");
            h.succeed();
        });
    }

    private static void moved(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        h.assertTrue(Teleport.of(p).go(h.getLevel(), at(h, 1.5, 1, 6.5)) && p.position().distanceTo(at(h, 1.5, 1, 6.5)) < 1, "you go where you like");
        h.succeed();
    }

    private static void handReach(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        h.runAfterDelay(15, () -> {
            near(h, p.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE), 16, "your hand reaches");
            SoulCore.setSequence(p, 0);
            h.runAfterDelay(15, () -> {
                near(h, p.getAttributeValue(Attributes.BLOCK_INTERACTION_RANGE), 48, "at 0");
                SoulCore.setPathway(p, "none");
                h.runAfterDelay(25, () -> {
                    h.assertTrue(p.getAttributeValue(Attributes.BLOCK_INTERACTION_RANGE) < 8, "gone with the Pathway");
                    h.succeed();
                });
            });
        });
    }

    private static AbstractArrow arrow(LivingEntity by, Vec3 at, Vec3 speed) {
        AbstractArrow arrow = EntityTypes.ARROW.create(by.level(), EntitySpawnReason.TRIGGERED);
        arrow.setOwner(by);
        arrow.setPos(at);
        arrow.setDeltaMovement(speed);
        by.level().addFreshEntity(arrow);
        return arrow;
    }

    private static void shots(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob far = mob(h, EntityTypes.HUSK, 1.5, 14.5), close = mob(h, EntityTypes.HUSK, 5.5, 1.5);
        hit(p, h.getLevel().damageSources().mobAttack(far), 10);                  // (once every 30 seconds they are simply not there)
        arrow(far, at(h, 1.5, 2, 12.5), new Vec3(0, .1, -1.5));
        h.runAfterDelay(40, () -> {
            near(h, lost(p), 0, "a shot from far away never arrives");
            for (int i = 0; i < 6; i++) h.runAfterDelay(1 + 12 * i, () -> arrow(close, at(h, 4.5, 2, 1.5), new Vec3(-1.5, 0, 0)));         // (they dodge some)
            boolean[] hurt = {false};
            h.onEachTick(() -> hurt[0] |= lost(p) > 0);                                  // (they heal quickly)
            h.runAfterDelay(80, () -> {
                h.assertTrue(hurt[0], "from close by it does");
                h.succeed();
            });
        });
    }

    private static void creature(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 8.5);
        BeyonderMobs.make(husk, DoorPathway.PATHWAY, 2);
        husk.setTarget(p);
        Teleport.of(p).go(h.getLevel(), at(h, 9.5, 1, -5.5));
        h.assertTrue(p.distanceTo(husk) < 5, "your pearl lands in front of it: " + p.distanceTo(husk));
        h.succeed();
    }

    // ---------- Replication ----------

    private static void replication(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 6.5);
        h.assertTrue(Casts.isSecretive(p) && !Casts.isSecretive(husk), "nobody copies what you do");
        h.succeed();
    }

    // ---------- Position ----------

    private static void position(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 13.5);
        husk.setTarget(p);
        h.runAfterDelay(15, () -> {
            h.assertTrue(husk.getTarget() != p, "it loses you");
            DoorPermissions.touches(p, husk);
            husk.setTarget(p);
            h.assertTrue(DoorPermissions.touched(p, husk), "you have touched it: it knows where you are");
            Vec3 before = p.getDeltaMovement();
            Spells.pull(p, husk.position(), 1, 0);
            h.assertTrue(p.getDeltaMovement().distanceTo(before) < .01, "nothing pulls you");
            h.succeed();
        });
    }

    private static void positionGod(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100));
        Tempo.apply(p, "test", .5, 100);
        Slumber.put(p, 100, Slumber.Kind.SLEEP);
        h.assertTrue(!p.hasEffect(MobEffects.SLOWNESS) && Tempo.of(p) == 1 && !Slumber.isAsleep(p), "neither slowing nor sleep");
        h.succeed();
    }

    // ---------- Seals ----------

    private static void seals(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 6.5);
        Root.applyOwned(p, "test", 200, RootRestriction.EVERYTHING);
        Root.applyOwned(husk, "test", 40, java.util.Set.of(RootRestriction.MOVE));
        h.assertTrue(Root.has(p, RootRestriction.MOVE), "it holds you");
        h.assertTrue(Suppression.complete(p), "your artifacts have no downsides");
        h.runAfterDelay(25, () -> h.assertTrue(!Root.has(p, RootRestriction.MOVE), "for one second"));
        h.runAfterDelay(50, () -> h.assertTrue(Root.has(husk, RootRestriction.MOVE), "an enemy is held half as long again"));
        h.runAfterDelay(65, () -> {
            h.assertTrue(!Root.has(husk, RootRestriction.MOVE), "and no longer");
            h.succeed();
        });
    }

    private static void sealsFriend(GameTestHelper h) {
        ServerPlayer p = player(h, 1), other = friend(h, p, 5.5, 5.5);
        Root.applyOwned(other, "test", 200, RootRestriction.EVERYTHING);
        h.runAfterDelay(25, () -> {
            h.assertTrue(!Root.has(other, RootRestriction.MOVE), "a friend is free after a second as well");
            h.succeed();
        });
    }

    private static void sealsGod(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Root.applyOwned(p, "test", 200, RootRestriction.EVERYTHING);
        h.assertTrue(!Root.has(p, RootRestriction.MOVE), "nothing holds you at all");
        h.succeed();
    }

    // ---------- Door ----------

    private static void doorShut(GameTestHelper h) {
        ServerPlayer p = player(h, 0), other = enemy(h, 5.5, 5.5, 6), friend = friend(h, p, 3.5, 3.5);
        BlockPos chest = new BlockPos(6, 1, 7);
        h.setBlock(chest, Blocks.CHEST);
        h.assertTrue(DoorPermissions.refuses(h.getLevel(), h.absolutePos(chest), other), "shut for an enemy");
        h.assertTrue(!DoorPermissions.refuses(h.getLevel(), h.absolutePos(chest), friend) && !DoorPermissions.refuses(h.getLevel(), h.absolutePos(chest), p), "not for you and yours");
        other.gameMode.useItemOn(other, h.getLevel(), other.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(h.absolutePos(chest)), net.minecraft.core.Direction.UP, h.absolutePos(chest), false));
        h.assertTrue(other.containerMenu == other.inventoryMenu, "it does not open");
        h.succeed();
    }

    private static void doorOpens(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        BlockPos gate = new BlockPos(1, 1, 3);
        h.setBlock(gate, Blocks.OAK_FENCE_GATE);
        p.setPos(at(h, 1.5, 1, 1.9));
        h.runAfterDelay(8, () -> {
            h.assertTrue(h.getBlockState(gate).getValue(BlockStateProperties.OPEN), "it opens before you");
            p.setPos(at(h, 1.5, 1, 9.5));
            h.runAfterDelay(25, () -> {
                h.assertTrue(!h.getBlockState(gate).getValue(BlockStateProperties.OPEN), "and shuts behind you");
                h.succeed();
            });
        });
    }

    private static void spawner(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        h.assertTrue(DoorPermissions.silent(h.getLevel(), at(h, 5, 1, 5), EntitySpawnReason.SPAWNER) && !DoorPermissions.silent(h.getLevel(), at(h, 5, 1, 5), EntitySpawnReason.NATURAL), "spawners are silent");
        SoulCore.setPathway(p, "none");
        h.succeed();
    }

    // ---------- Concealment, Conceptualization ----------

    private static void concealment(GameTestHelper h) {
        ServerPlayer p = player(h, 0), other = enemy(h, 5.5, 5.5, 6);
        boolean hides = net.lukario.circleofinevitability.Config.doorHidesNames;
        String name = p.getGameProfile().name(), text = DoorPermissions.written("I have seen " + name + " here", other, h.getLevel().getServer());
        h.assertTrue(!hides || !text.contains(name) && text.contains(DoorPermissions.STARS), "the name turns into stars: " + text);
        h.assertTrue(DoorPermissions.written("nobody at all", other, h.getLevel().getServer()).equals("nobody at all"), "the rest stays");
        h.succeed();
    }

    private static void concept(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 3.5);
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 100));
        h.assertTrue(!p.hasEffect(MobEffects.POISON), "no poison");
        hit(p, h.getLevel().damageSources().mobAttack(husk), 10);                 // (once every 30 seconds they are simply not there)
        near(h, hit(p, h.getLevel().damageSources().fall(), 10), 4, "a fall does 60% less");
        husk.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(10);
        float blow = 0;
        for (int i = 0; i < 30 && blow == 0; i++) {                                 // (a Beyonder as quick as this dodges some)
            p.setHealth(100);
            p.invulnerableTime = 0;
            husk.doHurtTarget(h.getLevel(), p);
            blow = lost(p);
        }
        near(h, blow, 4, "a blow as well");
        near(h, hit(p, h.getLevel().damageSources().magic(), 10), 10, "magic does not need a body");
        h.succeed();
    }

    // ---------- passives ----------

    private static void home(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        var sources = h.getLevel().damageSources();
        near(h, hit(p, sources.drown(), 5) + hit(p, sources.freeze(), 5) + hit(p, sources.hotFloor(), 5), 0, "water, cold and hot ground");
        h.assertTrue(hit(p, sources.lava(), 5) > 0, "lava still burns");
        SoulCore.setSequence(p, 2);
        near(h, hit(p, sources.lava(), 5), 0, "not from Sequence 2 on");
        SoulCore.setSequence(p, 1);
        ServerPlayer other = friend(h, p, 3.5, 3.5);
        near(h, hit(other, sources.drown(), 5), 0, "nor a friend beside you");
        h.runAfterDelay(6, () -> {
            Vec3 ground = p.position();
            p.setPos(p.getX(), h.getLevel().getMinY() - 20, p.getZ());
            h.runAfterDelay(4, () -> {
                h.assertTrue(p.getY() > h.getLevel().getMinY() && p.isAlive(), "you step out of a Door above the world");
                h.assertTrue(p.position().distanceTo(ground) < 3, "where you last stood");
                h.succeed();
            });
        });
    }

    private static void homeStill(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 8.5);
        h.assertTrue(!Home.isUnseen(p), "not at once");
        h.runAfterDelay(60, () -> {
            h.assertTrue(Home.cannotSee(husk, p), "after two seconds it does not see you");
            Home.moves(p);
            h.assertTrue(!Home.isUnseen(p), "a blow shows you");
            h.succeed();
        });
    }

    private static void prayers(GameTestHelper h) {
        ServerPlayer p = player(h, 3), other = friend(h, p, 7.5, 7.5);
        other.setHealth(20);
        h.runAfterDelay(25, () -> {
            h.assertTrue(Travels.leadsTo(p, other), "a Traveler's Door leads to them");
            h.succeed();
        });
    }

    private static void ritual(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        BlockPos table = new BlockPos(5, 1, 5);
        h.setBlock(table, net.lukario.circleofinevitability.ritual.RitualTableBlock.TABLE.get());
        int bare = RitualAltar.inspect(h.getLevel(), h.absolutePos(table)).rank();
        h.assertTrue(RitualAltar.inspect(p, h.absolutePos(table)).rank() == bare + 1, "one rank higher for you");
        SoulCore.setPathway(p, "Sun");
        h.assertTrue(RitualAltar.inspect(p, h.absolutePos(table)).rank() == bare, "for nobody else");
        h.succeed();
    }

    // ---------- acting, becoming the Door ----------

    private static void deeds(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        SoulCore.setDigestion(p, 0);
        for (var rule : Acting.rulesOf(h.getLevel(), DoorPathway.PATHWAY)) if (rule.isFor(p) && !rule.deed().isEmpty()) for (int i = 0; i < rule.count(); i++) Acting.did(p, rule.deed());
        h.assertTrue(SoulCore.getDigestion(p) > 0, "a deed of your Sequence is acting");
        for (int sequence = 9; sequence >= 1; sequence--) {
            int of = sequence;
            h.assertTrue(Acting.rulesOf(h.getLevel(), DoorPathway.PATHWAY).stream().anyMatch(rule -> rule.sequence() == of), "there is something to do at " + of);
        }
        h.assertTrue(Acting.first(p, "test", "one") && !Acting.first(p, "test", "one") && Acting.first(p, "test", "two"), "firsts count once");
        BlockPos chest = new BlockPos(1, 1, 3);
        h.setBlock(chest, Blocks.CHEST);
        Openables.first(p, h.getLevel(), h.absolutePos(chest));
        h.assertTrue(!Acting.first(p, "new_door", "minecraft:chest"), "a chest is known now");
        h.succeed();
    }

    private static void becomes(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Ascension.begins(p, h.getLevel());
        boolean now = Ascension.isNow(h.getLevel().getServer());
        Ascension.stops();                                                       // (it counts for every world, so not while the other tests run)
        h.assertTrue(now && !Ascension.isNow(h.getLevel().getServer()), "for one minute");
        h.succeed();
    }

    // ---------- creatures ----------

    /** One that does nothing by itself. */
    private static Mob beyonder(GameTestHelper h, double z, int sequence) {
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, z);
        BeyonderMobs.make(husk, DoorPathway.PATHWAY, sequence);
        husk.setNoAi(true);
        return husk;
    }

    private static MobAbility power(GameTestHelper h, String name) {
        for (MobAbility one : MobAbilities.of(DoorPathway.PATHWAY)) if (one.name().equals(name)) return one;
        throw h.assertionException("no " + name);
    }

    private static void mobShut(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        Mob husk = beyonder(h, 9.5, 0);
        TestKitHealth.ordinary(husk);
        DamageSource blow = h.getLevel().damageSources().playerAttack(p);
        near(h, DoorMobs.softens(husk, blow, 10), 10, "as always");
        h.assertTrue(power(h, "Every Door is shut").cast().run(husk, p, h.getLevel()), "it shuts them");
        near(h, DoorMobs.softens(husk, blow, 10), 1, "next to nothing reaches it");
        h.runAfterDelay(65, () -> {
            near(h, DoorMobs.softens(husk, blow, 10), 15, "strike into the open one");
            h.assertTrue(husk.distanceTo(p) < 6, "it stands beside you");
        });
        h.runAfterDelay(82, () -> h.assertTrue(lost(p) > 0, "and strikes: " + husk.distanceTo(p) + " " + p.isAlive() + " " + husk.isAlive()));
        h.runAfterDelay(110, () -> {
            near(h, DoorMobs.softens(husk, blow, 10), 1, "shut again");
            p.setHealth(100);
        });
        h.onEachTick(() -> p.setHealth(Math.max(p.getHealth(), 40)));
        h.runAfterDelay(365, () -> {
            near(h, DoorMobs.softens(husk, blow, 10), 10, "and over");
            h.succeed();
        });
    }

    private static void mobBows(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        Mob husk = beyonder(h, 5.5, 8);
        h.assertTrue(power(h, "Storm in a Jar").cast().run(husk, p, h.getLevel()), "fog");
        h.runAfterDelay(38, () -> {
            h.assertTrue(lost(p) > 0, "the shock comes from the other side");
            h.assertTrue(Root.has(husk, RootRestriction.MOVE), "and it bows");
        });
        h.runAfterDelay(80, () -> {
            h.assertTrue(!Root.has(husk, RootRestriction.MOVE), "for a moment");
            h.succeed();
        });
    }

    private static void mobPowers(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        Mob husk = beyonder(h, 6.5, 2);
        h.assertTrue(power(h, "Starlight Seal").cast().run(husk, p, h.getLevel()), "it seals");
        h.assertTrue(power(h, "Mythical Form").cast().run(husk, p, h.getLevel()) && MythicalForms.is(husk, 4), "it shows what it is");
        h.runAfterDelay(30, () -> {
            h.assertTrue(BodySeals.shut(p, SealsFx.BodySeal.FEET, false) || BodySeals.shut(p, SealsFx.BodySeal.SIGHT, false), "your feet or your eyes");
            net.lukario.circleofinevitability.status.GiantForm.end(husk);
            h.succeed();
        });
    }

    private static void guide(GameTestHelper h) {
        long permissions = DoorGuide.guide().cards().stream().filter(card -> card.section().equals("The Permissions")).count();
        h.assertTrue(permissions == 7, "a card for each: " + permissions);
        h.succeed();
    }
}
