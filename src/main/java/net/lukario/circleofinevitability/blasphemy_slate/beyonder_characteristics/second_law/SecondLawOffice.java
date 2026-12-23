package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobCasting;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.FiledDamage;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Organisations;
import net.lukario.circleofinevitability.combat.Organisations.Organisation;
import net.lukario.circleofinevitability.combat.Provoked;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Threats;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Freeze;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.Seal;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.SoulPact;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.illager.SpellcasterIllager;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Key 2, Office (Sequence 8): a Secretary is powerful while speaking for an organisation and nearly powerless without one.
 * Staff are the members of theirs within 32 blocks and whoever they have hollowed (Hollow): each makes them deal 4% more and
 * take 3% less, ten at most, and with none of them near everything on this key lasts half as long.
 *
 *   SecondLawOffice.staff(caster)            // the nearest first, never the caster
 *   SecondLawOffice.slips(who, "hold")       // does their Loophole take them out of this (see Loophole)
 *
 * A player takes office first (Take Office), until they die, leave or take another. A Beyonder mob always speaks for its
 * own kind: its pack, its raid, its master's court.
 */
public final class SecondLawOffice implements SecondLawPart {

    // Staff
    static final double STAFF_REACH = 32;
    static final int STAFF_MOST = 10;
    static final float STAFF_DAMAGE = 0.04f, STAFF_SHELTER = 0.03f;
    /** How long the count is kept before it is looked at again (ticks). */
    private static final int STAFF_KEPT = 10;

    // Take Office
    static final int OFFICE_COST = 60;
    static final double PACK_AIM = 32, PACK_NEAR = 16;

    // Pending Approval
    static final int PENDING_COST = 80;
    static final double PENDING_RANGE = 32;
    static final int PENDING_TICKS = 160, PENDING_DUE = 60;
    static final double PENDING_MOVED = 6;

    // Pass It Down
    static final int PASS_COST = 90;
    static final int PASS_TICKS = 200;
    static final float PASS_SHARE = 0.5f, PASS_LEAVES = 2f;

    // Loophole
    static final int LOOPHOLE_COST = 100;
    static final int LOOPHOLE_WAITS = 400, LOOPHOLE_TICKS = 200;

    // Read the Superior
    static final int READ_COST = 40;
    static final double READ_RANGE = 48;
    static final int READ_TICKS = 300, READ_EVERY = 10;
    /** What a player did longer ago than this says nothing about what they do next. */
    private static final int READ_FRESH = 100;

    /** Eloquence (8): what they heal in others is this much of what it would be. */
    static final float ELOQUENCE_HEALING = 0.9f;

    private static final String PENDING_TIMER = "second_law_pending", PASS_TIMER = "second_law_pass", LOOPHOLE_TIMER = "second_law_loophole",
            READ_TIMER = "second_law_read";
    private static final int INK = 0xA8322C, PAPER = 0xE9E0C8;

    /** Whom a player speaks for. 'known': the members seen last, by which it is found again. */
    private record Office(String kind, String id, String name, Set<UUID> known) {
        boolean isPack() { return kind.equals(Organisations.PACK) || kind.equals(Organisations.RAID); }
        boolean isTeam() { return kind.equals(Organisations.TEAM); }
    }

    private record Counted(long time, List<LivingEntity> staff) {}

    /** Waiting until 'until' for something to slip; then 'slips' is what it is, until 'until'. */
    private static final class Way {
        private long until;
        private @Nullable String slips;
    }

    private record Reading(LivingEntity superior, long until) {}

    private static final Map<UUID, Office> OFFICES = new HashMap<>();
    private static final Map<UUID, Counted> STAFF = new HashMap<>();
    private static final Map<UUID, FiledDamage> PENDING = new HashMap<>();
    private static final Map<UUID, Long> PASSING = new HashMap<>();
    private static final Map<UUID, Way> LOOPHOLES = new HashMap<>();
    private static final Map<UUID, Reading> READING = new HashMap<>();

