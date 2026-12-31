package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Intentions;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Permissions;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Cleansing;
import net.lukario.circleofinevitability.status.Exposed;
import net.lukario.circleofinevitability.status.Taunt;
import net.lukario.circleofinevitability.status.Tempo;
import net.lukario.circleofinevitability.status.Toy;
import net.lukario.circleofinevitability.status.Weight;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.fish.WaterAnimal;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Lend a Concept: an idea out of the thing in your hand is tied to somebody for 30 seconds. What each idea does while it is there is in tick(...), and at the events
 * that ask here (gives, takes). One more idea: a value in GraftFx.Idea (its things, its model, its icon), its words in SAYS, and one case below.
 */
final class LendAConcept {

    static final int TICKS = 600;
    static final double REACH = 32, PLACE = 8;

    static final Map<GraftFx.Idea, String> SAYS = new EnumMap<>(GraftFx.Idea.class);
    private record Lent(GraftFx.Idea idea, LivingEntity you, LivingEntity one, long until) {}
    private static final Map<UUID, Map<GraftFx.Idea, Lent>> ON = new HashMap<>();
    private record Place(GraftFx.Idea idea, LivingEntity you, ServerLevel sl, Vec3 at, long until) {}
    private static final List<Place> PLACES = new ArrayList<>();

    static {
        SAYS.put(GraftFx.Idea.LIGHT, "It floats up, can't come down, and every blow throws it three times as far.");
        SAYS.put(GraftFx.Idea.HEAVY, "It can't jump, it sinks, and it falls twice as hard.");
        SAYS.put(GraftFx.Idea.SLIPPERY, "It finds no footing anywhere.");
        SAYS.put(GraftFx.Idea.BURNING, "It burns, and no water helps.");
        SAYS.put(GraftFx.Idea.BRITTLE, "The next blow does twice as much.");
        SAYS.put(GraftFx.Idea.DRY, "Potions run off it, and what lives in water can't breathe there.");
        SAYS.put(GraftFx.Idea.LOUD, "Everybody hears each step it takes, whether it is invisible or not.");
        SAYS.put(GraftFx.Idea.SOFT, "Its blows do a third of the damage.");
        SAYS.put(GraftFx.Idea.PRICKLY, "Whoever touches it gets hurt, its friends too.");
        SAYS.put(GraftFx.Idea.STICKY, "It sticks to the ground, and whatever touches it sticks to it.");
        SAYS.put(GraftFx.Idea.SLOW, "It does everything half as fast.");
        SAYS.put(GraftFx.Idea.TARGET, "Every shot nearby finds it.");
        SAYS.put(GraftFx.Idea.DELICIOUS, "Every beast around wants to eat it.");
        SAYS.put(GraftFx.Idea.YOUNG, "A grown creature is a small one again, and strikes like one.");
        SAYS.put(GraftFx.Idea.OPEN, "Its name, its Sequence and its next attack can be read.");
        Cleansing.addListener(who -> { if (ON.remove(who.getUUID()) instanceof Map<?, ?> all && who.level() instanceof ServerLevel sl) for (Object idea : all.keySet()) GraftFx.ideaGoes(Eyes.all(sl), who, tag((GraftFx.Idea) idea, who)); });
    }

    private LendAConcept() {}

    static void init() {}

    private static String tag(GraftFx.Idea idea, LivingEntity who) { return FoolPathway.tag("idea_" + idea.id, who); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        int sequence = FoolPathway.sequenceOf(player);
        ItemStack held = player.getMainHandItem();
        double reach = FoolPathway.grownReach(player, 1, REACH);
        LivingEntity target = Spells.aimLiving(player, sl, reach, false, one -> one != player);
        if (sequence == 0 && target != null && (held.is(ItemTags.STONE_CRAFTING_MATERIALS) || held.is(Items.STONE))) return toAStone(player, sl, target);
        GraftFx.Idea idea = GraftFx.Idea.of(held);
        if (idea == null) return FoolPathway.refuse(player, "There is no idea in this that you could lend");
        int ticks = FoolPathway.grownTime(player, 1, TICKS);
        if (target == null && sequence == 0 && player.getXRot() > 20 && player.pick(reach, 1, false).getType() != HitResult.Type.MISS) {
            Vec3 at = Spells.aimGround(player, sl, reach);
            PLACES.add(new Place(idea, player, sl, at, sl.getGameTime() + ticks));
            GraftFx.lendsToAPlace(Eyes.all(sl), at, PLACE, idea, ticks, "fool_place_" + BlockPos.containing(at).asLong());
            return AbilityWheel.Result.DONE;
        }
        lends(player, target == null ? player : target, idea, ticks, sl);
        return AbilityWheel.Result.DONE;
    }

