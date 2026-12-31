package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Taunt;
import net.lukario.circleofinevitability.status.Tempo;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The Seven Lights: one stands beside you for 30 seconds and does what it knows for your side. What a Light does is in begins, every, or at the event it listens to (FoolEvents asks). */
final class SevenLights {

    static final int TICKS = 600, NO_FIGHT = 100, STARS = 7, STAR_EVERY = 8;
    static final double REACH = 48;
    static final float STAR = 60, LEAD = .5f;

    static final Map<FateFx.Light, String> SAYS = new EnumMap<>(FateFx.Light.class);
    private static final Identifier LEADEN = Physique.id("fool_lead");

    private static final class Shining {
        final LivingEntity you;
        final ServerLevel sl;
        final FateFx.Light light;
        final Vec3 at;
        final long begins, until;
        Shining(LivingEntity you, ServerLevel sl, FateFx.Light light, Vec3 at, int ticks) {
            this.you = you; this.sl = sl; this.light = light; this.at = at;
            begins = sl.getGameTime() + FateFx.LIGHT_THERE; until = sl.getGameTime() + ticks;
        }
        boolean on() { return sl.getGameTime() >= begins && sl.getGameTime() < until && you.isAlive() && you.level() == sl; }
        boolean mine(LivingEntity one) { return one == you || Spells.isFriend(you, one); }
        boolean reaches(LivingEntity one) { return one.level() == sl && one.position().distanceTo(you.position()) <= REACH; }
    }

    private static final Map<UUID, Shining> ON = new HashMap<>();
    private static boolean twice;

    static {
        SAYS.put(FateFx.Light.RED, "Will and creatures. Every beast in your reach fights for you, and nobody on your side can be frightened or controlled.");
        SAYS.put(FateFx.Light.ORANGE, "Knowledge and alchemy. The weapons and armour of all enemies turn to lead: heavy, slow and half as good.");
        SAYS.put(FateFx.Light.YELLOW, "Reason and the stars. Seven stars fall on the enemies you look at, 60 damage each.");
        SAYS.put(FateFx.Light.GREEN, "Harmony and the arts. Your side is healed completely, and for 5 seconds nobody can bring themselves to fight.");
        SAYS.put(FateFx.Light.BLUE, "Love and wisdom. The spirituality of your friends is full, and stays full.");
        SAYS.put(FateFx.Light.INDIGO, "Dedication and prayers. It takes every blow that is meant for your friends.");
        SAYS.put(FateFx.Light.VIOLET, "Ritual magic. Everything your friends cast works twice.");
        Fear.addImmunity(who -> shinesOn(who, FateFx.Light.RED) != null);
        Taunt.addImmunity(who -> shinesOn(who, FateFx.Light.RED) != null);
        Casts.addListener((caster, sl, cast) -> {
            if (twice || !cast.copyable() || !(caster instanceof ServerPlayer player) || !(shinesOn(caster, FateFx.Light.VIOLET) instanceof Shining shining)) return;
            Later.run(sl, 6, () -> {
                if (!player.isAlive()) return;
                twice = true;
                try {
                    if (Casts.recast(player, cast)) FateFx.lightGives(Eyes.all(sl), FateFx.Light.VIOLET, shining.at, player);
                } finally {
                    twice = false;
                }
            });
        });
    }

    private SevenLights() {}

    static void init() {}

    static void choose(ServerPlayer player) {
        String chosen = Kept.chosen(player, "the_seven_lights", "green");
        AbilityList list = AbilityList.create("fool_lights").title("Call a Light").hint("30 seconds, one at a time");
        for (FateFx.Light one : FateFx.Light.values()) list.row(FoolPathway.icon("light_" + one.id), one.title, one.id).description(SAYS.get(one)).marked(one.id.equals(chosen));
        list.onPick((you, picks) -> {
            if (picks.isEmpty() || picks.getFirst() < 0) return;
            Kept.choose(you, "the_seven_lights", FateFx.Light.values()[picks.getFirst()].id);
            FoolPathway.fire(you, "the_seven_lights");
        }).open(player);
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        String id = Kept.chosen(player, "the_seven_lights", "green");
        for (FateFx.Light light : FateFx.Light.values()) if (light.id.equals(id)) calls(player, sl, light);
        return AbilityWheel.Result.DONE;
    }

    static void calls(LivingEntity you, ServerLevel sl, FateFx.Light light) {
        Shining before = ON.remove(you.getUUID());
        if (before != null) goes(before);
        Vec3 at = Spells.groundNear(you, sl, you.position().add(Spells.rightOf(you).scale(2.5)), 4);
        if (at == null) at = you.position();
        Shining now = new Shining(you, sl, light, at, TICKS);
        ON.put(you.getUUID(), now);
        FateFx.light(Eyes.all(sl), light, at, you.getYRot(), TICKS, FoolPathway.tag("light", you));
        Later.run(sl, FateFx.LIGHT_THERE, () -> { if (ON.get(you.getUUID()) == now && now.on()) begins(now); });
    }

