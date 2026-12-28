package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Shot;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Key 7, Love (Sequence 2): the Arrow of the True Heart and the hearts it takes, Make a Match, Love Me. */
final class PatriarchCupid {

    static final String LOVE_GROUP = "patriarch_love";
    static final int LOVE_SLOTS = 4, FOREVER = 20 * 60 * 60 * 10, HEART_TICKS = 6000;

    record Heart(UUID owner, String name, long until) {}

    private static final Map<UUID, List<Heart>> SHELF = new HashMap<>();
    private static final Map<UUID, Integer> CHOSEN = new HashMap<>();
    /** Whose heart is gone, and until when: a mob turns on its own side. Value: the archer. */
    private record Heartless(UUID by, long until) {}
    private static final Map<UUID, Heartless> HEARTBROKEN = new HashMap<>();
    /** Players and bosses who cannot strike whom until when. */
    static final Map<UUID, Map<UUID, Long>> SMITTEN = new HashMap<>();
    /** The first half of "somebody else". */
    private static final Map<UUID, LivingEntity> FIRST = new HashMap<>();
    private static final String PICK = "patriarch_match";

    private static final Shot ARROW = Shot.of(PatriarchModels.of("true_arrow").glow().scale(1.2f)).speed(3.2).range(64).width(0.6);

    private PatriarchCupid() {}

    static void smite(LivingEntity one, LivingEntity loved, int ticks) {
        SMITTEN.computeIfAbsent(one.getUUID(), id -> new HashMap<>()).put(loved.getUUID(), one.level().getGameTime() + ticks);
    }

    static boolean cannotStrike(LivingEntity attacker, LivingEntity victim) {
        Map<UUID, Long> loved = SMITTEN.get(attacker.getUUID());
        Long until = loved == null ? null : loved.get(victim.getUUID());
        if (until != null && until > attacker.level().getGameTime()) return true;
        return holds(victim, attacker.getUUID()) && attacker instanceof Mob && attacker.getLastHurtByMob() != victim;
    }

    // ---- the shelf

    static List<Heart> hearts(LivingEntity caster) {
        List<Heart> mine = SHELF.get(caster.getUUID());
        if (mine == null) return List.of();
        mine.removeIf(heart -> heart.until <= caster.level().getGameTime());
        return mine;
    }

    static boolean holds(LivingEntity caster, UUID owner) {
        return hearts(caster).stream().anyMatch(heart -> heart.owner.equals(owner));
    }

    static int room(LivingEntity caster) {
        int sequence = Patriarch.sequenceOf(caster);
        return sequence <= 0 ? 8 : sequence <= 1 ? 6 : 4;
    }

    static Heart chosen(ServerPlayer player) {
        List<Heart> mine = hearts(player);
        return mine.isEmpty() ? null : mine.get(Math.floorMod(CHOSEN.getOrDefault(player.getUUID(), 0), mine.size()));
    }

    // ---- the arrow

