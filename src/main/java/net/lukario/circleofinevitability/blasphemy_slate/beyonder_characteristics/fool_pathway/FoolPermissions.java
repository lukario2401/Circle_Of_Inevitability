package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.FateWeave;
import net.lukario.circleofinevitability.combat.Graft;
import net.lukario.circleofinevitability.combat.Guise;
import net.lukario.circleofinevitability.combat.HitForecast;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.LatentFates;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Leaning;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Permissions;
import net.lukario.circleofinevitability.combat.Permissions.Permission;
import net.lukario.circleofinevitability.combat.Rewind;
import net.lukario.circleofinevitability.combat.Seeker;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Support;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.BentFate;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.DamageLink;
import net.lukario.circleofinevitability.status.DeclaredDead;
import net.lukario.circleofinevitability.status.FateThreads;
import net.lukario.circleofinevitability.status.Form;
import net.lukario.circleofinevitability.status.GiantForm;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.Transformed;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The nine Permissions of the Fool: from the Sequence you hold an authority at, nobody near you does certain things unless you let them. Who is bound, how far it
 * reaches and the switches are combat/Permissions; this says what each of them does. Everything else in the package asks here:
 * FoolPermissions.HISTORY.over(enemy), FoolPermissions.god(DESTINY, friend). MIRACLES, GRAFTING and MYSTERIES are held in part first; what they do only at
 * Sequence 0 asks with Authority.IN_FULL.
 */
public final class FoolPermissions {

    static final int SAID = 20, STAND = 30, FOLLOW = 200, SHAPES = 60, FIFTH = 5, DAY = 24000;
    static final double ELSE = 12;
    /** The abilities of a Fool that undo or call back something. */
    static final Set<String> CALLS_BACK = Set.of("fool_history", "borrow_from_yesterday", "call_it_up", "a_scene_from_the_past");
    private static final String STILL = "fool_permission_still", BACK = "fool_miracle_day";
    private static final Identifier UNMAPPED = Physique.id("fool_permission_unmapped");

    private static final Map<Authority, Permission> ALL = new EnumMap<>(Authority.class);

    public static final Permission DESTINY = one(Authority.DESTINY, "Luck, misfortune, curses and prophecies do not reach you or your friends, and no enemy is ever luckier than anybody else.");
    public static final Permission SPIRIT_WORLD = one(Authority.SPIRIT_WORLD, "Spirits, Vexes and Allays serve you. An enemy's spirituality comes back at half speed, and its intuition is silent.");
    public static final Permission FOOLING = one(Authority.FOOLING, "Every enemy has at least one eye closed, and no thinking opens the last one. True sight, divination and every sense for danger show it what you like. Nobody else's lies work on you or your friends.");
    public static final Permission GRAFTING = one(Authority.GRAFTING, "What enemies have tied together comes apart: reflected damage, shared damage, blows that are passed on. At Sequence 0 homing shots of enemies lose their target, their beacons and auras help nobody but themselves, and every fifth blow meant for you lands on somebody else.");
    public static final Permission SHAPESHIFTING = one(Authority.SHAPESHIFTING, "Nobody changes shape unless you let them. Disguises fall off, and the Mythical Form of a weaker Sequence ends after 3 seconds.");
    public static final Permission PUPPETRY = one(Authority.PUPPETRY, "Nothing obeys an enemy. Its servants, tamed beasts and puppets stand still, and after 10 seconds they follow you until you leave.");
    public static final Permission MYSTERIES = one(Authority.MYSTERIES, "Nothing about you gets out: no enemy sees your name, your health or your Sequence, and no map, compass or divination finds you. At Sequence 0 nobody outside sees or divines what happens within your reach, and no enemy inside can call for help.");
    public static final Permission MIRACLES = one(Authority.MIRACLES, "Whoever escapes death by a totem, a ward or a second life gets up with half a heart and nothing else. At Sequence 0 it does not happen at all, and a friend who dies near you gets up again, once in every Minecraft day.");
    public static final Permission HISTORY = one(Authority.HISTORY, "What happened stays happened. No enemy rewinds, undoes or calls back anything.");

