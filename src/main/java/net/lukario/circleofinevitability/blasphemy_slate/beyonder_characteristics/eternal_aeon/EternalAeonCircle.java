package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_aeon;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Circle;
import net.lukario.circleofinevitability.status.DeathWard;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Luck;
import net.lukario.circleofinevitability.status.Madness;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.Seal;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.Slumber;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Key 6, The Circle (Circle Inhabitant 4): Circle of Self, Circle of Another, Circle of Place, Close the Circle, and
 * Present State (Sufferer 3). A Circle (status/Circle) loops its target back each time its trigger is met; after the
 * last loop its Destined Fate arrives. Drawing one opens four short lists: trigger, what resets, loops, fate.
 *
 * A new trigger is one value in Trigger and a line where it is met (events below); a new fate is one value in Fate.
 */
public final class EternalAeonCircle {

    private EternalAeonCircle() {}

    static final int CIRCLE_SEQUENCE = EternalAeon.CIRCLE_INHABITANT;
    static final int SELF_COST = 10000, ANOTHER_COST = 12000, PLACE_COST = 15000;
    static final int COOLDOWN = 3600;                         // a Circle of the same kind, 3 minutes after the last ended
    static final double AIM = 32;
    static final double PLACE_RADIUS = 24;                    // 48 blocks across
    static final double WANDER = 8;
    static final float LOW = 0.3f, BIG_HIT = 0.2f;
    static final int PLACE_EVERY = 400;
    static final int LOOP_GAP = 10;                           // ticks between two loops of one member
    static final String READY = "eternal_aeon_circle_ready_";
    static final String LAST = "eternal_aeon_circle_last_";

    static final int PRESENT_SEQUENCE = EternalAeon.SUFFERER;
    static final int PRESENT_COST = 6000;
    static final int PRESENT_TICKS = 600;
    static final String PRESENT_UNTIL = "eternal_aeon_present_until";

    /** Who a Circle is drawn on. */
    enum Kind { SELF, ENEMY, ALLY, PLACE }

    enum Trigger {
        WOULD_DIE("I would die", "When it would die, it loops instead.", Kind.SELF, Kind.ALLY),
        LOW_HEALTH("Under 30% health", "When it drops under 30% of its health.", Kind.SELF, Kind.ALLY),
        BIG_HIT("A heavy hit", "When one hit takes 20% of its health.", Kind.SELF),
        NO_SPIRIT("Spirituality runs out", "When its spirituality runs out.", Kind.SELF),
        KEY("I press the key", "When you pick Circle of Self again.", Kind.SELF),
        ATTACKS("It attacks", "Each time it attacks.", Kind.ENEMY),
        CASTS("It casts", "Each time it casts an ability.", Kind.ENEMY),
        HEALS("It heals", "Each time it heals.", Kind.ENEMY),
        WANDERS("It wanders off", "When it goes 8 blocks from where it stood.", Kind.ENEMY),
        IS_HIT("It is hit", "Each time it is hit.", Kind.ALLY),
        EVERY_20S("Every 20 seconds", "Every 20 seconds.", Kind.PLACE),
        DEATH_INSIDE("A death inside", "When something dies inside.", Kind.PLACE),
        ENEMY_ENTERS("An enemy walks in", "When an enemy walks in.", Kind.PLACE);

        final String title, words;
        final Set<Kind> kinds;

        Trigger(String title, String words, Kind first, Kind... more) {
            this.title = title;
            this.words = words;
            this.kinds = EnumSet.of(first, more);
        }
    }

    enum Fate {
        SURVIVE("Survive", "Full health, cleansed.", 3, Kind.SELF, Kind.ALLY),
        PREVAIL("Prevail", "50% more damage for 15 seconds.", 3, Kind.SELF),
        ESCAPE("Escape", "Home to your bed.", 3, Kind.SELF),
        STRENGTH("Strength", "Strength II for 30 seconds.", 3, Kind.ALLY),
        REBIRTH("Rebirth", "A 10-minute death ward.", 6, Kind.ALLY),
        WEAKNESS("Weakness", "Weakness II and Slowness II for 20 seconds.", 3, Kind.ENEMY),
        CAPTIVITY("Captivity", "Sealed and rooted for 10 seconds.", 6, Kind.ENEMY),
        RUIN("Ruin", "Luck -100 and Misfortune 10.", 6, Kind.ENEMY),
        DEATH("Death", "Up to 100 max health it dies; players lose half their max health, bosses a fifth.", 9, Kind.ENEMY),
        STILLNESS("Stillness", "Every enemy inside frozen for 6 seconds.", 3, Kind.PLACE),
        SANCTUARY("Sanctuary", "Your side inside healed in full.", 3, Kind.PLACE),
        CALAMITY("Calamity", "Lightning on every enemy inside, and Misfortune 10.", 9, Kind.PLACE);

