package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobCasting;
import net.lukario.circleofinevitability.combat.BorrowedBlocks;
import net.lukario.circleofinevitability.combat.KeptPlaces;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LightsOut;
import net.lukario.circleofinevitability.combat.Projection;
import net.lukario.circleofinevitability.combat.SightLimit;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * A Scene from the Past: a whole piece of another time stands around you for 40 seconds. One more scene: a value in HistoryFx.Scene (its look, its sound, its icon) and one
 * line in the static block: what it says, what it does as it begins, what it does twice a second, and who comes along from Sequence 1 on.
 */
final class Scenes {

    static double radius = 16;
    static final int TICKS = 800, STEP = 10, DEEP = 6, PEOPLE = 3, DARK = 60;
    static final float WRONG = 30, DEAD = 10, FOUND = 40, WEATHER = 25;

    interface Does { void does(Here here, ServerLevel sl); }
    record Is(String says, EntityType<? extends Mob> people, Does begins, Does goesOn) {}
    static final Map<HistoryFx.Scene, Is> SCENES = new EnumMap<>(HistoryFx.Scene.class);

    static final class Here {
        final LivingEntity you;
        final ServerLevel sl;
        final HistoryFx.Scene scene;
        final Vec3 at;
        final double radius;
        final long until;
        int age;
        boolean stands;
        /** The hall: what each of them has begun. The city: how long they have stood in the dark. */
        final Map<UUID, Integer> counts = new HashMap<>();
        final Set<UUID> knowIt = new HashSet<>();

        Here(LivingEntity you, ServerLevel sl, HistoryFx.Scene scene, Vec3 at, double radius, int ticks) {
            this.you = you;
            this.sl = sl;
            this.scene = scene;
            this.at = at;
            this.radius = radius;
            this.until = sl.getGameTime() + ticks;
        }

        int left() { return (int) (until - sl.getGameTime()); }
        boolean holds(LivingEntity one) { return one.level() == sl && one.position().distanceToSqr(at) <= radius * radius; }
        List<LivingEntity> enemies() { return FoolPathway.foes(you, sl, at, radius); }
        String tag() { return "fool_scene_" + you.getId() + "_" + scene.id; }
    }

    private static final List<Here> ALL = new ArrayList<>();
    private static final Does NOTHING = (here, sl) -> {};

    static {
        scene(HistoryFx.Scene.CONSULS, "Everything in it is distorted. Every second ability of an enemy goes wrong and hits one of its own side, " + (int) WRONG + " damage.", EntityTypes.VINDICATOR, NOTHING, NOTHING);
        scene(HistoryFx.Scene.BATTLEFIELD, "The dead of both armies are still at it, and they strike everybody who isn't your friend, " + (int) DEAD + " damage a second.", EntityTypes.SKELETON, NOTHING, (here, sl) -> {
            if (here.age % 20 == 0) for (LivingEntity one : here.enemies()) hurts(here, one, DEAD);
        });
        scene(HistoryFx.Scene.SEA, "The sea is back, " + DEEP + " blocks deep. Whoever wears iron sinks. You and your friends breathe it.", EntityTypes.DROWNED,
                (here, sl) -> ChangeThePlace.sea(here.you, sl, here.at, here.radius, here.left(), DEEP), (here, sl) -> ChangeThePlace.drowns(here.you, sl, here.at, here.radius, here.enemies(), here.age % 20 == 0));
        scene(HistoryFx.Scene.SILVER, "No sun, only lightning. Every light goes out, and whoever stands in the dark for 3 seconds is found by what lives there, " + (int) FOUND + " damage. A new lamp helps.", EntityTypes.VINDICATOR, (here, sl) -> {
            for (BlockPos lamp : LightsOut.near(sl, here.at, here.radius, 200)) LightsOut.out(here.you, sl, lamp, here.left());
        }, (here, sl) -> {
            for (ServerPlayer one : sl.players()) if (here.holds(one) && Spells.isEnemy(here.you, one)) SightLimit.set(one, "fool_silver", 8, 0x05060A, STEP * 2);
            for (LivingEntity one : here.enemies()) {
                if (LightsOut.light(one) >= 8 || here.counts.merge(one.getUUID(), STEP, Integer::sum) < DARK) {
                    if (LightsOut.light(one) >= 8) here.counts.remove(one.getUUID());
                    continue;
                }
                here.counts.remove(one.getUUID());
                HistoryFx.darkFinds(Eyes.all(sl), one);
                Later.run(sl, HistoryFx.DARK_FINDS, () -> { if (one.isAlive() && one.level() == sl) hurts(here, one, FOUND); });
            }
        });
        scene(HistoryFx.Scene.HARBOUR, "Whoever is under the open sky is struck by something nobody has ever seen, " + (int) WEATHER + " damage every 2 seconds. A roof helps.", EntityTypes.PILLAGER, NOTHING, (here, sl) -> {
            if (here.age % 40 == 0) for (LivingEntity one : here.enemies()) if (sl.getHeight(Heightmap.Types.MOTION_BLOCKING, one.getBlockX(), one.getBlockZ()) <= one.getY() + one.getBbHeight()) {
                HistoryFx.weather(Eyes.all(sl), one);
                Later.run(sl, HistoryFx.WEATHER_STRIKES, () -> { if (one.isAlive() && one.level() == sl) hurts(here, one, WEATHER); });
            }
        });
        scene(HistoryFx.Scene.OWN, "The place you have recorded, with everything that stood in it.", EntityTypes.VINDICATOR,
                (here, sl) -> KeptPlaces.stands(here.you, sl, here.at, own(here.you), here.left()), NOTHING);
        AbilityWheel.addTwist((player, sl, wheel, wanted) -> {
            if (wanted == null || !distorts(player, sl)) return wanted;
            player.sendOverlayMessage(Component.literal("In this hall it means something else"));
            return null;
        });
        MobCasting.addFizzle((mob, ability, target, sl) -> distorts(mob, sl));
    }

