package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobCasting;
import net.lukario.circleofinevitability.combat.Dome;
import net.lukario.circleofinevitability.combat.Graft;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Organisations;
import net.lukario.circleofinevitability.combat.PassedOn;
import net.lukario.circleofinevitability.combat.SkyStrike;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Wall;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Frenzy (Sequence 3): chaos in seven ways, each an entry of the list that Frenzy opens. While the first of them lasts, every ability
 * near the Black Emperor rolls a die.
 *
 * One more way is one new Use(...) in USES and an icon with its id.
 * One more side of the die, once, in a static block:
 *
 *   Frenzy.side("sneeze", 10, 0, throwOfYours -> throwOfYours.times = 3, throwOfTheirs -> throwOfTheirs.lost = true);
 *
 * (its weight, the frame of the model frenzy_die that comes up, and what it does to an ability of yours and to one of theirs)
 */
public final class Frenzy {

    static final double REACH = 32, SKY = 8, SPILLS_WITHIN = 16;
    static final int COST = 24000, LASTS = 400, AGAIN = 100, RIOT = 200, BLOOD = 300, THINGS = 200, SKY_FOR = 200, BURNS = 160, ROLL_COUNTS = 60;
    static final float SKY_DAMAGE = 25;

    // ---------- the uses ----------

    public record Use(String id, String name, String description, AbilityWheel.Cast cast) {}

    /** In the order of the list. */
    public static final List<Use> USES = new ArrayList<>(List.of(
            new Use("frenzy", "Frenzy", "For 20 seconds every ability within 32 blocks rolls a die: yours are better for it, theirs hardly ever. The Disorder of every enemy misfires at once, once for each 4 points, and again every 5 seconds.", Frenzy::frenzy),
            new Use("riot", "Riot", "For 10 seconds your enemies within 32 blocks know no sides. Each goes for whatever is nearest, and a player's blows go to whoever is nearest.", Frenzy::riot),
            new Use("frenzied_blood", "Frenzied Blood", "You, or the friend you look at, for 15 seconds: blows twice as fast, 30% faster on foot, and nothing holds or stuns. It adds 5 to their Disorder.", Frenzy::frenziedBlood),
            new Use("frenzied_things", "Frenzied Things", "For 10 seconds whatever has no will of its own turns on its owner: arrows and potions in the air, summoned creatures, walls and domes.", Frenzy::frenziedThings),
            new Use("frenzied_sky", "Frenzied Sky", "For 10 seconds lightning, fire and anvils come down around the place you look at, most often on whoever has the most Disorder.", Frenzy::frenziedSky),
            new Use("burn_out", "Burn Out", "One enemy casts everything it has, one thing after another, at anybody, for 8 seconds (players 4). One without abilities lashes out wildly.", Frenzy::burnOut),
            new Use("spill", "Spill", "All your Disorder leaves you, and every enemy within 16 blocks gets that much, up to 19.", Frenzy::spill)));

    // ---------- the die ----------

    /** What the die has done to one ability. */
    public static final class Throw {
        public final LivingEntity caster;
        public final ServerLevel sl;
        /** Whose Frenzy it is. */
        public final LivingEntity host;
        /** What it does once more. */
        final Runnable again;
        /** Nothing comes of it. */
        public boolean lost;
        /** How much of its damage it does. */
        public float times = 1;
        /** It strikes a second one, gives 2 Disorder, heals its caster by half, calls lightning. */
        public boolean second, gives, drinks, lightning;
        /** It strikes the caster's own side, or heals whoever it hits. */
        public boolean ownSide, heals;
        private final long until;
        private final Set<UUID> given = new HashSet<>(), struck = new HashSet<>();

        private Throw(LivingEntity caster, ServerLevel sl, LivingEntity host, Runnable again) {
            this.caster = caster;
            this.sl = sl;
            this.host = host;
            this.again = again;
            this.until = sl.getGameTime() + ROLL_COUNTS;
        }

        public void happensAgain(int ticks) {
            Later.run(sl, ticks, () -> { if (caster.isAlive() && caster.level() == sl) again.run(); });
        }

        public void costsNothing() {
            if (!(caster instanceof ServerPlayer player)) return;
            float before = SoulCore.getSpirituality(player);
            Later.run(sl, 1, () -> Spells.giveSpirituality(player, Math.max(0, before - SoulCore.getSpirituality(player))));
        }

        public void show(String model, int ticks) { BlackEmperorFx.on(sl, BlackEmperorFx.run(model, ticks), caster, -caster.getBbHeight() * .4, null); }
    }