    @Override public void setUp() {
        // Eloquence: the price of it is empathy
        Healing.addScale((source, target) -> source != null && source != target && SecondLaw.isSecondLaw(source, SecondLaw.SECRETARY) ? ELOQUENCE_HEALING : 1);
        hookLoophole();
    }

    // =========================
    // Staff
    // =========================

    /** Whoever works for them within 32 blocks: members of the organisation they speak for, and their hollow ones. */
    static List<LivingEntity> staff(LivingEntity caster) {
        if (!(caster.level() instanceof ServerLevel sl)) return List.of();
        long now = sl.getGameTime();
        Counted counted = STAFF.get(caster.getUUID());
        if (counted == null || now - counted.time >= STAFF_KEPT || now < counted.time) {
            counted = new Counted(now, count(caster, sl));
            STAFF.put(caster.getUUID(), counted);
        }
        List<LivingEntity> here = new ArrayList<>(counted.staff);
        here.removeIf(one -> !serves(caster, one));
        return here;
    }

    /** Somebody new works for them: the next question is answered afresh. */
    static void recount(LivingEntity caster) {
        STAFF.remove(caster.getUUID());
    }

    private static boolean serves(LivingEntity caster, LivingEntity one) {
        return one != caster && one.isAlive() && !one.isRemoved() && !one.isSpectator() && one.level() == caster.level()
                && one.distanceToSqr(caster) <= STAFF_REACH * STAFF_REACH;
    }

    private static List<LivingEntity> count(LivingEntity caster, ServerLevel sl) {
        Set<LivingEntity> all = new LinkedHashSet<>(Hollow.near(caster, STAFF_REACH));
        Organisation its = organisation(caster, sl);
        if (its != null) for (LivingEntity one : its.members()) if (serves(caster, one)) all.add(one);
        List<LivingEntity> staff = new ArrayList<>(all);
        staff.sort(Comparator.comparingDouble(caster::distanceToSqr));
        return staff;
    }

    /** Whom they speak for, as it is now. Null: nobody, or nobody of it is here. */
    static @Nullable Organisation organisation(LivingEntity caster, ServerLevel sl) {
        if (!(caster instanceof Player player)) return Organisations.of(caster);
        Office office = OFFICES.get(player.getUUID());
        if (office == null) return null;
        if (office.isTeam()) return Organisations.of(player);
        List<LivingEntity> left = new ArrayList<>();
        for (UUID id : office.known) if (sl.getEntity(id) instanceof LivingEntity one && one.isAlive()) left.add(one);
        Organisation its = null;
        for (int i = 0; i < Math.min(3, left.size()) && its == null; i++) {
            Organisation found = Organisations.of(left.get(i));
            // a village keeps its name; a pack takes another when its leader dies, and is the same pack
            if (found != null && found.kind().equals(office.kind) && (office.isPack() || found.id().equals(office.id))) its = found;
        }
        if (its == null && !office.isPack()) {
            Organisation here = Organisations.villageAt(sl, player.blockPosition(), null);
            if (here != null && here.id().equals(office.id)) its = here;
        }
        if (its == null) return left.isEmpty() ? null : new Organisation(office.kind, office.id, office.name, left, null);
        office.known.clear();
        for (LivingEntity one : its.members()) office.known.add(one.getUUID());
        return its;
    }

    /** How long something on this key lasts: half as long for one who has nobody to do it for them. */
    static int lasting(LivingEntity caster, int ticks) {
        return staff(caster).isEmpty() ? ticks / 2 : ticks;
    }

    static float damageFactor(LivingEntity caster) {
        return 1f + STAFF_DAMAGE * Math.min(STAFF_MOST, staff(caster).size());
    }

    static float shelterFactor(LivingEntity caster) {
        return 1f - STAFF_SHELTER * Math.min(STAFF_MOST, staff(caster).size());
    }

    // =========================
    // Take Office
    // =========================

