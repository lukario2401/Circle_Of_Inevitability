package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.SealsFx.BodySeal;
import net.lukario.circleofinevitability.combat.Confiscated;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Support;
import net.lukario.circleofinevitability.combat.Voice;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Freeze;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.Bleeding;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.Cleansing;
import net.lukario.circleofinevitability.status.Deafened;
import net.lukario.circleofinevitability.status.Disarm;
import net.lukario.circleofinevitability.status.Disbelief;
import net.lukario.circleofinevitability.status.NoHeal;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.cubemob.AbstractCubeMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Starlight Seal: one thing in one body is shut. In an enemy it is gone, in a friend nobody else can touch it. What a seal does all the time is
 * in works(...), what it takes away again when it ends in ends(...), and what it keeps away from a friend in init().
 * BodySeals.shut(you, them, BodySeal.VOICE, false, ticks) sets one without a cast, for a creature of this Pathway too.
 */
final class BodySeals {

    static final double REACH = 24;
    static final int LASTS = 240, FRIEND = 1200, BEAT = 10;
    static final float TWO_HEARTS = 4;
    private static final List<Holder<MobEffect>> VEILS = List.of(MobEffects.BLINDNESS, MobEffects.DARKNESS, MobEffects.NAUSEA), POISONS = List.of(MobEffects.POISON, MobEffects.WITHER);

    private static final class One {
        final LivingEntity by, who;
        final BodySeal what;
        final boolean friend;
        final long until;
        /** It mends itself once. */
        boolean mends;

        One(LivingEntity by, LivingEntity who, BodySeal what, boolean friend, long until, boolean mends) {
            this.by = by;
            this.who = who;
            this.what = what;
            this.friend = friend;
            this.until = until;
            this.mends = mends;
        }

        String tag() { return Space.tag("seal_" + what.id, who); }
        int left() { return (int) Math.max(0, until - who.level().getGameTime()); }
    }

    private static final Map<UUID, List<One>> SEALS = new HashMap<>();

    private BodySeals() {}

    static void init() {
        Cleansing.addListener(BodySeals::lifts);
        // in an enemy
        Support.addBlocker((provider, receiver) -> shut(receiver, BodySeal.HEARING, false));
        DeathSaves.addForfeit(one -> shut(one, BodySeal.SOUL, false));
        // in a friend
        Blind.addImmunity(one -> shut(one, BodySeal.SIGHT, true));
        Deafened.addImmunity(one -> shut(one, BodySeal.HEARING, true));
        Voice.addDeafToRule((listener, speaker) -> shut(listener, BodySeal.HEARING, true) && !Spells.isFriend(listener, speaker));
        AbilityLock.addImmunity(one -> shut(one, BodySeal.VOICE, true));
        Disarm.addImmunity(one -> shut(one, BodySeal.HANDS, true));
        Confiscated.addImmunity(one -> shut(one, BodySeal.HANDS, true));
        Spells.addMoveImmunity(one -> shut(one, BodySeal.FEET, true));
        Freeze.addImmunity(one -> shut(one, BodySeal.FEET, true));
        Bleeding.addImmunity(one -> shut(one, BodySeal.WOUNDS, true));
        Root.addImmunity((one, what) -> switch (what) {
            case ABILITIES -> shut(one, BodySeal.VOICE, true);
            case USE_ITEMS -> shut(one, BodySeal.HANDS, true);
            case MOVE, JUMP, TELEPORT -> shut(one, BodySeal.FEET, true);
            default -> false;
        });
    }

    static String says(BodySeal seal, boolean friend) {
        return switch (seal) {
            case SIGHT -> friend ? "No blindness, darkness or illusion reaches them." : "It sees nothing and loses its target.";
            case HEARING -> friend ? "Voices, ravings and the Warden's boom pass them by." : "It hears no ally and no order.";
            case VOICE -> friend ? "Nobody can silence them." : "It cannot cast.";
            case HANDS -> friend ? "Nobody can disarm them." : "It cannot shoot, block or use an item.";
            case FEET -> friend ? "Nothing pushes, pulls or roots them." : "It cannot leave the spot.";
            case WOUNDS -> friend ? "They stop bleeding, burning and being poisoned." : "It cannot heal.";
            case SOUL -> friend ? "The next blow that would kill them leaves them 2 hearts." : "When it dies it stays dead: no totem, no splitting, no return.";
        };
    }

    // ---------- casting ----------

    static void choose(ServerPlayer player) {
        List<String> now = Kept.chosenAll(player, "body_seal");
        AbilityList list = AbilityList.create("door_body_seal").title("What do you shut?").maxPicks(DoorPathway.isDoor(player, 1) ? 2 : 1).confirmLabel("Seal");
        for (BodySeal one : BodySeal.values())
            list.row(DoorPathway.icon("seal_" + one.id), one.title, "").description("In an enemy: " + says(one, false) + " In a friend: " + says(one, true)).marked(now.contains(one.name()) || now.isEmpty() && one == BodySeal.SIGHT);
        list.onPick((you, picks) -> { if (!picks.isEmpty()) Kept.chooseAll(you, "body_seal", picks.stream().map(i -> BodySeal.values()[i].name()).toList()); }).open(player);
    }

