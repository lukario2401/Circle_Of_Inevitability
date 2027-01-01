package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.error.ErrorPathway;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The Fool against other Pathways: every special case in one place, asked where it matters. One more is a method here and one call. Three have a place of their own:
 * the White Tower (FiveEyes.most), the fires of the Red Priest (FlamingJump takes any flame) and a figurine that goes in your place (FoolPathway.paperTakesIt).
 */
final class FoolMatchups {

    /** What strikes a puppet or an image of yours and finds you: which part of the blow. */
    static final Map<String, Float> FINDS_YOU = Map.of("Everlasting", 1f, "Chained", .5f, "Abyss", .5f, "Patriarch", .5f);
    /** Against those who weave fate nobody gets anything out of it at the same Sequence. */
    static final Set<String> FATE = Set.of("Wheel Of Fortune", "Eternal Edict");
    static final int EATEN = 1200, ROTS = 100, PICKS = 100;
    static final double LIGHT = 16, SLIPS_IN = 32;
    static final float STEALS = 1 / 3f;

    private static final Map<UUID, Map<String, Long>> GONE = new HashMap<>();
    private static final Until MOTHERED = new Until();
    private static boolean finding;

    private FoolMatchups() {}

    private static boolean is(@Nullable LivingEntity one, String pathway) { return one != null && pathway.equals(FoolPathway.pathwayOf(one)); }

    /** Not weaker than you. */
    private static boolean equals(LivingEntity one, LivingEntity you) { return SequenceGap.sequenceOf(one) <= FoolPathway.sequenceOf(you); }

    static void init() {
        ErrorPathway.addTheftListener((thief, from) -> stolen(thief, from));
        AbilityWheel.addRefusal((player, entry) -> GONE.containsKey(player.getUUID()) && GONE.get(player.getUUID()).getOrDefault(entry.key(), 0L) > player.level().getGameTime() ? "It has been eaten: " + ((GONE.get(player.getUUID()).get(entry.key()) - player.level().getGameTime()) / 20 + 1) + " s" : null);
        Healing.addScale((source, target) -> {
            if (is(source, "Mother")) mothers(source, target);
            return 1;
        });
    }

    // ---------- minds ----------

    /** The Visionary rules over minds: two thoughts that are not their own cancel each other. */
    static boolean knowsThoughts(LivingEntity who) { return is(who, "Visionary"); }

    /** Nobody who follows the Wheel of Fortune takes a puppet for alive: its fate is eerily still. */
    static boolean neverBelieves(LivingEntity who, Lies.Lie lie) { return lie.kind.equals("puppet") && is(who, "Wheel Of Fortune"); }

    /** A contract finds you under any face. */
    static boolean knowsTheFace(LivingEntity who) { return is(who, "Justiciar"); }

    // ---------- fate ----------

    /** The Wheel turns for the stronger one, and against an Eternal Edict it is a tug of war: why you cannot jam this, or null. */
    static @Nullable String tugOfWar(LivingEntity you, LivingEntity target) {
        if (FoolPermissions.DESTINY.keepsOff(target, you)) return "Somebody stronger holds the fate of everybody here";
        if (!Beyonders.isBeyonder(target) || !FATE.contains(FoolPathway.pathwayOf(target))) return null;
        int gap = SequenceGap.sequenceOf(target) - FoolPathway.sequenceOf(you);
        return gap < 0 || gap == 0 && is(target, "Eternal Edict") ? "They pull at the other end of it, and nothing moves" : null;
    }

    // ---------- bodies and images ----------

    /** Somebody has struck what they took for you, or one of your puppets. */
    static void struckAnother(LivingEntity you, LivingEntity body, LivingEntity attacker, float amount) {
        if (finding || !you.isAlive() || body == you || !Spells.isEnemy(attacker, you) || you.level() != body.level()) return;
        Float part = FINDS_YOU.get(FoolPathway.pathwayOf(attacker));
        finding = true;
        try {
            if (part != null && amount > 0) Spells.strike(attacker, you, amount * part);
        } finally {
            finding = false;
        }
        if (is(attacker, "Second Law") && !Puppets.is(body)) you.addEffect(new MobEffectInstance(MobEffects.WITHER, ROTS, 1), attacker);                 // when your image rots, you rot along
    }