    static AbilityWheel.Result takeOffice(ServerPlayer player, ServerLevel sl) {
        List<Organisation> open = offices(player, sl);
        Office now = OFFICES.get(player.getUUID());
        if (now != null) open.removeIf(its -> its.kind().equals(now.kind) && its.id().equals(now.id));
        if (open.isEmpty()) return SecondLaw.refuse(player, "You speak for " + name(now) + " already, and there is nobody else here to speak for.");
        if (open.size() == 1) {
            take(player, sl, open.getFirst());
            return AbilityWheel.Result.DONE;
        }
        AbilityList list = AbilityList.create("second_law_office").title("Whom do you speak for?");
        for (Organisation its : open) list.row(SecondLawFx.WHEEL + "take_office", its.name(), its.members().size() + (its.members().size() == 1 ? " member" : " members"));
        list.onPick((who, picks) -> {
            if (picks.isEmpty() || !(who.level() instanceof ServerLevel here) || here != sl || !who.isAlive()) return;
            if (Spells.paySpirituality(who, OFFICE_COST)) take(who, sl, open.get(picks.getFirst()));
        }).open(player);
        return AbilityWheel.Result.FREE;                                        // paid for when one is chosen
    }

    /** What they could speak for here: their team, the village they stand in and, from Vermin on, a pack they look at or stand near. */
    static List<Organisation> offices(ServerPlayer player, ServerLevel sl) {
        List<Organisation> open = new ArrayList<>();
        Organisation team = Organisations.of(player), village = Organisations.villageAt(sl, player.blockPosition(), null);
        if (team != null) open.add(team);
        if (village != null) open.add(village);
        Organisation pack = SecondLaw.isSecondLaw(player, SecondLaw.VERMIN) ? packNear(player, sl) : null;
        if (pack != null) open.add(pack);
        return open;
    }

    private static @Nullable Organisation packNear(ServerPlayer player, ServerLevel sl) {
        Organisation aimed = packOf(Spells.aimEnemy(player, sl, PACK_AIM));
        if (aimed != null) return aimed;
        List<LivingEntity> near = Spells.livingAround(player, sl, player.position(), PACK_NEAR);
        near.removeIf(one -> !(one instanceof Enemy));
        near.sort(Comparator.comparingDouble(player::distanceToSqr));
        for (LivingEntity one : near.subList(0, Math.min(8, near.size()))) {
            Organisation its = packOf(one);
            if (its != null) return its;
        }
        return null;
    }

    private static @Nullable Organisation packOf(@Nullable LivingEntity one) {
        Organisation its = one == null ? null : Organisations.of(one);
        return its != null && (its.kind().equals(Organisations.PACK) || its.kind().equals(Organisations.RAID)) ? its : null;
    }

    static void take(ServerPlayer player, ServerLevel sl, Organisation its) {
        Set<UUID> known = new HashSet<>();
        for (LivingEntity one : its.members()) known.add(one.getUUID());
        Office office = new Office(its.kind(), its.id(), its.name(), known);
        OFFICES.put(player.getUUID(), office);
        STAFF.remove(player.getUUID());
        if (office.isPack()) for (LivingEntity one : its.members()) {
            Provoked.forgive(one, player);
            if (one instanceof Mob mob) Hollow.forget(mob, player);
        }
        List<LivingEntity> staff = staff(player);
        SecondLawFx.takeOffice(sl, player, staff);
        player.sendOverlayMessage(Component.literal("You speak for " + name(office) + " now. Staff near: " + staff.size()));
    }

    /** A pack takes whoever speaks for it for one of its own, until they strike it. */
    static boolean takesForItsOwn(LivingEntity mob, LivingEntity target) {
        if (OFFICES.isEmpty() || !(target instanceof Player)) return false;
        Office office = OFFICES.get(target.getUUID());
        return office != null && office.isPack() && office.known.contains(mob.getUUID());
    }