    record Side(String id, int weight, int frame, Consumer<Throw> yours, Consumer<Throw> theirs) {}

    static final List<Side> SIDES = new ArrayList<>();

    public static void side(String id, int weight, int frame, Consumer<Throw> yours, Consumer<Throw> theirs) { SIDES.add(new Side(id, weight, frame, yours, theirs)); }

    static {
        side("flowers", 20, 0, t -> t.times = 2, t -> {
            t.lost = true;
            t.show("flowers", 30);
        });
        side("doves", 15, 1, t -> t.second = true, t -> {
            t.lost = true;
            doves(t);
        });
        side("late", 15, 2, Throw::costsNothing, t -> {
            t.lost = true;
            t.happensAgain(60);
        });
        side("own_side", 15, 3, t -> t.gives = true, t -> t.ownSide = true);
        side("heals", 10, 4, t -> t.drinks = true, t -> t.heals = true);
        side("fireworks", 10, 5, t -> t.happensAgain(20), t -> {
            t.lost = true;
            t.show("firework", 24);
            Spells.sound(t.sl, t.caster.position(), SoundEvents.FIREWORK_ROCKET_BLAST, 1.2f, 1f);
        });
        side("twice", 10, 6, t -> t.lightning = true, t -> t.times = 2);
        side("cold_water", 5, 7, t -> {
            t.lost = true;
            doves(t);
            for (LivingEntity one : Spells.enemiesAround(t.caster, t.sl, t.caster.position(), 16)) {
                Spells.faceNow(one, one.getEyePosition().add(0, 5, .1));                        // everybody looks up
                Root.applyOwned(one, "black_emperor_doves", 20, EnumSet.of(RootRestriction.MOVE, RootRestriction.ATTACK, RootRestriction.ABILITIES));
            }
        }, t -> {
            t.lost = true;
            t.show("cold_water", 26);
            t.caster.clearFire();
            Spells.sound(t.sl, t.caster.position(), SoundEvents.BUCKET_EMPTY, 1f, 1f);
        });
    }

    private static void doves(Throw t) {
        for (int k = 0; k < 5; k++) {
            Vec3 from = Spells.spotAround(t.caster.position(), k * 72, .8).add(0, 1.2 + .2 * k, 0);
            BlackEmperorFx.at(t.sl, BlackEmperorFx.run("dove", 24), from, k * 72);
        }
        Spells.sound(t.sl, t.caster.position(), SoundEvents.PARROT_FLY, 1.2f, 1f);
    }

    private record Raging(ServerPlayer host, ServerLevel sl, long until) {}

    private record Bloody(LivingEntity who, long until) {}

    private static final Map<UUID, Raging> RAGING = new HashMap<>();
    private static final Map<UUID, Throw> THROWN = new HashMap<>();
    private static final Map<UUID, Long> RIOTING = new HashMap<>();
    private static final Map<UUID, Bloody> BLOODY = new HashMap<>();

    private Frenzy() {}

    static void init() {
        AbilityWheel.addTwist((player, sl, wheel, wanted) -> {
            Throw t = wanted == null ? null : roll(player, sl, () -> wheel.again(player, wanted));
            return t != null && t.lost ? null : wanted;
        });
        MobCasting.addFizzle((mob, ability, target, sl) -> {
            Throw t = roll(mob, sl, () -> { if (target == null || target.isAlive()) castAgain(mob, ability, target, sl); });
            return t != null && t.lost;
        });
        Spells.addMoveImmunity(Frenzy::isBloody);
        Root.addImmunity((one, what) -> isBloody(one));
        Fear.addImmunity(Frenzy::isBloody);
        Slumber.addImmunity(Frenzy::isBloody);
    }

    private static void castAgain(Mob mob, MobAbility ability, LivingEntity target, ServerLevel sl) { ability.cast().run(mob, target, sl); }

    /** Null: no Frenzy is near. */
    private static @Nullable Throw roll(LivingEntity caster, ServerLevel sl, Runnable again) {
        for (Raging one : RAGING.values()) {
            if (one.sl != sl || one.until <= sl.getGameTime() || one.host.distanceToSqr(caster) > REACH * REACH) continue;
            boolean yours = caster == one.host || Spells.isFriend(one.host, caster);
            if (!yours && !Spells.isEnemy(one.host, caster)) continue;
            int whole = SIDES.stream().mapToInt(Side::weight).sum(), at = sl.getRandom().nextInt(whole);
            Side up = SIDES.getLast();
            for (Side side : SIDES) if ((at -= side.weight) < 0) {
                up = side;
                break;
            }
            return comesUp(up, yours, caster, sl, one.host, again);
        }
        return null;
    }

