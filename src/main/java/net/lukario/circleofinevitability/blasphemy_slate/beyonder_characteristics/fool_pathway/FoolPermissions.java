package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.Graft;
import net.lukario.circleofinevitability.combat.Guise;
import net.lukario.circleofinevitability.combat.HitForecast;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Leaning;
import net.lukario.circleofinevitability.combat.Likeness;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Permissions;
import net.lukario.circleofinevitability.combat.Permissions.Permission;
import net.lukario.circleofinevitability.combat.Rewind;
import net.lukario.circleofinevitability.combat.Seeker;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Support;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.DamageLink;
import net.lukario.circleofinevitability.status.DamageWeb;
import net.lukario.circleofinevitability.status.DeclaredDead;
import net.lukario.circleofinevitability.status.Form;
import net.lukario.circleofinevitability.status.GiantForm;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.Transformed;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The nine Permissions of the Fool: from the Sequence you hold an authority at, nobody near you does certain things unless you let them. Who is bound, how far
 * it reaches and the switches are combat/Permissions; this says what each of the nine does. Everything else in the package asks here:
 * FoolPermissions.PUPPETRY.over(enemy), FoolPermissions.full(GRAFTING, enemy), FoolPermissions.god(DESTINY, friend).
 */
public final class FoolPermissions {

    static final int SAID = 20, DAY = 24000, STANDS_STILL = 200, SHAPE = 60, FIFTH = 5, HEARD = 60;
    private static final int HOLDS = 15;

    private static final Map<Authority, Permission> ALL = new EnumMap<>(Authority.class);

    public static final Permission DESTINY = one(Authority.DESTINY, "Luck, misfortune, curses and prophecies don't reach you or your friends, and no enemy is ever luckier than anybody else.");
    public static final Permission SPIRIT_WORLD = one(Authority.SPIRIT_WORLD, "Spirits, Vexes, Allays and whatever is summoned from there serve you. The spirituality of enemies comes back at half speed, and their intuition is silent.");
    public static final Permission FOOLING = one(Authority.FOOLING, "Every enemy has at least one eye closed, and no thinking opens the last one. True sight, divination and every sense for danger show it what you like. Nobody else's lies work on you or your friends.");
    public static final Permission GRAFTING = one(Authority.GRAFTING, "What enemies have tied together comes apart: reflected damage, shared damage, blows that are passed on. At Sequence 0 their homing shots lose you, what they do for their side helps nobody but themselves, and every fifth blow meant for you lands on somebody else.");
    public static final Permission SHAPESHIFTING = one(Authority.SHAPESHIFTING, "Nobody changes shape unless you let them. Disguises fall off, and the Mythical Form of a weaker Sequence ends after 3 seconds.");
    public static final Permission PUPPETRY = one(Authority.PUPPETRY, "Nothing obeys an enemy. Its servants, tamed beasts and puppets stand still, and after 10 seconds they follow you until you leave.");
    public static final Permission MYSTERIES = one(Authority.MYSTERIES, "Nothing about you gets out: no enemy sees your name, your health or your Sequence, and no map, compass or divination finds you. At Sequence 0 nothing that happens within your reach is known outside, and no enemy inside can call for help.");
    public static final Permission MIRACLES = one(Authority.MIRACLES, "Whoever escapes death by a totem, a ward or a second life gets up with half a heart and nothing else. At Sequence 0 it doesn't happen at all, and a friend who dies near you gets up again, once in every Minecraft day.");
    public static final Permission HISTORY = one(Authority.HISTORY, "What happened stays happened. No enemy rewinds, undoes or calls back anything.");

    private static final Map<UUID, Long> REFUSED = new HashMap<>();
    /** Blows meant for a holder, counted. */
    private static final Map<UUID, Integer> BLOWS = new HashMap<>();
    /** Servants that obey nobody: since when. Shapes that are not allowed: since when. */
    private static final Map<UUID, Long> IDLE = new HashMap<>(), SHAPED = new HashMap<>();
    private static final Identifier UNMAPPED = Physique.id("fool_permission_unmapped");
    private static boolean turning;

