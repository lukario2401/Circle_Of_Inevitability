package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Locks;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The seven locks in every enemy, one for each authority (status/Locks keeps them). DoorLocks.open(you, them, Authority.POSITION) opens one
 * for 15 seconds, 10 in players and bosses. What an open one does:
 *
 *   DOOR               armour and shields count a third less against you
 *   POSITION           it shows through walls, the Keyhole bends to it, the Slam goes along with it
 *   REPLICATION        the next power it uses writes itself into your book (key 4 asks isOpen)
 *   SPACE              it cannot teleport, dash or leap
 *   CONCEALMENT        nobody can heal, shield or strengthen it
 *   CONCEPTUALIZATION  a fifth of its blows go through you
 *   SEALS              it moves and strikes a fifth slower
 *
 * Each makes everything you do to it 6% stronger, except the Slam. Three are control(...), seven leave it helpless for a moment.
 */
public final class DoorLocks {

    static final int LASTS = 300, GREAT = 200, HELPLESS = 60, GREAT_HELPLESS = 20, SEEN = 48, ALL_AGAIN = 200;
    static final float EACH = .06f, MISSES = .2f, SLOWER = -.2f;
    private static final Identifier SLOW = Identifier.fromNamespaceAndPath("circle_of_inevitability", "door_seals_lock");
    public static final Locks<Authority> LOCKS = Locks.of(Authority.class);
    /** Slowed by the lock of Seals now, and those who see their own stars. */
    private static final Set<UUID> SLOWED = new HashSet<>(), READS_OWN = new HashSet<>();
    /** Only while a Slam lands: open locks count in their own way there. */
    static boolean slams;
    /** A strikeTrue: armour takes nothing off it, so there is none to open. */
    static boolean whole;

    private DoorLocks() {}

    static void init() {
        Teleport.addStop(one -> one != moved && LOCKS.isOpen(one, Authority.SPACE));
        net.lukario.circleofinevitability.status.Cleansing.addListener(DoorLocks::clean);
    }

    private static @Nullable LivingEntity moved;

    static boolean isMoved(LivingEntity who) { return who == moved; }

    /** You move them, not they themselves: their open Space lock does not stop that. */
    static void moves(LivingEntity who, Runnable action) {
        LivingEntity before = moved;
        moved = who;
        try {
            action.run();
        } finally {
            moved = before;
        }
    }

    /** Puts them there, through roots and locks and whatever world it is in. False: something else forbids it. */
    static boolean takes(LivingEntity who, ServerLevel to, Vec3 there, int fallGuard) {
        boolean[] went = {false};
        moves(who, () -> went[0] = Teleport.of(who).ignoringTeleportRoots().fallGuard(fallGuard).goTo(to, there));
        return went[0];
    }

    static boolean great(LivingEntity who) { return who instanceof Player || Spells.isBoss(who); }

    /** Opens one lock in an enemy, with its sign and its voice. */
    public static void open(LivingEntity you, LivingEntity who, Authority lock) {
        if (!(who.level() instanceof ServerLevel sl) || !who.isAlive() || !Spells.isEnemy(you, who)) return;
        int before = LOCKS.openedBy(you, who).size();
        boolean sprang = LOCKS.open(you, who, lock, DoorPathway.grownTime(you, 9, great(who) ? GREAT : LASTS));
        if (!sprang) return;
        LocksFx.opens(Eyes.all(sl), who, lock, you);
        if (lock == Authority.SPACE) Root.applyOwned(who, "door_space_lock", 20, Set.of(RootRestriction.TELEPORT));
        if (before == 6 && !net.lukario.circleofinevitability.status.OnceBitten.safeFrom(who, "door/wide_open")) {
            int ticks = great(who) ? GREAT_HELPLESS : HELPLESS;
            net.lukario.circleofinevitability.status.OnceBitten.bitten(who, "door/wide_open", ticks, ALL_AGAIN);
            LocksFx.allOpen(Eyes.all(sl), who);
            Root.applyOwned(who, "door_wide_open", ticks, RootRestriction.EVERYTHING);
        }
    }

    /** One more, whichever is still shut, in their order. False: all are open. */
    static boolean openNext(LivingEntity you, LivingEntity who) {
        Set<Authority> open = LOCKS.openedBy(you, who);
        for (Authority one : Authority.values()) if (!open.contains(one)) {
            open(you, who, one);
            return true;
        }
        return false;
    }

    static void openAll(LivingEntity you, LivingEntity who) { for (Authority one : Authority.values()) open(you, who, one); }

    public static boolean isOpen(LivingEntity you, LivingEntity who, Authority lock) { return LOCKS.isOpen(you, who, lock); }

    public static int count(LivingEntity you, LivingEntity who) { return LOCKS.openedBy(you, who).size(); }

    /** It is in your control: three open locks, or an ordinary creature. */
    public static boolean control(LivingEntity you, LivingEntity who) { return !great(who) && !Beyonders.isBeyonder(who) || count(you, who) >= 3; }

    /** The Slam bangs them all shut. How many were open. */
    static int bang(LivingEntity you, LivingEntity who) {
        int open = LOCKS.shut(you, who);
        if (open > 0 && who.level() instanceof ServerLevel sl) LocksFx.bangShut(Eyes.all(sl), who, you);
        return open;
    }

