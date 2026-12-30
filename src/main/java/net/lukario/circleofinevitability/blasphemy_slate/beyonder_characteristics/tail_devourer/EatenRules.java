package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAutoKit;
import net.lukario.circleofinevitability.combat.Absence;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Creed;
import net.lukario.circleofinevitability.combat.HudCounter;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Maw;
import net.lukario.circleofinevitability.combat.Shot;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.DamageWard;
import net.lukario.circleofinevitability.status.Falter;
import net.lukario.circleofinevitability.status.Invulnerable;
import net.lukario.circleofinevitability.status.Nocturnality;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The eight rules of the world that Eat a Rule takes away (Sequence 2), each one block: what is no longer true for whoever lost it, and
 * what happens when it is served back. The eight concepts are in EatenConcepts, the casting in TailDevourerRules. What a rule asks
 * of an attack ("is this light?", "did this fly?") stands at the end; the kit's own answers are used wherever there is one (combat/Maw).
 */
final class EatenRules {

    // =========================
    // Numbers
    // =========================
    /** What is served back reaches everyone within so many blocks of where its eater looks. (Not final: the game tests stand side by side and make it small.) */
    static double area = 48;
    private static final int DARK = 100, DARK_SEES = 3;
    static final int NOON = 200, NOON_BLINDS = 80;
    static final float NOON_BURNS = 60;
    static final double FIRE_AREA = 16;
    static final float FIRE_DAMAGE = 10;
    static final int FIRE_SECONDS = 6;
    static final double HANGS_AT = 4;
    static final Identifier FLOATS = Physique.id("tail_devourer_floats");
    static final float SLAM = 50;
    static final int SLAM_HOLDS = 40;
    static final float DULL = 0.25f;
    static final int EDGE_BLOWS = 5, SAFE = 160, SURE = 200, STEPS = 5;
    static final double STEP_RANGE = 96;
    /** Two presses of sneak within so many ticks are one step. */
    private static final int DOUBLE_TAP = 8;
    /** Nearer than this an ability that nothing shot is a blow with a weapon. */
    private static final double ARM = 5;
    private static final double TURNS = 60;

    // =========================
    // The rules
    // =========================

    static final EatenRule LIGHT = EatenRule.rule("light", "Light shines", 0xFFFFF0A0)
            .texts("It is pitch dark for them. Sun, torches and holy light do nothing, even ones made afterwards.",
                    "It is noon for 10 seconds: enemies are blind for 4, the undead and the evil burn for 60.",
                    "There is no light here any more.")
            .while_(law -> law.weighs((gone, blow) -> gone.holds(blow.by()) && isLight(blow) ? 0 : 1)
                    .onBeat((gone, one) -> {
                        noSunburn(gone, one);
                        if (gone.isFoe(one) && !seesWithoutLight(one) && Blind.ticksLeft(one) < 20) Blind.apply(one, DARK, DARK_SEES);
                    })
                    .onLeave((gone, one) -> { if (gone.isFoe(one)) Blind.remove(one); }))
            .served((owner, sl, gone, target, at, might) -> {
                Nocturnality.forceDay(sl, at, area, NOON);
                for (LivingEntity one : foes(owner, sl, at, area)) {
                    Blind.apply(one, NOON_BLINDS);
                    if (Spells.isEvil(one)) Spells.strike(owner, one, NOON_BURNS * might);
                }
                return true;
            });

    static final EatenRule FIRE = EatenRule.rule("fire", "Fire burns", 0xFFFF8030)
            .texts("No flame hurts or spreads, and their fire abilities do nothing.",
                    "Everything hostile within 16 blocks burns for 10 a second, 6 seconds long, and nothing puts it out.",
                    "Fire has forgotten how to burn.")
            .while_(law -> law.weighs((gone, blow) -> isFire(blow) && !isLitByUs(gone, blow.by(), blow.to()) ? 0 : 1)
                    .onBeat((gone, one) -> { if (one.isOnFire() && !isLitByUs(gone, null, one)) one.clearFire(); })
                    .onOurs((gone, one) -> one.clearFire())
                    .onBlock((gone, pos, state) -> {
                        if (state.getBlock() instanceof BaseFireBlock)
                            Later.run(gone.sl(), 1, () -> { if (gone.sl().getBlockState(pos).getBlock() instanceof BaseFireBlock) gone.sl().removeBlock(pos, false); });
                    }))
            .served((owner, sl, gone, target, at, might) -> {
                List<LivingEntity> burning = foes(owner, sl, at, FIRE_AREA);
                Later.repeat(sl, 20, FIRE_SECONDS * 20, tick -> {
                    if (!owner.isAlive() || tick >= FIRE_SECONDS * 20) return false;
                    for (LivingEntity one : burning) {
                        if (!one.isAlive() || one.level() != sl) continue;
                        one.igniteForSeconds(2);
                        Spells.strike(owner, one, FIRE_DAMAGE * might);
                    }
                    return true;
                });
                return true;
            });