    /** They struck one of the pack they speak for: it knows them now. */
    private static void struck(LivingEntity attacker, LivingEntity victim) {
        if (!(attacker instanceof ServerPlayer player) || !takesForItsOwn(victim, player) || Hollow.isHollowOf(victim, player)) return;
        Office office = OFFICES.remove(player.getUUID());
        STAFF.remove(player.getUUID());
        Spells.tell(player, Component.literal("You struck " + name(office) + ". They know now that you are not one of them."));
    }

    /** They hold office for this kind of organisation, but not for this one. */
    static boolean speaksForAnother(LivingEntity caster, Organisation its) {
        Office office = OFFICES.get(caster.getUUID());
        return office != null && office.kind.equals(its.kind()) && !office.id.equals(its.id());
    }

    private static String name(@Nullable Office office) {
        if (office == null) return "nobody";
        if (office.isTeam()) return "your team";
        return office.kind.equals(Organisations.VILLAGE) ? "this village" : "the " + office.name;
    }

    /** 'player' is null in the /sequence guide, which tells nobody in particular. */
    static String officeDescription(@Nullable ServerPlayer player) {
        String what = "Choose who you speak for: your team, or the village you stand in"
                + (player == null ? ", or from Vermin (7) a hostile pack, which takes you for one of its own until you strike it"
                : SecondLaw.isSecondLaw(player, SecondLaw.VERMIN) ? ", or a hostile pack, which takes you for one of its own until you strike it" : "")
                + ". Its members within 32 blocks are your staff: each gives you 4% more damage and 3% less damage taken, ten at most."
                + " With none near, everything on this key lasts half as long.";
        if (player == null) return what;
        Office office = OFFICES.get(player.getUUID());
        int staff = staff(player).size();
        return what + " Now you speak for " + (office == null ? "nobody" : name(office).replace("this village", "a village")) + ", with " + staff + " staff near.";
    }

    // =========================
    // Pending Approval
    // =========================

    static AbilityWheel.Result pendingApproval(ServerPlayer player, ServerLevel sl) {
        LivingEntity enemy = Spells.aimEnemy(player, sl, PENDING_RANGE);
        if (enemy == null) return SecondLaw.refuse(player, "Look at the enemy whose blows you want filed.");
        HudTimer.show(player, PENDING_TIMER, "Pending", file(player, enemy, sl), INK);
        return AbilityWheel.Result.DONE;
    }

    /** What 'enemy' does to the caster and their staff is filed from now on. One enemy at a time. Returns for how long. */
    static int file(LivingEntity caster, LivingEntity enemy, ServerLevel sl) {
        int ticks = lasting(caster, PENDING_TICKS);
        FiledDamage before = PENDING.remove(caster.getUUID());
        if (before != null) before.stop();
        PENDING.put(caster.getUUID(), FiledDamage.on(enemy)
                .against(victim -> caster.isAlive() && (victim == caster || staff(caster).contains(victim)))
                .lasts(ticks).due(PENDING_DUE)
                .deniedIf(SecondLawOffice::isDenied)
                .onFiled(blow -> SecondLawFx.filed(sl, blow.victim(), PENDING_DUE))
                .onDenied(blow -> SecondLawFx.denied(sl, blow.victim()))
                .onDue(blow -> SecondLawFx.approved(sl, blow.victim()))
                .start());
        SecondLawFx.pendingApproval(sl, caster, enemy, ticks);
        return ticks;
    }

    /** Denied: whoever it hit is 6 blocks from there, or the attacker is dead, held or silenced. */
    static boolean isDenied(FiledDamage.Blow blow) {
        LivingEntity by = blow.attacker();
        return blow.moved() >= PENDING_MOVED || !by.isAlive() || by.isRemoved() || Silence.isSilenced(by)
                || Root.has(by, RootRestriction.MOVE) || Root.has(by, RootRestriction.ATTACK) || Freeze.isFrozen(by) || Slumber.isAsleep(by);
    }

    // =========================
    // Pass It Down
    // =========================