    private static List<BodySeal> chosen(ServerPlayer player) {
        List<BodySeal> out = new ArrayList<>();
        for (BodySeal one : BodySeal.values()) if (Kept.chosenAll(player, "body_seal").contains(one.name()) && out.size() < (DoorPathway.sequenceOf(player) <= 1 ? 2 : 1)) out.add(one);
        return out.isEmpty() ? List.of(BodySeal.SIGHT) : out;
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel level) {
        Eye eye = Eye.of(player);
        ServerLevel sl = eye.level();
        List<BodySeal> seals = chosen(player);
        LivingEntity aimed = eye.anybody(player, DoorPathway.grownReach(player, 2, REACH));
        if (aimed == null) aimed = eye.enemy(player, DoorPathway.grownReach(player, 2, REACH));
        boolean friend = aimed != null && !Spells.isEnemy(player, aimed);
        if (friend || DoorPathway.sequenceOf(player) > 0) {
            if (aimed == null) return DoorPathway.refuse(player, "Look at an enemy, or at a friend.");
            return seals(player, aimed, seals, friend, true) ? AbilityWheel.Result.DONE : AbilityWheel.Result.REFUSED;
        }
        boolean any = false;
        for (LivingEntity one : Spells.enemiesAround(player, sl, eye.at(), REACH)) if (Spells.canBeChosen(player, one)) any |= seals(player, one, seals, false, one == aimed);
        return any ? AbilityWheel.Result.DONE : DoorPathway.refuse(player, "There is nobody within 24 blocks whom you could seal.");
    }

    static boolean seals(LivingEntity you, LivingEntity who, List<BodySeal> seals, boolean friend, boolean flies) {
        ServerLevel sl = (ServerLevel) who.level();
        Eyes eyes = Eyes.all(sl);
        boolean any = false;
        for (BodySeal seal : seals) {
            int ticks = friend ? DoorPathway.grownTime(you, 2, FRIEND) : DoorPathway.hold(you, who, "seal_" + seal.id, 2, LASTS);
            if (ticks == 0) continue;
            any = true;
            String tag = Space.tag("seal_" + seal.id, who);
            int arrives = SealsFx.SEALED;
            if (flies) {
                arrives += SealsFx.starlightFlies(you.getEyePosition(), who.getBoundingBox().getCenter());
                SealsFx.starlightSeal(eyes, you, who, seal, ticks, tag);
            } else SealsFx.sealSinks(eyes, who, you, seal, ticks, tag);
            Later.run(sl, arrives, () -> {
                if (!who.isAlive() || who.level() != sl) return;
                shut(you, who, seal, friend, ticks);
                if (!friend) DoorLocks.open(you, who, Authority.SEALS);
            });
        }
        return any;
    }

    /** It is shut from now on. */
    static void shut(LivingEntity you, LivingEntity who, BodySeal seal, boolean friend, int ticks) {
        List<One> its = SEALS.computeIfAbsent(who.getUUID(), id -> new ArrayList<>());
        its.removeIf(old -> old.what == seal && old.friend == friend);
        One one = new One(you, who, seal, friend, who.level().getGameTime() + ticks, DoorPathway.sequenceOf(you) <= 1);
        its.add(one);
        if (friend) frees(one);
        works(one);
    }

    static boolean shut(Entity who, BodySeal seal, boolean friend) {
        if (SEALS.isEmpty() || who == null) return false;
        List<One> its = SEALS.get(who.getUUID());
        if (its != null) for (One one : its) if (one.what == seal && one.friend == friend && one.left() > 0) return true;
        return false;
    }

    // ---------- while it is shut ----------

    static void tick(int now) {
        if (SEALS.isEmpty() || now % BEAT != 0) return;
        for (List<One> its : List.copyOf(SEALS.values())) for (One one : List.copyOf(its)) {
            if (one.left() <= 0 || !one.who.isAlive() || one.who.isRemoved()) ends(one, false);
            else works(one);
        }
        SEALS.values().removeIf(List::isEmpty);
    }

    /** Every half second. Short, so that nothing is left when the seal is gone. */
    private static void works(One one) {
        LivingEntity who = one.who;
        int ticks = Math.min(one.left(), BEAT + 5);
        if (one.friend) {
            if (one.what == BodySeal.WOUNDS) {
                who.clearFire();
                POISONS.forEach(who::removeEffect);
            }
            return;
        }
        switch (one.what) {
            case SIGHT -> {
                Blind.apply(who, Math.min(one.left(), 40));
                if (who instanceof Mob mob) mob.setTarget(null);
            }
            case HEARING -> {
                if (!Deafened.isDeaf(who)) Deafened.apply(who, one.left());
            }
            case VOICE -> AbilityLock.apply(who, ticks);
            case HANDS -> {
                Root.applyOwned(who, "door_seal_hands", ticks, Set.of(RootRestriction.USE_ITEMS));
                if (who.isUsingItem()) who.stopUsingItem();
            }
            case FEET -> Root.applyOwned(who, "door_seal_feet", ticks, RootRestriction.MOVEMENT);
            case WOUNDS -> NoHeal.apply(who, ticks);
            case SOUL -> {}
        }
    }