    static final EatenRule GRAVITY = EatenRule.rule("gravity", "Things fall", 0xFFB8A8D8)
            .texts("Enemies float off the ground and hang there.",
                    "Everything hostile is slammed down: 50 damage, and held for 2 seconds.",
                    "The ground lets go of you.")
            .while_(law -> law.onTick(EatenRules::floats).onLeave((gone, one) -> Physique.remove(one, Attributes.GRAVITY, FLOATS)))
            .served((owner, sl, gone, target, at, might) -> {
                for (LivingEntity one : foes(owner, sl, at, area)) {
                    if (!Spells.cannotBeMoved(one)) {
                        one.setDeltaMovement(0, -3, 0);
                        one.hurtMarked = true;
                    }
                    Spells.strike(owner, one, SLAM * might);
                    Root.apply(one, Spells.holdLength(one, SLAM_HOLDS), RootRestriction.EVERYTHING);
                }
                return true;
            });

    static final EatenRule HEALING = EatenRule.rule("healing", "Wounds close", 0xFF7FD08A)
            .texts("Nothing heals them.", "You and your friends are whole again.", "Your wounds have forgotten how to close.")
            .while_(Absence.Law::noHealing)
            .served((owner, sl, gone, target, at, might) -> {
                for (LivingEntity one : ours(owner, sl, area)) one.setHealth(one.getMaxHealth());
                return true;
            });

    static final EatenRule EDGES = EatenRule.rule("edges", "Edges cut", 0xFFC8D0D8)
            .texts("Their weapons, claws and teeth do a quarter of their damage.", "Your next 5 blows go through armour, wards and stand-ins.", "Every edge you have has gone soft.")
            .while_(law -> law.weighs((gone, blow) -> gone.holds(blow.by()) && isEdge(blow) ? DULL : 1))
            .served((owner, sl, gone, target, at, might) -> {
                sharpen(owner);
                return true;
            });

    static final EatenRule ARMOUR = EatenRule.rule("armour", "Armour holds", 0xFF8C98A8)
            .texts("Their armour, shields and wards count for nothing.", "For 8 seconds nothing gets through to you or your friends.", "Nothing you wear protects you.")
            .while_(law -> law.bares((gone, blow) -> blow.by() != null && gone.holds(blow.to())))
            .served((owner, sl, gone, target, at, might) -> {
                for (LivingEntity one : ours(owner, sl, area)) Invulnerable.grant(one, SAFE);
                return true;
            });

    static final EatenRule SHOTS = EatenRule.rule("shots", "What is thrown arrives", 0xFFC8B080)
            .texts("Their shots and beams drop to the ground.", "For 10 seconds nothing you send can miss.", "What you throw no longer arrives.")
            .while_(law -> law.weighs((gone, blow) -> gone.holds(blow.by()) && flew(blow) ? 0 : 1).onShot((gone, shot) -> drops(shot)))
            .served((owner, sl, gone, target, at, might) -> {
                makeSure(owner);
                return true;
            });

    static final EatenRule PASSAGE = EatenRule.rule("passage", "Here leads to there", 0xFF7A8CF0)
            .texts("No teleport, door or portal works for them.", "Five steps to any spot you can see: press sneak twice, quickly, for each.", "Here leads nowhere any more.")
            .while_(law -> law.binds(RootRestriction.TELEPORT))
            .served((owner, sl, gone, target, at, might) -> {
                if (!(owner instanceof ServerPlayer player)) return target != null && step(owner, sl, Teleport.standNear(owner, sl, target.position().subtract(Spells.flatLook(target).scale(1.5)), 3));
                giveSteps(player);
                return true;
            });

    static final List<EatenRule> RULES = List.of(LIGHT, FIRE, GRAVITY, HEALING, EDGES, ARMOUR, SHOTS, PASSAGE);

    private EatenRules() {}

    /** What the shared helpers must know. Once. */
    static void setUp() {
        Nocturnality.addSkyRule((level, spot, entity) -> missingAt(LIGHT, level, spot, entity) ? Nocturnality.Sky.DARK : null);
        Teleport.addStop(PASSAGE::isMissing);
        Shot.addSure(EatenRules::isSure);
    }

