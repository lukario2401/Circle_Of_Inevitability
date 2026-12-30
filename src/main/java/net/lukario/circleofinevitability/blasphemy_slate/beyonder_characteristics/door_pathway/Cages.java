package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.Shot;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Works;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Substitute;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Spatial Cage: three walls of shadow round one creature, and one side that is open. The open side is a real way out: whoever walks through it
 * is free. Cages.set(you, sl, them) puts one up, for a creature of this Pathway too.
 */
final class Cages implements Works.Work {

    static final double REACH = 24, ALL = 32, WIDE = 4, LEAST = 2, HIGH = 4, FAR = 6, CLOSER = .4;
    static final int LASTS = 200, PLAYERS = 100, BOSSES = 80, MOST = 24, TURNS = 10, JUMPS = 20;
    static final float MORE = 1.3f, CRUSHES = 15;
    /** Which side is open, seen from the middle of the cage. */
    enum Side {
        TO_YOU("Towards you", "What you send in lands. It can come out at you.", 0), AWAY("Away from you", "It can only run. You strike through the wall of shadow, without the 30%.", 180),
        LEFT("To your left", "", -90), RIGHT("To your right", "", 90);

        final String title, says;
        final float turned;

        Side(String title, String says, float turned) {
            this.title = title;
            this.says = says;
            this.turned = turned;
        }
    }

    private static final List<Cages> STANDING = new ArrayList<>();

    /** The walls strike now, and nothing through the open side. */
    private static boolean crushes;

    private final LivingEntity owner, held;
    private final ServerLevel sl;
    private final Vec3 centre;
    private final Side side;
    private final int until, sequence;
    private final String tag;
    private final Works.Reading reading = new Works.Reading();
    private double wide;
    private float open, drawn;
    private int age;
    private boolean over;

    private Cages(LivingEntity owner, ServerLevel sl, LivingEntity held, Side side, int ticks) {
        this.owner = owner;
        this.sl = sl;
        this.held = held;
        this.side = side;
        this.sequence = DoorPathway.sequenceOf(owner);
        this.centre = held.position();
        this.wide = Math.max(WIDE, held.getBbWidth() + 2);
        this.until = ticks;
        this.tag = Space.tag("cage", held);
        this.open = this.drawn = wanted();
    }

    static void init() {
        Works.add(sl -> STANDING.stream().filter(one -> one.sl == sl).toList());
        Substitute.addSuppression(one -> !STANDING.isEmpty() && one instanceof LivingEntity body && of(body) instanceof Cages cage && cage.faces(cage.owner.getEyePosition()));
        Shot.addSure(one -> !STANDING.isEmpty() && Spells.aimEnemy(one, (ServerLevel) one.level(), REACH) instanceof LivingEntity aimed && sure(aimed, one));
    }

    // ---------- casting ----------

    static void choose(ServerPlayer player) {
        if (!DoorPathway.isDoor(player, 2)) {
            Spells.tell(player, Component.literal("The open side faces you. From Sequence 2 on you choose it."));
            return;
        }
        String now = Kept.chosen(player, "cage");
        AbilityList list = AbilityList.create("door_cage").title("Which side stays open?");
        for (Side one : Side.values()) list.row(DoorPathway.icon("spatial_cage"), one.title, "").description(one.says).marked(now.equals(one.name()) || now.isEmpty() && one == Side.TO_YOU);
        list.onPick((you, picks) -> { if (!picks.isEmpty()) Kept.choose(you, "cage", Side.values()[picks.getFirst()].name()); }).open(player);
    }