    private FoolPermissions() {}

    private static Permission one(Authority authority, String text) {
        Permission one = Permissions.of(FoolPathway.PATHWAY, authority.id, authority.title).heldFrom(Math.max(authority.inPartFrom, Authority.IN_FULL)).says(text).allowed(() -> authority.allowed)
                .shows(holder -> FiveEyesFx.permission(Eyes.only(holder), holder, authority));
        ALL.put(authority, one);
        return one;
    }

    public static Permission of(Authority authority) { return ALL.get(authority); }

    /** What only Sequence 0 forbids: whose it is, or null. */
    static @Nullable LivingEntity full(Permission of, LivingEntity one) { return of.over(one, null, Authority.IN_FULL); }

    /** A holder of Sequence 0, or a friend beside one. */
    static boolean god(Permission of, @Nullable LivingEntity one) {
        if (one == null || !(one instanceof Player) && !(one instanceof OwnableEntity) && !(one instanceof Mob mob && Marionette.isMarionette(mob))) return false;
        LivingEntity holder = of.underOf(one);
        return holder != null && Beyonders.sequenceOf(holder) == 0;
    }

    /** It needed a Permission: the eye of the emblem looks at them and shuts, once a second at most. */
    static void refused(LivingEntity one) {
        long now = one.level().getGameTime();
        if (!(one.level() instanceof ServerLevel sl) || REFUSED.getOrDefault(one.getUUID(), 0L) > now) return;
        REFUSED.put(one.getUUID(), now + SAID);
        FiveEyesFx.refused(Eyes.all(sl), one);
    }

    static void init() {
        // ---------- Miracles ----------
        DeathSaves.addForfeit(one -> full(MIRACLES, one) != null);
        // ---------- Grafting ----------
        Seeker.addLost(entity -> entity instanceof LivingEntity one && god(GRAFTING, one));
        Support.addBlocker((provider, receiver) -> provider != null && provider != receiver && full(GRAFTING, provider) != null);
        // ---------- the Realm of Mysteries ----------
        Information.addMisreading((reader, target) -> reader instanceof LivingEntity who && target instanceof LivingEntity one && hides(one, who));
        EntitySight.addHidden((viewer, target) -> target instanceof LivingEntity one && hides(one, viewer));
        // ---------- Fooling and the Spirit World ----------
        HitForecast.addUnwarned(one -> FOOLING.over(one) != null || SPIRIT_WORLD.over(one) != null);
        Spells.addNoRegen(one -> (one.tickCount & 1) == 0 && one instanceof Player && SPIRIT_WORLD.over(one) != null);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpirituality.addRegenScale(one -> SPIRIT_WORLD.over(one) == null ? 1 : .5);
        // ---------- History ----------
        Rewind.addImmunity(one -> HISTORY.over(one) != null);
        // ---------- Destiny ----------
        Misfortune.addImmunity(one -> god(DESTINY, one));
        Leaning.addLuckless(one -> DESTINY.over(one) != null);
        FortuneBars.addRule((who, bar, before, after) -> (bar == FortuneBars.Bar.LUCK || bar == FortuneBars.Bar.FORTUNE) && after > before && DESTINY.over(who) != null ? before : after);
        net.lukario.circleofinevitability.combat.LatentFates.addImmunity((one, by) -> one != by && god(DESTINY, one));
        net.lukario.circleofinevitability.combat.FateWeave.addImmunity((one, by) -> one != by && god(DESTINY, one));
        // ---------- Shapeshifting ----------
        Transformed.addImmunity(one -> god(SHAPESHIFTING, one));
    }

    // ---------- Miracles ----------