    /** Sequence 0: their Permissions belong to the stone for 30 seconds, and the stone does nothing with them. */
    private static AbilityWheel.Result toAStone(ServerPlayer you, ServerLevel sl, LivingEntity holder) {
        if (Permissions.of(holder).isEmpty()) return FoolPathway.refuse(you, "They hold no Permission");
        GraftFx.authorityTied(Eyes.all(sl), you, holder, TICKS, FoolPathway.tag("authority", holder));
        Later.run(sl, GraftFx.AUTHORITY_TIED, () -> Permissions.takeAway(holder, TICKS));
        return AbilityWheel.Result.DONE;
    }

    static void lends(LivingEntity you, LivingEntity one, GraftFx.Idea idea, int ticks, ServerLevel sl) {
        GraftFx.lends(Eyes.all(sl), you, one, idea, ticks, tag(idea, one));
        int lasts = Spells.isEnemy(you, one) && FoolPathway.great(one) ? ticks / 2 : ticks;
        Later.run(sl, GraftFx.IDEA_THERE, () -> has(you, one, idea, lasts));
    }

    private static void has(LivingEntity you, LivingEntity one, GraftFx.Idea idea, int ticks) {
        if (!one.isAlive()) return;
        boolean friend = one == you || !Spells.isEnemy(you, one);
        ON.computeIfAbsent(one.getUUID(), id -> new EnumMap<>(GraftFx.Idea.class)).put(idea, new Lent(idea, you, one, one.level().getGameTime() + ticks));
        switch (idea) {
            case LIGHT -> one.addEffect(new MobEffectInstance(friend ? MobEffects.SLOW_FALLING : MobEffects.LEVITATION, friend ? ticks : Math.min(ticks, 200), 0, false, false), you);
            case HEAVY -> {
                Weight.put(one, 2, ticks);
                Root.applyOwned(one, "fool_heavy", ticks, Set.of(RootRestriction.JUMP));
            }
            case SLOW -> Tempo.apply(one, "fool_slow", .5, ticks);
            case STICKY -> Tempo.apply(one, "fool_sticky", .15, ticks);
            case YOUNG -> { if (one instanceof Mob && !Spells.isBoss(one)) Toy.make(one, ticks); }
            case LOUD, OPEN -> Exposed.apply(one, ticks);
            default -> {}
        }
        if (idea == GraftFx.Idea.OPEN) reads(you, one);
    }

    private static void reads(LivingEntity you, LivingEntity one) { Spells.tell(you, Component.literal(one.getDisplayName().getString() + (Beyonders.isBeyonder(one) ? ", " + Beyonders.pathwayOf(one) + ", Sequence " + Beyonders.sequenceOf(one) : ", no Beyonder"))); }

    static boolean is(@Nullable LivingEntity one, GraftFx.Idea idea) { return one != null && !ON.isEmpty() && ON.getOrDefault(one.getUUID(), Map.of()).get(idea) instanceof Lent lent && lent.until > one.level().getGameTime(); }

    /** What a blow of theirs is worth. */
    static float gives(LivingEntity attacker) { return is(attacker, GraftFx.Idea.SOFT) ? 1f / 3 : 1; }

    /** And one that lands on them: glass breaks once, a feather flies. */
    static float takes(LivingEntity victim, @Nullable Entity by) {
        if (ON.isEmpty()) return 1;
        if (is(victim, GraftFx.Idea.LIGHT) && by != null) Later.run((ServerLevel) victim.level(), 1, () -> Spells.push(victim, by.position(), 1.5, .5));
        if (!is(victim, GraftFx.Idea.BRITTLE)) return 1;
        ON.get(victim.getUUID()).remove(GraftFx.Idea.BRITTLE);
        GraftFx.ideaGoes(Eyes.all((ServerLevel) victim.level()), victim, tag(GraftFx.Idea.BRITTLE, victim));
        return 2;
    }

    static boolean falls(LivingEntity who) { return is(who, GraftFx.Idea.HEAVY); }

    static boolean dry(LivingEntity who) { return is(who, GraftFx.Idea.DRY); }