    private Scenes() {}

    static void init() {}

    private static void scene(HistoryFx.Scene scene, String says, EntityType<? extends Mob> people, Does begins, Does goesOn) { SCENES.put(scene, new Is(says, people, begins, goesOn)); }

    private static void hurts(Here here, LivingEntity one, float damage) { FoolPathway.strikeFlat(here.you, one, FoolPathway.grown(here.you, 2, damage), FoolPathway.How.STILL); }

    private static String own(LivingEntity you) { return "fool_scene/" + you.getStringUUID(); }

    // ---------- casting ----------

    static void choose(ServerPlayer player) {
        String chosen = Kept.chosen(player, "a_scene_from_the_past", HistoryFx.Scene.CONSULS.id);
        boolean kept = KeptPlaces.has(player.level().getServer(), own(player));
        List<HistoryFx.Scene> all = List.of(HistoryFx.Scene.values());
        AbilityList list = AbilityList.create("fool_scenes").title("Which piece of the past?").hint("It stands around you for 40 seconds" + (FoolPathway.sequenceOf(player) == 0 ? ". Two at the same time" : ""));
        for (HistoryFx.Scene one : all) {
            boolean lacks = one == HistoryFx.Scene.OWN && !kept;
            list.row(FoolPathway.icon("scene_" + one.id), one.title, lacks ? "Nothing recorded" : "").description(SCENES.get(one).says).locked(lacks).marked(one.id.equals(chosen));
        }
        list.row(FoolPathway.icon("scene_record"), "Record this place", "free").description("Everything within 16 blocks of you, as it is now, becomes your own scene. It replaces the one you had. Chests and signs are not in it.");
        list.onPick((you, picks) -> {
            if (picks.isEmpty() || picks.getFirst() < 0) return;
            if (picks.getFirst() >= all.size()) {
                records(you, you.level());
                return;
            }
            Kept.choose(you, "a_scene_from_the_past", all.get(picks.getFirst()).id);
            FoolPathway.fire(you, "a_scene_from_the_past");
        }).open(player);
    }

    static void records(ServerPlayer you, ServerLevel sl) {
        HistoryFx.sceneKept(Eyes.all(sl), you, radius);
        KeptPlaces.keep(sl, you.position(), (int) Math.ceil(FoolPathway.grownReach(you, 2, radius)), own(you));
        Kept.choose(you, "a_scene_from_the_past", HistoryFx.Scene.OWN.id);
        you.sendOverlayMessage(Component.literal("This place is recorded"));
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        HistoryFx.Scene scene = HistoryFx.Scene.CONSULS;
        for (HistoryFx.Scene one : HistoryFx.Scene.values()) if (one.id.equals(Kept.chosen(player, "a_scene_from_the_past", ""))) scene = one;
        if (scene == HistoryFx.Scene.OWN && !KeptPlaces.has(sl.getServer(), own(player))) return FoolPathway.refuse(player, "You have not recorded a place yet");
        comes(player, sl, scene, player.position());
        return AbilityWheel.Result.DONE;
    }

