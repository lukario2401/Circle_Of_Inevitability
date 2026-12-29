package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.LowSequenceCosts;
import net.lukario.circleofinevitability.combat.AimCreature;
import net.lukario.circleofinevitability.combat.CertainDamage;
import net.lukario.circleofinevitability.combat.Dodge;
import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Threats;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Connection;
import net.lukario.circleofinevitability.status.FateThreads;
import net.lukario.circleofinevitability.status.Silence;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

/**
 * Key 1 of the Eternal Edict Pathway, Fate Sensation (Dreamless, Sequence 9): feeling who is near and who hunts you,
 * plucking a thread out of an enemy, following a thread to what it is tied to, and stepping out of a blow before it
 * falls.
 *
 * Follow the Thread offers whatever its registry finds. One more thing to be led to is one call, in a static block:
 *
 *   EternalEdictSensation.addLead(player -> List.of(new Lead("My tower", "a place you marked", p -> new Place(level, at))));
 */
public final class EternalEdictSensation {

    static final int FLOW_COST = LowSequenceCosts.SEQ9_LIGHT;
    static final int FLOW_TICKS = 200;
    static final double FLOW_RADIUS = 24, FLOW_RADIUS_PER_SEQUENCE = 4, FLOW_RADIUS_MOST = 40;
    static final double FLOW_AIM = 20;                          // degrees round the crosshair
    /** Outlines and hunters' threads are drawn once a second and last a little longer, so they do not blink. */
    static final int SHOWN_TICKS = 30;

    static final int PLUCK_COST = LowSequenceCosts.SEQ9_LIGHT;
    static final double PLUCK_RANGE = 16, PLUCK_RANGE_PER_SEQUENCE = 2;
    static final float PLUCK_DAMAGE = 3;
    static final int PLUCK_HUSH = 10;
    static final int PLUCK_FUSE = 20;                           // a creeper's fuse burns backwards this long

    static final int FOLLOW_COST = LowSequenceCosts.SEQ9_LIGHT;
    static final int FOLLOW_TICKS = 1200;
    static final int FOLLOW_CREATURES = 8;
    static final double FOLLOW_HUNTERS = 64;
    static final double FOLLOW_ENDS = 3;

    static final int CHANGE_COST = LowSequenceCosts.SEQ9_NORMAL;
    static final int CHANGE_TICKS = 160;
    static final double CHANGE_STEP = 2.5, CHANGE_LIFT = 0.25;

    private static final String FLOW = "blade_of_fate_flow", FOLLOW = "blade_of_fate_follow", CHANGE = "blade_of_fate_change",
            CHANGE_LEFT = "blade_of_fate_change_left";

    // =========================
    // Leads
    // =========================

    /** Where a thread ends: a spot in a world. */
    public record Place(ResourceKey<Level> level, Vec3 at) {}

    /** Something a thread can lead to. 'where' is asked again and again while it is followed; null: the thread is lost. */
    public record Lead(String icon, String name, String detail, Function<ServerPlayer, @Nullable Place> where) {
        /** With the plain icon of a thread. */
        public Lead(String name, String detail, Function<ServerPlayer, @Nullable Place> where) {
            this(EternalEdictFx.SMALL + "thread", name, detail, where);
        }
    }