    static AbilityWheel.Result arrow(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, 64);
        if (target == null && !hearts(player).isEmpty()) {
            Patriarch.HEART_KEY.open(player);
            return AbilityWheel.Result.FREE;
        }
        Vec3 hand = Spells.clearStart(player, sl, player.getEyePosition().add(0, -0.2, 0));
        shoot(player, sl, hand, Spells.aimFrom(player, sl, hand, 64));
        if (net.lukario.circleofinevitability.status.Form.isIn(player, PatriarchForms.CUPID))           // the Cupid's bow looses two
            shoot(player, sl, hand, Spells.turned(Spells.aimFrom(player, sl, hand, 64), 4));
        PatriarchFx.on(sl, "true_bow", player, 0.6, 10);
        Spells.sound(sl, hand, net.lukario.circleofinevitability.sounds.ModSounds.patriarch("bowstring"), 1.5f, 0.7f);
        return AbilityWheel.Result.DONE;
    }

    private static void shoot(ServerPlayer player, ServerLevel sl, Vec3 from, Vec3 way) {
        ARROW.onHit((target, at) -> strikeHeart(player, sl, target)).fire(player, sl, from, way);
    }

    /** Whoever has lost it does not know any more whom they are fighting for. */
    static void strikeHeart(LivingEntity caster, ServerLevel sl, LivingEntity target) {
        if (!target.isAlive() || Spells.isFriend(caster, target)) return;
        int ticks = Spells.isBoss(target) ? 200 : target instanceof Player ? 160 : 600;
        HEARTBROKEN.put(target.getUUID(), new Heartless(caster.getUUID(), sl.getGameTime() + ticks));
        if (target instanceof Player) {
            target.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 160, 0));
            target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0));
            Spells.tell(target, Component.literal("Your heart is gone. Who were you fighting for?"));
        }
        List<Heart> mine = SHELF.computeIfAbsent(caster.getUUID(), id -> new ArrayList<>());
        mine.removeIf(heart -> heart.owner.equals(target.getUUID()) || heart.until <= sl.getGameTime());
        while (mine.size() >= room(caster)) mine.remove(0);
        mine.add(new Heart(target.getUUID(), target.getName().getString(), sl.getGameTime() + HEART_TICKS));
        PatriarchFx.on(sl, "stolen_heart", target, 0.8, 30);
        Spells.sound(sl, target.position(), net.lukario.circleofinevitability.sounds.ModSounds.patriarch("heartbeat"), 2f, 0.5f);
    }

    private static LivingEntity owner(ServerPlayer player, ServerLevel sl, Heart heart) {
        return heart != null && sl.getEntity(heart.owner) instanceof LivingEntity one && one.isAlive() ? one
                : heart != null ? sl.getServer().getPlayerList().getPlayer(heart.owner) : null;
    }

    private static void spend(ServerPlayer player, Heart heart) {
        List<Heart> mine = SHELF.get(player.getUUID());
        if (mine != null) mine.remove(heart);
        HEARTBROKEN.remove(heart.owner);
    }

    static AbilityWheel.Result give(ServerPlayer player, ServerLevel sl) {
        Heart heart = chosen(player);
        LivingEntity one = owner(player, sl, heart);
        if (one == null || one.level() != sl) return Patriarch.refuse(player, "Its owner is nowhere to be found.");
        spend(player, heart);
        PatriarchFx.on(sl, "stolen_heart", one, 0.8, 20);
        love(player, sl, one, 2);                                                   // grateful: Love Me for free, twice as long
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result whisper(ServerPlayer player, ServerLevel sl) {
        Heart heart = chosen(player);
        LivingEntity one = owner(player, sl, heart);
        if (one == null || one.level() != sl) return Patriarch.refuse(player, "Its owner is nowhere to be found.");
        Craving.Want most = Craving.strongest(one);
        Craving.add(player, one, most != null ? most.desire : Desire.natureOf(one), 60, Patriarch.CUPID);
        PatriarchFx.on(sl, "sweet_talk", one, 1.0, 30);
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result crush(ServerPlayer player, ServerLevel sl) {
        Heart heart = chosen(player);
        LivingEntity one = owner(player, sl, heart);
        if (one == null || one.level() != sl) return Patriarch.refuse(player, "Its owner is nowhere to be found.");
        spend(player, heart);
        PatriarchFx.on(sl, "stolen_heart", one, 0.8, 20);
        one.invulnerableTime = 0;
        if (!(one instanceof Player) && !Spells.isBoss(one) && !Beyonders.isBeyonder(one)) Spells.execute(player, one);
        else Spells.strikeTrue(player, one, 80f * Patriarch.growth(player, Patriarch.CUPID));
        Spells.sound(sl, one.position(), SoundEvents.SLIME_SQUISH, 2f, 0.5f);
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result nextHeart(ServerPlayer player, ServerLevel sl) {
        if (hearts(player).isEmpty()) return Patriarch.refuse(player, "Your shelf is empty.");
        CHOSEN.merge(player.getUUID(), 1, Integer::sum);
        Spells.tell(player, Component.literal("You hold the heart of " + chosen(player).name + "."));
        Patriarch.HEART_KEY.open(player);
        return AbilityWheel.Result.FREE;
    }

    static String held(ServerPlayer player) {
        Heart heart = chosen(player);
        return heart == null ? "Your shelf is empty." : "In your hand: the heart of " + heart.name + " (" + hearts(player).size() + " of " + room(player) + ").";
    }

    // ---- Make a Match

    static Match picked(Player player) {
        return Match.of(player.getPersistentData().getStringOr(PICK, "somebody"));
    }

    static void pick(Player player, Match match) {
        player.getPersistentData().putString(PICK, match.id());
        FIRST.remove(player.getUUID());
    }

    static AbilityWheel.Result makeAMatch(ServerPlayer player, ServerLevel sl) {
        Match match = picked(player);
        LivingEntity target = Spells.aimEnemy(player, sl, 32);
        if (target == null) target = Spells.aimAlly(player, sl, 32);
        if (target == null) {
            if (!match.friendly()) return Patriarch.refuse(player, "Nobody is there to fall in love.");
            target = player;
        }
        if (match.id().equals("somebody")) {
            LivingEntity first = FIRST.get(player.getUUID());
            if (first == null || !first.isAlive() || first == target || first.level() != sl) {
                FIRST.put(player.getUUID(), target);
                PatriarchFx.on(sl, "love_halo", target, 1.25, 60);
                Spells.tell(player, Component.literal(target.getName().getString() + " will love whoever you choose next."));
                return AbilityWheel.Result.FREE;
            }
            FIRST.remove(player.getUUID());
            boolean friends = Spells.isFriend(player, first) && Spells.isFriend(player, target);
            int ticks = friends ? match.ticks() : Math.min(match.ticksFor(player, first), match.ticksFor(player, target));
            Match.start(match, player, first, target, ticks);
        } else Match.start(match, player, target, null, match.ticksFor(player, target));
        Spells.sound(sl, target.position(), SoundEvents.ALLAY_ITEM_GIVEN, 1.5f, 1.4f);
        return AbilityWheel.Result.DONE;
    }

    // ---- Love Me

    static AbilityWheel.Result loveMe(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, 32);
        if (target == null) return Patriarch.refuse(player, "Nobody is there to love you.");
        if (!love(player, sl, target, 1)) return Patriarch.refuse(player, "You have as many who love you as you can keep.");
        return AbilityWheel.Result.DONE;
    }

    static boolean love(ServerPlayer player, ServerLevel sl, LivingEntity target, int times) {
        Craving.clear(target);
        if (target instanceof Mob mob && !Spells.isBoss(mob)) {
            boolean beyonder = Beyonders.isBeyonder(mob);
            if (!Marionette.controlInGroup(mob, player, beyonder ? 600 * times + 40 : FOREVER, LOVE_GROUP, LOVE_SLOTS)) return false;
            if (beyonder) Later.run(sl, 600 * times, () -> {
                if (Marionette.isMarionetteOf(mob, player)) Marionette.release(mob);
            });
        } else {
            smite(target, player, (Spells.isBoss(target) ? 160 : 120) * times);
            if (target instanceof Mob mob) mob.setTarget(null);
        }
        PatriarchFx.on(sl, "love_halo", target, 1.25, 60);
        Spells.sound(sl, target.position(), SoundEvents.ALLAY_AMBIENT_WITH_ITEM, 1.5f, 1.2f);
        return true;
    }

    /** Once a second. */
    static void second(ServerLevel any) {
        for (Iterator<Map.Entry<UUID, Heartless>> all = HEARTBROKEN.entrySet().iterator(); all.hasNext(); ) {
            Map.Entry<UUID, Heartless> one = all.next();
            Mob mob = null;
            LivingEntity archer = null;
            for (ServerLevel level : any.getServer().getAllLevels()) {
                if (level.getEntity(one.getKey()) instanceof Mob found) mob = found;
                if (level.getEntity(one.getValue().by) instanceof LivingEntity found) archer = found;
            }
            if (one.getValue().until <= any.getServer().overworld().getGameTime() || mob != null && !mob.isAlive()) {
                if (mob != null) Taunt.remove(mob);
                all.remove();
                continue;
            }
            if (mob == null || archer == null || !(mob.level() instanceof ServerLevel sl)) continue;
            LivingEntity self = mob, by = archer;
            // its own side: whoever is the archer's enemy, as it was
            LivingEntity near = Spells.nearest(Spells.enemiesAround(by, sl, self.position(), 16).stream().filter(other -> other != self).toList(), self);
            if (near != null) Taunt.apply(mob, near, 25);
            else mob.setTarget(null);
        }
    }

    static void forget(LivingEntity one) {
        HEARTBROKEN.remove(one.getUUID());
        SMITTEN.remove(one.getUUID());
        FIRST.remove(one.getUUID());
    }

    /** Another Patriarch: you are not the one you were. */
    static void empty(LivingEntity caster) {
        SHELF.remove(caster.getUUID());
        Match.RUNNING.removeIf(match -> match.caster == caster);
    }

    static void stops() {
        SHELF.clear();
        CHOSEN.clear();
        HEARTBROKEN.clear();
        SMITTEN.clear();
        FIRST.clear();
        Match.RUNNING.clear();
    }
}