    static Throw comesUp(Side side, boolean yours, LivingEntity caster, ServerLevel sl, LivingEntity host, Runnable again) {
        Throw t = new Throw(caster, sl, host, again);
        BlackEmperorFx.on(sl, BlackEmperorFx.still("frenzy_die", side.frame, 24), caster, .7, null);
        (yours ? side.yours : side.theirs).accept(t);
        if (t.lost) THROWN.remove(caster.getUUID());
        else THROWN.put(caster.getUUID(), t);
        return t;
    }

    private static @Nullable Throw thrown(LivingEntity caster) {
        Throw t = THROWN.isEmpty() ? null : THROWN.get(caster.getUUID());
        return t != null && t.until > caster.level().getGameTime() ? t : null;
    }

    /** Their ability is about to land on somebody. True: it strikes somebody else, or heals. */
    static boolean lands(LivingEntity caster, LivingEntity victim, float amount, ServerLevel sl) {
        Throw t = thrown(caster);
        if (t == null || !t.ownSide && !t.heals) return false;
        if (t.heals) victim.heal(amount);
        else {
            LivingEntity other = Spells.nearest(EntropyMeter.sideOf(caster, t.host, sl, 10), caster.position());
            PassedOn.run(() -> Misfires.quietly(() -> Misfires.hit(caster, other == null ? caster : other, amount)));
        }
        return true;
    }

    /** ...and it does: what is left of its damage, and what comes with it. */
    static float strikes(LivingEntity caster, LivingEntity victim, float amount, ServerLevel sl) {
        Throw t = thrown(caster);
        if (t == null) return amount;
        amount *= t.times;
        float whole = amount;
        if (t.gives && t.given.add(victim.getUUID())) DisorderMeter.add(caster, victim, 2);
        if (t.drinks) caster.heal(whole / 2);
        if ((t.second || t.lightning) && t.struck.add(victim.getUUID())) Later.run(sl, 1, () -> PassedOn.run(() -> {
            if (!caster.isAlive()) return;
            if (t.lightning) {
                SpellFx.bolt(sl, victim.position());
                if (victim.isAlive()) Spells.strike(caster, victim, SKY_DAMAGE);
            }
            if (!t.second) return;
            LivingEntity other = Spells.nearest(Spells.enemiesAround(caster, sl, victim.position(), 10).stream().filter(one -> one != victim).toList(), victim.position());
            if (other != null) Spells.strike(caster, other, whole);
        }));
        return amount;
    }

    // ---------- 1: Frenzy ----------

    static AbilityWheel.Result frenzy(ServerPlayer player, ServerLevel sl) {
        RAGING.put(player.getUUID(), new Raging(player, sl, sl.getGameTime() + LASTS));
        Spells.sound(sl, player.position(), SoundEvents.TRIAL_SPAWNER_BREAK, 1.4f, .5f);
        Later.repeat(sl, 1, LASTS, tick -> {
            Raging one = RAGING.get(player.getUUID());
            if (one == null || !Spells.casterStillHere(player, sl)) return false;
            if (tick % 20 == 1) BlackEmperorFx.on(sl, BlackEmperorFx.run("tile_wave", 22), player, -player.getBbHeight(), null);
            if (tick % AGAIN == 1) for (LivingEntity enemy : Spells.enemiesAround(player, sl, player.position(), REACH)) Misfires.burst(enemy, sl, DisorderMeter.of(enemy) / 4);
            return true;
        });
        return AbilityWheel.Result.DONE;
    }

    // ---------- 2: Riot ----------

    static AbilityWheel.Result riot(ServerPlayer player, ServerLevel sl) {
        List<LivingEntity> all = Spells.enemiesAround(player, sl, player.position(), REACH).stream().filter(one -> !OnGuard.against(one, "riot")).toList();
        if (all.size() < 2) return BlackEmperorPathway.refuse(player, "It takes at least two for a riot.");
        for (LivingEntity one : all) {
            OnGuard.fooled(one, "riot", RIOT);
            RIOTING.put(one.getUUID(), sl.getGameTime() + RIOT);
            BlackEmperorFx.on(sl, BlackEmperorFx.run("riot", 40), one, .3, player);
        }
        Spells.sound(sl, player.position(), SoundEvents.RAID_HORN.value(), 1f, .8f);
        Later.repeat(sl, 10, RIOT, tick -> {
            for (LivingEntity one : all) {
                if (!(one instanceof Mob mob) || !mob.isAlive() || mob.level() != sl) continue;
                LivingEntity near = nearestTo(mob, sl, 16);
                if (near != null && mob.getTarget() != near) Taunt.apply(mob, near, 15);
            }
            return true;
        });
        return AbilityWheel.Result.DONE;
    }

