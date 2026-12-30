package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Phase;
import net.lukario.circleofinevitability.status.WeaponCoat;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.SpiritsFx.Blood;

/**
 * Bloodline: the power that came with the blood you advanced with. Eight of them, one block each, and all only against what has no body: spirits, the
 * undead, from Sequence 2 on people who have turned into mist or shadow, from 1 on everybody at half strength.
 *
 *   blood(Blood.EARTH_MOTHER, "Mother", "Roots hold everything...", (you, sl, power) -> { ...; return true; })
 *
 * power is 1 and grows: half as much again from Sequence 3 on, and a fifth for each further characteristic of the same Pathway. The ritual says which
 * blood and how much of it: Bloodlines.gives(player, blood, extra). Until somebody has done that, they choose freely.
 */
final class Bloodlines {

    static final double REACH = 24, JUMPS = 10, HOLDS = 8;
    static final int SLEEPS = 60, SERVES = 600, BLINDED = 100, NAMED = 400, NAIL = 12000, ROOTS = 100, HAND = 600, MOST = 4;
    static final float BEAM = 60, BOLT = 25, NAME = .5f, FLESH = .25f;
    private static final String BLOOD = "darkness_blood", MORE = "darkness_blood_more", SERVANTS = "darkness_blood";

    @FunctionalInterface interface Power { boolean works(ServerPlayer you, ServerLevel sl, float power); }

    /** What it does, and the Pathway whose characteristic brings it. */
    record One(Blood blood, String pathway, String does, Power power) {}

    static final Map<Blood, One> ALL = new EnumMap<>(Blood.class);

    private record Until(UUID by, long until, float power) {}
    private static final Map<UUID, Until> NAMES = new HashMap<>(), HANDS = new HashMap<>();
    private static final Map<UUID, Long> GIFT = new HashMap<>();

    static {
        Marionette.noStrings(SERVANTS);
        blood(Blood.EVERNIGHT, "Darkness", "Everyone who sees you lies down and sleeps for 3 seconds.", Bloodlines::evernight);
        blood(Blood.DEATH, "Death", "One of them serves you for 30 seconds.", Bloodlines::death);
        blood(Blood.ETERNAL_BLAZING_SUN, "Sun", "One beam of clean light, 60 damage. For 5 seconds your own Night is 0.", Bloodlines::sun);
        blood(Blood.LORD_OF_STORMS, "Tyrant", "Lightning that only strikes what has no body, and jumps between five of them for 25.", Bloodlines::storms);
        blood(Blood.GOD_OF_KNOWLEDGE, "White Tower", "You read its name. For 20 seconds everybody on your side does half as much damage again to it.", Bloodlines::knowledge);
        blood(Blood.GOD_OF_STEAM, "Paragon", "You nail one into the thing in your hand: for 10 minutes it digs faster, and every 3 seconds a blow with it leaves the mark of that spirit.", Bloodlines::steam);
        blood(Blood.EARTH_MOTHER, "Mother", "Roots hold everything without a body within 8 blocks for 5 seconds.", Bloodlines::mother);
        blood(Blood.GOD_OF_COMBAT, "Twilight Giant", "For 30 seconds your hand and your weapon strike spirits as if they were flesh, and a quarter harder.", Bloodlines::combat);
    }

    private Bloodlines() {}

    private static void blood(Blood blood, String pathway, String does, Power power) { ALL.put(blood, new One(blood, pathway, does, power)); }

    // ---------- whose blood ----------

    /** For the ritual to Sequence 4: this blood for good, and how many further characteristics of it were offered (0 to 4). */
    static void gives(Player player, Blood blood, int more) {
        Kept.of(player).putString(BLOOD, blood.id);
        Kept.of(player).putInt(MORE, Math.clamp(more, 0, MOST));
    }

    /** Whether a ritual has settled it. */
    static boolean isSettled(Player player) { return !Kept.of(player).getStringOr(BLOOD, "").isEmpty(); }

    static Blood of(Player player) {
        String id = Kept.of(player).getStringOr(BLOOD, Kept.chosen(player, "bloodline", Blood.EVERNIGHT.id));
        for (Blood blood : Blood.values()) if (blood.id.equals(id)) return blood;
        return Blood.EVERNIGHT;
    }

    static float power(Player player) { return (1 + .2f * Kept.of(player).getIntOr(MORE, 0)) * (DarknessPathway.sequenceOf(player) <= 3 ? 1.5f : 1); }