    private static final Map<UUID, Long> REFUSED = new HashMap<>();
    /** How many blows at them so far; how long a form has been worn. */
    private static final Map<UUID, Integer> BLOWS = new HashMap<>(), WORN = new HashMap<>();
    /** Since when a servant stands still, and when it was last told to. */
    private record Stood(long since, long last) {}
    private static final Map<UUID, Stood> STOOD = new HashMap<>();
    private static boolean passing;

    private FoolPermissions() {}

    private static Permission one(Authority authority, String text) {
        Permission one = Permissions.of(FoolPathway.PATHWAY, authority.id, authority.title).heldFrom(authority.heldFrom()).says(text).allowed(() -> authority.allowed)
                .shows(holder -> FiveEyesFx.permission(Eyes.only(holder), holder, authority));
        ALL.put(authority, one);
        return one;
    }

    public static Permission of(Authority authority) { return ALL.get(authority); }

    /** A holder of Sequence 0, or a friend beside one. */
    static boolean god(Permission of, LivingEntity one) {
        LivingEntity holder = of.underOf(one);
        return holder != null && Beyonders.sequenceOf(holder) == 0;
    }

    /** What only Sequence 0 forbids. */
    static @Nullable LivingEntity overInFull(Permission of, LivingEntity one) { return of.over(one, null, Authority.IN_FULL); }

    /** It needed a Permission: the eye of the emblem looks at them and shuts, once a second at most. */
    static void refused(LivingEntity one) {
        long now = one.level().getGameTime();
        if (!(one.level() instanceof ServerLevel sl) || REFUSED.getOrDefault(one.getUUID(), 0L) > now) return;
        REFUSED.put(one.getUUID(), now + SAID);
        FiveEyesFx.refused(Eyes.all(sl), one);
    }

    static void init() {
        // ---------- Destiny ----------
        Leaning.addLuckless(one -> DESTINY.over(one) != null);
        FortuneBars.addRule((who, bar, before, after) -> after <= before ? after : bar == FortuneBars.Bar.LUCK || bar == FortuneBars.Bar.FORTUNE ? DESTINY.over(who) != null ? before : after : god(DESTINY, who) ? before : after);
        Misfortune.addImmunity(one -> god(DESTINY, one));
        BentFate.addImmunity(one -> god(DESTINY, one));
        FateThreads.addImmunity((one, by) -> DESTINY.keepsOff(one, by));
        LatentFates.addImmunity((one, by) -> DESTINY.keepsOff(one, by));
        FateWeave.addImmunity((one, by) -> DESTINY.keepsOff(one, by));
        // ---------- the Spirit World ----------
        Spells.addNoRegen(one -> one.level().getGameTime() / 20 % 2 == 0 && SPIRIT_WORLD.over(one) != null);
        HitForecast.addUnwarned(one -> SPIRIT_WORLD.over(one) != null || FOOLING.over(one) != null);
        // ---------- Fooling ----------
        Information.addMisreading((reader, target) -> reader instanceof LivingEntity who && target instanceof LivingEntity one && who != one && (hides(FOOLING, one, who) || hides(MYSTERIES, one, who)));
        // ---------- Grafting ----------
        Seeker.addLost(target -> target instanceof LivingEntity one && god(GRAFTING, one));
        Support.addBlocker((from, to) -> from != to && overInFull(GRAFTING, from) != null);
        // ---------- Shapeshifting ----------
        Guise.addImmunity(one -> SHAPESHIFTING.over(one) != null);
        Transformed.addImmunity(one -> god(SHAPESHIFTING, one));
        // ---------- the Realm of Mysteries ----------
        Casts.addSecretive(one -> one instanceof ServerPlayer player && MYSTERIES.holds(player));
        EntitySight.addHidden((viewer, target) -> target instanceof LivingEntity one && isOutside(viewer, one));
        // ---------- Miracles ----------
        DeathSaves.addForfeit(one -> overInFull(MIRACLES, one) != null);
        // ---------- History ----------
        Rewind.addImmunity(one -> HISTORY.over(one) != null);
        AbilityWheel.addRefusal((player, entry) -> CALLS_BACK.contains(entry.key()) && HISTORY.over(player) != null ? "What happened stays happened: somebody stronger holds history here" : null);
    }

