package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.Config;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpirituality;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Intentions;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Leaning;
import net.lukario.circleofinevitability.combat.LightsOut;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Permissions;
import net.lukario.circleofinevitability.combat.Permissions.Permission;
import net.lukario.circleofinevitability.combat.SightLimit;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Written;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.AttackTempo;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.DeclaredDead;
import net.lukario.circleofinevitability.status.EffectDuration;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Madness;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.Nocturnality;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The five Permissions of Darkness: from the Sequence you hold an authority at, nobody near you does certain things unless you let them. Who is bound, how far
 * it reaches and the switches are combat/Permissions; this says what each of the five does. Everything else in the package asks here:
 * DarknessPermissions.DARKNESS.over(enemy), DarknessPermissions.god(HORROR, friend).
 */
public final class DarknessPermissions {

    static final int BOOSTS = 40, LAMP = 40, LAMP_OUT = 12000, LONG = 20, SAID = 20, HERE = 128, SOULS = 24, AT_LEAST = 2, AT_LEAST_ZERO = 5;
    static final double SEES = 8, SPREADS = 6, SLEEPS = 2, COSTS = 2;
    static final float FLOWS = .5f;
    static final String SCRIBBLE = "▒▒▒▒▒";

    private static final Map<Authority, Permission> ALL = new EnumMap<>(Authority.class);

    public static final Permission DARKNESS = one(Authority.DARKNESS, "A light that an enemy makes goes out after 2 seconds. Whoever sleeps sleeps twice as long, and only you can wake them. At Sequence 0 it is night wherever you are, and nobody who dies there comes back: no totem, no second life.");
    public static final Permission SPIRIT = one(Authority.SPIRIT, "The spirituality of enemies does not come back, every ability costs them double, and half of what they spend flows to you. No spirit, no undead and no summoned creature attacks you. The dead leave their spirit behind, and it is yours if you want it.");
    public static final Permission CONCEALMENT = one(Authority.CONCEALMENT, "Nothing finds you or your friends: no marker, no outline, no divination. Nobody outside notices what happens within your reach. At Sequence 0 enemies see 8 blocks far, nothing is hidden from you, and in the chat your name and your place turn into pencil scribble.");
    public static final Permission MISFORTUNE = one(Authority.MISFORTUNE, "No enemy has luck: no critical hits, no dodges, and no chance of theirs comes true. Each of them has at least 2 Misfortune. At Sequence 0 it is 5, a mishap of one also happens to every other enemy within 6 blocks, and you and your friends never have any.");
    public static final Permission HORROR = one(Authority.HORROR, "Whoever looks at you trembles and strikes a fifth slower. Whatever takes an enemy longer than a second breaks off the moment you look at it: eating, drawing a bow, a Creeper's fuse, a long cast. At Sequence 0 every boost of an enemy ends after 2 seconds, and nobody frightens, charms or maddens you and your friends.");

    private static final Map<UUID, Long> REFUSED = new HashMap<>();
    private static final Set<UUID> UNNAMED = new HashSet<>();
    /** While a mishap spreads, it does not spread again. */
    private static boolean spreading;

    private DarknessPermissions() {}

    private static Permission one(Authority authority, String text) {
        Permission one = Permissions.of(DarknessPathway.PATHWAY, authority.id, authority.title).heldFrom(authority.heldFrom).says(text).allowed(() -> authority.allowed)
                .reach(sequence -> sequence <= 0 ? 128 : sequence == 1 ? 64 : sequence == 2 ? 32 : 16)
                .shows(holder -> FormsFx.permission(Eyes.only(holder), holder, authority, of(authority).reach(holder)));
        ALL.put(authority, one);
        return one;
    }

    public static Permission of(Authority authority) { return ALL.get(authority); }

    /** A holder of Sequence 0, or a friend beside one. */
    static boolean god(Permission of, LivingEntity one) {
        if (!(one instanceof Player) && !(one instanceof OwnableEntity)) return false;
        LivingEntity holder = of.underOf(one);
        return holder != null && Beyonders.sequenceOf(holder) == 0;
    }

    /** What only Sequence 0 forbids. */
    static @Nullable LivingEntity overInFull(Permission of, LivingEntity one) { return of.over(one, null, Authority.IN_FULL); }

