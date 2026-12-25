package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict;

import net.lukario.circleofinevitability.combat.AimCreature;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityMenu;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.BentFate;
import net.lukario.circleofinevitability.status.Connection;
import net.lukario.circleofinevitability.status.DamageLink;
import net.lukario.circleofinevitability.status.FateThreads;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Key 6 of the Eternal Edict Pathway, Fatebending (Fatebender, Sequence 4): bending someone's fate until everything goes
 * wrong or right for them (status/BentFate), tying fates together so that one suffers what another does
 * (status/DamageLink), and making two paths cross. The Mythical Form is in EternalEdictForm, the Destiny Thread in
 * DestinyThread.
 */
public final class EternalEdictBending {

    static final int BEND_COST = 5000;
    static final double BEND_RANGE = 32;
    static final int BEND_TICKS = 400;

    static final int TIE_COST = 6000;
    static final double TIE_RANGE = 32, TIE_REACH = 12;
    static final int TIE_MOST = 5;                              // the one looked at and four others
    static final int TIE_TICKS = 300;
    static final float TIE_SHARE = 0.5f, TIE_MINE = 0.4f;

    static final int MEETING_COST = 4000;
    static final double MEETING_RANGE = 32, MEETING_CONE = 12;
    static final int MEETING_MOST = 24;                         // rows in the list
    static final double MEETING_APART = 2;                      // blocks between two who meet, beside their bodies
    static final double MEETING_SEARCH = 5;
    static final int MEETING_FALL_GUARD = 40;

    private static final String BENT = "blade_of_fate_bent", BENT_THEM = "blade_of_fate_bent_them", TIED = "blade_of_fate_tied";
    private static final int RGB = EternalEdictFx.SILVER & 0xFFFFFF, RED = EternalEdictFx.CUT & 0xFFFFFF;

    /** Someone a player means, wherever they are by the time they choose what to do with them. */
    record Chosen(UUID id, String name) {}

    private record Tie(UUID to, Object link) {}