    /** Does this one stand under a holder who keeps that one from reading them? */
    private static boolean hides(Permission of, LivingEntity one, LivingEntity from) {
        LivingEntity holder = of.underOf(one);
        return holder != null && holder != from && of.binds(holder, from);
    }

    // ---------- Destiny ----------

    private static final Set<Holder<MobEffect>> ILL_OMENS = Set.of(MobEffects.UNLUCK, MobEffects.LUCK, MobEffects.BAD_OMEN, MobEffects.RAID_OMEN, MobEffects.TRIAL_OMEN);

    /** Effects that never take hold: fate on you and yours, luck on an enemy, and at Sequence 0 the light of an enemy's beacon. */
    static boolean denies(LivingEntity one, MobEffectInstance effect) {
        if (ILL_OMENS.contains(effect.getEffect())) return effect.getEffect() != MobEffects.LUCK && god(DESTINY, one) || effect.getEffect() == MobEffects.LUCK && DESTINY.over(one) != null;
        return effect.isAmbient() && effect.getEffect().value().isBeneficial() && overInFull(GRAFTING, one) != null;
    }

    // ---------- the Spirit World ----------

    private static boolean isSpirit(Mob mob) { return mob instanceof Vex || mob instanceof Allay || BodyKind.of(mob) == BodyKind.SPIRIT; }

    /** Those of the Spirit World who come near a holder serve them: whoever hunted them turns on their enemies. */
    private static void spirits(ServerPlayer holder, ServerLevel sl) {
        double far = Math.min(48, SPIRIT_WORLD.reach(holder));
        for (Mob mob : sl.getEntitiesOfClass(Mob.class, holder.getBoundingBox().inflate(far), one -> one.isAlive() && isSpirit(one))) {
            if (Spells.isBoss(mob) || Puppets.is(mob) || CallItUp.is(mob) || Beyonders.isBeyonder(mob) && !SPIRIT_WORLD.binds(holder, mob) || mob instanceof OwnableEntity pet && pet.getOwnerReference() != null && Spells.isFriend(holder, mob)) continue;
            SERVES.put(mob.getUUID(), new Serves(holder.getUUID(), sl.getGameTime() + 40));
            obeys(mob, holder, sl);
        }
    }

    private record Serves(UUID holder, long until) {}
    private static final Map<UUID, Serves> SERVES = new HashMap<>();

    /** Whom a creature serves because of a Permission, or null. */
    static @Nullable UUID serves(LivingEntity mob) { return !SERVES.isEmpty() && SERVES.get(mob.getUUID()) instanceof Serves one && one.until > mob.level().getGameTime() ? one.holder : null; }

    /** It neither hunts nor strikes the one it serves, nor their friends. */
    static boolean spares(LivingEntity mob, LivingEntity target) {
        UUID holder = serves(mob);
        return holder != null && (holder.equals(target.getUUID()) || mob.level().getPlayerByUUID(holder) instanceof Player player && Spells.isFriend(player, target));
    }

    /** It goes after whoever is nearest among their enemies, or comes to them. */
    private static void obeys(Mob mob, LivingEntity holder, ServerLevel sl) {
        LivingEntity target = mob.getTarget();
        if (target != null && target.isAlive() && !spares(mob, target)) return;
        List<LivingEntity> foes = FoolPathway.foes(holder, sl, mob.position(), 24);
        foes.removeIf(one -> one == mob || serves(one) != null);
        LivingEntity prey = Spells.nearest(foes, mob.position());
        if (mob.getTarget() != prey) mob.setTarget(prey);
        if (prey == null && mob.distanceTo(holder) > 6) mob.getNavigation().moveTo(holder, 1.2);
    }

    // ---------- Puppetry ----------

    private static @Nullable UUID masterOf(Mob mob) {
        UUID master = DeclaredDead.masterOf(mob);
        if (master != null) return master;
        if (Marionette.isMarionette(mob)) return Marionette.masterId(mob);
        return mob instanceof OwnableEntity pet && pet.getOwnerReference() != null ? pet.getOwnerReference().getUUID() : null;
    }