    /** Something has kept them alive: under your Permission half a heart is all they have. */
    static void escapes(LivingEntity victim) {
        LivingEntity holder = MIRACLES.over(victim);
        if (holder == null || !(victim.level() instanceof ServerLevel sl) || Puppets.is(victim)) return;
        boolean dies = full(MIRACLES, victim) != null;
        Later.run(sl, 1, () -> {
            if (!victim.isAlive() || victim.isRemoved()) return;
            refused(victim);
            if (dies && !victim.level().isClientSide()) {
                victim.invulnerableTime = 0;
                victim.kill(sl);
                return;
            }
            for (MobEffectInstance effect : List.copyOf(victim.getActiveEffects())) if (effect.getEffect().value().isBeneficial()) victim.removeEffect(effect.getEffect());
            victim.setAbsorptionAmount(0);
            victim.setHealth(Math.min(1, victim.getHealth()));
        });
    }

    /** A friend who dies beside a god of miracles gets up again, once in every Minecraft day. */
    static boolean wakes(LivingEntity victim, net.minecraft.world.damagesource.DamageSource source) {
        if (!(victim instanceof ServerPlayer friend) || !DeathSaves.allowed(friend, source, false)) return false;
        LivingEntity holder = MIRACLES.underOf(friend);
        if (holder == null || holder == friend || Beyonders.sequenceOf(holder) != 0) return false;
        long now = friend.level().getGameTime();
        if (Kept.of(friend).getLongOr("fool_woken", -DAY) + DAY > now || !DeathSaves.spend(friend)) return false;
        Kept.of(friend).putLong("fool_woken", now);
        friend.setHealth(friend.getMaxHealth() / 2);
        friend.clearFire();
        DeathSaves.grace(friend, 40);
        FormsFx.returns(Eyes.all(friend.level()), friend.position(), friend.getYRot(), 1);
        return true;
    }

    // ---------- Grafting ----------

    /** Harm that has been sent back or handed on by whoever is bound never arrives. */
    static boolean comesApart(LivingEntity attacker, net.minecraft.world.damagesource.DamageSource source) {
        if (!Graft.isSentBack(source) || GRAFTING.over(attacker) == null) return false;
        refused(attacker);
        return true;
    }

    /** Every fifth blow that is meant for you lands on somebody else. */
    static boolean landsElsewhere(LivingEntity attacker, LivingEntity victim, float amount) {
        if (turning || !(victim instanceof ServerPlayer you) || !GRAFTING.holds(you, Authority.IN_FULL) || !GRAFTING.binds(you, attacker)) return false;
        if (BLOWS.merge(you.getUUID(), 1, Integer::sum) % FIFTH != 0) return false;
        LivingEntity other = Spells.nearest(FoolPathway.foes(you, you.level(), you.position(), 24).stream().filter(one -> one != attacker).toList(), you.position());
        turning = true;
        try {
            LivingEntity hit = other == null ? attacker : other;
            FoolDeeds.instead(you, hit, amount, () -> FoolPathway.strikeFlat(you, hit, amount, FoolPathway.How.PLAIN));
        } finally {
            turning = false;
        }
        return true;
    }

    private static void grafting(ServerPlayer you, ServerLevel sl) {
        for (LivingEntity one : GRAFTING.bound(you, sl)) {
            if (FoolMatchups.knowsYou(one)) continue;                                                    // what a Justiciar has joined stays joined
            boolean apart = false;
            LivingEntity to = DamageLink.redirectTarget(one);
            if (to != null && !Spells.isEnemy(one, to)) {                                                // what sends it to an enemy of theirs is somebody else's trick, perhaps yours
                DamageLink.clearRedirect(one);
                apart = true;
            }
            DamageWeb.Web web = DamageWeb.of(one);
            if (web != null && theirs(you, sl, web.credit())) {
                web.remove(one);
                apart = true;
            }
            if (DamageLink.isShared(one) && theirs(you, sl, DamageLink.sharedBy(one))) {
                DamageLink.unshare(one);
                apart = true;
            }
            if (apart) refused(one);
        }
        if (GRAFTING.holds(you, Authority.IN_FULL)) for (ShulkerBullet shot : sl.getEntitiesOfClass(ShulkerBullet.class, you.getBoundingBox().inflate(24))) if (!(shot.getOwner() instanceof LivingEntity by) || GRAFTING.binds(you, by)) shot.discard();
    }