    static final PlayerMap<Chosen> CHOSEN = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH, PlayerMap.Clear.DIMENSION);
    /** Who passes 40% of what they suffer on, and to whom. */
    private static final PlayerMap<Tie> MINE = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    /** Everyone in a knot of enemies, until when: for the look of what runs between them. */
    private static final Map<UUID, Long> KNOTTED = new HashMap<>();

    static {
        BentFate.addListener((who, moment, wrong, at) -> {
            if (!(who.level() instanceof ServerLevel sl)) return;
            switch (moment) {
                case BEGAN -> { }                               // drawn where it is cast: the caster is known there
                case BEAT -> EternalEdictFxHigher.bentBeat(sl, who, wrong);
                case ENDED -> {
                    EternalEdictFxHigher.bentOver(sl, who);
                    if (who instanceof Player player) HudTimer.hide(player, BENT);
                }
                default -> EternalEdictFxHigher.bentMoment(sl, at, wrong);
            }
        });
        DamageLink.addShareListener((from, to, amount, credit) -> {
            Long until = KNOTTED.get(from.getUUID());
            if (until != null && until > from.level().getGameTime() && from.level() instanceof ServerLevel sl) EternalEdictFxHigher.passedOn(sl, from, to);
        });
    }

    private EternalEdictBending() {}

    // =========================
    // Bend Fate
    // =========================

    static AbilityWheel.Result bendFate(ServerPlayer player, ServerLevel sl) {
        LivingEntity enemy = Spells.aimEnemy(player, sl, BEND_RANGE);
        if (enemy != null) return bend(player, enemy, true, sl) ? AbilityWheel.Result.DONE
                : EternalEdict.refuse(player, "Its fate does not bend.");
        LivingEntity friend = Spells.aimAlly(player, sl, BEND_RANGE);
        if (bend(player, friend == null ? player : friend, false, sl)) return AbilityWheel.Result.DONE;
        return EternalEdict.refuse(player, friend == null ? "Your fate does not bend." : "Their fate does not bend.");
    }

    /** Everything goes wrong (or right) for the target. False, and nothing happened, when it cannot be bent. */
    static boolean bend(LivingEntity caster, LivingEntity target, boolean wrong, ServerLevel sl) {
        int ticks = wrong ? Spells.holdLength(target, BEND_TICKS) : BEND_TICKS;
        if (!(wrong ? BentFate.wrong(target, caster, ticks) : BentFate.right(target, caster, ticks))) return false;
        EternalEdictFxHigher.bendFate(sl, caster, target, wrong, ticks);
        String name = target.getDisplayName().getString();
        if (target instanceof ServerPlayer they) {
            HudTimer.show(they, BENT, wrong ? "All goes wrong" : "All goes right", ticks, wrong ? RED : RGB);
            if (they != caster) Spells.tell(they, Component.literal(wrong ? "Your fate has been bent. Nothing goes right for you."
                    : caster.getDisplayName().getString() + " bends your fate. Everything goes right."));
        }
        if (caster instanceof ServerPlayer player && player != target)
            HudTimer.show(player, BENT_THEM, name + (wrong ? ": all goes wrong" : ": all goes right"), ticks, wrong ? RED : RGB);
        return true;
    }

    // =========================
    // Tie Fates
    // =========================

    private static final AbilityMenu TIE_MENU = AbilityMenu.create("blade_of_fate_tie").title("Tie Fates").iconSize(40)
            .option(EternalEdictFx.SMALL + "tie_theirs", "To each other", -50, 0, (p, level) -> tieTheirs((ServerPlayer) p))
            .details(p -> "up to " + TIE_MOST + " of them")
            .description(p -> "It and up to four others within 12 blocks of it: each suffers half of what any of them does, for 15 seconds.")
            .option(EternalEdictFx.SMALL + "tie_mine", "To you", 50, 0, (p, level) -> tieMine((ServerPlayer) p))
            .details(p -> "it bears 40%")
            .description(p -> "For 15 seconds 40% of what is done to you is done to it instead.");

    static AbilityWheel.Result tieFates(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, TIE_RANGE);
        if (target == null) return EternalEdict.refuse(player, "Look at the enemy whose fate you want to tie.");
        choose(player, target);
        TIE_MENU.open(player);
        return AbilityWheel.Result.FREE;                        // paid when it is chosen
    }

    static void tieTheirs(ServerPlayer player) {
        ServerLevel sl = (ServerLevel) player.level();
        LivingEntity target = stillThere(player, sl);
        if (target == null) return;
        List<LivingEntity> group = knotAround(player, target, sl);
        if (group.size() < 2) {
            EternalEdict.refuse(player, "There is no other enemy near it to tie it to.");
            return;
        }
        if (!Spells.paySpirituality(player, TIE_COST)) return;
        tieTheirs(player, group, sl);
        HudTimer.show(player, TIED, group.size() + " fates tied", TIE_TICKS, RGB);
    }

    /** The one looked at and the enemies nearest to it. */
    static List<LivingEntity> knotAround(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        List<LivingEntity> near = Spells.enemiesAround(caster, sl, target.position(), TIE_REACH);
        near.removeIf(one -> one == target || !Spells.canBeChosen(caster, one));
        near.sort(Comparator.comparingDouble(one -> one.distanceToSqr(target)));
        List<LivingEntity> group = new ArrayList<>(List.of(target));
        group.addAll(near.subList(0, Math.min(TIE_MOST - 1, near.size())));
        return group;
    }

    static void tieTheirs(LivingEntity caster, List<LivingEntity> group, ServerLevel sl) {
        long now = sl.getGameTime();
        KNOTTED.values().removeIf(until -> until <= now);
        for (LivingEntity one : group) KNOTTED.put(one.getUUID(), now + TIE_TICKS);
        DamageLink.share(group, TIE_SHARE, TIE_TICKS, caster);
        EternalEdictFxHigher.tieFates(sl, caster, group, TIE_TICKS);
    }

    static void tieMine(ServerPlayer player) {
        ServerLevel sl = (ServerLevel) player.level();
        LivingEntity target = stillThere(player, sl);
        if (target == null || !Spells.paySpirituality(player, TIE_COST)) return;
        tieMine(player, target, sl);
        HudTimer.show(player, TIED, "Tied to " + target.getDisplayName().getString(), TIE_TICKS, RGB);
    }

    static void tieMine(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        Object link = DamageLink.redirectWhen(caster, target, TIE_MINE, TIE_TICKS, () -> true);
        if (link == null) return;
        MINE.put(caster, new Tie(target.getUUID(), link));
        EternalEdictFxHigher.tieFates(sl, caster, List.of(caster, target), TIE_TICKS);
    }

    /** The enemy chosen when the menu opened, if it can still be tied; else it says why. */
    private static @Nullable LivingEntity stillThere(ServerPlayer player, ServerLevel sl) {
        Chosen chosen = CHOSEN.remove(player);
        if (chosen == null) return null;
        if (sl.getEntity(chosen.id) instanceof LivingEntity one && Spells.isEnemy(player, one)
                && Spells.distanceToBody(one, player.position()) <= TIE_RANGE * 2) return one;
        EternalEdict.refuse(player, chosen.name + " is out of your reach.");
        return null;
    }

    private static void choose(ServerPlayer player, LivingEntity target) {
        CHOSEN.put(player, new Chosen(target.getUUID(), target.getDisplayName().getString()));
    }

    // =========================
    // Fated Meeting
    // =========================

    private static final AbilityMenu MEETING_MENU = AbilityMenu.create("blade_of_fate_meeting").title("Fated Meeting").iconSize(40).ring(62)
            .option(EternalEdictFx.SMALL + "meet_comes", "It comes to you", 0, 0, (p, level) -> comes((ServerPlayer) p))
            .option(EternalEdictFx.SMALL + "meet_go", "You go to it", 0, 0, (p, level) -> goes((ServerPlayer) p))
            .option(EternalEdictFx.SMALL + "meet_other", "It meets another", 0, 0, (p, level) -> chooseOther((ServerPlayer) p));

    static AbilityWheel.Result fatedMeeting(ServerPlayer player, ServerLevel sl) {
        List<Chosen> all = candidates(player, sl);
        if (all.isEmpty()) return EternalEdict.refuse(player, "Look at a creature, or gather a thread of one first.");
        list(player, "Whose path will cross another?", all, (p, chosen) -> {
            CHOSEN.put(p, chosen);
            MEETING_MENU.open(p);
        });
        return AbilityWheel.Result.FREE;                        // paid when the meeting is chosen
    }

    /** The creature looked at, then those the player holds threads of. */
    static List<Chosen> candidates(ServerPlayer player, ServerLevel sl) {
        List<Chosen> all = new ArrayList<>();
        LivingEntity seen = AimCreature.pick(player, sl, MEETING_RANGE, MEETING_CONE);
        if (seen != null) all.add(new Chosen(seen.getUUID(), seen.getDisplayName().getString()));
        for (FateThreads.Hold hold : FateThreads.of(player)) {
            if (all.size() >= MEETING_MOST) break;
            if (seen == null || !hold.target().equals(seen.getUUID())) all.add(new Chosen(hold.target(), hold.name()));
        }
        return all;
    }

    private static void list(ServerPlayer player, String title, List<Chosen> all, java.util.function.BiConsumer<ServerPlayer, Chosen> then) {
        AbilityList list = AbilityList.create("blade_of_fate_meeting_list").title(title).hint("Fate carries no one between worlds");
        for (Chosen one : all) list.row(EternalEdictFx.SMALL + "lead_creature", one.name, detail(player, one));
        list.onPick((p, picks) -> {
            if (!picks.isEmpty() && p.isAlive()) then.accept(p, all.get(picks.getFirst()));
        }).open(player);
    }

    private static String detail(ServerPlayer player, Chosen one) {
        FateThreads.Hold hold = FateThreads.hold(player, one.id);
        EternalEdictSensation.Place place = whereIs(player, one);
        String threads = hold == null ? "you see it" : hold.count() + (hold.count() == 1 ? " thread" : " threads");
        if (place == null) return threads;
        if (place.level() != player.level().dimension()) return threads + ", in " + EternalEdictSensation.world(place.level());
        String away = Math.round(player.position().distanceTo(place.at())) + " blocks away";
        return threads + (find(player, one) == null ? ", last seen " : ", ") + away;
    }

    private static @Nullable LivingEntity find(ServerPlayer player, Chosen one) {
        return Connection.find(player.level().getServer(), one.id);
    }

    /** Where it is, or was last seen while a thread of it is still held; null: nobody knows. */
    private static EternalEdictSensation.@Nullable Place whereIs(ServerPlayer player, Chosen chosen) {
        LivingEntity one = find(player, chosen);
        if (one != null) return new EternalEdictSensation.Place(one.level().dimension(), one.position());
        FateThreads.Hold hold = FateThreads.hold(player, chosen.id);
        return hold == null || hold.level() == null ? null : new EternalEdictSensation.Place(hold.level(), hold.lastSeen());
    }

    /** Why this one cannot be moved by a meeting, or null when it can. */
    static @Nullable String staysWhereItIs(ServerPlayer player, UUID id, String name) {
        Chosen chosen = new Chosen(id, name);
        EternalEdictSensation.Place place = whereIs(player, chosen);
        if (place == null) return "Nothing is left of the thread to " + name + ".";
        if (place.level() != player.level().dimension())
            return name + " is in " + EternalEdictSensation.world(place.level()) + ". Fate carries no one between worlds.";
        LivingEntity one = find(player, chosen);
        if (one == null) return name + " is too far away to be moved. You can go to where it was last seen.";
        if (Spells.isBoss(one)) return name + " comes to no one. You have to go to it.";
        if (!Teleport.canGo(one) || Spells.cannotBeMoved(one)) return "Something holds " + name + " where it is.";
        return Spells.canBeChosen(player, one) ? null : "Fate finds no hold on " + name + ".";
    }

    static void comes(ServerPlayer player) {
        ServerLevel sl = (ServerLevel) player.level();
        Chosen chosen = CHOSEN.remove(player);
        if (chosen == null) return;
        String why = staysWhereItIs(player, chosen.id, chosen.name);
        if (why != null) {
            EternalEdict.refuse(player, why);
            return;
        }
        LivingEntity one = find(player, chosen);
        Vec3 spot = besideOf(one, player, Spells.flatLook(player), sl);
        if (spot == null) EternalEdict.refuse(player, "There is no room for " + chosen.name + " here.");
        else if (Spells.paySpirituality(player, MEETING_COST)) carry(one, spot, sl, "Fate brings you to " + player.getDisplayName().getString() + ".");
    }

    static void goes(ServerPlayer player) {
        ServerLevel sl = (ServerLevel) player.level();
        Chosen chosen = CHOSEN.remove(player);
        if (chosen == null) return;
        EternalEdictSensation.Place place = whereIs(player, chosen);
        String why = place == null ? "Nothing is left of the thread to " + chosen.name + "."
                : place.level() != sl.dimension() ? chosen.name + " is in " + EternalEdictSensation.world(place.level()) + ". Fate carries no one between worlds."
                : !Teleport.canGo(player) ? "Something holds you where you are." : null;
        if (why != null) {
            EternalEdict.refuse(player, why);
            return;
        }
        LivingEntity one = find(player, chosen);
        Vec3 spot = one != null ? besideOf(player, one, Spells.flatLook(player).scale(-1), sl)
                : SafeSpots.landing(player, sl, place.at(), MEETING_SEARCH, true);
        if (spot == null) {
            EternalEdict.refuse(player, "There is no safe place to stand near " + chosen.name + ".");
            return;
        }
        if (!Spells.paySpirituality(player, MEETING_COST)) return;
        carry(player, spot, sl, null);
        if (one != null) Spells.faceNow(player, one.getEyePosition());
        else Spells.tell(player, Component.literal("This is where " + chosen.name + " was last seen."));
    }

    private static void chooseOther(ServerPlayer player) {
        Chosen first = CHOSEN.remove(player);
        if (first == null || !(player.level() instanceof ServerLevel sl)) return;
        List<Chosen> others = candidates(player, sl);
        others.removeIf(one -> one.id.equals(first.id));
        if (others.isEmpty()) EternalEdict.refuse(player, "You hold no thread of anyone else.");
        else list(player, "Whom does " + first.name + " meet?", others, (p, second) -> meet(p, first.id, first.name, second.id, second.name));
    }

    /** The first goes to the second; if it cannot be moved, the second comes to the first. */
    static void meet(ServerPlayer player, UUID firstId, String firstName, UUID secondId, String secondName) {
        ServerLevel sl = (ServerLevel) player.level();
        String why = staysWhereItIs(player, firstId, firstName);
        LivingEntity first = Connection.find(sl.getServer(), firstId), second = Connection.find(sl.getServer(), secondId);
        if (first == null || first.level() != sl || second == null || second.level() != sl) {
            String missing = first == null || first.level() != sl ? why : staysWhereItIs(player, secondId, secondName);
            EternalEdict.refuse(player, missing == null ? "One of them is out of your reach." : missing);
            return;
        }
        boolean turned = why != null;
        if (turned && staysWhereItIs(player, secondId, secondName) != null) {
            EternalEdict.refuse(player, "Neither of them can be moved. " + why);
            return;
        }
        LivingEntity goes = turned ? second : first, stays = turned ? first : second;
        Vec3 spot = besideOf(goes, stays, stays.getLookAngle(), sl);
        if (spot == null) EternalEdict.refuse(player, "There is no room for them to meet.");
        else if (Spells.paySpirituality(player, MEETING_COST)) carry(goes, spot, sl, "Fate brings you to " + stays.getDisplayName().getString() + ".");
    }

    /** A safe place for 'who' beside 'other', if there is one toward 'way'; else as near as it can be. */
    private static @Nullable Vec3 besideOf(LivingEntity who, LivingEntity other, Vec3 way, ServerLevel sl) {
        Vec3 flat = new Vec3(way.x, 0, way.z);
        flat = flat.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : flat.normalize();
        double apart = MEETING_APART + (who.getBbWidth() + other.getBbWidth()) / 2;
        Vec3 wanted = other.position().add(flat.scale(apart));
        // never behind a wall: short of it, right beside them
        if (!Spells.clearLine(other, sl, other.getEyePosition(), wanted.add(0, Math.min(1, other.getEyeHeight()), 0))) wanted = other.position();
        return SafeSpots.landing(who, sl, wanted, MEETING_SEARCH, true);
    }

    private static void carry(LivingEntity who, Vec3 spot, ServerLevel sl, @Nullable String words) {
        Vec3 from = who.position();
        if (!stand(who, spot, sl)) return;
        EternalEdictFxHigher.meeting(sl, who, from, spot);
        if (words != null && who instanceof Player) Spells.tell(who, Component.literal(words));
    }

    /** It stands there at once, and still. False: something holds it. */
    private static boolean stand(LivingEntity who, Vec3 spot, ServerLevel sl) {
        who.stopRiding();
        if (!Teleport.of(who).fallGuard(MEETING_FALL_GUARD).go(sl, spot)) return false;
        who.setDeltaMovement(Vec3.ZERO);
        who.hurtMarked = true;
        return true;
    }

    /** Whether a meeting can move this one at all: no boss comes to anyone, and nothing may hold it where it is. */
    public static boolean canBeBrought(LivingEntity one) {
        return !Spells.isBoss(one) && Teleport.canGo(one) && !Teleport.isStopped(one) && !Spells.cannotBeMoved(one);
    }

    /**
     * Someone else's Fated Meeting (The Fate Spindle): 'one' stands before 'other' at once, on a safe spot where they look. Returns where, or
     * null, and nothing happened, when it cannot be moved, is in another world or there is no room. No looks and no words: those are the caller's.
     */
    public static @Nullable Vec3 bring(LivingEntity one, LivingEntity other) {
        if (!(other.level() instanceof ServerLevel sl) || one.level() != sl || !canBeBrought(one)) return null;
        Vec3 spot = besideOf(one, other, Spells.flatLook(other), sl);
        return spot != null && stand(one, spot, sl) ? spot : null;
    }

    // =========================
    // Events
    // =========================

    static void tick(ServerPlayer player, ServerLevel sl) {
        if (player.tickCount % 20 != 0 || !MINE.has(player)) return;
        if (tiedTo(player) != null) return;
        MINE.remove(player);
        HudTimer.hide(player, TIED);                            // time, or it is gone
    }

    /** The creature that bears a part of what this one suffers, or null. */
    static @Nullable LivingEntity tiedTo(LivingEntity who) {
        Tie tie = MINE.get(who);
        LivingEntity to = tie == null ? null : DamageLink.redirectTarget(who);
        return to != null && to.getUUID().equals(tie.to) ? to : null;
    }

    /** True stops the blow. BentFate and DamageLink look after their own. */
    static boolean attacked(LivingAttackEvent event) {
        return false;
    }

    static void hurt(LivingHurtEvent event) {
        LivingEntity to = MINE.isEmpty() ? null : tiedTo(event.getEntity());
        if (to != null && event.getAmount() > 0 && event.getEntity().level() instanceof ServerLevel sl) EternalEdictFxHigher.passedOn(sl, event.getEntity(), to);
    }

    static void clearState(Player player) {
        CHOSEN.remove(player);
        Tie tie = MINE.remove(player);
        if (tie != null) DamageLink.clearRedirectIf(player, tie.link);
        if (BentFate.isBent(player)) BentFate.end(player);
        for (String timer : List.of(BENT, BENT_THEM, TIED)) HudTimer.hide(player, timer);
    }
}