    /** What is on a friend already falls off. */
    private static void frees(One one) {
        LivingEntity who = one.who;
        switch (one.what) {
            case SIGHT -> {
                Blind.remove(who);
                VEILS.forEach(who::removeEffect);
                Disbelief.end(who);
            }
            case HEARING -> Deafened.remove(who);
            case VOICE -> {
                AbilityLock.lift(who);
                Root.remove(who, RootRestriction.ABILITIES);
            }
            case HANDS -> {
                Disarm.lift(who);
                Root.remove(who, RootRestriction.USE_ITEMS);
                if (who instanceof Player player) Confiscated.giveBack(player);
            }
            case FEET -> {
                Freeze.thaw(who);
                Root.remove(who, RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.TELEPORT);
            }
            case WOUNDS -> Bleeding.remove(who);
            case SOUL -> {}
        }
    }

    private static void ends(One one, boolean early) {
        SEALS.getOrDefault(one.who.getUUID(), new ArrayList<>()).remove(one);
        if (one.who.level() instanceof ServerLevel sl) SealsFx.sealEnds(Eyes.all(sl), one.who, one.tag());
        if (one.friend || !early) return;
        switch (one.what) {
            case SIGHT -> Blind.remove(one.who);
            case HEARING -> Deafened.remove(one.who);
            case VOICE -> AbilityLock.lift(one.who);
            case HANDS -> Root.removeOwned(one.who, "door_seal_hands");
            case FEET -> Root.removeOwned(one.who, "door_seal_feet");
            case WOUNDS -> NoHeal.remove(one.who);
            case SOUL -> {}
        }
    }

    /** Milk, or whatever else washes everything off. A seal of Sequence 1 mends itself once. */
    static void lifts(LivingEntity who) {
        List<One> its = SEALS.get(who.getUUID());
        if (its == null || !(who.level() instanceof ServerLevel sl)) return;
        for (One one : List.copyOf(its)) {
            if (one.friend) continue;
            if (!one.mends) {
                ends(one, true);
                continue;
            }
            one.mends = false;
            SealsFx.sealEnds(Eyes.all(sl), who, one.tag());
            Later.run(sl, BEAT, () -> { if (who.isAlive() && who.level() == sl && its.contains(one) && one.left() > 0) SealsFx.sealLook(Eyes.all(sl), who, one.what, one.left(), one.tag()); });
        }
    }

    // ---------- what the world asks ----------

    /** This effect does not take on them. */
    static boolean denies(LivingEntity who, Holder<MobEffect> effect) {
        return VEILS.contains(effect) && shut(who, BodySeal.SIGHT, true) || POISONS.contains(effect) && shut(who, BodySeal.WOUNDS, true);
    }

    /** The boom of a Warden, unheard. */
    static boolean unheard(LivingEntity who, DamageSource source) { return source.is(DamageTypes.SONIC_BOOM) && shut(who, BodySeal.HEARING, true); }

    static boolean handsAreShut(Entity shot) { return shot instanceof Projectile one && shut(one.getOwner(), BodySeal.HANDS, false); }

    static boolean stands(LivingEntity who) { return shut(who, BodySeal.FEET, true); }

    /** A friend's soul: the blow leaves them 2 hearts, and the seal is used up. */
    static boolean saves(LivingEntity who, DamageSource source) {
        if (!shut(who, BodySeal.SOUL, true) || !DeathSaves.allowed(who, source, false) || !DeathSaves.spend(who)) return false;
        for (One one : List.copyOf(SEALS.get(who.getUUID()))) if (one.what == BodySeal.SOUL && one.friend) ends(one, true);
        who.setHealth(Math.min(who.getMaxHealth(), TWO_HEARTS));
        DeathSaves.grace(who, DeathSaves.GRACE);
        if (who instanceof ServerPlayer player) player.sendOverlayMessage(Component.literal("The seal on your soul held."));
        return true;
    }

    /** It dies, and with a shut soul it stays one: nothing small crawls out of it. */
    static void dies(LivingEntity who) {
        if (shut(who, BodySeal.SOUL, false) && who instanceof AbstractCubeMob slime && slime.getSize() > 1) slime.setSize(1, false);
    }

    static void forget(LivingEntity who) {
        for (One one : List.copyOf(SEALS.getOrDefault(who.getUUID(), List.of()))) ends(one, true);
        SEALS.remove(who.getUUID());
    }

    static void stops() { SEALS.clear(); }
}