    /** Not a tie of yours, or of a friend. */
    private static boolean theirs(LivingEntity you, ServerLevel sl, @Nullable UUID credit) { return credit == null || !credit.equals(you.getUUID()) && !(sl.getEntity(credit) instanceof LivingEntity by && Spells.isFriend(you, by)); }

    // ---------- the Realm of Mysteries ----------

    /** Is this one kept from that one? */
    static boolean hides(LivingEntity one, LivingEntity from) {
        if (one == from) return false;
        LivingEntity holder = MYSTERIES.underOf(one);
        if (holder != null && MYSTERIES.binds(holder, from)) return true;
        holder = FOOLING.underOf(one);
        return holder != null && FOOLING.binds(holder, from);
    }

    /** Nobody out there learns of it, and nobody in there can call for help: only whoever sees you themselves, or was struck by you, wants you. */
    static boolean unknown(LivingEntity mob, LivingEntity target) {
        LivingEntity holder = MYSTERIES.underOf(target);
        if (holder == null || Beyonders.sequenceOf(holder) != 0 || !MYSTERIES.binds(holder, mob)) return false;
        return mob.distanceTo(holder) > MYSTERIES.reach(holder) || mob instanceof Mob one && !net.lukario.circleofinevitability.combat.Provoked.within(one, target, HEARD) && !one.hasLineOfSight(target);
    }

    private static void mysteries(ServerPlayer you) { for (Mob mob : LoseTrack.chasing(you, 2 * MYSTERIES.reach(you))) if (mob.distanceTo(you) > MYSTERIES.reach(you) && MYSTERIES.binds(you, mob)) LoseTrack.forget(mob, you); }

    // ---------- Fooling ----------

    /** Somebody else's lie does not work on them. */
    static boolean seesThrough(LivingEntity liar, LivingEntity who) { return FOOLING.keepsOff(who, liar); }

    private static void fooling(ServerPlayer you, ServerLevel sl) { for (LivingEntity one : FOOLING.bound(you, sl)) if (FiveEyes.of(one) == 0 && !FoolPathway.onlyLivesHere(you, one)) FiveEyes.shut(you, one, 1); }

    // ---------- the Spirit World ----------

    private static boolean fromThere(Mob mob) { return mob instanceof Vex || mob instanceof Allay || BodyKind.of(mob) == BodyKind.SPIRIT || Marionette.isSummoned(mob); }

    static boolean serves(LivingEntity mob, LivingEntity target) {
        LivingEntity holder = target instanceof Player ? SPIRIT_WORLD.underOf(target) : null;
        return holder != null && mob instanceof Mob one && fromThere(one) && !Spells.isBoss(one) && SPIRIT_WORLD.binds(holder, one);
    }

    private static void spirits(ServerPlayer you, ServerLevel sl) {
        for (Mob mob : sl.getEntitiesOfClass(Mob.class, you.getBoundingBox().inflate(48), one -> one.isAlive() && fromThere(one) && !Spells.isBoss(one) && !Puppets.is(one))) {
            if (mob instanceof Allay || SPIRIT_WORLD.binds(you, mob)) {
                LivingEntity had = mob.getTarget();
                if (had != null && had != you && !Spells.isFriend(you, had)) continue;
                LivingEntity enemy = Spells.nearest(FoolPathway.foes(you, sl, you.position(), 24).stream().filter(one -> one != mob && !(one instanceof Mob other && fromThere(other)) && !FoolPathway.onlyLivesHere(you, one)).toList(), mob.position());
                mob.setTarget(enemy);
                if (enemy == null && mob.distanceTo(you) > 6) mob.getMoveControl().setWantedPosition(you.getX(), you.getEyeY() + 1, you.getZ(), 1);
            }
        }
    }