    private static @Nullable LivingEntity nearestTo(LivingEntity one, ServerLevel sl, double radius) {
        return Spells.nearest(sl.getEntitiesOfClass(LivingEntity.class, one.getBoundingBox().inflate(radius), other -> other != one && DisorderMeter.canHave(other)), one.position());
    }

    static boolean isRioting(LivingEntity who) { return !RIOTING.isEmpty() && RIOTING.getOrDefault(who.getUUID(), 0L) > who.level().getGameTime(); }

    /** A player in a riot strikes whoever is nearest. True: this blow went there. */
    static boolean strikesNearest(LivingEntity attacker, LivingEntity victim, float amount, ServerLevel sl) {
        if (!(attacker instanceof Player) || !isRioting(attacker)) return false;
        LivingEntity near = nearestTo(attacker, sl, 8);
        if (near == null || near == victim) return false;
        PassedOn.run(() -> Misfires.quietly(() -> Misfires.hit(attacker, near, amount)));
        return true;
    }

    // ---------- 3: Frenzied Blood ----------

    static AbilityWheel.Result frenziedBlood(ServerPlayer player, ServerLevel sl) {
        LivingEntity friend = Spells.aimAlly(player, sl, REACH), who = friend == null ? player : friend;
        BLOODY.put(who.getUUID(), new Bloody(who, sl.getGameTime() + BLOOD));
        Root.remove(who);
        Fear.end(who);
        Slumber.wake(who);
        blood(who, true);
        Spells.sound(sl, who.position(), SoundEvents.WARDEN_HEARTBEAT, 1.4f, 1.3f);
        DisorderMeter.add(null, who, 5);
        return AbilityWheel.Result.DONE;
    }

    static boolean isBloody(LivingEntity who) {
        Bloody one = BLOODY.isEmpty() ? null : BLOODY.get(who.getUUID());
        return one != null && one.until > who.level().getGameTime();
    }

    private static void blood(LivingEntity who, boolean on) {
        Physique.keep(who, Attributes.ATTACK_SPEED, Physique.id("black_emperor_blood"), 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, on);
        Physique.keep(who, Attributes.MOVEMENT_SPEED, Physique.id("black_emperor_blood"), .3, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, on);
    }

    /** A creature has no attack speed: it strikes a second time half a second later. */
    static void struck(LivingEntity attacker, LivingEntity victim, ServerLevel sl) {
        if (!(attacker instanceof Mob mob) || !isBloody(mob) || PassedOn.now()) return;
        Later.run(sl, 10, () -> {
            if (mob.isAlive() && victim.isAlive() && mob.distanceToSqr(victim) < 16) PassedOn.run(() -> Misfires.hit(mob, victim, Distortions.blowOf(mob)));
        });
    }

    // ---------- 4: Frenzied Things ----------

    static AbilityWheel.Result frenziedThings(ServerPlayer player, ServerLevel sl) {
        Spells.sound(sl, player.position(), SoundEvents.EVOKER_PREPARE_ATTACK, 1f, .7f);
        BlackEmperorFx.on(sl, BlackEmperorFx.run("frenzied_things", 30), player, .6, null);
        Set<Object> turned = new HashSet<>();
        Later.repeat(sl, 2, THINGS, tick -> {
            if (!Spells.casterStillHere(player, sl)) return false;
            for (Projectile shot : Spells.hostileShotsAround(player, sl, player.position(), REACH))
                if (shot.getOwner() instanceof LivingEntity owner && !Graft.grafted(shot) && Spells.isEnemy(player, owner)) Graft.projectileBack(shot, owner, player);
            if (tick % 20 != 2) return true;
            for (LivingEntity one : Spells.enemiesAround(player, sl, player.position(), REACH)) {
                if (one instanceof Mob mob && Organisations.masterOf(mob) instanceof LivingEntity master && master != player) {
                    if (Marionette.isMarionette(mob)) Marionette.turnOn(mob, 40);
                    else {
                        LoseTrack.forget(mob, player);
                        Taunt.apply(mob, master, 40);
                    }
                    if (turned.add(mob.getUUID())) BlackEmperorFx.on(sl, BlackEmperorFx.run("frenzied_things", 40), master, .6, player);
                }
                worksTurn(player, one, sl, turned);
            }
            return true;
        });
        return AbilityWheel.Result.DONE;
    }