    /** Whatever obeys an enemy stands still, and after ten seconds it follows you until you leave. */
    private static void servants(ServerPlayer holder, ServerLevel sl) {
        double far = PUPPETRY.reach(holder);
        for (Mob mob : sl.getEntitiesOfClass(Mob.class, holder.getBoundingBox().inflate(far), one -> one.isAlive() && one.distanceTo(holder) <= far)) {
            UUID id = masterOf(mob);
            if (id == null || !(sl.getEntity(id) instanceof LivingEntity master) || master == holder || !PUPPETRY.binds(holder, master)) continue;
            long now = sl.getGameTime();
            Stood before = STOOD.get(mob.getUUID());
            boolean fresh = before == null || now - before.last > 60;
            STOOD.put(mob.getUUID(), new Stood(fresh ? now : before.since, now));
            long stood = fresh ? 0 : now - before.since;
            if (stood < FOLLOW) {
                Root.applyOwned(mob, STILL, STAND, Set.of(RootRestriction.MOVE, RootRestriction.ATTACK, RootRestriction.ABILITIES));
                if (mob.getTarget() != null) mob.setTarget(null);
                if (fresh) refused(mob);
                continue;
            }
            Root.removeOwned(mob, STILL);
            if (before.last - before.since < FOLLOW) ThreadsFx.rises(Eyes.all(sl), mob, FoolPathway.tag("rises", mob));
            SERVES.put(mob.getUUID(), new Serves(holder.getUUID(), sl.getGameTime() + 40));
            Marionette.turnOn(mob, 40);
            obeys(mob, holder, sl);
        }
    }

    // ---------- Grafting ----------

    /** What an enemy has tied together comes apart. */
    private static void unties(ServerPlayer holder, ServerLevel sl) {
        for (LivingEntity one : GRAFTING.bound(holder, sl)) {
            if (DamageLink.redirectTarget(one) != null) {
                DamageLink.clearRedirect(one);
                refused(one);
            }
            if (DamageLink.isShared(one) && theirs(holder, sl, DamageLink.sharedBy(one))) {
                DamageLink.unshare(one);
                refused(one);
            }
        }
        if (DamageLink.isShared(holder) && theirs(holder, sl, DamageLink.sharedBy(holder))) DamageLink.unshare(holder);
    }

    private static boolean theirs(LivingEntity holder, ServerLevel sl, @Nullable UUID by) { return by == null || !(sl.getEntity(by) instanceof LivingEntity judge && FoolMatchups.knowsTheFace(judge)) && !by.equals(holder.getUUID()) && !(sl.getEntity(by) instanceof LivingEntity one && !GRAFTING.binds(holder, one)); }

    /** Does this blow not arrive at all: sent back by an enemy, by somebody who serves, or by a servant that ought to stand still? */
    static boolean stops(LivingEntity attacker, LivingEntity victim, DamageSource source) {
        if (spares(attacker, victim)) return true;
        boolean sentBack = source.is(DamageTypes.THORNS) || Graft.isSentBack(source) || DamageLink.isPassing();
        if (!sentBack || !GRAFTING.shelters(victim) || !GRAFTING.binds(GRAFTING.underOf(victim), attacker)) return false;
        refused(attacker);
        return true;
    }

    /** At Sequence 0 every fifth blow meant for you lands on somebody else. */
    static boolean somebodyElse(LivingEntity attacker, LivingEntity victim, float amount) {
        if (passing || !(victim instanceof ServerPlayer you) || !GRAFTING.holds(you, Authority.IN_FULL) || !GRAFTING.binds(you, attacker) || !(you.level() instanceof ServerLevel sl)) return false;
        if (BLOWS.merge(you.getUUID(), 1, Integer::sum) % FIFTH != 0) return false;
        LivingEntity near = FoolPathway.nextTo(you, attacker, sl, ELSE), other = near == null ? attacker : near;
        passing = true;
        try {
            FoolPathway.blaming(attacker, () -> FoolPathway.strikeFlat(you, other, amount, FoolPathway.How.PLAIN));
        } finally {
            passing = false;
        }
        return true;
    }

    // ---------- Shapeshifting ----------