    // ---------- Puppetry ----------

    /** Whom it obeys, or null. */
    static @Nullable LivingEntity obeys(Mob mob) {
        if (Marionette.isMarionette(mob) && Marionette.sideOf(mob) instanceof LivingEntity master) return master;
        if (mob instanceof OwnableEntity pet && pet.getOwner() instanceof LivingEntity owner) return owner;
        return DeclaredDead.masterOf(mob) instanceof UUID id && mob.level() instanceof ServerLevel sl && sl.getEntity(id) instanceof LivingEntity master ? master : null;
    }

    private static @Nullable LivingEntity takesFrom(LivingEntity you, Mob mob) {
        LivingEntity master = obeys(mob);
        return master != null && master != you && PUPPETRY.binds(you, master) ? master : null;
    }

    /** Its threads are held by somebody whom nothing obeys any more. */
    static boolean idle(LivingEntity mob) { return !IDLE.isEmpty() && IDLE.containsKey(mob.getUUID()); }

    private static void puppetry(ServerPlayer you, ServerLevel sl) {
        long now = sl.getGameTime();
        for (Mob mob : sl.getEntitiesOfClass(Mob.class, you.getBoundingBox().inflate(PUPPETRY.reach(you)), Mob::isAlive)) {
            if (mob.distanceTo(you) > PUPPETRY.reach(you) || takesFrom(you, mob) == null) continue;
            long since = IDLE.computeIfAbsent(mob.getUUID(), id -> {
                refused(mob);
                return now;
            });
            mob.setTarget(null);
            if (now - since < STANDS_STILL) {
                Root.applyOwned(mob, "fool_obeys_nobody", HOLDS, Set.of(RootRestriction.MOVE, RootRestriction.ATTACK));
                continue;
            }
            Root.removeOwned(mob, "fool_obeys_nobody");
            if (mob.distanceTo(you) > 4) mob.getNavigation().moveTo(you, 1.2);
            else mob.getNavigation().stop();
        }
    }

    // ---------- Destiny ----------

    private static void destiny(ServerPlayer you, ServerLevel sl) {
        for (LivingEntity one : DESTINY.bound(you, sl)) for (var bar : List.of(FortuneBars.Bar.LUCK, FortuneBars.Bar.FORTUNE)) if (FortuneBars.get(one, bar) > 0) FortuneBars.set(one, bar, 0);
        untouched(you);
        for (LivingEntity friend : Spells.alliesAround(you, sl, you.position(), DESTINY.reach(you))) if (Spells.isFriend(you, friend)) untouched(friend);
    }

    private static void untouched(LivingEntity one) {
        if (Misfortune.level(one) > 0) Misfortune.clear(one);
        for (var omen : List.of(MobEffects.UNLUCK, MobEffects.BAD_OMEN, MobEffects.TRIAL_OMEN, MobEffects.RAID_OMEN)) if (one.hasEffect(omen)) one.removeEffect(omen);
    }

    // ---------- Shapeshifting ----------

    private static void shapes(ServerPlayer you, ServerLevel sl) {
        long now = sl.getGameTime();
        for (LivingEntity one : SHAPESHIFTING.bound(you, sl)) {
            boolean fell = false;
            if (Guise.of(one) != null) {
                Guise.takeOff(one);
                fell = true;
            }
            if (one instanceof Mob mob && Likeness.faceOf(mob) != null) {
                Likeness.takeOff(mob);
                fell = true;
            }
            if (one instanceof Player && Transformed.isTransformed(one)) {
                Transformed.end(one);
                fell = true;
            }
            if (fell) refused(one);
            boolean form = GiantForm.isGiant(one) || one instanceof Player player && Form.current(player) != null;
            if (!form || Beyonders.sequenceOf(one) <= Beyonders.sequenceOf(you)) {
                SHAPED.remove(one.getUUID());
                continue;
            }
            if (now - SHAPED.computeIfAbsent(one.getUUID(), id -> now) < SHAPE) continue;
            SHAPED.remove(one.getUUID());
            if (GiantForm.isGiant(one)) GiantForm.end(one);
            if (one instanceof Player player && Form.current(player) != null) Form.end(player);
            refused(one);
        }
    }