    /** It needed a Permission: they see the sign of the authority, once a second at most. */
    static void refused(LivingEntity one, Authority authority) {
        long now = one.level().getGameTime();
        if (!(one.level() instanceof ServerLevel sl) || REFUSED.getOrDefault(one.getUUID(), 0L) > now) return;
        REFUSED.put(one.getUUID(), now + SAID);
        FormsFx.refused(Eyes.all(sl), authority, one);
    }

    static void init() {
        // ---------- Darkness ----------
        Slumber.addDurationScale(one -> DARKNESS.over(one) == null ? 1 : SLEEPS);
        Slumber.addDeepSleep((sleeper, by) -> DARKNESS.over(sleeper) instanceof LivingEntity holder && holder != by);
        DeathSaves.addForfeit(one -> overInFull(DARKNESS, one) != null);
        // ---------- Spirit ----------
        Spells.addNoRegen(one -> SPIRIT.over(one) != null);
        Spells.addCostScale(player -> SPIRIT.over(player) == null ? 1 : (float) COSTS);
        MobSpirituality.addCostScale(one -> SPIRIT.over(one) == null ? 1 : COSTS);
        Spells.addSpendListener((who, amount) -> { if (SPIRIT.over(who) instanceof LivingEntity holder) Spells.giveSpirituality(holder, amount * FLOWS); });
        // ---------- Concealment ----------
        Information.addMisreading((reader, target) -> reader instanceof LivingEntity who && target instanceof LivingEntity one && hides(one, who));
        EntitySight.addHidden((viewer, target) -> target instanceof LivingEntity one && hides(one, viewer));
        Casts.addSecretive(one -> one instanceof ServerPlayer player && CONCEALMENT.holds(player));
        Written.addRule(DarknessPermissions::written);
        // ---------- Misfortune ----------
        Leaning.addLuckless(one -> MISFORTUNE.over(one) != null);
        FortuneBars.addRule((who, bar, before, after) -> (bar == FortuneBars.Bar.LUCK || bar == FortuneBars.Bar.FORTUNE) && after > before && MISFORTUNE.over(who) != null ? before : after);
        Misfortune.addImmunity(one -> god(MISFORTUNE, one));
        Misfortune.addListener((victim, mishap, source) -> {
            if (spreading || !(victim.level() instanceof ServerLevel sl) || !(overInFull(MISFORTUNE, victim) instanceof LivingEntity holder)) return;
            Later.run(sl, 5, () -> spreads(holder, sl, victim, mishap));
        });
        // ---------- Horror ----------
        EffectDuration.addRule((one, effect) -> effect.getDuration() > BOOSTS && effect.getEffect().value().isBeneficial() && overInFull(HORROR, one) != null ? (double) BOOSTS / effect.getDuration() : 1);
        Fear.addImmunity(one -> god(HORROR, one));
        Madness.addImmunity(one -> god(HORROR, one));
    }

    // ---------- Darkness ----------

    /** Somebody has put up a light: under your Permission it burns for two seconds. */
    static void lights(Entity by, ServerLevel sl, BlockPos pos) {
        if (!(by instanceof LivingEntity who) || !LightsOut.shines(sl.getBlockState(pos)) || DARKNESS.over(who, Vec3.atCenterOf(pos)) == null) return;
        BlockPos here = pos.immutable();
        Later.run(sl, LAMP, () -> {
            LivingEntity holder = DARKNESS.over(who, Vec3.atCenterOf(here));
            if (holder == null || !LightsOut.out(holder, sl, here, LAMP_OUT)) return;
            NightFx.lampSpark(Eyes.all(sl), Vec3.atCenterOf(here), 40, DarknessPathway.tag("permission_lamp", holder));
            refused(who, Authority.DARKNESS);
        });
    }

    /** How much longer somebody sleeps. */
    static double sleeps(LivingEntity who) { return DARKNESS.over(who) == null ? 1 : SLEEPS; }

    /** Whoever strikes them or makes a noise does not wake them, unless it is the holder. */
    static boolean keepsAsleep(LivingEntity who, @Nullable LivingEntity by) { return DARKNESS.over(who) instanceof LivingEntity holder && holder != by; }

    /** It is night around whoever holds it in full. */
    static boolean isTheirNight(LivingEntity one) {
        if (!(one.level() instanceof ServerLevel sl)) return false;
        for (ServerPlayer holder : sl.players()) if (DARKNESS.holds(holder, Authority.IN_FULL) && holder.distanceTo(one) <= DARKNESS.reach(holder)) return true;
        return false;
    }