    /** No figurine saves you from a blow of Death, and the fire of a Red Priest burns paper. */
    static boolean paperFails(DamageSource source) { return source.getEntity() instanceof LivingEntity by && (is(by, "Death") || is(by, "Red Priest") && (source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_EXPLOSION))); }

    /** A figurine catches the curse of a weaker Demoness. Against a strong one you need the fog as well. */
    static boolean catchesCurse(LivingEntity by, LivingEntity who) { return (SequenceGap.sequenceOf(by) > FoolPathway.sequenceOf(who) || HideInTheFog.is(who)) && FoolPathway.paperTakesIt(who); }

    /** Death can take a puppet that has no worm in it: one blow, and it belongs to nobody any more and turns on you. */
    static boolean deathTakes(Mob puppet, LivingEntity attacker) {
        if (!is(attacker, "Death") || !Puppets.is(puppet) || WormOfSpirit.has(puppet) || !(Puppets.master(puppet) instanceof LivingEntity you) || !Spells.isEnemy(you, attacker)) return false;
        Puppets.letsGo(puppet);
        Marionette.release(puppet);
        puppet.setTarget(you);
        Spells.tell(you, Component.literal("Death has taken one of your puppets."));
        return true;
    }

    /** What a Mother gives life to is alive again and nobody's puppet, and her healing opens an eye. */
    private static void mothers(LivingEntity mother, LivingEntity who) {
        if (MOTHERED.is(who)) return;
        MOTHERED.set(who, 20);
        if (who instanceof Mob mob && Puppets.is(mob)) {
            if (!(Puppets.master(mob) instanceof LivingEntity you) || !Spells.isEnemy(you, mother)) return;
            Puppets.letsGo(mob);
            Marionette.release(mob);
        } else FiveEyes.open(who, 1);
    }

    /** A Tail Devourer has eaten a puppet with a worm in it: one of your abilities is gone for a minute. */
    static void eaten(LivingEntity you, LivingEntity by) {
        if (!(you instanceof ServerPlayer player) || !is(by, "Tail Devourer")) return;
        List<AbilityWheel.Entry> all = new ArrayList<>();
        for (AbilityWheel wheel : FoolPathway.keys()) for (AbilityWheel.Entry entry : wheel.entries()) if (FoolPathway.sequenceOf(player) <= entry.sequence()) all.add(entry);
        if (all.isEmpty()) return;
        AbilityWheel.Entry one = all.get(player.getRandom().nextInt(all.size()));
        GONE.computeIfAbsent(player.getUUID(), id -> new HashMap<>()).put(one.key(), player.level().getGameTime() + EATEN);
        player.sendSystemMessage(Component.literal(by.getName().getString() + " has eaten your worm, and with it " + one.name() + ". It comes back in a minute."));
    }

    static boolean isEaten(LivingEntity you, String id) { return GONE.containsKey(you.getUUID()) && GONE.get(you.getUUID()).getOrDefault(id, 0L) > you.level().getGameTime(); }

    // ---------- ways and thieves ----------

    /** A Door of your own Sequence or better walks out through a Door of its own. */
    static boolean walksOut(LivingEntity you, LivingEntity one) { return is(one, "Door") && equals(one, you); }

    /** Error steals what you throw: a card, a sheet of paper. */
    static boolean stealsIt(LivingEntity you, LivingEntity target) {
        if (!is(target, "Error") || !equals(target, you) || target.getRandom().nextFloat() >= STEALS || !(target.level() instanceof ServerLevel sl)) return false;
        sl.addFreshEntity(new ItemEntity(sl, target.getX(), target.getY() + 1, target.getZ(), new ItemStack(Items.PAPER)));
        Spells.tell(you, Component.literal(target.getName().getString() + " has it in their pocket now."));
        return true;
    }

    /** ...and somebody out of the past, whose time is only borrowed. */
    static void stolen(LivingEntity thief, LivingEntity from) {
        if (!FoolPathway.isFool(from, 3) || !(from.level() instanceof ServerLevel)) return;
        Mob one = (Mob) Spells.nearest(CallItUp.of(from), thief.position());
        if (one == null) return;
        int left = CallItUp.left(one);
        CallItUp.changesSides(one);
        if (left > 0) Marionette.summon(one, thief, left);
        Spells.tell(from, Component.literal(thief.getName().getString() + " has stolen " + one.getName().getString() + "."));
    }

    // ---------- every second ----------

    /** In the light of the Sun your Lies last half as long. A stronger Darkness slips into one of its people that you have called up. */
    static void tick(ServerPlayer you, ServerLevel sl) {
        if (you.tickCount % 20 != 11) return;
        for (Lies.Lie lie : Lies.of(you)) if (!lie.forEver && !lie.kind.equals("puppet") && lie.sl == sl && shines(you, sl, lie)) lie.lasts -= 20;
        if (you.tickCount % PICKS != 11) return;
        for (Mob mob : CallItUp.of(you)) if (is(mob, "Darkness") && mob.level() == sl) for (LivingEntity one : FoolPathway.foes(you, sl, mob.position(), SLIPS_IN)) {
            if (!is(one, "Darkness") || SequenceGap.sequenceOf(one) >= SequenceGap.sequenceOf(mob)) continue;
            int left = CallItUp.left(mob);
            CallItUp.changesSides(mob);
            if (left > 0) Marionette.summon(mob, one, left);
            mob.setTarget(you);
            Spells.tell(you, Component.literal("Somebody else looks at you out of " + mob.getName().getString() + "'s eyes."));
            break;
        }
    }

    private static boolean shines(LivingEntity you, ServerLevel sl, Lies.Lie lie) {
        for (LivingEntity one : FoolPathway.foes(you, sl, lie.at(), LIGHT)) if (is(one, "Sun")) return true;
        return false;
    }

    static void forget(UUID who) { GONE.remove(who); }

    static void stops() {
        GONE.clear();
        MOTHERED.clear();
        finding = false;
    }
}