    static AbilityWheel.Result passItDown(ServerPlayer player, ServerLevel sl) {
        if (staff(player).isEmpty()) return SecondLaw.refuse(player, "You have no staff near to pass it down to.");
        passDown(player, sl);
        HudTimer.show(player, PASS_TIMER, "Pass It Down", PASS_TICKS, INK);
        return AbilityWheel.Result.DONE;
    }

    static void passDown(LivingEntity caster, ServerLevel sl) {
        int ticks = lasting(caster, PASS_TICKS);
        PASSING.put(caster.getUUID(), sl.getGameTime() + ticks);
        SecondLawFx.passItDown(sl, caster, ticks);
    }

    /** Half of what a blow comes to is taken by the healthiest of the staff, down to one heart. Returns what is left for the caster. */
    static float shared(LivingEntity caster, float amount) {
        if (!(caster.level() instanceof ServerLevel sl) || PASSING.getOrDefault(caster.getUUID(), 0L) <= sl.getGameTime()) return amount;
        LivingEntity heir = null;
        for (LivingEntity one : staff(caster)) {
            if (one.isInvulnerable() || one instanceof Player player && player.getAbilities().invulnerable) continue;
            if (heir == null || one.getHealth() > heir.getHealth()) heir = one;
        }
        float passed = heir == null ? 0f : Math.min(amount * PASS_SHARE, heir.getHealth() - PASS_LEAVES);
        if (passed <= 0f) return amount;
        // simply gone, not a blow of its own: nothing makes it more, so it can never kill
        heir.setHealth(heir.getHealth() - passed);
        sl.broadcastDamageEvent(heir, sl.damageSources().magic());
        SecondLawFx.passed(sl, caster, heir);
        return amount - passed;
    }

    // =========================
    // Loophole
    // =========================

    static AbilityWheel.Result loophole(ServerPlayer player, ServerLevel sl) {
        HudTimer.show(player, LOOPHOLE_TIMER, "Loophole", findLoophole(player, sl), PAPER);
        return AbilityWheel.Result.DONE;
    }

    /** The next thing that would bind them does not. Returns how long it waits for one. */
    static int findLoophole(LivingEntity caster, ServerLevel sl) {
        int ticks = lasting(caster, LOOPHOLE_WAITS);
        Way way = new Way();
        way.until = sl.getGameTime() + ticks;
        LOOPHOLES.put(caster.getUUID(), way);
        SecondLawFx.loophole(sl, caster, ticks);
        return ticks;
    }

    /**
     * Whether their Loophole takes them out of what binds them now. Ask it only when something really would: the first
     * 'what' that asks is the one they slip, for 10 seconds, and nothing else is.
     */
    static boolean slips(@Nullable LivingEntity who, String what) {
        if (LOOPHOLES.isEmpty() || who == null || !(who.level() instanceof ServerLevel sl)) return false;
        Way way = LOOPHOLES.get(who.getUUID());
        if (way == null || way.until <= sl.getGameTime()) return false;
        if (way.slips != null) return way.slips.equals(what);
        int ticks = lasting(who, LOOPHOLE_TICKS);
        way.slips = what;
        way.until = sl.getGameTime() + ticks;
        SecondLawFx.loopholeUsed(sl, who, ticks);
        if (who instanceof ServerPlayer player) {
            HudTimer.show(player, LOOPHOLE_TIMER, "Slipping", ticks, INK);
            player.sendOverlayMessage(Component.literal("That does not apply to you."));
        }
        return true;
    }

    /** They slip this already: asks without using the Loophole up. */
    static boolean isSlipping(@Nullable LivingEntity who, String what) {
        if (LOOPHOLES.isEmpty() || who == null || who.level().isClientSide()) return false;
        Way way = LOOPHOLES.get(who.getUUID());
        return way != null && what.equals(way.slips) && way.until > who.level().getGameTime();
    }

    static final String HOLD = "hold", CONTRACT = "contract", GROUND = "ground:";

