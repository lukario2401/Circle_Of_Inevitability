package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.PathwayAbilities;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Supplier;

/**
 * WhatHit: what a blow really was. Which ability, weapon or shot of its dealer it came from, and which ONE use of it, so that
 * a field that burns ten times or a volley of nine arrows is one thing and not ten or nine. For players and mobs:
 *
 *   WhatHit.Use use = WhatHit.by(source, victim);   // in any damage event; null: nobody else is behind it
 *   use.id()        // the same for the same ability or weapon: "cast/Justiciar/1", "blow/minecraft:iron_axe", "shot/minecraft:arrow"
 *   use.name()      // for people: "Halt", "Iron Axe", "Arrow"
 *   use.number()    // the same for everything one use does. "Once per cast": remember the number
 *   use.kind()      // ABILITY a Beyonder's cast, POWER other harm that is no plain weapon (a fireball, a beam, a boom, a poison),
 *                   // BLOW by hand or weapon, SHOT an arrow or trident
 *   use.isAbility() // ABILITY or POWER
 *   use.caster()
 *   WhatHit.now()   // the cast that is at work at this very moment, or null: whose hold, whose effect is this
 *   WhatHit.of(projectile)                          // the use a shot in the air belongs to
 *
 * HOW A CAST IS KNOWN. While a cast runs (a mob's in MobCasting, a player's key, wheel pick or combo through CastContext)
 * now() is that cast, and it stays with what the cast leaves behind: its Later tasks (so every Shot, Ray, Seeker and Later.repeat),
 * its Zones, and the projectiles and fangs it brought into the world. What cannot be followed (an effect with a clock of its
 * own) goes by its dealer: an ability's strike is the last thing they cast within CAST_WINDOW, other harm goes by its damage
 * type and counts as one use for as long as it comes without a pause of HARM_GAP.
 *
 * ONE USE never lasts longer than LASTS: a field that stands for a minute is a new use every 20 seconds.
 * A blow that was held back and lands later with its own DamageSource (FiledDamage) is still the use it was.
 * Something of your own that ticks by itself: keep now() when it begins, and WhatHit.during(use, () -> tick()).
 *
 * Its neighbours: Casts (who cast what, afterwards), CastContext (the name of a player's power while it is paid for), UseWard
 * (a use that comes to nothing on somebody). Server only. Nothing is saved.
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WhatHit {

    /** One use is a new one after so long (ticks). */
    public static int LASTS = 400;
    /** An ability's strike that cannot be followed to its cast belongs to what its dealer cast last, up to so long ago (ticks). */
    public static int CAST_WINDOW = 200;
    /** Harm of one kind by one dealer is one use until it has paused for so long (ticks). */
    private static final int HARM_GAP = 40;

    public enum Kind { ABILITY, POWER, BLOW, SHOT }

    /** One use of one thing by one dealer. */
    public static final class Use {
        private static long numbers;

        private final LivingEntity caster;
        private final Kind kind;
        private final String id;
        private final @Nullable String name;
        private final long number, born;
        /** The last moment harm of this use was seen (only what goes by its damage type). */
        private long seen;
        /** What it becomes once it has lasted too long to be one use. */
        private @Nullable Use after;

        private Use(LivingEntity caster, Kind kind, String id, @Nullable String name) {
            this.caster = caster;
            this.kind = kind;
            this.id = id;
            this.name = name;
            this.number = ++numbers;
            this.born = this.seen = caster.level().getGameTime();
        }

        public LivingEntity caster() { return caster; }
        public Kind kind() { return kind; }
        public String id() { return id; }
        public long number() { return number; }
        public boolean isAbility() { return kind == Kind.ABILITY || kind == Kind.POWER; }
        public String name() { return name != null && !name.isEmpty() ? name : nameOf(id); }

        private int age() {
            return (int) Math.clamp(caster.level().getGameTime() - born, 0, Integer.MAX_VALUE);
        }

        private Use current() {
            Use last = this;
            while (last.age() >= LASTS) {
                if (last.after == null) last.after = new Use(caster, kind, id, name);
                last = last.after;
            }
            return last;
        }

        private boolean isBy(@Nullable Entity who) {
            return who != null && who.getUUID().equals(caster.getUUID());
        }

        @Override public String toString() {
            return id + " #" + number;
        }
    }

    /** A dealer's blows, or shots, of one tick. */
    private record Dealt(long time, String id, Use use) {}

    /** The cast at work right now (everything here runs on the server thread). */
    private static @Nullable Use now;
    /** What each began last, and the last of those that went off. */
    private static final Map<UUID, Use> BEGUN = new HashMap<>(), CAST = new HashMap<>();
    private static final Map<UUID, Dealt> BLOWS = new HashMap<>(), SHOTS = new HashMap<>();
    private static final Map<String, Use> HARM = new HashMap<>();
    /** What a cast sent out, and each source once it has been read: a DamageSource with somebody behind it is made for one blow. */
    private static final Map<Entity, Use> SENT = new WeakHashMap<>();
    private static final Map<DamageSource, Use> READ = new WeakHashMap<>();

    static {
        Casts.addAnyCasterListener((caster, sl, cast) -> {
            Use begun = BEGUN.get(caster.getUUID());
            if (begun != null) CAST.put(caster.getUUID(), begun);
        });
    }

    private WhatHit() {}

    // =========================
    // Asking
    // =========================

    /** The use this harm belongs to. Null: nobody is behind it, or only the victim. */
    public static @Nullable Use by(DamageSource source, LivingEntity victim) {
        if (victim.level().isClientSide() || !(source.getEntity() instanceof LivingEntity by) || by.getUUID().equals(victim.getUUID())) return null;
        Use use = READ.get(source);
        if (use != null && FiledDamage.isLanding()) return use;                          // the use it was when it struck, however long ago that began
        use = (use == null ? find(source, victim, by) : use).current();
        READ.put(source, use);
        return use;
    }

    /** The use a projectile belongs to. Null: nobody shot it. */
    public static @Nullable Use of(Projectile shot) {
        if (shot.level().isClientSide()) return null;
        Use sent = SENT.get(shot);
        if (sent == null && shot.getOwner() instanceof LivingEntity by) SENT.put(shot, sent = shot(by, shot));
        return sent == null ? null : sent.current();
    }

    /** The cast at work at this moment: it is running, or something it left behind is. Null: none. */
    public static @Nullable Use now() {
        return now == null ? null : now.current();
    }

    /** The cast this one began last (MobCasting's watchers run after now() is over). Null: none lately. */
    static @Nullable Use lastBegun(LivingEntity caster) {
        return BEGUN.get(caster.getUUID());
    }

    // =========================
    // Following a cast
    // =========================

    /** A new use of an ability. 'name' may be null: then the id is read. For whoever casts by other ways than the keys, wheels and MobCasting. */
    public static Use cast(LivingEntity caster, String id, @Nullable String name) {
        Use use = new Use(caster, Kind.ABILITY, id, name);
        if (!caster.level().isClientSide()) BEGUN.put(caster.getUUID(), use);
        return use;
    }

    /** What runs inside is this use's doing (null: nobody's). */
    public static <T> T during(@Nullable Use use, Supplier<T> action) {
        Use before = now;
        now = use;
        try {
            return action.get();
        } finally {
            now = before;
        }
    }

    public static void during(@Nullable Use use, Runnable action) {
        during(use, () -> {
            action.run();
            return null;
        });
    }

    /** combat/Later wraps every task in this: what a cast scheduled is still its doing when it runs. */
    static Runnable carry(Runnable task) {
        Use use = now();
        return use == null ? task : () -> during(use, task);
    }

    /** CastContext: a key press begins, and is handled. */
    static void begin(LivingEntity caster, String id) {
        now = cast(caster, id, null);
    }

    static void end(LivingEntity caster) {
        if (now != null && now.isBy(caster)) now = null;
    }

    // =========================
    // Finding out
    // =========================

    private static Use find(DamageSource source, LivingEntity victim, LivingEntity by) {
        Entity direct = source.getDirectEntity();
        if (direct != null && direct != by) {
            Use sent = direct instanceof Projectile shot ? of(shot) : SENT.get(direct);
            if (sent != null) return sent;
        }
        if (now != null && now.isBy(by)) return now;
        boolean spell = Spells.isSpellHit(victim);
        if (!spell && Spells.isMelee(source, victim)) return blow(by);
        if (spell || source.is(DamageTypes.MOB_ATTACK) || source.is(DamageTypes.PLAYER_ATTACK)) {
            Use last = CAST.get(by.getUUID());
            if (last != null && last.age() <= CAST_WINDOW) return last;
        }
        return harm(by, spell ? "spell" : source.getMsgId());
    }

    /** Everything it strikes in one tick with the same thing is one blow (a sweep). */
    private static Use blow(LivingEntity by) {
        ItemStack weapon = by.getMainHandItem();
        String id = weapon.isEmpty() ? "blow/unarmed" : "blow/" + BuiltInRegistries.ITEM.getKey(weapon.getItem());
        return dealt(BLOWS, by, Kind.BLOW, id, weapon.isEmpty() ? "Bare hands" : weapon.getHoverName().getString());
    }

    /** Everything it lets go of in one tick is one shot (a volley). */
    private static Use shot(LivingEntity by, Projectile shot) {
        String id = "shot/" + BuiltInRegistries.ENTITY_TYPE.getKey(shot.getType());
        return dealt(SHOTS, by, shot instanceof AbstractArrow || shot instanceof FireworkRocketEntity ? Kind.SHOT : Kind.POWER,
                id, shot.getType().getDescription().getString());
    }

    private static Use dealt(Map<UUID, Dealt> kept, LivingEntity by, Kind kind, String id, String name) {
        long time = by.level().getGameTime();
        Dealt last = kept.get(by.getUUID());
        if (last != null && last.time == time && last.id.equals(id)) return last.use;
        Use use = new Use(by, kind, id, name);
        kept.put(by.getUUID(), new Dealt(time, id, use));
        return use;
    }

    private static Use harm(LivingEntity by, String type) {
        String key = by.getUUID() + "/" + type;
        long time = by.level().getGameTime();
        Use use = HARM.get(key);
        if (use == null || time - use.seen > HARM_GAP) HARM.put(key, use = new Use(by, Kind.POWER, "harm/" + type, null));
        use.seen = time;
        return use;
    }

    /** What an id says to people: "key/Moon/3/false" is that key's ability, anything else its last part in words. */
    private static String nameOf(String id) {
        String[] parts = id.split("/");
        if (parts.length >= 3 && parts[0].equals("key")) {
            try {
                PathwayAbilities.Ability ability = PathwayAbilities.of(parts[1], Integer.parseInt(parts[2]));
                return ability == null ? "That power" : ability.name();
            } catch (NumberFormatException e) {
                return "That power";
            }
        }
        StringBuilder words = new StringBuilder();
        for (String word : parts[parts.length - 1].replaceAll("([a-z])([A-Z])", "$1_$2").toLowerCase(Locale.ROOT).split("[_:. ]+"))
            if (!word.isEmpty()) words.append(words.isEmpty() ? "" : " ").append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        return words.isEmpty() ? "That power" : words.toString();
    }

    // =========================
    // Events
    // =========================

    /** What comes into the world while a cast is at work is that cast's: a bolt, fangs, a cloud. Creatures are not: their blows are their own. */
    @SubscribeEvent(priority = Priority.HIGHEST)
    public static void onWhatHitJoins(EntityJoinLevelEvent event) {
        Entity one = event.getEntity();
        if (event.getLevel().isClientSide() || event.loadedFromDisk() || one instanceof LivingEntity) return;
        if (now != null && (!(one instanceof Projectile shot) || shot.getOwner() == null || now.isBy(shot.getOwner()))) SENT.put(one, now);
        else if (one instanceof Projectile shot) of(shot);                              // now: what flies out in the same tick is one volley
    }

    /** What is over is forgotten. */
    @SubscribeEvent
    public static void onWhatHitTick(TickEvent.ServerTickEvent.Post event) {
        now = null;                                                                     // no cast outlasts its tick, not even one that failed
        long time = event.server().overworld().getGameTime();
        if (time % 1200 != 0) return;
        BEGUN.values().removeIf(use -> time - use.born > LASTS);
        CAST.values().removeIf(use -> time - use.born > LASTS);
        HARM.values().removeIf(use -> time - use.seen > LASTS);
        BLOWS.values().removeIf(dealt -> time - dealt.time > LASTS);
        SHOTS.values().removeIf(dealt -> time - dealt.time > LASTS);
        READ.values().removeIf(use -> time - use.born > LASTS * 4L);
    }

    @SubscribeEvent
    public static void onWhatHitServerStopped(ServerStoppedEvent event) {
        now = null;
        for (Map<?, ?> kept : List.of(BEGUN, CAST, BLOWS, SHOTS, HARM, SENT, READ)) kept.clear();
    }
}