    /** For this one, or at a place when nobody is named. */
    static boolean missingAt(EatenRule rule, net.minecraft.world.level.Level level, Vec3 spot, @Nullable Entity entity) {
        return entity == null ? Absence.isMissing(rule.law, level, spot) : Absence.isMissing(rule.law, entity);
    }

    // =========================
    // Who
    // =========================

    static List<LivingEntity> foes(LivingEntity owner, ServerLevel sl, Vec3 at, double radius) {
        List<LivingEntity> all = new ArrayList<>(Spells.enemiesAround(owner, sl, at, radius));
        all.removeIf(one -> !Creed.isFoe(owner, one));
        return all;
    }

    /** The owner and their side, round the owner. */
    static List<LivingEntity> ours(LivingEntity owner, ServerLevel sl, double radius) {
        List<LivingEntity> all = new ArrayList<>(Spells.livingAround(owner, sl, owner.position(), radius));
        all.removeIf(one -> !Spells.isFriend(owner, one));
        all.addFirst(owner);
        return all;
    }

    private static long timeOf(LivingEntity one) {
        return one.level().getServer().overworld().getGameTime();
    }

    // =========================
    // Light and fire
    // =========================

    /** The sun does not burn the dead where there is no light, or no day. */
    static void noSunburn(Absence gone, LivingEntity one) {
        if (one.isOnFire() && one.is(EntityTypeTags.UNDEAD) && !gone.isOurs(one.getLastHurtByMob()) && one.level().isBrightOutside() && one.level().canSeeSky(one.blockPosition())) one.clearFire();
    }

    /** Who is at home where there is none. */
    private static boolean seesWithoutLight(LivingEntity one) {
        return one.is(EntityTypes.WARDEN) || Beyonders.pathwayOf(one) instanceof String pathway && (pathway.equals("Darkness") || pathway.equals("Servant Of Concealment"));
    }

    private static boolean isLitByUs(Absence gone, @Nullable LivingEntity by, LivingEntity to) {
        return gone.isOurs(by) || by == null && gone.holds(to) && gone.isOurs(to.getLastHurtByMob());
    }

    private static boolean isFire(Absence.Blow blow) {
        return blow.source().is(DamageTypeTags.IS_FIRE) || "fire".equals(elementOf(blow));
    }

    private static boolean isLight(Absence.Blow blow) {
        if ("light".equals(elementOf(blow))) return true;
        Casts.Cast cast = castOf(blow);
        return cast != null && cast.pathway().equals("Sun");
    }

    // =========================
    // Gravity
    // =========================

    private static void floats(Absence gone, LivingEntity one) {
        if (!gone.isFoe(one) || Spells.cannotBeMoved(one)) return;
        if (one instanceof Player) Physique.keep(one, Attributes.GRAVITY, FLOATS, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, true);      // or a server kicks them for flying
        Map<UUID, Double> from = gone.memo("ground", HashMap::new);
        double top = from.computeIfAbsent(one.getUUID(), id -> one.getY()) + HANGS_AT;
        Vec3 way = one.getDeltaMovement();
        one.setDeltaMovement(way.x * 0.9, one.getY() < top ? Math.min(0.14, Math.max(way.y, 0) + 0.06) : Math.clamp((top - one.getY()) * 0.1, -0.2, 0) + 0.02, way.z * 0.9);
        one.fallDistance = 0;
        one.hurtMarked = true;
    }

    // =========================
    // Edges
    // =========================

    /** How the names of abilities that are a blow with something sharp begin. */
    private static final Set<String> SHARP_WORDS = Set.of("sword", "blade", "slash", "cut", "cleav", "claw", "bite", "fang", "knife", "dagger", "axe", "spear", "lance", "slic", "carv", "stab",
            "rend", "thorn", "scythe", "talon", "teeth", "tooth", "pierc", "impal", "razor", "scalpel");

    private static boolean isEdge(Absence.Blow blow) {
        if (blow.melee()) return true;
        if (!blow.spell() || blow.by() == null || blow.by().distanceTo(blow.to()) > ARM) return false;
        Casts.Cast cast = castOf(blow);
        return cast != null && (cast.pathway().equals("Twilight Giant") || begins(cast.name(), SHARP_WORDS));
    }

    static boolean begins(String name, Set<String> words) {
        for (String word : name.toLowerCase(Locale.ROOT).split("[^a-z]+")) for (String start : words) if (word.startsWith(start)) return true;
        return false;
    }