    static void choose(ServerPlayer player) {
        if (isSettled(player)) {
            player.sendOverlayMessage(Component.literal("Yours is the blood of " + of(player).title + "."));
            return;
        }
        List<One> all = List.copyOf(ALL.values());
        AbilityList list = AbilityList.create("darkness_blood").title("Whose blood is in you?").hint("It only works on what has no body");
        for (One one : all) list.row(DarknessPathway.icon("blood_" + one.blood.id), one.blood.title, one.pathway).description(one.does).marked(of(player) == one.blood);
        list.onPick((you, picks) -> { if (!picks.isEmpty() && !isSettled(you)) Kept.choose(you, "bloodline", all.get(Math.clamp(picks.getFirst(), 0, all.size() - 1)).blood.id); }).open(player);
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        One one = ALL.get(of(player));
        if (!one.power.works(player, sl, power(player))) return DarknessPathway.refuse(player, DarknessPathway.sequenceOf(player) <= 1 ? "There is nobody here for it." : "It only works on spirits, on the undead and on what has no body.");
        SpiritsFx.blood(Eyes.all(sl), player, one.blood);
        return AbilityWheel.Result.DONE;
    }

    // ---------- on whom ----------

    /** 0: not at all, .5: at half strength, 1. */
    static float on(LivingEntity you, LivingEntity one) {
        int sequence = DarknessPathway.sequenceOf(you);
        BodyKind kind = BodyKind.of(one);
        if (kind == BodyKind.SPIRIT || kind == BodyKind.UNDEAD || sequence == 0) return 1;
        if (sequence <= 2 && (Phase.isPhased(one) || HiddenBody.isHidden(one) || Concealment.isHidden(one))) return 1;
        return sequence == 1 && kind != BodyKind.CONSTRUCT ? .5f : 0;
    }

    private static List<LivingEntity> around(LivingEntity you, ServerLevel sl, Vec3 at, double radius) { return Spells.enemiesAround(you, sl, at, radius).stream().filter(one -> on(you, one) > 0).toList(); }

    private static LivingEntity aimed(ServerPlayer you, ServerLevel sl) { return Spells.aimLiving(you, sl, REACH, false, one -> on(you, one) > 0 && !Spells.isFriend(you, one) && !(one instanceof Player player && player.isCreative())); }

    /** So long, for them: half on players and bosses. */
    private static int time(LivingEntity you, LivingEntity one, float power, int ticks) { return Math.round(ticks * power * on(you, one) * (DarknessPathway.great(one) ? .5f : 1)); }

    // ---------- the eight ----------

    private static boolean evernight(ServerPlayer you, ServerLevel sl, float power) {
        boolean any = false;
        for (LivingEntity one : around(you, sl, you.position(), REACH)) {
            if (!one.hasLineOfSight(you) || one.getLookAngle().dot(you.getEyePosition().subtract(one.getEyePosition()).normalize()) < .2) continue;
            int ticks = DarknessPathway.holdFor(one, "blood_of_evernight", time(you, one, power, SLEEPS));
            if (ticks > 0 && Sleepers.put(you, one, ticks, false) != null) any = true;
        }
        if (any) SpiritsFx.bloodOfEvernight(Eyes.all(sl), you, REACH);
        return any;
    }

    private static boolean death(ServerPlayer you, ServerLevel sl, float power) {
        LivingEntity target = aimed(you, sl);
        if (target == null) return false;
        int ticks = Math.round(SERVES * power * on(you, target));
        if (!(target instanceof Mob mob) || DarknessPathway.great(target)) {                                              // it only kneels
            int kneels = DarknessPathway.holdFor(target, "blood_of_death", time(you, target, power, 60));
            if (kneels == 0) return false;
            Root.applyOwned(target, "darkness_blood", kneels, Set.of(RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.ATTACK));
            SpiritsFx.bloodCollar(Eyes.all(sl), target, kneels, DarknessPathway.tag("collar", target));
            return true;
        }
        if (!Commander.serves(you, sl, mob, ticks, SERVANTS, 1)) return false;
        SpiritsFx.bloodCollar(Eyes.all(sl), mob, ticks, DarknessPathway.tag("collar", mob));
        return true;
    }

    private static boolean sun(ServerPlayer you, ServerLevel sl, float power) {
        LivingEntity target = aimed(you, sl);
        if (target == null) return false;
        SpiritsFx.bloodBeam(Eyes.all(sl), you, target.getBoundingBox().getCenter());
        Later.run(sl, 2, () -> { if (target.isAlive()) DarknessPathway.strikeFlat(you, target, BEAM * power * on(you, target), DarknessPathway.How.HALF_TRUE); });
        Night.lightFor(you, BLINDED);
        return true;
    }