    private static List<LivingEntity> side(Shining on) {
        List<LivingEntity> all = new ArrayList<>(List.of(on.you));
        for (LivingEntity one : Spells.alliesAround(on.you, on.sl, on.you.position(), REACH)) if (one != on.you && Spells.isFriend(on.you, one)) all.add(one);
        return all;
    }

    private static void begins(Shining on) {
        Eyes all = Eyes.all(on.sl);
        switch (on.light) {
            case GREEN -> { for (LivingEntity one : side(on)) {
                Healing.apply(on.you, one, one.getMaxHealth());
                FateFx.lightGives(all, on.light, on.at, one);
            } }
            case RED -> { for (Mob mob : on.sl.getEntitiesOfClass(Mob.class, on.you.getBoundingBox().inflate(REACH), mob -> beast(mob) && !Marionette.isMarionette(mob) && !Spells.isBoss(mob))) {
                Marionette.noStrings("fool_red");
                if (Marionette.controlInGroup(mob, on.you, TICKS, "fool_red", 24)) FateFx.lightGives(all, on.light, on.at, mob);
            } }
            case YELLOW -> Later.times(on.sl, 1, STAR_EVERY, STARS, n -> {
                if (!on.you.isAlive()) return;
                List<LivingEntity> seen = Spells.enemiesInSight(on.you, on.sl, REACH, 60);
                seen.removeIf(one -> FoolPathway.onlyLivesHere(on.you, one));
                if (seen.isEmpty()) return;
                LivingEntity one = seen.get(n % seen.size());
                FateFx.lightStar(all, one);
                Later.run(on.sl, FateFx.STAR_STRIKES, () -> FoolPathway.strikeFlat(on.you, one, STAR, FoolPathway.How.THROUGH));
            });
            default -> {}
        }
    }

    private static boolean beast(Mob mob) { return mob instanceof Animal || mob.is(FiveEyes.INSTINCT); }

    static void tick(long time) {
        if (ON.isEmpty()) return;
        for (Shining on : List.copyOf(ON.values())) {
            if (on.sl.getGameTime() >= on.until || !on.you.isAlive() || on.you.level() != on.sl) {
                ON.remove(on.you.getUUID(), on);
                goes(on);
                continue;
            }
            if (!on.on() || time % 20 != 0) continue;
            if (on.light == FateFx.Light.BLUE) for (LivingEntity one : side(on)) {
                Spells.giveSpirituality(one, Spells.maxSpiritualityOf(one));
                if (time % 100 == 0) FateFx.lightGives(Eyes.all(on.sl), on.light, on.at, one);
            }
            if (on.light == FateFx.Light.ORANGE) for (LivingEntity one : FoolPathway.foes(on.you, on.sl, on.you.position(), REACH)) {
                Tempo.apply(one, "fool_lead", .7, 30);
                Physique.keep(one, Attributes.ARMOR, LEADEN, -LEAD, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, true);
                Later.run(on.sl, 30, () -> { if (!leaden(one)) Physique.remove(one, Attributes.ARMOR, LEADEN); });
            }
        }
    }

    private static void goes(Shining on) {
        FateFx.lightGoes(Eyes.all(on.sl), on.at, on.you.getYRot(), FoolPathway.tag("light", on.you));
        if (on.light == FateFx.Light.RED) for (Mob mob : Marionette.of(on.you)) if ("fool_red".equals(Marionette.groupOf(mob))) Marionette.release(mob);
    }

    /** The Light that shines for this one's side, or null. */
    private static @Nullable Shining shinesOn(LivingEntity who, FateFx.Light light) {
        if (ON.isEmpty()) return null;
        for (Shining on : ON.values()) if (on.light == light && on.on() && on.reaches(who) && on.mine(who)) return on;
        return null;
    }

    /** What an enemy holds is lead: half as good. */
    static boolean leaden(LivingEntity who) {
        if (ON.isEmpty()) return false;
        for (Shining on : ON.values()) if (on.light == FateFx.Light.ORANGE && on.on() && on.reaches(who) && Spells.isEnemy(on.you, who)) return true;
        return false;
    }

    /** Green: nobody fights. Indigo: the Light takes it. True: this blow does not land. */
    static boolean stops(LivingEntity attacker, LivingEntity victim) {
        if (ON.isEmpty()) return false;
        for (Shining on : ON.values()) if (on.light == FateFx.Light.GREEN && on.on() && on.sl.getGameTime() - on.begins < NO_FIGHT && on.reaches(victim) && on.reaches(attacker)) return true;
        Shining indigo = shinesOn(victim, FateFx.Light.INDIGO);
        if (indigo == null || victim == indigo.you || indigo.mine(attacker)) return false;
        FateFx.lightGives(Eyes.all(indigo.sl), FateFx.Light.INDIGO, indigo.at, victim);
        return true;
    }

    static void forget(UUID who) { if (ON.remove(who) instanceof Shining on) goes(on); }

    static void stops() { ON.clear(); }
}