    /** Blows left, and the tick of the last one: what one blow does to several is one blow. */
    private static final Map<UUID, int[]> SHARP = new HashMap<>();
    private static boolean landing;

    private static void sharpen(LivingEntity one) {
        SHARP.put(one.getUUID(), new int[] {EDGE_BLOWS, -1});
        showSharp(one);
    }

    /** One of the five. True: it has landed already, through everything. */
    static boolean cutsThrough(LivingAttackEvent event) {
        if (SHARP.isEmpty() || landing || event.getAmount() <= 0 || !(event.getSource().getEntity() instanceof LivingEntity by) || by == event.getEntity()) return false;
        int[] left = SHARP.get(by.getUUID());
        LivingEntity to = event.getEntity();
        if (left == null || !Spells.isEnemy(by, to) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        int now = to.level().getServer().getTickCount();
        if (left[1] != now) {
            if (left[0] <= 0) {
                SHARP.remove(by.getUUID());
                return false;
            }
            left[0]--;
            left[1] = now;
            showSharp(by);
        }
        landing = true;
        try {
            DamageWard.clear(to);
            Spells.landLater(new Spells.StrikeKind(Spells.isSpellHit(to), true, true), to, event.getSource(), event.getAmount());
        } finally {
            landing = false;
        }
        return true;
    }

    static int blowsLeft(LivingEntity one) {
        int[] left = SHARP.get(one.getUUID());
        return left == null ? 0 : left[0];
    }

    private static void showSharp(LivingEntity one) {
        if (!(one instanceof Player player)) return;
        if (blowsLeft(one) <= 0) HudCounter.hide(player, "tail_devourer_edges");
        else HudCounter.show(player, "tail_devourer_edges", EDGES.icon(), "Edges", blowsLeft(one), EDGE_BLOWS, EDGES.rgb & 0xFFFFFF);
    }

    // =========================
    // What is thrown
    // =========================

    private record Sure(LivingEntity who, long until) {}

    private static final Map<UUID, Sure> SURELY = new HashMap<>();

    private static void makeSure(LivingEntity one) {
        SURELY.put(one.getUUID(), new Sure(one, timeOf(one) + SURE));
    }

    static boolean isSure(LivingEntity one) {
        Sure sure = SURELY.get(one.getUUID());
        return sure != null && sure.until > timeOf(one);
    }

    /** It crossed the space between: a projectile, a beam, a breath, a bolt. Not what comes out of the ground or the sky, or goes off all around. */
    private static boolean flew(Absence.Blow blow) {
        if (blow.source().getDirectEntity() instanceof Projectile) return true;
        Maw.Taken taken = Maw.recognise(blow.to(), blow.source(), blow.amount());
        if (taken == null) return false;
        if (taken.kind() != Maw.Kind.ABILITY) return !taken.element().equals("lightning") && !taken.element().equals("blast");
        return switch (MobAutoKit.kindOf(taken.name(), taken.name())) {
            case AREA, SUMMON, CURSE, CONTROL, SELF -> false;
            default -> !taken.element().equals("lightning");
        };
    }

    private static void drops(Projectile shot) {
        if (shot.noPhysics) return;                                             // a trident on its way home would sink through the world
        if (shot.isNoGravity() && shot.tickCount > 0) Maw.takeOut(shot);
        else if (shot.getDeltaMovement().horizontalDistanceSqr() > 1.0E-4) {
            shot.setDeltaMovement(0, -0.4, 0);
            shot.hurtMarked = true;
        }
    }

    /** Every shot of theirs in the air turns to whoever it is nearest to hitting. */
    private static void seeks(LivingEntity one, ServerLevel sl) {
        Falter.clear(one);
        for (Projectile shot : sl.getEntitiesOfClass(Projectile.class, new AABB(one.position(), one.position()).inflate(area * 2), shot -> shot.isAlive() && shot.getOwner() == one)) {
            Vec3 way = shot.getDeltaMovement();
            if (way.lengthSqr() < 0.01 || shot.noPhysics) continue;
            LivingEntity prey = null;
            double best = TURNS;
            for (LivingEntity foe : Spells.enemiesAround(one, sl, shot.position(), area)) {
                Vec3 to = foe.getBoundingBox().getCenter().subtract(shot.position());
                double off = Math.toDegrees(Math.acos(Math.clamp(way.normalize().dot(to.normalize()), -1, 1)));
                if (off < best) {
                    best = off;
                    prey = foe;
                }
            }
            if (prey == null) continue;
            shot.setDeltaMovement(prey.getBoundingBox().getCenter().subtract(shot.position()).normalize().scale(way.length()));
            shot.hurtMarked = true;
        }
    }

    // =========================
    // Steps
    // =========================

    private static final class Steps {
        int left = STEPS;
        boolean sneaked;
        int pressed = -100;
    }

    private static final Map<UUID, Steps> PASSES = new HashMap<>();

    private static void giveSteps(ServerPlayer player) {
        PASSES.put(player.getUUID(), new Steps());
        showSteps(player);
        Spells.tell(player, Component.literal("Five steps, to wherever you look. Press sneak twice for each."));
    }

    static int stepsLeft(LivingEntity one) {
        Steps steps = PASSES.get(one.getUUID());
        return steps == null ? 0 : steps.left;
    }

    private static void watchesSneak(ServerPlayer player, ServerLevel sl, Steps steps) {
        boolean sneaks = player.isShiftKeyDown();
        if (sneaks && !steps.sneaked) {
            if (player.tickCount - steps.pressed <= DOUBLE_TAP) {
                steps.pressed = -100;
                takeStep(player, sl);
            } else steps.pressed = player.tickCount;
        }
        steps.sneaked = sneaks;
    }

    /** One of the five, to where they look. */
    static boolean takeStep(ServerPlayer player, ServerLevel sl) {
        Steps steps = PASSES.get(player.getUUID());
        if (steps == null || !step(player, sl, Spells.blinkSpot(player, sl, STEP_RANGE))) return false;
        if (--steps.left <= 0) PASSES.remove(player.getUUID());
        showSteps(player);
        return true;
    }

    private static boolean step(LivingEntity one, ServerLevel sl, @Nullable Vec3 to) {
        if (to == null) return false;
        Vec3 from = one.position();
        if (!Teleport.of(one).ignoringTeleportRoots().fallGuard(40).go(sl, to)) return false;
        TailDevourerFxHighest.ruleReturns(sl, from, PASSAGE.id, PASSAGE.rgb);
        TailDevourerFxHighest.ruleReturns(sl, to, PASSAGE.id, PASSAGE.rgb);
        return true;
    }

    private static void showSteps(ServerPlayer player) {
        int left = stepsLeft(player);
        if (left <= 0) HudCounter.hide(player, "tail_devourer_steps");
        else HudCounter.show(player, "tail_devourer_steps", PASSAGE.icon(), "Steps", left, STEPS, PASSAGE.rgb & 0xFFFFFF);
    }

    // =========================
    // What an attack is
    // =========================

    /** The ability this blow belongs to, when it is one's strike. */
    static Casts.@Nullable Cast castOf(Absence.Blow blow) {
        return blow.spell() && blow.by() != null && blow.to().level() instanceof ServerLevel sl ? Maw.castOf(blow.by(), sl) : null;
    }

    /** fire, light, lightning, blast...: by the ability's name, the projectile, or whoever sent it. */
    private static String elementOf(Absence.Blow blow) {
        if (blow.source().getDirectEntity() instanceof Projectile shot) return Maw.recognise(shot).element();
        Casts.Cast cast = castOf(blow);
        if (cast != null) return Maw.elementOf(cast.name());
        if (blow.spell() || blow.melee()) return "";
        Maw.Taken taken = Maw.recognise(blow.to(), blow.source(), blow.amount());
        return taken == null ? "" : taken.element();
    }

    // =========================
    // Time
    // =========================

    static void tick(ServerPlayer player, ServerLevel sl) {
        Steps steps = PASSES.isEmpty() ? null : PASSES.get(player.getUUID());
        if (steps != null) watchesSneak(player, sl, steps);
    }

    static void serverTick() {
        if (SURELY.isEmpty()) return;
        SURELY.values().removeIf(sure -> !sure.who.isAlive() || sure.who.isRemoved() || !isSure(sure.who));
        for (Sure sure : List.copyOf(SURELY.values())) if (sure.who.level() instanceof ServerLevel sl) seeks(sure.who, sl);
    }

    /** Nothing that was served to them is left over. */
    static void forget(LivingEntity one) {
        SHARP.remove(one.getUUID());
        SURELY.remove(one.getUUID());
        PASSES.remove(one.getUUID());
        showSharp(one);
        if (one instanceof ServerPlayer player) showSteps(player);
    }

    static void stops() {
        for (Map<UUID, ?> each : List.<Map<UUID, ?>>of(SHARP, SURELY, PASSES)) each.clear();
    }
}