        final String title, words;
        final int loops;
        final Set<Kind> kinds;

        Fate(String title, String words, int loops, Kind first, Kind... more) {
            this.title = title;
            this.words = words;
            this.loops = loops;
            this.kinds = EnumSet.of(first, more);
        }
    }

    /** What is being drawn, filled in list by list. */
    record Draft(Kind kind, LivingEntity target, Set<Trigger> triggers, Set<Circle.Reset> resets, int loops, Fate fate, int baseCost) {
        Draft with(Set<Trigger> t) { return new Draft(kind, target, t, resets, loops, fate, baseCost); }
        Draft withResets(Set<Circle.Reset> r) { return new Draft(kind, target, triggers, r, loops, fate, baseCost); }
        Draft withLoops(int l) { return new Draft(kind, target, triggers, resets, l, fate, baseCost); }
        Draft withFate(Fate f) { return new Draft(kind, target, triggers, resets, loops, f, baseCost); }
    }

    // =========================
    // Casting
    // =========================

    static AbilityWheel.Result circleOfSelf(ServerPlayer player, ServerLevel sl) {
        Circle mine = Circle.ownedBy(player);
        if (mine != null && mine.has(player) && triggers(mine).contains(Trigger.KEY)) {
            mine.loop(player);
            return AbilityWheel.Result.FREE;
        }
        if (!ready(player, sl, "self")) return AbilityWheel.Result.REFUSED;
        begin(player, new Draft(Kind.SELF, player, Set.of(), Set.of(), 3, null, SELF_COST));
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result circleOfAnother(ServerPlayer player, ServerLevel sl) {
        if (!ready(player, sl, "another")) return AbilityWheel.Result.REFUSED;
        LivingEntity target = Spells.aimLiving(player, sl, AIM, false, e -> e != player);
        if (target == null) {
            Spells.tell(player, Component.literal("Look at the creature you will draw a Circle around."));
            return AbilityWheel.Result.REFUSED;
        }
        if (above(player, target) >= 2) {
            Spells.tell(player, Component.literal("Its fate is far too heavy for your Circle."));
            return AbilityWheel.Result.REFUSED;
        }
        if (Circle.on(target) != null) {
            Spells.tell(player, Component.literal("It is already inside a Circle."));
            return AbilityWheel.Result.REFUSED;
        }
        begin(player, new Draft(Spells.isFriend(player, target) ? Kind.ALLY : Kind.ENEMY, target, Set.of(), Set.of(), 3, null, ANOTHER_COST));
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result circleOfPlace(ServerPlayer player, ServerLevel sl) {
        if (!ready(player, sl, "place")) return AbilityWheel.Result.REFUSED;
        begin(player, new Draft(Kind.PLACE, player, Set.of(), Set.of(), 3, null, PLACE_COST));
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result closeTheCircle(ServerPlayer player, ServerLevel sl) {
        Circle mine = Circle.ownedBy(player);
        if (mine == null) {
            Spells.tell(player, Component.literal("You have no Circle drawn."));
            return AbilityWheel.Result.REFUSED;
        }
        closedLook(sl, player, mine);
        ended(player, sl, mine);
        mine.close();
        Spells.tell(player, Component.literal("You close the Circle. Its fate will not come."));
        return AbilityWheel.Result.FREE;
    }

    /** How many Sequences the target is above the caster (bosses count one more). */
    static int above(ServerPlayer player, LivingEntity target) {
        int theirs = Beyonders.sequenceOf(target);
        int above = theirs >= 0 ? Math.max(0, EternalAeon.sequenceOf(player) - theirs) : 0;
        return Spells.isBoss(target) ? above + 1 : above;
    }

    private static boolean ready(ServerPlayer player, ServerLevel sl, String kind) {
        if (Beyonder.hasSequence(player, EternalAeon.ETERNAL_AEON)) return true;            // Inevitability: no cooldown
        long readyAt = player.getPersistentData().getLongOr(READY + kind, 0L);
        if (readyAt <= sl.getGameTime()) return true;
        Spells.tell(player, Component.literal("A Circle of that kind can be drawn again in " + (readyAt - sl.getGameTime()) / 20 + " seconds."));
        return false;
    }

    static String kindName(Kind kind) {
        return kind == Kind.SELF ? "self" : kind == Kind.PLACE ? "place" : "another";
    }

    static void ended(ServerPlayer player, ServerLevel sl, Circle circle) {
        Object kind = circle.notes.get("kindName");
        if (kind != null) player.getPersistentData().putLong(READY + kind, sl.getGameTime() + COOLDOWN);
        Object tag = circle.notes.get("tag");
        Object center = circle.notes.get("center");
        if (tag instanceof String t && center instanceof Vec3 c) ParticleShapes.clearModels(sl, c, t);
        for (LivingEntity member : circle.members()) if (tag instanceof String t) ParticleShapes.clearModels(sl, member, t);
    }

    @SuppressWarnings("unchecked")
    static Set<Trigger> triggers(Circle circle) {
        Object t = circle.notes.get("triggers");
        return t instanceof Set<?> set ? (Set<Trigger>) set : Set.of();
    }

    static int triggersAllowed(Player player) {
        return Beyonder.hasSequence(player, EternalAeon.ETERNAL_AEON) ? 3 : Beyonder.hasSequence(player, EternalAeon.SINNER) ? 2 : 1;
    }

    // =========================
    // The four lists
    // =========================

    private static void begin(ServerPlayer player, Draft draft) {
        AbilityList list = AbilityList.create("eternal_aeon_circle_trigger").title("What sends it back?").glyphs(true)
                .maxPicks(triggersAllowed(player));
        Draft last = lastDraft(player, draft);
        List<Trigger> shown = new ArrayList<>();
        if (last != null) list.row(EternalAeonFx.icon("close_the_circle"), "Same as last time", describe(last));
        for (Trigger trigger : Trigger.values()) if (trigger.kinds.contains(draft.kind())) {
            shown.add(trigger);
            list.row(EternalAeonFx.icon("circle_of_self"), trigger.title, "").description(trigger.words);
        }
        list.onPick((p, picks) -> {
            if (last != null && picks.contains(0)) {
                finish(p, last);
                return;
            }
            Set<Trigger> chosen = EnumSet.noneOf(Trigger.class);
            for (int i : picks) chosen.add(shown.get(i - (last != null ? 1 : 0)));
            resets(p, draft.with(chosen));
        });
        list.open(player);
    }

    private static void resets(ServerPlayer player, Draft draft) {
        AbilityList list = AbilityList.create("eternal_aeon_circle_resets").title("What goes back?").glyphs(true).maxPicks(4);
        for (Circle.Reset reset : Circle.Reset.values()) list.row(EternalAeonFx.icon("close_the_circle"), reset.title, reset.words);
        list.onPick((p, picks) -> {
            Set<Circle.Reset> chosen = EnumSet.noneOf(Circle.Reset.class);
            for (int i : picks) chosen.add(Circle.Reset.values()[i]);
            loops(p, draft.withResets(chosen));
        });
        list.open(player);
    }

    private static void loops(ServerPlayer player, Draft draft) {
        AbilityList list = AbilityList.create("eternal_aeon_circle_loops").title("How many loops?").glyphs(true);
        for (int n : new int[]{3, 6, 9}) list.row(EternalAeonFx.icon("the_great_cycle"), n + " loops", "x" + n / 3 + " cost");
        list.onPick((p, picks) -> fates(p, draft.withLoops(3 * (picks.getFirst() + 1))));
        list.open(player);
    }

    private static void fates(ServerPlayer player, Draft draft) {
        List<Fate> shown = new ArrayList<>();
        AbilityList list = AbilityList.create("eternal_aeon_circle_fate").title("Its Destined Fate").glyphs(true);
        for (Fate fate : Fate.values()) if (fate.kinds.contains(draft.kind()) && fate.loops <= draft.loops()) {
            shown.add(fate);
            list.row(EternalAeonFx.icon("it_is_inevitable"), fate.title, fate.loops + " loops").description(fate.words);
        }
        list.onPick((p, picks) -> finish(p, draft.withFate(shown.get(picks.getFirst()))));
        list.open(player);
    }

    private static String describe(Draft draft) {
        StringBuilder out = new StringBuilder();
        for (Trigger t : draft.triggers()) out.append(t.title).append(", ");
        return out + "" + draft.loops() + " loops, " + (draft.fate() == null ? "?" : draft.fate().title);
    }

    private static Draft lastDraft(ServerPlayer player, Draft draft) {
        String saved = player.getPersistentData().getStringOr(LAST + draft.kind().name(), "");
        if (saved.isEmpty()) return null;
        try {
            String[] parts = saved.split(";", -1);
            Set<Trigger> triggers = EnumSet.noneOf(Trigger.class);
            for (String t : parts[0].split(",")) if (!t.isEmpty()) triggers.add(Trigger.valueOf(t));
            Set<Circle.Reset> resets = EnumSet.noneOf(Circle.Reset.class);
            for (String r : parts[1].split(",")) if (!r.isEmpty()) resets.add(Circle.Reset.valueOf(r));
            if (triggers.size() > triggersAllowed(player)) return null;
            return new Draft(draft.kind(), draft.target(), triggers, resets, Integer.parseInt(parts[2]), Fate.valueOf(parts[3]), draft.baseCost());
        } catch (RuntimeException broken) {
            return null;
        }
    }

    private static void saveDraft(ServerPlayer player, Draft draft) {
        StringBuilder t = new StringBuilder(), r = new StringBuilder();
        for (Trigger one : draft.triggers()) t.append(one.name()).append(',');
        for (Circle.Reset one : draft.resets()) r.append(one.name()).append(',');
        player.getPersistentData().putString(LAST + draft.kind().name(), t + ";" + r + ";" + draft.loops() + ";" + draft.fate().name());
    }

    // =========================
    // Drawing it
    // =========================

    /** The lists are done: pay for the extra loops and draw it. Returns the Circle, or null. */
    static Circle finish(ServerPlayer player, Draft draft) {
        if (!(player.level() instanceof ServerLevel sl) || draft.fate() == null || draft.triggers().isEmpty()) return null;
        LivingEntity target = draft.target();
        if (!target.isAlive()) return null;
        int extra = draft.baseCost() * (draft.loops() / 3 - 1);
        if (extra > 0 && !EternalAeonForm.circlesFree(player) && !Spells.paySpirituality(player, EternalAeon.cost(player, extra))) {
            Spells.tell(player, Component.literal("You cannot invest that much Inevitability."));
            return null;
        }
        saveDraft(player, draft);
        Circle circle = draw(player, sl, draft);
        EternalAeon.counted(player, sl);
        return circle;
    }

    /** Draws a Circle without the lists (also The Great Cycle and tests). */
    static Circle draw(ServerPlayer player, ServerLevel sl, Draft draft) {
        Circle old = Circle.ownedBy(player);
        if (old != null) ended(player, sl, old);
        Fate fate = draft.fate();
        Circle circle = Circle.draw(player, kindName(draft.kind()), draft.resets(), draft.loops(),
                (c, members) -> fulfil(player, sl, c, fate, members));
        circle.hud(EternalAeonFx.icon("the_great_cycle"), "Loop");       // "Loop 1/3" by the hotbar
        circle.onLoop(EternalAeonFx::loopBack);                          // loop arrows, a clock running back, the loop sound
        String tag = EternalAeonFx.tagFor("circle");
        circle.notes.put("kindName", kindName(draft.kind()));
        circle.notes.put("kind", draft.kind());
        circle.notes.put("triggers", EnumSet.copyOf(draft.triggers()));
        circle.notes.put("tag", tag);
        circle.notes.put("owner", player);
        circle.notes.put("half", draft.kind() == Kind.ENEMY && above(player, draft.target()) >= 1);
        if (draft.kind() == Kind.PLACE) {
            Vec3 center = player.position();
            circle.notes.put("center", center);
            circle.notes.put("inside", new HashSet<UUID>());
            circle.notes.put("next", sl.getGameTime() + PLACE_EVERY);
            for (LivingEntity one : enemiesInside(player, sl, center)) circle.add(one);
            EternalAeonFx.floor(sl, EternalAeonFx.CIRCLE_OF_PLACE, center, PLACE_RADIUS, EternalAeonFx.PATHWAY_COLOR, 20 * 60 * 60, 0.3f, tag);
        } else {
            circle.add(draft.target());
            circle.notes.put("origin", draft.target().position());
            EternalAeonFx.circleRound(sl, draft.target(), 20 * 60 * 60, tag);
        }
        drawnLook(sl, draft.kind() == Kind.PLACE ? player.position() : draft.target().position(),
                draft.kind() == Kind.PLACE ? PLACE_RADIUS : Math.max(0.8, draft.target().getBbWidth() + 0.4));
        Spells.tell(player, Component.literal("The Circle is drawn: " + draft.loops() + " loops, then " + fate.title.toLowerCase(Locale.ROOT) + "."));
        return circle;
    }

    static List<LivingEntity> enemiesInside(ServerPlayer player, ServerLevel sl, Vec3 center) {
        return sl.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(center, center).inflate(PLACE_RADIUS, 16, PLACE_RADIUS),
                e -> e != player && e.isAlive() && e.position().distanceTo(center) <= PLACE_RADIUS && !Spells.isFriend(player, e));
    }

    /** The last loop is spent: the Destined Fate arrives. */
    static void fulfil(ServerPlayer player, ServerLevel sl, Circle circle, Fate fate, List<LivingEntity> members) {
        ended(player, sl, circle);
        Vec3 center = circle.notes.get("center") instanceof Vec3 c ? c : null;
        List<LivingEntity> targets = center != null ? enemiesInside(player, sl, center) : members;
        if (fate == Fate.SANCTUARY && center != null) {
            targets = sl.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(center, center).inflate(PLACE_RADIUS, 16, PLACE_RADIUS),
                    e -> e.isAlive() && (e == player || Spells.isFriend(player, e)) && e.position().distanceTo(center) <= PLACE_RADIUS);
        }
        for (LivingEntity target : targets) befall(player, sl, target, fate);
        EternalAeonFx.sound(sl, center != null ? center : player.position(), "destined_fate", 1.5f, 1f);
        Spells.tell(player, Component.literal("The Circle closes: " + fate.title.toLowerCase(Locale.ROOT) + "."));
    }

    /** One Destined Fate on one creature. */
    static void befall(ServerPlayer player, ServerLevel sl, LivingEntity target, Fate fate) {
        if (!target.isAlive()) return;
        EternalAeonFx.flash(sl, EternalAeonFx.DESTINED_FATE, target.getEyePosition().add(0, 0.7, 0), target.getYRot(), EternalAeonFx.TULIP_CRIMSON, 0.8f, 40);
        destinedLook(sl, target, fate);
        switch (fate) {
            case SURVIVE -> {
                target.setHealth(target.getMaxHealth());
                cleanse(target);
            }
            case PREVAIL -> target.getPersistentData().putLong("eternal_aeon_prevail_until", sl.getGameTime() + 300);
            case ESCAPE -> {
                if (target instanceof ServerPlayer p) home(p, sl);
            }
            case STRENGTH -> target.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 600, 1));
            case REBIRTH -> DeathWard.arm(target, 12000, 0.5f, (saved, source, level) -> { });
            case WEAKNESS -> {
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400, 1));
                target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 400, 1));
            }
            case CAPTIVITY -> {
                Seal.apply(target, 200);
                Root.apply(target, 200, RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.TELEPORT);
            }
            case RUIN -> {
                net.lukario.circleofinevitability.fate.LuckUse.spend(target, 200);                   // its Luck is gone and its Hex at least 100
                net.lukario.circleofinevitability.fate.LuckUse.atLeast(target, net.lukario.circleofinevitability.fate.FortuneBars.Bar.HEX, 100);
                Misfortune.add(target, player, 10, 10, 6000);
            }
            case DEATH -> {
                if (target instanceof Player) Spells.strikeTrue(player, target, target.getMaxHealth() * 0.5f);
                else if (Spells.isBoss(target)) Spells.strikeTrue(player, target, target.getMaxHealth() * 0.2f);
                else if (target.getMaxHealth() <= 100) Spells.strikeTrue(player, target, target.getHealth() + target.getMaxHealth());
                else Spells.strikeTrue(player, target, target.getMaxHealth() * 0.5f);
            }
            case STILLNESS -> {
                Root.apply(target, 120, RootRestriction.MOVE, RootRestriction.JUMP);
                target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 120, 4));
            }
            case SANCTUARY -> target.setHealth(target.getMaxHealth());
            case CALAMITY -> {
                LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(sl, EntitySpawnReason.TRIGGERED);
                if (bolt != null) {
                    bolt.snapTo(target.position());
                    sl.addFreshEntity(bolt);
                }
                Misfortune.add(target, player, 10, 10, 6000);
            }
        }
    }

    static void cleanse(LivingEntity target) {
        for (MobEffectInstance effect : new ArrayList<>(target.getActiveEffects()))
            if (!effect.getEffect().value().isBeneficial()) target.removeEffect(effect.getEffect());
        target.clearFire();
    }

    static void home(ServerPlayer player, ServerLevel sl) {
        var respawn = player.getRespawnConfig();
        if (respawn != null && respawn.respawnData().dimension() == sl.dimension()) {
            Vec3 bed = Vec3.atBottomCenterOf(respawn.respawnData().pos()).add(0, 0.6, 0);
            player.teleportTo(bed.x, bed.y, bed.z);
        } else {
            var spawn = sl.getRespawnData().pos();
            player.teleportTo(spawn.getX() + 0.5, spawn.getY() + 1, spawn.getZ() + 0.5);
        }
        player.fallDistance = 0;
    }

    // =========================
    // Triggers
    // =========================

    /** A Black Emperor rises: every Circle there is misses one turn. */
    public static void missesATurn() {
        for (Circle circle : Circle.all()) {
            circle.notes.put("misses", true);
            if (circle.notes.get("next") instanceof Long next) circle.notes.put("next", next + PLACE_EVERY);
        }
    }

    /** The trigger was met: loop it next tick (after the hit that met it lands), unless it is fixed in the Present. */
    static void met(LivingEntity member, Trigger trigger) {
        Circle circle = Circle.on(member);
        if (circle == null || !triggers(circle).contains(trigger) || !(member.level() instanceof ServerLevel sl)) return;
        if (member instanceof Player p && presentState(p) && Circle.ownedBy(p) == circle) return;
        if (circle.notes.remove("misses") != null) return;
        long now = sl.getGameTime();
        Object last = circle.notes.get("last_" + member.getUUID());
        if (last instanceof Long l && now - l < LOOP_GAP) return;
        circle.notes.put("last_" + member.getUUID(), now);
        if (Boolean.TRUE.equals(circle.notes.get("half")) && member.getRandom().nextBoolean()) return;
        Later.run(sl, 1, () -> {
            if (!circle.isOpen() || !member.isAlive()) return;
            if (circle.notes.containsKey("center")) circle.loopAll();
            else circle.loop(member);
            if (circle.notes.get("origin") instanceof Vec3 && !circle.resets.contains(Circle.Reset.PLACE))
                circle.notes.put("origin", member.position());
        });
    }

    /** Every tick: wanderers, spirituality, place edges and the place clock. */
    static void serverTick(net.minecraft.server.MinecraftServer server) {
        for (Circle circle : Circle.all()) {
            if (!(circle.notes.get("owner") instanceof ServerPlayer owner) || !(owner.level() instanceof ServerLevel sl)) {
                circle.close();
                continue;
            }
            long now = sl.getGameTime();
            if (circle.notes.get("center") instanceof Vec3 center) {
                placeTick(owner, sl, circle, center, now);
                continue;
            }
            for (LivingEntity member : circle.members()) {
                if (circle.notes.get("origin") instanceof Vec3 origin && member.position().distanceTo(origin) > WANDER) met(member, Trigger.WANDERS);
                if (member instanceof Player p && now % 20 == 0 && Beyonder.maxSpirituality(p) > 0 && SoulCore.getSpirituality(p) < 1)
                    met(member, Trigger.NO_SPIRIT);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static void placeTick(ServerPlayer owner, ServerLevel sl, Circle circle, Vec3 center, long now) {
        if (circle.notes.get("next") instanceof Long next && now >= next) {
            circle.notes.put("next", now + PLACE_EVERY);
            if (triggers(circle).contains(Trigger.EVERY_20S)) circle.loopAll();
            if (!circle.isOpen()) return;
        }
        if (now % 10 != 0) return;
        Set<UUID> inside = (Set<UUID>) circle.notes.get("inside");
        Set<UUID> nowInside = new HashSet<>();
        for (LivingEntity one : enemiesInside(owner, sl, center)) {
            nowInside.add(one.getUUID());
            if (!circle.has(one)) {
                circle.add(one);
                if (inside != null && !inside.contains(one.getUUID()) && triggers(circle).contains(Trigger.ENEMY_ENTERS)) {
                    circle.notes.put("inside", nowInside);
                    circle.loopAll();
                    return;
                }
            }
        }
        circle.notes.put("inside", nowInside);
        // whoever reaches the edge walks back in
        for (LivingEntity member : circle.members()) {
            Vec3 flat = new Vec3(member.getX() - center.x, 0, member.getZ() - center.z);
            if (flat.length() > PLACE_RADIUS - 1 && flat.length() < PLACE_RADIUS + 4) {
                Vec3 in = flat.normalize().scale(-0.6);
                member.setDeltaMovement(in.x, member.getDeltaMovement().y, in.z);
                member.hurtMarked = true;
            }
        }
    }

    // =========================
    // Present State
    // =========================

    static AbilityWheel.Result presentState(ServerPlayer player, ServerLevel sl) {
        int ticks = Math.round(PRESENT_TICKS * EternalAeon.power(player, PRESENT_SEQUENCE));
        player.getPersistentData().putLong(PRESENT_UNTIL, sl.getGameTime() + ticks);
        if (Fear.isAfraid(player)) Fear.end(player);
        Madness.clear(player);
        Silence.lift(player);
        if (Slumber.isAsleep(player)) Slumber.wake(player);
        EternalAeonFx.flash(sl, EternalAeonFx.TRINITY_BEADS, player.getEyePosition().add(0, 0.6, 0), player.getYRot(), EternalAeonFx.SLATE_LIGHT, 0.6f, 30);
        presentLook(sl, player);
        Spells.tell(player, Component.literal("Your mind is fixed in the present."));
        return AbilityWheel.Result.DONE;
    }

    /** In the Present State: desire, fear, sleep, silence and madness slide off (the Redemption form keeps it on). */
    static boolean presentState(Player player) {
        return player.getPersistentData().getLongOr(PRESENT_UNTIL, 0L) > player.level().getGameTime()
                || EternalAeonForm.presentAlways(player);
    }

    // =========================
    // Looks and sounds (particles in EternalAeonFx, sounds in sounds/eternal_aeon/)
    // =========================

    /** A Circle drawn round a creature or a place: loop arrows turning round its edge, thorns at its heart. */
    static void drawnLook(ServerLevel sl, Vec3 center, double radius) {
        Vec3 ground = center.add(0, 0.3, 0);
        int count = (int) Math.min(48, Math.max(10, radius * 6));
        ParticleShapes.ring(sl, EternalAeonFx.LOOP, ground, radius, count, 0);
        ParticleShapes.ring(sl, EternalAeonFx.MOTE.gravity(0f), ground, radius, count * 2, 0.01);
        EternalAeonFx.thornBurst(sl, ground.add(0, 0.6, 0), 10, 0.25);
        EternalAeonFx.sound(sl, center, "circle_drawn", 1f, 1f);
    }

    private static boolean kindFate(Fate fate) {
        return switch (fate) {
            case SURVIVE, PREVAIL, ESCAPE, STRENGTH, REBIRTH, SANCTUARY -> true;
            default -> false;
        };
    }

    /** One Destined Fate arriving on one creature: holy light for a kind fate, thorns and the end mark for a cruel one. */
    static void destinedLook(ServerLevel sl, LivingEntity target, Fate fate) {
        Vec3 chest = target.position().add(0, target.getBbHeight() * 0.55, 0);
        if (kindFate(fate)) {
            EternalAeonFx.holyColumn(sl, target.position(), 0.8, 3, 24);
            EternalAeonFx.petals(sl, target.position(), 1.2, 2.5, 10);
        } else {
            EternalAeonFx.thornBurst(sl, chest, 14, 0.3);
            EternalAeonFx.cracks(sl, chest, EternalAeonFx.TULIP_CRIMSON, 5, 0.4);
            ParticleShapes.spawn(sl, EternalAeonFx.MARK, target.getEyePosition().add(0, 0.9, 0));
        }
        EternalAeonFx.ripples(sl, chest, kindFate(fate) ? EternalAeonFx.HOLY_GOLD : EternalAeonFx.TULIP_CRIMSON, 2);
    }

    /** A Circle closed early: its light falls still round everyone in it. */
    static void closedLook(ServerLevel sl, ServerPlayer player, Circle circle) {
        if (circle.notes.get("center") instanceof Vec3 c)
            ParticleShapes.ring(sl, EternalAeonFx.MOTE.gravity(0.03f), c.add(0, 0.6, 0), PLACE_RADIUS, 40, 0);
        for (LivingEntity member : circle.members())
            ParticleShapes.ring(sl, EternalAeonFx.MOTE.gravity(0.03f), member.position().add(0, 0.8, 0),
                    Math.max(0.8, member.getBbWidth() + 0.4), 14, 0);
        EternalAeonFx.sound(sl, player.position(), "circle_closed", 1f, 1f);
    }

    /** Fixed in the present: a clock that has stopped over your head, and a ring of still light. */
    static void presentLook(ServerLevel sl, ServerPlayer player) {
        ParticleShapes.spawn(sl, EternalAeonFx.CLOCK.spin(0f).lifetime(30), player.getEyePosition().add(0, 0.9, 0));
        EternalAeonFx.ripples(sl, EternalAeon.chest(player), EternalAeonFx.SLATE_LIGHT, 2);
        ParticleShapes.ring(sl, EternalAeonFx.MOTE.gravity(0f).friction(0.6f), EternalAeon.chest(player), 0.9, 16, 0.02);
        EternalAeonFx.sound(sl, player.position(), "present_state", 1f, 1f);
    }

    static void init() {}

    static {
        Fear.addImmunity(e -> e instanceof Player p && presentState(p));
        Madness.addImmunity(e -> e instanceof Player p && presentState(p));
        Slumber.addImmunity(e -> e instanceof Player p && presentState(p));
        Casts.addAnyCasterListener((caster, sl, cast) -> met(caster, Trigger.CASTS));
    }

    static void secondTick(ServerPlayer player, ServerLevel sl) {
        if (presentState(player) && Silence.isSilenced(player)) Silence.lift(player);
    }

    static void clearState(Player player) {
        player.getPersistentData().remove(PRESENT_UNTIL);
        Circle mine = Circle.ownedBy(player);
        if (mine != null && player instanceof ServerPlayer sp && sp.level() instanceof ServerLevel sl && !mine.has(player)) {
            ended(sp, sl, mine);
            mine.close();
        }
    }

    // =========================
    // Events
    // =========================

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class CircleEvents {

        @SubscribeEvent
        public static void onCircleServerTick(TickEvent.ServerTickEvent.Post event) {
            serverTick(event.server());
        }

        @SubscribeEvent
        public static void onCircleHurt(LivingHurtEvent event) {
            LivingEntity victim = event.getEntity();
            if (victim.level().isClientSide()) return;
            if (event.getSource().getEntity() instanceof LivingEntity attacker && attacker != victim) {
                met(attacker, Trigger.ATTACKS);
                if (attacker.getPersistentData().getLongOr("eternal_aeon_prevail_until", 0L) > attacker.level().getGameTime())
                    event.setAmount(event.getAmount() * 1.5f);
            }
        }

        @SubscribeEvent
        public static void onCircleDamage(LivingDamageEvent event) {
            LivingEntity victim = event.getEntity();
            if (victim.level().isClientSide() || Circle.on(victim) == null) return;
            float amount = event.getAmount();
            met(victim, Trigger.IS_HIT);
            if (amount >= victim.getMaxHealth() * BIG_HIT) met(victim, Trigger.BIG_HIT);
            if (victim.getHealth() >= victim.getMaxHealth() * LOW && victim.getHealth() - amount < victim.getMaxHealth() * LOW
                    && victim.getHealth() - amount > 0) met(victim, Trigger.LOW_HEALTH);
        }

        @SubscribeEvent
        public static void onCircleHeal(LivingHealEvent event) {
            if (!event.getEntity().level().isClientSide()) met(event.getEntity(), Trigger.HEALS);
        }

        /**
         * Every way an Eternal Aeon cheats a death, in order: a Circle with "I would die", the Sinner form's second body,
         * the Angel of Redemption's instinct (an ally), Inevitability (yourself). Then a death inside a Circle of Place.
         */
        @SubscribeEvent
        public static boolean onCircleDeath(LivingDeathEvent event) {
            LivingEntity dead = event.getEntity();
            if (!(dead.level() instanceof ServerLevel sl)) return false;
            Circle circle = Circle.on(dead);
            if (circle != null && triggers(circle).contains(Trigger.WOULD_DIE) && !circle.isHeld(dead)) {
                dead.setHealth(1);
                circle.loop(dead);
                return true;
            }
            if (EternalAeonForm.secondBody(dead, sl)) return true;
            if (EternalAeonTrinity.redeem(dead, sl)) return true;
            if (EternalAeonTrinity.inevitability(dead, sl)) return true;
            for (Circle place : Circle.all())
                if (place.notes.get("center") instanceof Vec3 center && dead.position().distanceTo(center) <= PLACE_RADIUS
                        && triggers(place).contains(Trigger.DEATH_INSIDE) && dead.level() == ((LivingEntity) place.notes.get("owner")).level())
                    place.loopAll();
            return false;
        }
    }
}
