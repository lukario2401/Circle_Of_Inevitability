package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.PathwayAbilities;
import net.lukario.circleofinevitability.combat.AbilityCatalog;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Cooldowns;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Real-server checks for the Door's seen abilities (DoorSeen). Run with -PdoorSeenTests (every name starts with
 * door_seen_, so a door_* filter runs them too). Registered by CircleOfInevitability; register nowhere else.
 */
public final class DoorSeenGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        register(FUNCTIONS);
    }

    private static void register(DeferredRegister<Consumer<GameTestHelper>> functions) {
        functions.register("door_seen_learns", () -> DoorSeenGameTests::learns);
        functions.register("door_seen_kept", () -> DoorSeenGameTests::kept);
        functions.register("door_seen_sealed", () -> DoorSeenGameTests::sealed);
        functions.register("door_seen_every_pathway", () -> DoorSeenGameTests::everyPathway);
        functions.register("door_seen_witness", () -> DoorSeenGameTests::witness);
        functions.register("door_seen_refusals", () -> DoorSeenGameTests::refusals);
        functions.register("door_seen_forget", () -> DoorSeenGameTests::forget);
    }

    private DoorSeenGameTests() {}

    private static ServerPlayer player(GameTestHelper h, String name) {
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), name), false);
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
        h.addCleanup(ok -> p.discard());
        return p;
    }

    /** The first copyable power of a Pathway in the catalog. */
    private static AbilityCatalog.Power first(GameTestHelper h) {
        return DoorSeen.catalog().values().stream().findFirst().orElseThrow(() -> new AssertionError("The catalog is empty"));
    }

    /** Learned once: listed with its Pathway and Sequence; seen again: counted, not listed twice. */
    private static void learns(GameTestHelper h) {
        ServerPlayer p = player(h, "door-seen-learns");
        AbilityCatalog.Power power = first(h);
        h.assertTrue(DoorSeen.seen(p).isEmpty(), "A new bearer has seen nothing");
        h.assertTrue(DoorSeen.learn(p, power.cast(), null), "The first sighting is new");
        h.assertFalse(DoorSeen.learn(p, power.cast(), null), "The second sighting is not new");
        List<DoorSeen.Seen> seen = DoorSeen.seen(p);
        h.assertTrue(seen.size() == 1, "Seen twice, listed once");
        DoorSeen.Seen s = seen.getFirst();
        h.assertTrue(s.abilityId().equals(AbilityCatalog.id(power.cast())), "The id is the catalog's");
        h.assertTrue(s.pathwayId().equals(power.cast().pathway()), "The Pathway is kept");
        h.assertTrue(s.sequence() == power.sequence(), "The Sequence is kept");
        h.assertTrue(s.name().getString().equals(power.cast().name()), "The name is the ability's");
        h.assertTrue(DoorSeen.timesSeen(p, s.abilityId()) == 2, "It counts sightings");
        h.assertTrue(DoorSeen.castAt(p, s.abilityId(), s.sequence()) == s.sequence(), "Seen from nobody: it works at its own Sequence");
        h.assertTrue(DoorSeen.power(s).id().equals("door/seen/" + s.abilityId()), "It makes a Uniqueness power");
        h.assertTrue(!DoorSeen.detail(p, s).isEmpty() && DoorSeen.icon(s) != null, "It has a picker row");
        h.succeed();
    }

    /** Kept under the soul tag: what SoulCore copies on death and what is saved with the player. */
    private static void kept(GameTestHelper h) {
        ServerPlayer p = player(h, "door-seen-kept");
        AbilityCatalog.Power power = first(h);
        DoorSeen.learn(p, power.cast(), null);
        CompoundTag soul = p.getPersistentData().getCompoundOrEmpty(DoorSeen.SOUL);
        h.assertTrue(soul.contains(DoorSeen.BOOK), "The book lives under the soul tag");

        ServerPlayer reborn = player(h, "door-seen-reborn");
        reborn.getPersistentData().put(DoorSeen.SOUL, soul.copy());          // what SoulCore.onPlayerClone does on death
        h.assertTrue(DoorSeen.seen(reborn).equals(DoorSeen.seen(p)), "After death the same abilities are remembered");

        CompoundTag saved = new CompoundTag();
        saved.put(DoorSeen.SOUL, soul.copy());                                // a save and a load
        ServerPlayer loaded = player(h, "door-seen-loaded");
        loaded.getPersistentData().merge(saved);
        h.assertTrue(DoorSeen.knows(loaded, AbilityCatalog.id(power.cast())), "After a relog it is still known");
        h.succeed();
    }

    /** What only its own Pathway can use is remembered as sealed: never castable, never in the list. */
    private static void sealed(GameTestHelper h) {
        ServerPlayer p = player(h, "door-seen-sealed");
        Optional<PathwayAbilities.Ability> own = PathwayAbilities.ALL.stream().filter(a -> !a.stealable()).findFirst();
        if (own.isEmpty()) {
            h.succeed();                                                    // every ability copyable: nothing to check
            return;
        }
        PathwayAbilities.Ability ability = own.get();
        Casts.Cast cast = new Casts.Cast(p.getUUID(), "x", ability.pathway(), ability.key(), false, null, null, ability,
                p.level().dimension().toString(), p.position(), 0);
        h.assertTrue(DoorSeen.learnQuietly(p, cast, null) == DoorSeen.Learned.SEALED_NEW, "The first sighting is sealed");
        h.assertTrue(DoorSeen.learnQuietly(p, cast, null) == DoorSeen.Learned.SEALED_AGAIN, "And stays sealed");
        h.assertTrue(DoorSeen.seen(p).isEmpty(), "A sealed power is not offered");
        h.assertTrue(DoorSeen.sealed(p).size() == 1, "It is listed as sealed");
        h.assertFalse(DoorSeen.cast(p, AbilityCatalog.id(cast), 1f), "A sealed power cannot be cast");
        h.succeed();
    }

    /** Every copyable ability of every Pathway can be seen and comes back out of the list to be cast. */
    private static void everyPathway(GameTestHelper h) {
        ServerPlayer p = player(h, "door-seen-all");
        for (AbilityCatalog.Power power : DoorSeen.catalog().values()) DoorSeen.learn(p, power.cast(), null);
        List<DoorSeen.Seen> seen = DoorSeen.seen(p);
        h.assertTrue(seen.size() == DoorSeen.catalogSize(), "Every ability is remembered: " + seen.size() + "/" + DoorSeen.catalogSize());
        Set<String> pathways = new HashSet<>();
        for (DoorSeen.Seen s : seen) {
            pathways.add(s.pathwayId());
            h.assertTrue(DoorSeen.find(p, s.abilityId()).isPresent(), "Found again: " + s.abilityId());
            h.assertTrue(s.sequence() >= 0 && s.sequence() <= 9, "A real Sequence: " + s.abilityId());
        }
        h.assertTrue(pathways.size() >= 10, "Abilities of many Pathways: " + pathways.size());
        for (int i = 1; i < seen.size(); i++) {
            DoorSeen.Seen a = seen.get(i - 1), b = seen.get(i);
            int byPathway = DoorSeen.pathwayLabel(a.pathwayId()).compareToIgnoreCase(DoorSeen.pathwayLabel(b.pathwayId()));
            h.assertTrue(byPathway < 0 || (byPathway == 0 && a.sequence() >= b.sequence()), "Sorted by Pathway, weakest first");
        }
        h.succeed();
    }

    /** Seen means: carrying the Door, facing the caster, in sight, not blinded. Without the Door nothing is learned. */
    private static void witness(GameTestHelper h) {
        ServerPlayer p = player(h, "door-seen-witness");
        Husk caster = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(1.5, 1, 2.5));
        p.lookAt(EntityAnchorArgument.Anchor.EYES, caster.getEyePosition());
        h.assertTrue(DoorSeen.witnesses(p, caster), "Facing it in sight: seen");
        p.lookAt(EntityAnchorArgument.Anchor.EYES, p.getEyePosition().add(p.getEyePosition().subtract(caster.getEyePosition())));
        h.assertFalse(DoorSeen.witnesses(p, caster), "Facing away: not seen");
        p.lookAt(EntityAnchorArgument.Anchor.EYES, caster.getEyePosition());
        p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
        h.assertFalse(DoorSeen.witnesses(p, caster), "Blinded: not seen");
        p.removeEffect(MobEffects.BLINDNESS);

        AbilityCatalog.Power power = first(h);
        if (!DoorUniqueness.carried(p)) {
            DoorSeen.observed(caster, p.level(), Casts.madeUpFor(caster, p.level(),
                    power.cast().ability() != null ? power.cast().ability() : PathwayAbilities.ALL.getFirst(), false));
            h.assertTrue(DoorSeen.seen(p).isEmpty(), "Without the Door nothing is learned");
        }
        h.assertTrue(DoorSeen.depthOf(caster, 5) <= 5, "Never stronger than the ability allows");
        h.succeed();
    }

    /** Unknown, locked, held, hidden or recovering: refused. Wild casts skip the recovery. */
    private static void refusals(GameTestHelper h) {
        ServerPlayer p = player(h, "door-seen-refusals");
        AbilityCatalog.Power power = first(h);
        String id = AbilityCatalog.id(power.cast());
        h.assertFalse(DoorSeen.cast(p, id, 1f), "Not seen: refused");
        DoorSeen.learn(p, power.cast(), null);
        DoorSeen.Seen s = DoorSeen.find(p, id).orElseThrow();
        h.assertTrue(DoorSeen.blocked(p, s) == null, "Seen and free: castable");

        Cooldowns.start(p, DoorSeen.COOLDOWN + id, 200);
        h.assertTrue(!DoorSeen.RECOVERY_ON ? DoorSeen.blocked(p, s) == null : DoorSeen.blocked(p, s) != null,
                "Recovering: a deliberate cast waits (no recovery at all while RECOVERY_ON is off)");
        h.assertTrue(DoorSeen.blocked(p, s, false) == null, "A wild cast does not wait");
        Cooldowns.reset(p, DoorSeen.COOLDOWN + id);

        AbilityLock.apply(p, 100);
        h.assertTrue(DoorSeen.blocked(p, s) != null, "Abilities locked: refused");
        AbilityLock.lift(p);
        Root.apply(p, 100, RootRestriction.ABILITIES);
        h.assertTrue(DoorSeen.blocked(p, s) != null && !DoorSeen.cast(p, s, 1f), "Held: refused");

        h.assertTrue(!DoorSeen.RECOVERY_ON ? DoorSeen.recovery(0) == 0 && DoorSeen.recovery(9) == 0
                        : DoorSeen.recovery(0) > DoorSeen.recovery(5) && DoorSeen.recovery(5) > DoorSeen.recovery(9),
                "No recovery (RECOVERY_ON off), else deeper Sequences recover longer");
        h.succeed();
    }

    /** Forgetting one or all of them. */
    private static void forget(GameTestHelper h) {
        ServerPlayer p = player(h, "door-seen-forget");
        var powers = DoorSeen.catalog().values().stream().limit(3).toList();
        for (AbilityCatalog.Power power : powers) DoorSeen.learn(p, power.cast(), null);
        h.assertTrue(DoorSeen.forget(p, AbilityCatalog.id(powers.getFirst().cast())), "Forgets one");
        h.assertTrue(DoorSeen.count(p) == powers.size() - 1, "The others stay");
        DoorSeen.forgetAll(p);
        h.assertTrue(DoorSeen.seen(p).isEmpty(), "Forgets all");
        h.succeed();
    }
}