    // ---------- Spirit ----------

    /** No spirit, no undead and no summoned creature attacks them. */
    static boolean servesTheDead(LivingEntity mob, LivingEntity target) {
        if (!SPIRIT.holds(target) || !SPIRIT.binds(target, mob)) return false;
        BodyKind kind = BodyKind.of(mob);
        return kind == BodyKind.SPIRIT || kind == BodyKind.UNDEAD || mob instanceof Mob one && DeclaredDead.masterOf(one) != null;
    }

    /** Its spirit stays, and it is yours if you want it. */
    static void dies(LivingEntity victim) {
        if (!(victim.level() instanceof ServerLevel sl) || victim instanceof net.minecraft.world.entity.decoration.ArmorStand || WildSpirits.isWild(victim) || victim instanceof Mob mob && DeclaredDead.masterOf(mob) != null) return;
        for (ServerPlayer holder : sl.players()) {
            if (holder == victim || !SPIRIT.holds(holder) || holder.distanceTo(victim) > SPIRIT.reach(holder) || WildSpirits.around(sl, holder.position(), HERE).size() >= SOULS) continue;
            Vec3 at = victim.position().add(0, .2, 0);
            SpiritsFx.Spirit kind = WildSpirits.kindOf(victim);
            Later.run(sl, 20, () -> WildSpirits.comes(sl, at, kind, Knell.SOUL * 3, true));
            return;
        }
    }

    // ---------- Concealment ----------

    /** Does somebody's Concealment keep this one from being found by that one? Another who conceals at the same Sequence (a Door) cancels it. */
    static boolean hides(LivingEntity one, LivingEntity from) {
        if (one == from) return false;
        LivingEntity holder = CONCEALMENT.underOf(one, true);
        return holder != null && binds(holder, from);
    }

    private static boolean binds(LivingEntity holder, LivingEntity one) { return CONCEALMENT.binds(holder, one) && !cancels(holder, one); }

    private static boolean cancels(LivingEntity holder, LivingEntity one) {
        if (Beyonders.sequenceOf(holder) != Beyonders.sequenceOf(one)) return false;
        for (Permission other : Permissions.of(one)) if (other != CONCEALMENT && other.id().equals(CONCEALMENT.id()) && other.holds(one)) return true;
        return DarknessMatchups.KNOWS_ALL.contains(DarknessPathway.pathwayOf(one));
    }

    /** Whoever stands outside does not notice them, and against a god nobody sees further than 8 blocks. */
    static boolean overlooks(LivingEntity mob, LivingEntity target) {
        LivingEntity holder = CONCEALMENT.underOf(target, true);
        if (holder == null || !binds(holder, mob)) return false;
        return mob.distanceTo(holder) > CONCEALMENT.reach(holder) || Beyonders.sequenceOf(holder) == 0 && mob.distanceTo(target) > SEES && !DarknessMatchups.seesInTheDark(mob);
    }

    private static void concealment(ServerPlayer player, ServerLevel sl) {
        for (Mob mob : LoseTrack.chasing(player, 2 * CONCEALMENT.reach(player))) if (overlooks(mob, player)) LoseTrack.forget(mob, player);
        if (!CONCEALMENT.holds(player, Authority.IN_FULL)) return;
        for (LivingEntity one : CONCEALMENT.bound(player, sl)) {
            if (cancels(player, one)) continue;
            if (one instanceof ServerPlayer enemy && !DarknessMatchups.seesInTheDark(enemy)) SightLimit.set(enemy, "darkness_permission", SEES, 0x05030A, 30);
            if (Reveal.isHidden(one) && !(one instanceof Player other && other.isSpectator()) && !Erase.isGone(one)) {
                Reveal.comesOut(one, 40);
                EntitySight.extend(player, one, 30);
            }
        }
    }

    static boolean isNameless(Player player) { return Config.darknessHidesNames && CONCEALMENT.holds(player, Authority.IN_FULL); }

    private static final Pattern PLACE = Pattern.compile("(-?\\d{1,8})(?:[.,]\\d+)?[\\s,;/]+(?:(-?\\d{1,4})(?:[.,]\\d+)?[\\s,;/]+)?(-?\\d{1,8})(?:[.,]\\d+)?");