    /** Walls fall on whoever raised them, and domes turn inside out. */
    private static void worksTurn(ServerPlayer player, LivingEntity owner, ServerLevel sl, Set<Object> turned) {
        Vec3 middle = player.position();
        for (int k = 0; k < 8; k++) {
            Vec3 to = Spells.spotAround(middle.add(0, 1, 0), k * 45, REACH);
            for (Wall.Raised one : Wall.crossedBy(sl, middle.add(0, 1, 0), to)) if (one.owner() == owner && turned.add(one.token())) {
                Wall.close(owner, one.name());
                Spells.strike(player, owner, SKY_DAMAGE);
            }
            for (Dome.Raised one : Dome.crossedBy(sl, middle.add(0, 1, 0), to)) if (one.owner() == owner && turned.add(owner.getUUID() + one.name()) && !Dome.isFlipped(owner, one.name()))
                Dome.flip(owner, one.name());
        }
    }

    // ---------- 5: Frenzied Sky ----------

    static AbilityWheel.Result frenziedSky(ServerPlayer player, ServerLevel sl) {
        Vec3 at = Spells.aimGround(player, sl, REACH);
        BlackEmperorFx.at(sl, BlackEmperorFx.run("frenzied_sky", SKY_FOR), at.add(0, 9, 0), player.getYRot());
        Spells.sound(sl, at, SoundEvents.TRIDENT_THUNDER.value(), 1f, .7f);
        float damage = SKY_DAMAGE * BlackEmperorPathway.growth(player, 3);
        Later.repeat(sl, 8, SKY_FOR, tick -> {
            if (!Spells.casterStillHere(player, sl)) return false;
            LivingEntity one = unlucky(Spells.enemiesAround(player, sl, at, SKY), sl);
            Vec3 there = one != null ? one.position() : Spells.groundAt(player, sl, Spells.spotAround(at, sl.getRandom().nextFloat() * 360, SKY * Math.sqrt(sl.getRandom().nextDouble())));
            switch (sl.getRandom().nextInt(3)) {
                case 0 -> {
                    SpellFx.bolt(sl, there);
                    strikeAll(player, sl, there, 1.5, damage, 0);
                }
                case 1 -> SkyStrike.at(there).radius(2).damage(damage).height(9).speed(1.5).size(.6f).burn(60)
                        .blast((caster, level, spot) -> strikeAll(player, level, spot, 2, damage, 60)).call(player, sl);
                default -> anvil(player, sl, there, damage);
            }
            return true;
        });
        return AbilityWheel.Result.DONE;
    }

    /** Somebody at random, and most often whoever has the highest meter. */
    private static @Nullable LivingEntity unlucky(List<LivingEntity> among, ServerLevel sl) {
        if (among.isEmpty() || sl.getRandom().nextInt(4) == 0) return null;
        int whole = among.stream().mapToInt(one -> 1 + DisorderMeter.of(one)).sum(), at = sl.getRandom().nextInt(whole);
        for (LivingEntity one : among) if ((at -= 1 + DisorderMeter.of(one)) < 0) return one;
        return among.getLast();
    }

    private static void strikeAll(ServerPlayer player, ServerLevel sl, Vec3 at, double radius, float damage, int burns) {
        for (LivingEntity one : Spells.enemiesAround(player, sl, at, radius)) {
            Spells.strike(player, one, damage);
            if (burns > 0) one.setRemainingFireTicks(Math.max(one.getRemainingFireTicks(), burns));
        }
    }

    private static void anvil(ServerPlayer player, ServerLevel sl, Vec3 at, float damage) {
        BlockPos up = BlockPos.containing(at).above(8);
        if (sl.getBlockState(up).isAir()) {
            FallingBlockEntity falling = FallingBlockEntity.fall(sl, up, Blocks.ANVIL.defaultBlockState());
            falling.disableDrop();                                                        // it is gone when it lands
        }
        Later.run(sl, 20, () -> {
            Spells.sound(sl, at, SoundEvents.ANVIL_LAND, .8f, .9f);
            if (Spells.casterStillHere(player, sl)) strikeAll(player, sl, at, 1.5, damage, 0);
        });
    }

    // ---------- 6: Burn Out ----------