    static void comes(LivingEntity you, ServerLevel sl, HistoryFx.Scene scene, Vec3 at) {
        List<Here> yours = new ArrayList<>(ALL.stream().filter(here -> here.you == you).toList());
        for (Here old : List.copyOf(yours)) if (old.scene == scene) {                                       // the same one again: only once
            ends(old);
            yours.remove(old);
        }
        int most = FoolPathway.sequenceOf(you) == 0 ? 2 : 1;
        while (yours.size() >= most) ends(yours.removeFirst());
        int ticks = FoolPathway.grownTime(you, 2, TICKS) + HistoryFx.SCENE;
        Here here = new Here(you, sl, scene, at, FoolPathway.grownReach(you, 2, radius), ticks);
        HistoryFx.scene(Eyes.all(sl), at, you.getYRot(), scene, here.radius, ticks, here.tag());
        ALL.add(here);
        Later.run(sl, HistoryFx.SCENE, () -> {
            if (!ALL.contains(here)) return;
            here.stands = true;
            SCENES.get(scene).begins.does(here, sl);
            if (FoolPathway.sequenceOf(you) <= 1) people(here);
        });
    }

    /** From Sequence 1 on the people of that time are there too, and they are on your side. */
    private static void people(Here here) {
        for (int i = 0; i < PEOPLE; i++) {
            Vec3 wanted = here.at.add(Vec3.directionFromRotation(0, here.you.getYRot() + i * 120 + 60).scale(4)), spot = Teleport.standNear(here.you, here.sl, wanted, 4);
            if (spot == null) spot = here.at;
            HistoryFx.calledUp(Eyes.all(here.sl), spot, here.you.getYRot(), 1, false);
            Vec3 at = spot;
            Later.run(here.sl, HistoryFx.CALLED, () -> { if (ALL.contains(here) && here.you.isAlive()) Projection.summon(here.sl, here.you, SCENES.get(here.scene).people, at, here.you.getYRot(), Math.max(20, here.left())); });
        }
    }

    static List<HistoryFx.Scene> of(LivingEntity you) { return ALL.stream().filter(here -> here.you == you).map(here -> here.scene).toList(); }

    private static void ends(Here here) {
        if (!ALL.remove(here)) return;
        HistoryFx.sceneEnds(Eyes.all(here.sl), here.at, here.radius, here.tag());
        if (here.stands && (here.scene == HistoryFx.Scene.SEA || here.scene == HistoryFx.Scene.OWN)) BorrowedBlocks.giveBack(here.sl, here.at);
    }

    static void tick() {
        if (ALL.isEmpty()) return;
        for (Here here : List.copyOf(ALL)) {
            if (here.left() <= 0 || !here.you.isAlive() || here.you.isRemoved()) {
                ends(here);
                continue;
            }
            here.age++;
            if (!here.stands || here.age % STEP != 0) continue;
            SCENES.get(here.scene).goesOn.does(here, here.sl);
            for (LivingEntity one : here.enemies()) if (one.getDeltaMovement().horizontalDistanceSqr() > .0001 && here.knowIt.add(one.getUUID())) FiveEyes.fallsFor(here.you, one, "scene");      // they take a step in it: it is a Lie, and they believe it
        }
    }

    // ---------- the hall ----------

    /** Every second thing an enemy begins in there goes wrong, and hits one of its own side. */
    private static boolean distorts(LivingEntity caster, ServerLevel sl) {
        if (ALL.isEmpty()) return false;
        for (Here here : ALL) if (here.scene == HistoryFx.Scene.CONSULS && here.stands && here.holds(caster) && Spells.isEnemy(here.you, caster) && here.counts.merge(caster.getUUID(), 1, Integer::sum) % 2 == 0) {
            HistoryFx.distorted(Eyes.all(sl), caster);
            LivingEntity other = FoolPathway.nextTo(here.you, caster, sl, here.radius);
            LivingEntity hit = other == null ? caster : other;
            FoolPathway.blaming(caster, () -> hurts(here, hit, WRONG));
            return true;
        }
        return false;
    }

    static void forget(LivingEntity who) { for (Here here : List.copyOf(ALL)) if (here.you == who) ends(here); }

    static void stops() { ALL.clear(); }
}