    static void tick(long time) {
        for (Place place : List.copyOf(PLACES)) {
            if (place.until <= place.sl.getGameTime() || !place.you.isAlive()) {
                PLACES.remove(place);
                continue;
            }
            if (time % 20 == 0) for (LivingEntity one : place.sl.getEntitiesOfClass(LivingEntity.class, new AABB(place.at, place.at).inflate(PLACE), one -> one != place.you && one.position().distanceTo(place.at) <= PLACE)) has(place.you, one, place.idea, 30);
        }
        if (ON.isEmpty()) return;
        for (var entry : List.copyOf(ON.entrySet())) {
            for (Lent lent : List.copyOf(entry.getValue().values())) {
                if (!lent.one.isAlive() || lent.one.isRemoved() || lent.until <= lent.one.level().getGameTime()) entry.getValue().remove(lent.idea);
                else goesOn(lent, (ServerLevel) lent.one.level(), time);
            }
            if (entry.getValue().isEmpty()) ON.remove(entry.getKey());
        }
    }

    private static void goesOn(Lent lent, ServerLevel sl, long time) {
        LivingEntity one = lent.one;
        boolean enemy = Spells.isEnemy(lent.you, one);
        switch (lent.idea) {
            case SLIPPERY -> {
                Vec3 v = one.getDeltaMovement();
                double speed = v.horizontalDistance();
                if (!one.onGround() || speed < .02) break;
                double more = Math.min(1.35, .7 / speed);
                one.setDeltaMovement(v.x * more, v.y, v.z * more);
                one.hurtMarked = true;
            }
            case BURNING -> {
                if (time % 20 != 0) break;
                if (one.isInWaterOrRain()) FoolPathway.strikeFlat(lent.you, one, 1, FoolPathway.How.PLAIN);
                one.igniteForTicks(40);
            }
            case DRY -> {
                if (time % 10 != 0) break;
                for (MobEffectInstance effect : List.copyOf(one.getActiveEffects())) if (!effect.isInfiniteDuration()) one.removeEffect(effect.getEffect());
                if (time % 20 == 0 && (one instanceof WaterAnimal || one.isSensitiveToWater() || one.getType() == EntityTypes.GUARDIAN || one.getType() == EntityTypes.DROWNED)) FoolPathway.strikeFlat(lent.you, one, 2, FoolPathway.How.TRUE);
            }
            case LOUD -> {
                if (time % 8 != 0 || one.getDeltaMovement().horizontalDistanceSqr() < .001) break;
                Spells.sound(sl, one.position(), SoundEvents.BELL_BLOCK, .7f, 1.4f);
                sl.gameEvent(one, GameEvent.STEP, one.position());
                one.addEffect(new MobEffectInstance(MobEffects.GLOWING, 20, 0, false, false));
            }
            case PRICKLY -> { if (time % 10 == 0) for (LivingEntity near : sl.getEntitiesOfClass(LivingEntity.class, one.getBoundingBox().inflate(.4), near -> near != one && near != lent.you)) near.hurtServer(sl, sl.damageSources().cactus(), 3); }
            case STICKY -> { if (time % 10 == 0) for (LivingEntity near : sl.getEntitiesOfClass(LivingEntity.class, one.getBoundingBox().inflate(.4), near -> near != one && near != lent.you)) Tempo.apply(near, "fool_sticky", .15, 20); }
            case TARGET -> { for (Projectile shot : sl.getEntitiesOfClass(Projectile.class, one.getBoundingBox().inflate(16), shot -> shot.isAlive() && shot.getOwner() != one && shot.getDeltaMovement().lengthSqr() > .04 && !(enemy && shot.getOwner() == null))) {
                double speed = shot.getDeltaMovement().length();
                shot.setDeltaMovement(shot.getDeltaMovement().normalize().scale(.6).add(one.getBoundingBox().getCenter().subtract(shot.position()).normalize().scale(.6)).normalize().scale(speed));
                shot.hurtMarked = true;
            } }
            case DELICIOUS -> { if (time % 40 == 0) for (Mob beast : sl.getEntitiesOfClass(Mob.class, one.getBoundingBox().inflate(24), beast -> beast != one && beast.isAlive() && (beast.is(FiveEyes.INSTINCT) || beast instanceof Animal && beast.getAttribute(Attributes.ATTACK_DAMAGE) != null))) Taunt.apply(beast, one, 60); }
            case OPEN -> { if (time % 20 == 0 && lent.you instanceof ServerPlayer you && you.level() == sl && !Information.blocked(you, one)) you.sendOverlayMessage(Component.literal(Intentions.advice(you, one, sl))); }
            default -> {}
        }
    }

    static void forget(UUID who) { ON.remove(who); }

    static void stops() {
        ON.clear();
        PLACES.clear();
    }
}