    static AbilityWheel.Result burnOut(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, REACH);
        if (target == null) return BlackEmperorPathway.refuse(player, "There is nobody to burn out.");
        if (OnGuard.against(target, "burn_out")) return OnGuard.refuse(player, target);
        int ticks = Spells.isBoss(target) || target instanceof Player ? BURNS / 2 : BURNS;
        OnGuard.fooled(target, "burn_out", ticks);
        BlackEmperorFx.on(sl, BlackEmperorFx.run("burn_out", ticks), target, .5, player);
        Spells.sound(sl, target.position(), SoundEvents.FIRECHARGE_USE, 1f, .7f);
        Later.repeat(sl, 10, ticks, tick -> {
            if (!target.isAlive() || target.level() != sl) return false;
            burns(target, player, sl);
            return true;
        });
        return AbilityWheel.Result.DONE;
    }

    private static void burns(LivingEntity who, ServerPlayer you, ServerLevel sl) {
        if (who instanceof ServerPlayer player) {
            List<Runnable> casts = new ArrayList<>();
            for (AbilityWheel wheel : AbilityWheel.registered()) if (wheel.pathway().equals(SoulCore.getPathway(player)))
                for (AbilityWheel.Entry entry : wheel.unlocked(player)) if (entry.copyable() && entry.cost() > 0 && entry.missing(player).isEmpty())
                    casts.add(() -> { if (Spells.paySpirituality(player, entry.cost())) wheel.again(player, entry); });
            if (!casts.isEmpty()) {
                casts.get(sl.getRandom().nextInt(casts.size())).run();
                return;
            }
        }
        List<LivingEntity> near = sl.getEntitiesOfClass(LivingEntity.class, who.getBoundingBox().inflate(16), one -> one != who && one != you && DisorderMeter.canHave(one));
        if (who instanceof Mob mob) {
            LivingEntity at = near.isEmpty() ? you : near.get(sl.getRandom().nextInt(near.size()));
            if (Distortions.castsAnything(mob, at, sl)) return;
        }
        who.swing(InteractionHand.MAIN_HAND, true);
        LivingEntity next = Spells.nearest(near, who.position());
        if (next != null && next.distanceToSqr(who) <= 9) Misfires.quietly(() -> Misfires.hit(who, next, Distortions.blowOf(who)));
    }

    // ---------- 7: Spill ----------

    static AbilityWheel.Result spill(ServerPlayer player, ServerLevel sl) {
        int mine = DisorderMeter.of(player);
        if (mine == 0) return BlackEmperorPathway.refuse(player, "There is nothing to spill.");
        List<LivingEntity> all = Spells.enemiesAround(player, sl, player.position(), SPILLS_WITHIN);
        if (all.isEmpty()) return BlackEmperorPathway.refuse(player, "There is nobody to spill it over.");
        DisorderMeter.take(player, DisorderMeter.MAX);
        BlackEmperorFx.at(sl, BlackEmperorFx.run("spill", 30), player.position().add(0, .05, 0), player.getYRot());
        Spells.sound(sl, player.position(), SoundEvents.DECORATED_POT_SHATTER, 1.4f, .7f);
        for (LivingEntity one : all) DisorderMeter.add(player, one, Math.min(19, mine));
        player.sendOverlayMessage(Component.literal(Math.min(19, mine) + " Disorder, for each of them."));
        return AbilityWheel.Result.DONE;
    }

    // ---------- time ----------

    static void tick() {
        if (BLOODY.isEmpty()) return;
        for (Bloody one : List.copyOf(BLOODY.values())) {
            if (!one.who.isAlive() || !(one.who.level() instanceof ServerLevel sl) || one.until <= sl.getGameTime()) {
                BLOODY.remove(one.who.getUUID(), one);
                blood(one.who, false);
            } else if ((one.until - sl.getGameTime()) % 20 == 0) BlackEmperorFx.on(sl, BlackEmperorFx.run("frenzied_blood", 22), one.who, -one.who.getBbHeight(), null);
        }
    }

    static void sweep(long now) {
        RAGING.values().removeIf(one -> one.until <= now);
        THROWN.values().removeIf(one -> one.until <= now);
        RIOTING.values().removeIf(until -> until <= now);
    }

    static void forget(LivingEntity who) {
        RAGING.remove(who.getUUID());
        THROWN.remove(who.getUUID());
        if (BLOODY.remove(who.getUUID()) != null) blood(who, false);
    }

    static void stops() {
        RAGING.clear();
        THROWN.clear();
        RIOTING.clear();
        BLOODY.clear();
    }
}