    private static void hookLoophole() {
        // holds and silences: Root is asked all the time, so only a root that is really there uses the Loophole up
        Root.addImmunity((who, restriction) -> !LOOPHOLES.isEmpty() && (isSlipping(who, HOLD)
                || (Root.ticksLeft(who, restriction) > 0 || Seal.isSealed(who) && (restriction == RootRestriction.ABILITIES || restriction == RootRestriction.TELEPORT))
                && !SecondLawPatient.inBed(who) && slips(who, HOLD)));
        Freeze.addImmunity(who -> slips(who, HOLD));
        Slumber.addImmunity(who -> slips(who, HOLD));
        AbilityLock.addImmunity(who -> slips(who, HOLD));
        // rules and domains: a Decree, a Zone, an Enclosure and an abolished rule all ask here once they have caught someone
        Zone.addEscape((owner, who) -> !LOOPHOLES.isEmpty() && LOOPHOLES.containsKey(who.getUUID()) && Spells.isEnemy(owner, who)
                && slips(who, GROUND + owner.getUUID()));
        SoulPact.addEscape(who -> slips(who, CONTRACT));
    }

    // =========================
    // Read the Superior
    // =========================

    static AbilityWheel.Result readTheSuperior(ServerPlayer player, ServerLevel sl) {
        LivingEntity superior = superior(player, sl);
        if (superior == null) return SecondLaw.refuse(player, "There is nobody here to read.");
        int ticks = lasting(player, READ_TICKS);
        READING.put(player.getUUID(), new Reading(superior, sl.getGameTime() + ticks));
        HudTimer.show(player, READ_TIMER, "Reading", ticks, PAPER);
        read(player, sl, superior);
        return AbilityWheel.Result.DONE;
    }

    /** The strongest creature within 48 blocks that is not on their side: the lowest Sequence, then the most health. */
    static @Nullable LivingEntity superior(LivingEntity caster, ServerLevel sl) {
        LivingEntity best = null;
        for (LivingEntity one : Spells.livingAround(caster, sl, caster.position(), READ_RANGE)) {
            if (one == caster || one instanceof ArmorStand || Spells.isFriend(caster, one) || !Spells.canBeChosen(caster, one) || Information.blocked(caster, one)) continue;
            if (best == null || stronger(one, best)) best = one;
        }
        return best;
    }

    private static boolean stronger(LivingEntity one, LivingEntity other) {
        int gap = SequenceGap.sequenceOf(one) - SequenceGap.sequenceOf(other);
        return gap < 0 || gap == 0 && one.getHealth() > other.getHealth();
    }

    private static void read(ServerPlayer player, ServerLevel sl, LivingEntity superior) {
        List<LivingEntity> commands = commandedBy(superior);
        LivingEntity next = huntedBy(superior);
        SecondLawFx.readSuperior(player, sl, superior, commands, next);
        String sequence = Beyonders.isBeyonder(superior) ? " (Sequence " + Beyonders.sequenceOf(superior) + ")" : "";
        String whom = next == null ? "nobody" : next == player ? "you" : next.getDisplayName().getString();
        String act = aboutTo(superior, sl);
        player.sendOverlayMessage(Component.literal(superior.getDisplayName().getString() + sequence + ": commands " + commands.size()
                + ", strikes " + whom + " next" + (act.isEmpty() ? "" : ", " + act)));
    }

    /** Whoever serves it, and whoever follows it as the leader of their pack. */
    static List<LivingEntity> commandedBy(LivingEntity superior) {
        Organisation its = Organisations.of(superior);
        if (its == null) return List.of();
        List<LivingEntity> found = new ArrayList<>(its.members());
        found.removeIf(one -> one == superior || its.leader() != superior && Organisations.masterOf(one) != superior);
        return found;
    }