    private static void shapes(ServerPlayer holder, ServerLevel sl) {
        for (LivingEntity one : SHAPESHIFTING.bound(holder, sl)) {
            if (Guise.of(one) != null) {
                if (TakeAFace.wears(one)) TakeAFace.off(one, false);
                Guise.takeOff(one);
                refused(one);
            }
            boolean form = GiantForm.isGiant(one) || one instanceof Player player && Form.current(player) != null;
            if (!form || SequenceGap.sequenceOf(one) <= Beyonders.sequenceOf(holder)) WORN.remove(one.getUUID());
            else if (WORN.merge(one.getUUID(), 20, Integer::sum) >= SHAPES) {
                WORN.remove(one.getUUID());
                if (GiantForm.isGiant(one)) GiantForm.end(one);
                if (one instanceof Player player && Form.current(player) != null) Form.end(player);
                refused(one);
            }
        }
    }

    // ---------- the Realm of Mysteries ----------

    /** An enemy who stands outside, while the other one is inside with a holder of Sequence 0: nothing that happens in there is known out here. */
    static boolean isOutside(LivingEntity from, LivingEntity one) {
        if (from == one || !(one.level() instanceof ServerLevel sl) || from.level() != sl) return false;
        for (ServerPlayer holder : sl.players()) {
            if (!MYSTERIES.holds(holder, Authority.IN_FULL) || one != holder && !Spells.isFriend(holder, one) || !MYSTERIES.binds(holder, from)) continue;
            double far = MYSTERIES.reach(holder);
            if (one.distanceTo(holder) <= far && from.distanceTo(holder) > far) return true;
        }
        return false;
    }

    /** Somebody has only been told about you: it was not struck by you, and it does not see you. Nobody calls for help here. */
    static boolean wasOnlyTold(LivingEntity mob, LivingEntity target) {
        return mob.getLastHurtByMob() != target && !mob.hasLineOfSight(target) && god(MYSTERIES, target) && MYSTERIES.binds(MYSTERIES.underOf(target), mob);
    }

    /** Nobody comes when an enemy calls: no reinforcements in reach of a holder. */
    static boolean nobodyComes(ServerLevel sl, net.minecraft.world.phys.Vec3 at) {
        for (ServerPlayer holder : sl.players()) if (MYSTERIES.holds(holder, Authority.IN_FULL) && holder.position().distanceTo(at) <= MYSTERIES.reach(holder)) return true;
        return false;
    }

    // ---------- Miracles ----------

    /** An enemy has cheated death: with half a heart, and nothing else. */
    static void escaped(LivingEntity who) {
        if (!(who.level() instanceof ServerLevel sl) || Puppets.is(who) || MIRACLES.over(who) == null) return;
        Later.run(sl, 1, () -> {
            if (!who.isAlive() || MIRACLES.over(who) == null) return;
            who.setHealth(Math.min(1, who.getHealth()));
            who.setAbsorptionAmount(0);
            for (MobEffectInstance effect : List.copyOf(who.getActiveEffects())) if (effect.getEffect().value().isBeneficial()) who.removeEffect(effect.getEffect());
            refused(who);
        });
    }

    /** A friend dies near a holder of Sequence 0 and gets up again, once in every Minecraft day. */
    static boolean friendGetsUp(LivingEntity victim, DamageSource source) {
        if (!(victim.level() instanceof ServerLevel sl) || Puppets.is(victim) || Marionette.isSummoned(victim) || CallItUp.is(victim) || Lies.is(victim) != null) return false;
        LivingEntity holder = null;
        for (ServerPlayer one : sl.players()) if (one != victim && MIRACLES.holds(one, Authority.IN_FULL) && one.distanceTo(victim) <= MIRACLES.reach(one) && Spells.isFriend(one, victim)) holder = one;
        if (holder == null || !DeathSaves.allowed(victim, source, false)) return false;
        CompoundTag kept = victim instanceof Player player ? Kept.of(player) : victim.getPersistentData();
        long day = sl.getServer().overworld().getGameTime() / DAY;
        if (kept.getLongOr(BACK, -1) == day) return false;
        kept.putLong(BACK, day);
        victim.setHealth(victim.getMaxHealth() / 2);
        victim.clearFire();
        DeathSaves.grace(victim, 40);
        FiveEyesFx.sign(Eyes.all(sl), victim.position().add(0, victim.getBbHeight() + .5, 0), victim.getYRot(), Authority.MIRACLES, 3, 50, FoolPathway.tag("miracle", victim));
        Authority.MIRACLES.sound(Eyes.all(sl), victim.position(), 1.4f);
        Spells.tell(victim, Component.literal("You have died. " + holder.getName().getString() + " does not allow it."));
        return true;
    }