    private static final List<Function<ServerPlayer, List<Lead>>> LEADS = new ArrayList<>();
    private static final PlayerMap<Lead> FOLLOWING = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);

    /** Once, in a static block: one more kind of thing Follow the Thread can lead to. */
    public static void addLead(Function<ServerPlayer, List<Lead>> finder) {
        LEADS.add(finder);
    }

    static {
        addLead(EternalEdictSensation::creatures);
        addLead(EternalEdictSensation::hunter);
        addLead(EternalEdictSensation::bed);
        addLead(EternalEdictSensation::death);
    }

    private EternalEdictSensation() {}

    // =========================
    // Feel the Flow
    // =========================

    static AbilityWheel.Result feelTheFlow(ServerPlayer player, ServerLevel sl) {
        double radius = flowRadius(player);
        Timers.start(player, FLOW, FLOW_TICKS);
        HudTimer.show(player, FLOW, "Feel the Flow", FLOW_TICKS, EternalEdictFx.RIVER & 0xFFFFFF);
        EternalEdictFx.feelTheFlow(sl, player, radius);
        flow(player, sl);
        LivingEntity target = AimCreature.pick(player, sl, FLOW_RADIUS, FLOW_AIM);
        if (target == null) {
            List<LivingEntity> enemies = Spells.enemiesAround(player, sl, player.position(), radius);
            enemies.removeIf(e -> !Spells.canBeChosen(player, e));
            target = Spells.nearest(enemies, player);
        }
        if (target != null) EternalEdict.gather(player, target, 1);
        return AbilityWheel.Result.DONE;
    }

    static double flowRadius(LivingEntity caster) {
        int past = Math.round((EternalEdict.growth(caster, EternalEdict.DREAMLESS) - 1) / EternalEdict.GROWTH_PER_SEQUENCE);
        return Math.min(FLOW_RADIUS_MOST, FLOW_RADIUS + FLOW_RADIUS_PER_SEQUENCE * past);
    }

    /** One second of it: every life near shows, and those that hunt the player are pointed out. How many hunt them. */
    static int flow(ServerPlayer player, ServerLevel sl) {
        double radius = flowRadius(player);
        Set<UUID> threatening = new HashSet<>();
        for (Threats.Threat threat : Threats.incoming(player, sl, radius, 20)) {
            if (threat.source() instanceof LivingEntity one) threatening.add(one.getUUID());
            else if (threat.source() instanceof Projectile shot && shot.getOwner() instanceof LivingEntity one) threatening.add(one.getUUID());
        }
        int hunters = 0;
        for (LivingEntity one : Spells.livingAround(player, sl, player.position(), radius)) {
            if (Concealment.isHidden(one) || Information.blocked(player, one)) continue;
            EntitySight.show(player, one, SHOWN_TICKS);
            if (!threatening.contains(one.getUUID()) && !(one instanceof Mob mob && LoseTrack.isTargeting(mob, player))) continue;
            hunters++;
            EternalEdictFx.huntsYou(player, one, SHOWN_TICKS);
        }
        player.sendOverlayMessage(Component.literal(hunters == 0 ? "Nothing hunts you." : hunters == 1 ? "One of them hunts you."
                : number(hunters) + " of them hunt you.").withStyle(hunters == 0 ? ChatFormatting.GRAY : ChatFormatting.RED));
        return hunters;
    }

    private static String number(int n) {
        String[] words = {"None", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten"};
        return n < words.length ? words[n] : Integer.toString(n);
    }

    // =========================
    // Pluck a Thread
    // =========================

    static AbilityWheel.Result pluck(ServerPlayer player, ServerLevel sl) {
        int past = Math.round((EternalEdict.growth(player, EternalEdict.DREAMLESS) - 1) / EternalEdict.GROWTH_PER_SEQUENCE);
        LivingEntity target = Spells.aimEnemy(player, sl, PLUCK_RANGE + PLUCK_RANGE_PER_SEQUENCE * past);
        if (target == null) return EternalEdict.refuse(player, "Look at the enemy whose thread you want to pluck.");
        pluck(player, target, sl);
        return AbilityWheel.Result.DONE;
    }

    /** The thread is plucked: a small wound, whatever it prepared is gone, and a thread of it is in the caster's hand. */
    static void pluck(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        EternalEdictFx.pluck(sl, caster, target);
        interrupt(target, sl);
        Spells.strike(caster, target, PLUCK_DAMAGE * EternalEdict.growth(caster, EternalEdict.DREAMLESS) * EternalEdict.grip(caster, target));
        if (target.isAlive()) EternalEdict.gather(caster, target, 1);
    }

    /** A drawn bow, a spell half cast, a channel, a burning fuse: it has to start again. */
    static void interrupt(LivingEntity target, ServerLevel sl) {
        target.stopUsingItem();
        Silence.apply(target, Spells.holdLength(target, PLUCK_HUSH));               // ends channels, and mobs' casts
        if (!(target instanceof Mob mob)) return;
        for (WrappedGoal goal : List.copyOf(mob.goalSelector.getAvailableGoals())) if (goal.isRunning()) goal.stop();
        if (mob instanceof Creeper creeper && creeper.getSwellDir() > 0) {
            creeper.setSwellDir(-1);
            Later.times(sl, 1, 1, Spells.holdLength(mob, PLUCK_FUSE), i -> {
                if (creeper.isAlive()) creeper.setSwellDir(-1);
            });
        }
    }

    // =========================
    // Follow the Thread
    // =========================

    static AbilityWheel.Result follow(ServerPlayer player, ServerLevel sl) {
        List<Lead> leads = leads(player);
        if (leads.isEmpty()) return EternalEdict.refuse(player, "Your fate is tied to nothing yet. Gather a thread of something first.");
        AbilityList list = AbilityList.create("blade_of_fate_follow").title("Follow the Thread").hint("Only you see where it leads");
        for (Lead lead : leads) list.row(lead.icon, lead.name, lead.detail);
        list.onPick((p, picks) -> {
            if (picks.isEmpty() || !(p.level() instanceof ServerLevel)) return;
            Lead lead = leads.get(picks.getFirst());
            if (lead.where.apply(p) == null) {
                EternalEdict.refuse(p, "That thread has gone slack.");
                return;
            }
            if (Spells.paySpirituality(p, FOLLOW_COST)) followLead(p, lead);
        }).open(player);
        return AbilityWheel.Result.FREE;
    }

    /** Everything a thread could lead this player to now. */
    static List<Lead> leads(ServerPlayer player) {
        List<Lead> all = new ArrayList<>();
        for (var finder : LEADS) all.addAll(finder.apply(player));
        return all;
    }

    static void followLead(ServerPlayer player, Lead lead) {
        FOLLOWING.put(player, lead);
        Timers.start(player, FOLLOW, FOLLOW_TICKS);
        HudTimer.show(player, FOLLOW, "Following", FOLLOW_TICKS, EternalEdictFx.SILVER & 0xFFFFFF);
        lead(player, true);
    }

    static boolean isFollowing(ServerPlayer player) {
        return FOLLOWING.has(player);
    }

    /** Half a second of being led. 'say': the distance is said too. */
    static void lead(ServerPlayer player, boolean say) {
        Lead lead = FOLLOWING.get(player);
        if (lead == null) return;
        if (!Timers.active(player, FOLLOW)) {
            endFollowing(player, null);
            return;
        }
        Place place = lead.where.apply(player);
        if (place == null) {
            endFollowing(player, "The thread to " + lead.name + " goes slack. There is nothing at its end.");
            return;
        }
        if (place.level != player.level().dimension()) {
            if (say) player.sendOverlayMessage(Component.literal("The thread to " + lead.name + " leaves this world for " + world(place.level) + ".").withStyle(ChatFormatting.GRAY));
            return;
        }
        double distance = player.position().distanceTo(place.at);
        if (distance <= FOLLOW_ENDS) {
            endFollowing(player, "The thread ends here: " + lead.name + ".");
            return;
        }
        EternalEdictFx.leads(player, place.at);
        if (say) player.sendOverlayMessage(Component.literal(lead.name + ": " + Math.round(distance) + " blocks").withStyle(ChatFormatting.GRAY));
    }

    private static void endFollowing(ServerPlayer player, @Nullable String why) {
        FOLLOWING.remove(player);
        Timers.clear(player, FOLLOW);
        HudTimer.hide(player, FOLLOW);
        if (why != null) player.sendOverlayMessage(Component.literal(why).withStyle(ChatFormatting.GRAY));
    }

    /** "the Nether", "the End", "another world". */
    static String world(ResourceKey<Level> level) {
        if (level == Level.OVERWORLD) return "the Overworld";
        if (level == Level.NETHER) return "the Nether";
        if (level == Level.END) return "the End";
        return level.identifier().getPath().replace('_', ' ');
    }

    private static String away(ServerPlayer player, Place place) {
        return place.level != player.level().dimension() ? "in " + world(place.level)
                : Math.round(player.position().distanceTo(place.at)) + " blocks";
    }

    /** The creatures whose threads the player holds, most threads first. */
    private static List<Lead> creatures(ServerPlayer player) {
        List<Lead> found = new ArrayList<>();
        for (FateThreads.Hold hold : FateThreads.of(player)) {
            if (found.size() >= FOLLOW_CREATURES) break;
            UUID id = hold.target();
            Place now = whereIs(player, id);
            if (now == null) continue;
            found.add(new Lead(EternalEdictFx.SMALL + "lead_creature", hold.name(), hold.count() + (hold.count() == 1 ? " thread, " : " threads, ") + away(player, now), p -> whereIs(p, id)));
        }
        return found;
    }

    /** Where a creature is, or was last seen while a thread of it is still held; null when it is gone. */
    private static @Nullable Place whereIs(ServerPlayer player, UUID id) {
        LivingEntity one = Connection.find(player.level().getServer(), id);
        if (one != null) return one.isAlive() ? new Place(one.level().dimension(), one.position()) : null;
        FateThreads.Hold hold = FateThreads.hold(player, id);
        return hold == null || hold.level() == null ? null : new Place(hold.level(), hold.lastSeen());
    }

    private static List<Lead> hunter(ServerPlayer player) {
        List<Mob> hunting = LoseTrack.chasing(player, FOLLOW_HUNTERS);
        if (hunting.isEmpty()) return List.of();
        UUID id = hunting.getFirst().getUUID();
        Place now = whereIs(player, id);
        return now == null ? List.of() : List.of(new Lead(EternalEdictFx.SMALL + "lead_hunter", hunting.getFirst().getDisplayName().getString(), "hunts you, " + away(player, now), p -> whereIs(p, id)));
    }

    private static List<Lead> bed(ServerPlayer player) {
        var respawn = player.getRespawnConfig();
        if (respawn == null) return List.of();
        Place place = new Place(respawn.respawnData().dimension(), Vec3.atBottomCenterOf(respawn.respawnData().pos()));
        return List.of(new Lead(EternalEdictFx.SMALL + "lead_bed", "Your bed", away(player, place), p -> place));
    }

    private static List<Lead> death(ServerPlayer player) {
        return player.getLastDeathLocation().map(death -> {
            Place place = new Place(death.dimension(), Vec3.atBottomCenterOf(death.pos()));
            return List.of(new Lead(EternalEdictFx.SMALL + "lead_death", "Where you last died", away(player, place), p -> place));
        }).orElse(List.of());
    }

    // =========================
    // Feel the Change
    // =========================

    static AbilityWheel.Result feelTheChange(ServerPlayer player, ServerLevel sl) {
        feelTheChange((LivingEntity) player, sl);
        return AbilityWheel.Result.DONE;
    }

    static void feelTheChange(LivingEntity caster, ServerLevel sl) {
        Timers.start(caster, CHANGE, CHANGE_TICKS);
        caster.getPersistentData().putInt(CHANGE_LEFT, blows(caster));
        showChange(caster);
        EternalEdictFx.feelTheChange(sl, caster, CHANGE_TICKS);
    }

    /** How many blows this one steps out of with one cast. */
    static int blows(LivingEntity caster) {
        return EternalEdict.isEternalEdict(caster, EternalEdict.FATEBENDER) ? 3 : EternalEdict.isEternalEdict(caster, EternalEdict.FATE_PRYER) ? 2 : 1;
    }

    static int changeLeft(LivingEntity caster) {
        return Timers.active(caster, CHANGE) ? caster.getPersistentData().getIntOr(CHANGE_LEFT, 0) : 0;
    }

    private static void showChange(LivingEntity caster) {
        if (!(caster instanceof ServerPlayer player)) return;
        int left = changeLeft(player);
        if (left > 0) HudTimer.show(player, CHANGE, left == 1 ? "Next blow" : "Next " + left + " blows", Timers.left(player, CHANGE), EternalEdictFx.SILVER & 0xFFFFFF);
        else HudTimer.hide(player, CHANGE);
    }

    static String changeDescription(@Nullable ServerPlayer player) {
        int blows = player == null ? 1 : blows(player);
        return "Feel the blow before it falls. In the next " + CHANGE_TICKS / 20 + " seconds you step out of the next "
                + (blows == 1 ? "blow or shot" : blows + " blows or shots") + " and gather a thread of whoever struck. "
                + "You cannot step away while you are held in place" + (blows >= 3 ? "." : ", and stronger Sequences step out of more.");
    }

    /** Steps out of the blow, if this one feels it coming. True stops the blow. */
    static boolean attacked(LivingAttackEvent event) {
        LivingEntity who = event.getEntity();
        int left = changeLeft(who);
        if (left <= 0 && !(event.getSource().getDirectEntity() instanceof Projectile)) return false;
        DamageSource source = event.getSource();
        if (source.getDirectEntity() instanceof Projectile shot && Dodge.dodged(who, shot)) return true;   // it flies on through where they stood
        if (left <= 0 || !avoidable(who, source) || who.invulnerableTime > 10 || !Dodge.free(who) || Root.has(who, RootRestriction.MOVE)) return false;
        if (!(who.level() instanceof ServerLevel sl)) return false;
        Vec3 from = who.position();
        Vec3 side = side(who, source);
        // cornered: they still lean out of it, only without going anywhere
        boolean stepped = Dodge.leap(who, sl, side, CHANGE_STEP, CHANGE_LIFT);
        if (source.getDirectEntity() instanceof Projectile shot) Dodge.remember(who, shot);
        who.getPersistentData().putInt(CHANGE_LEFT, left - 1);
        if (left <= 1) Timers.clear(who, CHANGE);
        showChange(who);
        EternalEdictFx.steppedOut(sl, who, from, stepped ? from.add(side.scale(CHANGE_STEP)) : from);
        if (source.getEntity() instanceof LivingEntity attacker && attacker != who) EternalEdict.gather(who, attacker, 1);
        return true;
    }

    /** Whether Feel the Change is ready to step out of the next blow for them. */
    public static boolean isFeelingTheChange(LivingEntity one) {
        return changeLeft(one) > 0;
    }

    /** A blow or a shot of someone else that is not certain to land: Feel the Change and Read Ahead (the Fate Spindle's too) can turn it. */
    public static boolean avoidable(LivingEntity victim, DamageSource source) {
        return Dodge.catchable(source) && source.getEntity() != victim && !Spells.isPiercing(victim) && !source.is(CertainDamage.TYPE);
    }

    private static Vec3 side(LivingEntity who, DamageSource source) {
        boolean left = who.getRandom().nextBoolean();
        if (source.getDirectEntity() instanceof Projectile shot) {
            Vec3 across = Dodge.acrossShot(shot, left);
            if (across.lengthSqr() > 1e-4) return across;
        }
        Vec3 from = source.getSourcePosition();
        Vec3 away = Dodge.awayFrom(who, from == null ? who.position() : from);
        return Spells.turned(away, left ? 70 : -70).normalize();
    }

    // =========================
    // Time
    // =========================

    static void tick(ServerPlayer player, ServerLevel sl) {
        if (player.tickCount % 20 == 0 && Timers.active(player, FLOW)) flow(player, sl);
        if (player.tickCount % 10 == 0) lead(player, player.tickCount % 20 == 0);
    }

    static void hurt(LivingHurtEvent event) {}

    static void clearState(Player player) {
        FOLLOWING.remove(player);
        for (String timer : List.of(FLOW, FOLLOW, CHANGE)) {
            Timers.clear(player, timer);
            HudTimer.hide(player, timer);
        }
        player.getPersistentData().remove(CHANGE_LEFT);
    }
}