    static @Nullable LivingEntity huntedBy(LivingEntity superior) {
        if (!(superior instanceof Mob mob)) {
            boolean lately = superior.tickCount - superior.getLastHurtMobTimestamp() <= READ_FRESH;
            LivingEntity last = lately ? superior.getLastHurtMob() : null;
            return last != null && last.isAlive() ? last : null;
        }
        if (mob.getTarget() != null) return mob.getTarget();
        var brain = mob.getBrain();
        return brain.hasMemoryValue(MemoryModuleType.ATTACK_TARGET) ? brain.getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null) : null;
    }

    /** "about to cast Fireball", or "" when nothing can be told. */
    static String aboutTo(LivingEntity superior, ServerLevel sl) {
        if (superior instanceof Creeper creeper && creeper.getSwellDir() > 0) return "about to burst";
        if (Threats.drawing(superior)) return "about to shoot";
        if (superior instanceof SpellcasterIllager caster && caster.isCastingSpell()) return "about to finish a spell";
        if (superior instanceof Mob mob) {
            MobAbility next = MobCasting.likelyNext(mob, sl);
            return next == null ? "" : "about to cast " + next.name();
        }
        Casts.Cast last = Casts.last(superior);
        return last == null || last.age(sl) > READ_FRESH ? "" : "last cast " + last.name();
    }

    // =========================
    // Moments
    // =========================

    @Override public void tick(ServerPlayer player, ServerLevel sl) {
        if (READING.isEmpty() || player.tickCount % READ_EVERY != 0) return;
        Reading reading = READING.get(player.getUUID());
        if (reading == null) return;
        LivingEntity superior = reading.superior;
        if (reading.until <= sl.getGameTime() || !superior.isAlive() || superior.isRemoved() || superior.level() != sl
                || superior.distanceToSqr(player) > READ_RANGE * READ_RANGE * 2 || Information.blocked(player, superior)) {
            READING.remove(player.getUUID());
            HudTimer.hide(player, READ_TIMER);
            return;
        }
        read(player, sl, superior);
    }

    /** Whoever has joined the organisation since is known by the next second. */
    @Override public void second(ServerPlayer player, ServerLevel sl) {
        if (OFFICES.containsKey(player.getUUID())) staff(player);
    }

    @Override public void serverTick(long time) {
        if (time % 200 != 0) return;
        PASSING.values().removeIf(until -> until <= time);
        LOOPHOLES.values().removeIf(way -> way.until <= time);
        PENDING.values().removeIf(filing -> !filing.isOpen());
        STAFF.values().removeIf(counted -> time - counted.time > 200);
    }

    @Override public void hurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (event.getSource().getEntity() instanceof LivingEntity attacker && attacker != victim && SecondLaw.isSecondLaw(attacker, SecondLaw.SECRETARY)) {
            event.setAmount(event.getAmount() * damageFactor(attacker));
        }
        if (SecondLaw.isSecondLaw(victim, SecondLaw.SECRETARY)) event.setAmount(event.getAmount() * shelterFactor(victim));
    }

    @Override public void damaged(LivingDamageEvent event) {
        if (event.getAmount() <= 0f) return;
        LivingEntity victim = event.getEntity();
        if (event.getSource().getEntity() instanceof LivingEntity attacker && attacker != victim && !Cases.isStrainDamage(event.getSource())) struck(attacker, victim);
        if (!PASSING.isEmpty() && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) event.setAmount(shared(victim, event.getAmount()));
    }

    @Override public void died(LivingDeathEvent event) {
        forget(event.getEntity());
    }

    private static void forget(LivingEntity who) {
        UUID id = who.getUUID();
        OFFICES.remove(id);
        STAFF.remove(id);
        PASSING.remove(id);
        LOOPHOLES.remove(id);
        READING.remove(id);
        FiledDamage filing = PENDING.remove(id);
        if (filing != null) filing.stop();
    }

    @Override public void clearState(Player player) {
        forget(player);
        for (String timer : List.of(PENDING_TIMER, PASS_TIMER, LOOPHOLE_TIMER, READ_TIMER)) HudTimer.hide(player, timer);
    }

    @Override public void leaves(ServerPlayer player) {
        forget(player);
    }

    @Override public void stops() {
        OFFICES.clear();
        STAFF.clear();
        PASSING.clear();
        LOOPHOLES.clear();
        READING.clear();
        PENDING.clear();
    }
}