    // ---------- the emblem ----------

    /** How far they are with an authority: held down while somebody stronger near them holds it. */
    static FoolHud.Point point(ServerPlayer player, Authority authority) {
        int sequence = FoolPathway.sequenceOf(player);
        if (authority.heldAt(sequence) && player.level() instanceof ServerLevel sl) for (ServerPlayer other : sl.players())
            if (other != player && FoolPathway.sequenceOf(other) < sequence && of(authority).holds(other) && other.distanceTo(player) <= of(authority).reach(other) && !Spells.isFriend(other, player)) return FoolHud.Point.HELD;
        return FoolHud.Point.of(authority, sequence);
    }

    // ---------- time ----------

    /** Every player: a friend stands under them as well. */
    static void tick(ServerPlayer player, ServerLevel sl) {
        if (player.tickCount % 20 != 0) return;
        boolean hidden = MYSTERIES.shelters(player);
        Physique.keep(player, Attributes.WAYPOINT_TRANSMIT_RANGE, UNMAPPED, hidden ? -1 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, hidden);
        if (!FoolPathway.isFool(player, 2)) return;
        if (GRAFTING.holds(player)) unties(player, sl);
        if (MYSTERIES.holds(player, Authority.IN_FULL)) for (Mob mob : LoseTrack.chasing(player, 2 * MYSTERIES.reach(player))) if (isOutside(mob, player)) LoseTrack.forget(mob, player);
        if (FOOLING.holds(player)) for (LivingEntity one : FOOLING.bound(player, sl)) if (FiveEyes.of(one, player) == 0) FiveEyes.shut(player, one, 1);
        if (SPIRIT_WORLD.holds(player)) spirits(player, sl);
        if (PUPPETRY.holds(player)) servants(player, sl);
        if (SHAPESHIFTING.holds(player)) shapes(player, sl);
        if (DESTINY.holds(player)) {
            if (Misfortune.level(player) > 0) Misfortune.clear(player);
            if (BentFate.isWrong(player)) BentFate.end(player);
        }
        if (player.tickCount % 40 == 0) begins(player, sl);
    }

    /** An authority is yours from now on. */
    private static void begins(ServerPlayer player, ServerLevel sl) {
        List<String> had = Arrays.asList(Kept.chosen(player, "authorities", "").split(",")), now = new ArrayList<>();
        List<Authority> fresh = new ArrayList<>();
        for (Authority one : Authority.values()) if (of(one).isTheirs(player)) {
            now.add(one.id);
            if (!had.contains(one.id)) fresh.add(one);
        }
        if (String.join(",", now).equals(String.join(",", had))) return;
        Kept.choose(player, "authorities", String.join(",", now));
        if (fresh.isEmpty()) return;
        FormsFx.emblem(Eyes.all(sl), player, player, 80, FoolPathway.tag("emblem", player));
        for (int i = 0; i < fresh.size(); i++) {
            Authority one = fresh.get(i);
            Later.run(sl, 10 + i * 24, () -> { if (player.isAlive() && player.level() == sl) FiveEyesFx.permission(Eyes.all(sl), player, one); });
        }
        player.sendSystemMessage(Component.literal((fresh.size() == 1 ? "The authority of " : "The authorities of ") + String.join(", ", fresh.stream().map(one -> one.title).toList()) + (fresh.size() == 1 ? " is" : " are")
                + " yours: nobody within " + Math.round(MIRACLES.reach(player)) + " blocks does it without your permission. /beyonder permission shows and switches them."));
    }

    static void sweep(long now) {
        REFUSED.values().removeIf(until -> until < now);
        SERVES.values().removeIf(one -> one.until < now);
        STOOD.values().removeIf(one -> now - one.last > 60);
    }

    static void forget(UUID who) {
        REFUSED.remove(who);
        BLOWS.remove(who);
        WORN.remove(who);
    }

    static void stops() {
        REFUSED.clear();
        BLOWS.clear();
        STOOD.clear();
        WORN.clear();
        SERVES.clear();
        passing = false;
    }
}