    /** Their name, and any numbers that would lead to them. */
    static String written(String text, @Nullable Entity writer, MinecraftServer server) {
        if (!Config.darknessHidesNames) return text;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!isNameless(player)) continue;
            String name = player.getGameProfile().name();
            if (name.length() > 1) text = text.replaceAll("(?i)" + Pattern.quote(name), SCRIBBLE);
            if (writer == player) continue;                                                                            // what you tell of yourself you want told
            Matcher places = PLACE.matcher(text);
            text = places.replaceAll(found -> Math.abs(Long.parseLong(found.group(1)) - player.getX()) <= HERE && Math.abs(Long.parseLong(found.group(3)) - player.getZ()) <= HERE ? SCRIBBLE : Matcher.quoteReplacement(found.group()));
        }
        return text;
    }

    private static void names(ServerPlayer player) {
        boolean now = isNameless(player);
        if (now ? !UNNAMED.add(player.getUUID()) : !UNNAMED.remove(player.getUUID())) return;
        player.refreshDisplayName();
    }

    // ---------- Misfortune ----------

    /** No critical hits either. */
    static boolean isLuckless(LivingEntity one) { return MISFORTUNE.over(one) != null; }

    private static void misfortune(ServerPlayer player, ServerLevel sl) {
        boolean full = MISFORTUNE.holds(player, Authority.IN_FULL);
        int least = full ? AT_LEAST_ZERO : AT_LEAST;
        for (LivingEntity one : MISFORTUNE.bound(player, sl)) {
            int has = Misfortune.level(one);
            if (has < least) Curse.gives(player, one, least - has, least);
            for (var bar : List.of(FortuneBars.Bar.LUCK, FortuneBars.Bar.FORTUNE)) if (FortuneBars.get(one, bar) > 0) FortuneBars.set(one, bar, 0);
        }
        if (!full) return;
        for (LivingEntity one : Spells.alliesAround(player, sl, player.position(), MISFORTUNE.reach(player))) if (Spells.isFriend(player, one) && Misfortune.level(one) > 0) Misfortune.clear(one);
        if (Misfortune.level(player) > 0) Misfortune.clear(player);
    }

    private static void spreads(LivingEntity holder, ServerLevel sl, LivingEntity victim, Misfortune.Mishap mishap) {
        if (!holder.isAlive()) return;
        spreading = true;
        try {
            for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, victim.getBoundingBox().inflate(SPREADS), one -> one != victim && one.isAlive() && one.distanceTo(victim) <= SPREADS && MISFORTUNE.binds(holder, one)))
                Misfortune.befall(one, mishap, Math.max(1, Misfortune.level(one)), holder instanceof Player player ? player : null);
        } finally {
            spreading = false;
        }
    }

    // ---------- Horror ----------

    private static void horror(ServerPlayer player, ServerLevel sl) {
        double reach = HORROR.reach(player);
        boolean seen = HorrorAura.canBeSeen(player);
        for (LivingEntity one : HORROR.bound(player, sl)) {
            if (seen && HorrorAura.looksAt(one, player, reach)) AttackTempo.apply(one, "darkness_permission_horror", .8, 15);
            if (takesLong(one, sl) && HorrorAura.looksAt(player, one, reach)) {
                Intentions.breakOff(one, sl, 10);
                refused(one, Authority.HORROR);
            }
        }
    }

    /** What it does takes longer than a second: no quick blow, no raised shield. */
    static boolean takesLong(LivingEntity one, ServerLevel sl) {
        if (one.isUsingItem()) return !one.isBlocking() && one.getUseItem().getUseDuration(one) > LONG;
        Intentions.Intent now = Intentions.begunBy(one, sl);
        return now != null && (now.kind() == Intentions.Kind.BURST || now.soon() >= LONG);
    }

    /** Boosts that were there before, or that never end. */
    private static void boosts(ServerPlayer player, ServerLevel sl) {
        for (LivingEntity one : HORROR.bound(player, sl)) for (MobEffectInstance effect : List.copyOf(one.getActiveEffects())) {
            if (!effect.getEffect().value().isBeneficial() || !effect.isInfiniteDuration() && effect.getDuration() <= BOOSTS + 20) continue;
            one.removeEffect(effect.getEffect());
            one.addEffect(new MobEffectInstance(effect.getEffect(), BOOSTS, effect.getAmplifier(), effect.isAmbient(), effect.isVisible()));
        }
        for (LivingEntity friend : Spells.alliesAround(player, sl, player.position(), HORROR.reach(player))) if (Spells.isFriend(player, friend)) calms(friend);
        calms(player);
    }

    private static void calms(LivingEntity one) {
        if (Fear.isAfraid(one)) Fear.end(one);
        if (Taunt.isTaunted(one)) Taunt.remove(one);
        if (Madness.get(one) > 0) Madness.clear(one);
        Moods.ends(one);
    }

    // ---------- the emblem ----------

    /** How far they are with an authority: held down while somebody stronger near them holds it. */
    static DarknessHud.Point point(ServerPlayer player, Authority authority) {
        int sequence = DarknessPathway.sequenceOf(player);
        if (authority.heldAt(sequence) && player.level() instanceof ServerLevel sl)
            for (ServerPlayer other : sl.players()) if (other != player && DarknessPathway.sequenceOf(other) < sequence && of(authority).holds(other) && other.distanceTo(player) <= of(authority).reach(other) && !Spells.isFriend(other, player)) return DarknessHud.Point.HELD;
        return DarknessHud.Point.of(authority, sequence);
    }

    // ---------- time ----------

    private static final net.minecraft.resources.Identifier UNMAPPED = Physique.id("darkness_permission_unmapped");

    /** Every player: a friend stands under them as well. */
    static void tick(ServerPlayer player, ServerLevel sl) {
        if (player.tickCount % 20 == 0) {
            boolean hidden = CONCEALMENT.shelters(player, true);
            if (hidden && player.hasEffect(MobEffects.GLOWING)) player.removeEffect(MobEffects.GLOWING);
            Physique.keep(player, Attributes.WAYPOINT_TRANSMIT_RANGE, UNMAPPED, hidden ? -1 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, hidden);
            names(player);
        }
        if (!DarknessPathway.isDarkness(player, 3)) return;
        if (player.tickCount % 5 == 0 && HORROR.holds(player)) horror(player, sl);
        if (player.tickCount % 20 != 0) return;
        if (HORROR.holds(player, Authority.IN_FULL)) boosts(player, sl);
        if (CONCEALMENT.holds(player)) concealment(player, sl);
        if (MISFORTUNE.holds(player)) misfortune(player, sl);
        if (SPIRIT.holds(player)) for (Mob mob : LoseTrack.chasing(player, 48)) if (servesTheDead(mob, player)) LoseTrack.forget(mob, player);
        if (DARKNESS.holds(player, Authority.IN_FULL)) Nocturnality.forceNight(sl, player.position(), DARKNESS.reach(player), 25);
        if (player.tickCount % 40 == 0) begins(player);
    }

    /** An authority is yours from now on. */
    private static void begins(ServerPlayer player) {
        List<String> had = Arrays.asList(Kept.chosen(player, "authorities", "").split(",")), now = new ArrayList<>();
        List<Authority> fresh = new ArrayList<>();
        for (Authority one : Authority.values()) if (of(one).isTheirs(player)) {
            now.add(one.id);
            if (!had.contains(one.id)) fresh.add(one);
        }
        if (String.join(",", now).equals(String.join(",", had))) return;
        Kept.choose(player, "authorities", String.join(",", now));
        if (fresh.isEmpty() || !(player.level() instanceof ServerLevel sl)) return;
        FormsFx.emblem(Eyes.all(sl), player, 80);
        for (int i = 0; i < fresh.size(); i++) {
            Authority one = fresh.get(i);
            Later.run(sl, 10 + i * 24, () -> { if (player.isAlive() && player.level() == sl) FormsFx.permission(Eyes.all(sl), player, one, Math.min(24, of(one).reach(player))); });
        }
        Spells.tell(player, Component.literal((fresh.size() == 1 ? "The authority of " : "The authorities of ") + String.join(", ", fresh.stream().map(one -> one.title).toList()) + (fresh.size() == 1 ? " is" : " are")
                + " yours: nobody within " + Math.round(HORROR.reach(player)) + " blocks does it without your permission. /beyonder permission shows and switches them."));
    }

    static void sweep(long now) { REFUSED.values().removeIf(until -> until < now); }

    static void forget(UUID who) {
        REFUSED.remove(who);
        UNNAMED.remove(who);
    }

    static void stops() {
        REFUSED.clear();
        UNNAMED.clear();
        spreading = false;
    }
}