    private static Side chosen(LivingEntity you) {
        if (you instanceof Player player && DoorPathway.sequenceOf(you) <= 2) for (Side one : Side.values()) if (one.name().equals(Kept.chosen(player, "cage"))) return one;
        return Side.TO_YOU;
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel level) {
        Eye eye = Eye.of(player);
        ServerLevel sl = eye.level();
        int sequence = DoorPathway.sequenceOf(player);
        List<LivingEntity> all = new ArrayList<>();
        if (sequence == 0) {
            for (LivingEntity one : Spells.enemiesAround(player, sl, eye.at(), ALL)) if (all.size() < MOST && Spells.canBeChosen(player, one)) all.add(one);
            if (all.isEmpty()) return DoorPathway.refuse(player, "There is no enemy within 32 blocks.");
        } else {
            double reach = DoorPathway.grownReach(player, 3, REACH);
            LivingEntity aimed = eye.enemy(player, reach);
            if (aimed == null) return DoorPathway.refuse(player, "Look at an enemy.");
            all.add(aimed);
            if (sequence <= 2) for (LivingEntity one : eye.near(player, reach, 60, false)) if (all.size() < 3 && !all.contains(one)) all.add(one);
        }
        boolean any = false;
        for (LivingEntity one : all) any |= set(player, sl, one);
        return any ? AbilityWheel.Result.DONE : AbilityWheel.Result.REFUSED;
    }

    /** One cage. False: it has just had one. */
    static boolean set(LivingEntity you, ServerLevel sl, LivingEntity them) {
        int ticks = DoorPathway.holdFor(you, them, "cage", DoorPathway.grownTime(you, 3, Spells.isBoss(them) ? BOSSES : them instanceof Player ? PLAYERS : LASTS));
        if (ticks == 0 || net.lukario.circleofinevitability.combat.Zone.escapes(you, them)) return false;
        if (of(them) instanceof Cages old) old.end();
        if (them.isPassenger()) them.stopRiding();
        Cages cage = new Cages(you, sl, them, chosen(you), ticks);
        STANDING.add(cage);
        SealsFx.cage(Eyes.all(sl), cage.centre, cage.open, cage.wide, ticks, cage.tag);
        cage.bind();
        DoorLocks.open(you, them, Authority.SEALS);
        return true;
    }

    // ---------- asking ----------

    static @Nullable Cages of(LivingEntity who) {
        for (Cages one : STANDING) if (one.held == who) return one;
        return null;
    }

    /** Its walls are between these two: the one in the cage strikes nobody through them. */
    static boolean blocks(LivingEntity attacker, LivingEntity victim) {
        return !STANDING.isEmpty() && of(attacker) instanceof Cages cage && victim != attacker && !cage.faces(victim.getBoundingBox().getCenter());
    }

    /** This one strikes in through the open side: it lands, whatever they do. */
    static boolean sure(LivingEntity victim, LivingEntity attacker) {
        return !STANDING.isEmpty() && of(victim) instanceof Cages cage && (attacker == cage.owner || Spells.isFriend(cage.owner, attacker)) && cage.faces(attacker.getEyePosition());
    }

    static float strikes(LivingEntity victim, LivingEntity attacker, float amount) { return !crushes && sure(victim, attacker) ? amount * MORE : amount; }

    private Vec3 way() { return Vec3.directionFromRotation(0, open); }

    private float wanted() {
        Vec3 to = owner.position().subtract(centre);
        return (to.horizontalDistanceSqr() < .01 ? open : Spells.yawOf(to)) + side.turned;
    }

    /** Someone at this place looks in through the open side, or is in the cage as well. */
    private boolean faces(Vec3 spot) {
        Vec3 from = spot.subtract(centre), way = way();
        double ahead = from.x * way.x + from.z * way.z, aside = from.z * way.x - from.x * way.z, half = wide / 2;
        if (Math.abs(ahead) <= half && Math.abs(aside) <= half) return true;
        if (ahead <= half) return false;
        double crosses = aside * half / ahead;                                               // where the line to the middle passes the open side
        return Math.abs(crosses) <= half;
    }

    // ---------- while it stands ----------

    static void tick() { for (Cages one : List.copyOf(STANDING)) one.beat(); }

    private void bind() { Root.applyOwned(held, "door_cage", 10, Set.of(RootRestriction.TELEPORT)); }