    // ---------- the emblem ----------

    /** How far they are with an authority: held down while somebody stronger near them holds it. */
    static FoolHud.Point point(ServerPlayer player, Authority authority) {
        int sequence = FoolPathway.sequenceOf(player);
        if (authority.heldAt(sequence) && player.level() instanceof ServerLevel sl)
            for (ServerPlayer other : sl.players()) if (other != player && FoolPathway.isFool(other, 2) && FoolPathway.sequenceOf(other) < sequence && of(authority).holds(other) && other.distanceTo(player) <= of(authority).reach(other) && !Spells.isFriend(other, player)) return FoolHud.Point.HELD;
        return FoolHud.Point.of(authority, sequence);
    }

    // ---------- time ----------

    /** Every player: a friend stands under them as well. */
    static void tick(ServerPlayer player, ServerLevel sl) {
        if (player.tickCount % 20 == 0) {
            boolean hidden = MYSTERIES.underOf(player) != null;
            if (hidden && player.hasEffect(MobEffects.GLOWING)) player.removeEffect(MobEffects.GLOWING);
            Physique.keep(player, Attributes.WAYPOINT_TRANSMIT_RANGE, UNMAPPED, hidden ? -1 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, hidden);
        }
        if (!FoolPathway.isFool(player, 2)) return;
        if (player.tickCount % 10 == 0) {
            if (GRAFTING.holds(player)) grafting(player, sl);
            if (PUPPETRY.holds(player)) puppetry(player, sl);
        }
        if (player.tickCount % 20 != 0) return;
        if (MYSTERIES.holds(player, Authority.IN_FULL)) mysteries(player);
        if (SPIRIT_WORLD.holds(player)) spirits(player, sl);
        if (DESTINY.holds(player)) destiny(player, sl);
        if (SHAPESHIFTING.holds(player)) shapes(player, sl);
        if (player.tickCount % 40 != 0) return;
        if (FOOLING.holds(player)) fooling(player, sl);
        begins(player, sl);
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
        FormsFx.emblem(Eyes.all(sl), player, null, 80, FoolPathway.tag("emblem", player));
        FoolHud.emblem(player, authority -> point(player, authority));
        for (int i = 0; i < fresh.size(); i++) {
            Authority one = fresh.get(i);
            Later.run(sl, 10 + i * 16, () -> { if (player.isAlive() && player.level() == sl) FiveEyesFx.permission(Eyes.all(sl), player, one); });
        }
        Spells.tell(player, Component.literal((fresh.size() == 1 ? "The authority of " : "The authorities of ") + String.join(", ", fresh.stream().map(one -> one.title).toList()) + (fresh.size() == 1 ? " is" : " are")
                + " yours: nobody within " + Math.round(MIRACLES.reach(player)) + " blocks does it without your permission. /beyonder permission shows and switches them."));
    }

    /** Servants that nobody holds back any more obey their masters again. */
    static void sweep(net.minecraft.server.MinecraftServer server, long now) {
        REFUSED.values().removeIf(until -> until < now);
        IDLE.keySet().removeIf(id -> {
            for (ServerLevel sl : server.getAllLevels()) if (sl.getEntity(id) instanceof Mob mob && mob.isAlive())
                return sl.players().stream().noneMatch(you -> PUPPETRY.holds(you) && you.distanceTo(mob) <= PUPPETRY.reach(you) && takesFrom(you, mob) != null);
            return true;
        });
    }

    static void forget(UUID who) {
        REFUSED.remove(who);
        BLOWS.remove(who);
        SHAPED.remove(who);
    }

    static void stops() {
        REFUSED.clear();
        BLOWS.clear();
        IDLE.clear();
        SHAPED.clear();
        turning = false;
    }
}