    private static boolean storms(ServerPlayer you, ServerLevel sl, float power) {
        LivingEntity target = aimed(you, sl);
        if (target == null) return false;
        List<LivingEntity> way = new ArrayList<>(List.of(target));
        while (way.size() < 5) {
            LivingEntity last = way.getLast(), next = Spells.nearest(around(you, sl, last.position(), JUMPS).stream().filter(one -> !way.contains(one)).toList(), last);
            if (next == null) break;
            way.add(next);
        }
        List<Vec3> spots = new ArrayList<>(List.of(you.getEyePosition().add(you.getLookAngle())));
        way.forEach(one -> spots.add(one.getBoundingBox().getCenter()));
        SpiritsFx.bloodBolts(Eyes.all(sl), spots);
        Later.each(sl, way, 1, SpiritsFx.BOLT_JUMPS, one -> { if (one.isAlive()) DarknessPathway.strike(you, one, BOLT * power * on(you, one), DarknessPathway.How.PLAIN); });
        return true;
    }

    private static boolean knowledge(ServerPlayer you, ServerLevel sl, float power) {
        LivingEntity target = aimed(you, sl);
        if (target == null) return false;
        int ticks = Math.round(NAMED * power);
        NAMES.put(target.getUUID(), new Until(you.getUUID(), sl.getGameTime() + ticks, NAME * on(you, target)));
        SpiritsFx.bloodName(Eyes.all(sl), target, you, ticks, DarknessPathway.tag("name", target));
        return true;
    }

    private static boolean steam(ServerPlayer you, ServerLevel sl, float power) {
        LivingEntity target = aimed(you, sl);
        if (target == null || target instanceof Player || DarknessPathway.great(target) || BodyKind.of(target) == BodyKind.LIVING) return false;
        var spirit = WildSpirits.kindOf(target);
        SpiritsFx.bloodNail(Eyes.all(sl), you, target.getBoundingBox().getCenter());
        DarknessPathway.strike(you, target, 20 * power, DarknessPathway.How.TRUE);
        int ticks = Math.round(NAIL * power);
        var held = you.getMainHandItem().getItem();
        Later.run(sl, SpiritsFx.NAILED, () -> {
            WeaponCoat.arm(you, "darkness_nail", 100000, ticks, (attacker, one, amount, level) -> {
                if (attacker.getMainHandItem().getItem() != held || GIFT.getOrDefault(attacker.getUUID(), 0L) > level.getGameTime()) return amount;
                GIFT.put(attacker.getUUID(), level.getGameTime() + 60);
                Later.run(level, 1, () -> { if (one.isAlive()) Spirits.ALL.get(spirit).mark.on(attacker, one, level); });
                return amount * 1.1f;
            });
            you.addEffect(new MobEffectInstance(MobEffects.HASTE, ticks, 0, true, false));
            you.sendOverlayMessage(Component.literal("The " + spirit.title + " is nailed to it: " + Spirits.ALL.get(spirit).marks));
        });
        return true;
    }

    private static boolean mother(ServerPlayer you, ServerLevel sl, float power) {
        boolean any = false;
        for (LivingEntity one : around(you, sl, you.position(), HOLDS * Math.min(2, power))) {
            int ticks = DarknessPathway.holdFor(one, "blood_of_the_mother", time(you, one, power, ROOTS));
            if (ticks == 0) continue;
            any = true;
            Root.applyOwned(one, "darkness_roots", ticks, Set.of(RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.TELEPORT));
            SpiritsFx.bloodRoots(Eyes.all(sl), one, ticks, DarknessPathway.tag("roots", one));
        }
        return any;
    }

    private static boolean combat(ServerPlayer you, ServerLevel sl, float power) {
        int ticks = Math.round(HAND * power);
        HANDS.put(you.getUUID(), new Until(you.getUUID(), sl.getGameTime() + ticks, FLESH * power));
        SpiritsFx.bloodHand(Eyes.all(sl), you, ticks, DarknessPathway.tag("hand", you));
        return true;
    }

    /** What a blow becomes through a name that was read, and through a hand that strikes spirits like flesh. */
    static float strikes(LivingEntity victim, LivingEntity attacker, float amount, boolean spell) {
        if (NAMES.isEmpty() && HANDS.isEmpty()) return amount;
        long now = victim.level().getGameTime();
        if (NAMES.get(victim.getUUID()) instanceof Until name && name.until > now) {
            LivingEntity reader = victim.level().getPlayerByUUID(name.by);
            if (reader != null && (attacker == reader || Spells.isFriend(reader, attacker))) amount *= 1 + name.power;
        }
        if (!spell && HANDS.get(attacker.getUUID()) instanceof Until hand && hand.until > now) amount *= 1 + hand.power * on(attacker, victim);
        return amount;
    }

    static void sweep(long now) {
        NAMES.values().removeIf(one -> one.until < now);
        HANDS.values().removeIf(one -> one.until < now);
    }

    static void forget(UUID who) {
        HANDS.remove(who);
        GIFT.remove(who);
    }

    static void stops() {
        NAMES.clear();
        HANDS.clear();
        GIFT.clear();
    }
}