    private void beat() {
        if (++age > until || !held.isAlive() || held.isRemoved() || held.level() != sl || !owner.isAlive() || owner.isRemoved() || reading.isTurned() || reading.spares(held)) {
            end();
            return;
        }
        if (age % 5 == 0) bind();
        boolean turned = false;
        if (sequence == 0) {
            if (age % JUMPS == 0) {
                open += 90 * (1 + held.getRandom().nextInt(3));
                turned = true;
                SealsFx.cageExit(Eyes.all(sl), centre, open, wide, JUMPS);
            }
        } else if (owner.level() == sl && age % TURNS == 0) {
            open = wanted();
            turned = Math.abs(Mth.wrapDegrees(open - drawn)) > 20;
        }
        if (sequence <= 1 && age % 20 == 0) {
            double least = Math.max(LEAST, held.getBbWidth() + .6);
            if (wide > least) {
                wide = Math.max(least, wide - CLOSER);
                turned = true;
            }
            SealsFx.cageCreeps(Eyes.all(sl), centre);
            crushes = true;
            try {
                DoorPathway.strike(owner, held, CRUSHES, true);
            } finally {
                crushes = false;
            }
            if (over || !held.isAlive()) return;
        }
        if (turned) {
            drawn = open;
            SealsFx.cageTurns(Eyes.all(sl), centre, open, wide, until - age, tag);
        }
        shots();
        holds();
    }

    /** Back inside the walls, or out through the open side and free. */
    private void holds() {
        Vec3 at = held.position().subtract(centre), way = way();
        double ahead = at.x * way.x + at.z * way.z, aside = at.z * way.x - at.x * way.z, half = wide / 2, room = Math.max(.1, half - held.getBbWidth() / 2);
        if (at.horizontalDistance() > half + FAR || at.y > HIGH + FAR || at.y < -FAR) {                // something stronger has moved it
            end();
            return;
        }
        if (ahead > half && Math.abs(aside) <= half) {
            end();
            return;
        }
        double back = Math.max(ahead, -room), across = Math.clamp(aside, -room, room), up = Math.min(at.y, Math.max(0, HIGH - held.getBbHeight()));
        if (Math.abs(aside) > half && ahead > room) back = room;
        if (Math.abs(back - ahead) + Math.abs(across - aside) + Math.abs(up - at.y) < .01) return;
        held.teleportTo(centre.x + way.x * back - way.z * across, centre.y + up, centre.z + way.z * back + way.x * across);
        held.setDeltaMovement(0, Math.min(0, held.getDeltaMovement().y), 0);
        held.hurtMarked = true;
    }

    /** What it shoots ends at the walls. */
    private void shots() {
        for (Projectile shot : sl.getEntitiesOfClass(Projectile.class, new AABB(centre, centre).inflate(wide / 2 + 3, HIGH + 1, wide / 2 + 3), one -> one.isAlive() && one.getOwner() == held))
            if (!faces(shot.position().add(shot.getDeltaMovement())) && shot.getY() < centre.y + HIGH) {
                SealsFx.shotFalls(Eyes.all(sl), shot.position());
                shot.discard();
            }
    }

    private void end() {
        if (over) return;
        over = true;
        STANDING.remove(this);
        Root.removeOwned(held, "door_cage");
        SealsFx.cageEnds(Eyes.all(sl), centre, open, wide, tag);
    }

    static void forget(LivingEntity who) { for (Cages one : List.copyOf(STANDING)) if (one.held == who || one.owner == who) one.end(); }

    static void stops() { STANDING.clear(); }

    // ---------- as a work (combat/Works) ----------

    @Override public String kind() { return "cage"; }
    @Override public LivingEntity owner() { return owner; }
    @Override public String name() { return tag; }
    @Override public Vec3 center() { return centre; }
    @Override public double radius() { return wide / 2; }
    @Override public boolean covers(Vec3 at) { return box().contains(at); }
    @Override public boolean crossedBy(Vec3 from, Vec3 to) { return box().clip(from, to).isPresent(); }
    @Override public Works.Reading reading() { return reading; }
    @Override public void endWork() { end(); }

    private AABB box() { return new AABB(centre.x - wide / 2, centre.y - .5, centre.z - wide / 2, centre.x + wide / 2, centre.y + HIGH, centre.z + wide / 2); }
}