    /** Milk. */
    static void clean(LivingEntity who) {
        if (LOCKS.open(who).isEmpty()) return;
        // what a god has opened no milk shuts
        if (who.level().getServer() != null) for (Locks.Pair<Authority> pair : LOCKS.pairs(who.level().getServer()))
            if (pair.who().equals(who.getUUID()) && find(who.level().getServer(), pair.opener()) instanceof LivingEntity you && DoorPermissions.keepsSeals(you) && you != who) return;
        LOCKS.shut(who);
        if (who.level() instanceof ServerLevel sl) LocksFx.bangShut(Eyes.all(sl), who, who);
        Root.removeOwned(who, "door_space_lock");
    }

    // ---------- what they do ----------

    static float strikes(LivingEntity you, LivingEntity who, DamageSource source, float amount) {
        Set<Authority> open = LOCKS.openedBy(you, who);
        if (open.isEmpty()) return amount;
        if (!slams) amount *= 1 + EACH * open.size();
        if (!whole && open.contains(Authority.DOOR)) {
            float armour = who.getArmorValue(), tough = (float) who.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
            float now = CombatRules.getDamageAfterAbsorb(who, amount, source, armour, tough);
            if (now > 0 && armour > 0) amount *= CombatRules.getDamageAfterAbsorb(who, amount, source, armour * 2 / 3, tough) / now;
        }
        return amount;
    }

    /** A blow of theirs at you goes through like smoke. */
    static boolean misses(LivingEntity you, LivingEntity attacker) {
        return LOCKS.isOpen(you, attacker, Authority.CONCEPTUALIZATION) && you.getRandom().nextFloat() < MISSES;
    }

    static boolean cannotBeHelped(LivingEntity who) { return LOCKS.isOpen(who, Authority.CONCEALMENT); }

    private static @Nullable Entity find(MinecraftServer server, UUID id) {
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        if (player != null) return player;
        for (ServerLevel sl : server.getAllLevels()) {
            Entity one = sl.getEntity(id);
            if (one != null) return one;
        }
        return null;
    }

    static void tick(MinecraftServer server) {
        int now = server.getTickCount();
        List<Locks.Pair<Authority>> pairs = LOCKS.pairs(server);
        if (pairs.isEmpty() && SLOWED.isEmpty() && READS_OWN.isEmpty()) return;
        Set<UUID> slow = new HashSet<>(), own = new HashSet<>();
        for (Locks.Pair<Authority> pair : pairs) {
            if (!(find(server, pair.who()) instanceof LivingEntity who) || !(who.level() instanceof ServerLevel sl)) continue;
            if (pair.open().contains(Authority.SEALS)) slow.add(pair.who());
            if (pair.open().contains(Authority.SPACE)) still(who);
            if (now % LocksFx.ROW_EVERY != 0) continue;
            if (pair.open().contains(Authority.SPACE)) Root.applyOwned(who, "door_space_lock", 15, Set.of(RootRestriction.TELEPORT));
            if (server.getPlayerList().getPlayer(pair.opener()) instanceof ServerPlayer you && you.level() == sl) {
                if (you.distanceTo(who) <= SEEN && who.isAlive()) {
                    LocksFx.row(you, who, pair.open());
                    if (pair.open().size() >= 3) LocksFx.control(you, who);
                    if (pair.open().contains(Authority.DOOR) && DoorPathway.isDoor(you, 0)) DoorsFx.keyholeMark(Eyes.only(you), who, you, LocksFx.ROW_EVERY + 1, "door_keyhole_mark");
                }
                if (now % 20 == 0 && pair.open().contains(Authority.POSITION)) PositionFx.pin(you, who);
            }
            if (who instanceof ServerPlayer victim && DoorPathway.isDoor(victim, 9)) {
                own.add(victim.getUUID());
                DoorHud.locks(victim, EnumSet.copyOf(LOCKS.open(victim)));
            }
        }
        for (UUID id : slow) if (SLOWED.add(id) && find(server, id) instanceof LivingEntity one) slow(one, true);
        for (UUID id : new ArrayList<>(SLOWED)) if (!slow.contains(id)) {
            SLOWED.remove(id);
            if (find(server, id) instanceof LivingEntity one) slow(one, false);
        }
        if (now % LocksFx.ROW_EVERY != 0) return;
        for (UUID id : READS_OWN) if (!own.contains(id) && server.getPlayerList().getPlayer(id) instanceof ServerPlayer you) DoorPathway.stars(you);
        READS_OWN.clear();
        READS_OWN.addAll(own);
    }

    private static void slow(LivingEntity one, boolean on) {
        for (var kind : List.of(Attributes.MOVEMENT_SPEED, Attributes.ATTACK_SPEED)) {
            var value = one.getAttribute(kind);
            if (value == null) continue;
            value.removeModifier(SLOW);
            if (on) value.addTransientModifier(new AttributeModifier(SLOW, SLOWER, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    /** No dash, no leap: whatever is faster than a run is a run. Not while a blow throws them. */
    private static void still(LivingEntity who) {
        if (who.hurtTime > 0 || who.isPassenger()) return;
        Vec3 way = who.getDeltaMovement();
        double fast = way.horizontalDistance();
        if (fast <= .45) return;
        who.setDeltaMovement(way.x * .3 / fast, Math.min(way.y, .42), way.z * .3 / fast);
        who.hurtMarked = true;
    }

    static void stops() {
        LOCKS.clear();
        SLOWED.clear();
        READS_OWN.clear();
    }
}
