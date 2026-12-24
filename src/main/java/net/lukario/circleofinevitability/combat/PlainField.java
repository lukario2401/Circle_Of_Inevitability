package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.Predicate;

/**
 * A plain field: a piece of the world where only matter counts. Powers are weak in it, steel is strong, nobody blinks away, and what was called up by power
 * withers. It holds for EVERYONE inside, whoever made it as well. (A Decree of Reality is a judge's version: it spares its writer and makes abilities dear.)
 *
 *   PlainField.at(ground, 12)                        // its middle on the ground, and how far it reaches (blocks)
 *           .lasts(240).height(8)                    // ticks (default 200), blocks up (default 8)
 *           .abilities(0.3f)                         // what is left of an ability's damage and healing (default 0.3)
 *           .blows(1.25f)                            // plain blows, shots and falls (default 1.25)
 *           .noTeleports()                           // nobody inside goes anywhere but on foot
 *           .withers(0.1f)                           // every second conjured things lose a tenth of their time
 *           .spares(entity -> isMadeOfSteel(entity)) // whose abilities and conjured things it leaves alone
 *           .onFizzle(at -> MyFx.dust(sl, at))       // an ability came to little here (3 times a second at most)
 *           .onPulse(ticksLeft -> ...)               // every second, at once for the first time
 *           .onEnd(() -> ...)                        // once
 *           .open(owner, sl, "my_class_field");      // one with this name that the owner has already ends first
 *
 *   PlainField.isIn(entity)    PlainField.covers(sl, spot)    PlainField.isOpen(owner, name)    PlainField.ticksLeft(owner, name)    PlainField.close(owner, name)
 *
 * A blow counts as in the field when either the one who strikes or the one who is struck stands in it. Where fields overlap the strongest holds.
 * What withers: every Zone, Dome, Wall and Enclosure whose middle is near, conjured weapons and armour (Weathering.wear), and creatures that were summoned or
 * built by power (they lose WITHER_LIFE ticks of their time for each 1.0). It is no Zone itself: nothing that ends Zones ends it, and it goes on when
 * its owner walks away. It ends when its owner dies, leaves or changes world. Not saved.
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PlainField {
    /** What a share of 1.0 takes from the time of a summoned creature (a minute). */
    public static final int WITHER_LIFE = 1200;
    private static final double BELOW = 1.5;
    private static final int BEAT = 20, FIZZLE_GAP = 7;

    private static final List<PlainField> OPEN = new ArrayList<>();

    static {
        Root.addHold((entity, restriction) -> restriction == RootRestriction.TELEPORT && !OPEN.isEmpty() && strongest(entity, field -> field.noTeleports) != null);
        Healing.addScale((source, target) -> source == null || target == null ? 1 : share(target, source));
    }

    private final Vec3 centre;
    private final double radius;
    private double height = 8;
    private int lasts = 200;
    private float abilities = 0.3f, blows = 1.25f, withers;
    private boolean noTeleports;
    private Predicate<LivingEntity> spares = one -> false;
    private @Nullable Consumer<Vec3> onFizzle;
    private @Nullable IntConsumer onPulse;
    private @Nullable Runnable onEnd;

    private LivingEntity owner;
    private ServerLevel level;
    private String name;
    private long began, fizzled;

    private PlainField(Vec3 centre, double radius) {
        this.centre = centre;
        this.radius = Math.max(0.5, radius);
    }

    // =========================
    // Beginning
    // =========================

    public static PlainField at(Vec3 ground, double radius) { return new PlainField(ground, radius); }

    public PlainField lasts(int ticks) { this.lasts = Math.max(1, ticks); return this; }
    public PlainField height(double blocks) { this.height = Math.max(1, blocks); return this; }
    /** What is left of an ability's damage and healing (0.3: 70% less). */
    public PlainField abilities(float left) { this.abilities = Math.max(0, left); return this; }
    /** Blows by hand and weapon, ordinary shots and falls, times this. */
    public PlainField blows(float times) { this.blows = Math.max(0, times); return this; }
    public PlainField noTeleports() { this.noTeleports = true; return this; }
    /** Each second conjured things lose this share of their whole time. */
    public PlainField withers(float share) { this.withers = Math.max(0, share); return this; }
    public PlainField spares(Predicate<LivingEntity> rule) { this.spares = rule; return this; }
    public PlainField onFizzle(Consumer<Vec3> action) { this.onFizzle = action; return this; }
    public PlainField onPulse(IntConsumer action) { this.onPulse = action; return this; }
    public PlainField onEnd(Runnable action) { this.onEnd = action; return this; }

    public void open(LivingEntity owner, ServerLevel sl, String name) {
        close(owner, name);
        this.owner = owner;
        this.level = sl;
        this.name = name;
        began = sl.getGameTime();
        OPEN.add(this);
        if (onPulse != null) onPulse.accept(lasts);
    }

    // =========================
    // Asking
    // =========================

    public static boolean isIn(@Nullable Entity entity) { return strongest(entity, field -> true) != null; }

    public static boolean covers(ServerLevel sl, Vec3 spot) {
        for (PlainField field : OPEN) if (field.level == sl && field.reaches(spot)) return true;
        return false;
    }

    public static boolean isOpen(LivingEntity owner, String name) { return find(owner, name) != null; }

    public static int ticksLeft(LivingEntity owner, String name) {
        PlainField field = find(owner, name);
        return field == null ? 0 : (int) Math.max(0, field.began + field.lasts - field.level.getGameTime());
    }

    public static void close(LivingEntity owner, String name) {
        PlainField field = find(owner, name);
        if (field != null) field.end();
    }

    /** Every plain field of this owner ends now. How many there were. */
    public static int closeAll(LivingEntity owner) {
        List<PlainField> its = OPEN.stream().filter(field -> field.owner.getUUID().equals(owner.getUUID())).toList();
        its.forEach(PlainField::end);
        return its.size();
    }

    // =========================
    // Internals
    // =========================

    private static @Nullable PlainField find(LivingEntity owner, String name) {
        for (PlainField field : OPEN) if (field.name.equals(name) && field.owner.getUUID().equals(owner.getUUID())) return field;
        return null;
    }

    private boolean reaches(Vec3 spot) {
        double x = spot.x - centre.x, z = spot.z - centre.z;
        return x * x + z * z <= radius * radius && spot.y >= centre.y - BELOW && spot.y <= centre.y + height;
    }

    /** Of the fields it stands in that pass the test, the one that weakens abilities most. */
    private static @Nullable PlainField strongest(@Nullable Entity entity, Predicate<PlainField> which) {
        if (entity == null || OPEN.isEmpty()) return null;
        PlainField found = null;
        for (PlainField field : OPEN)
            if (field.level == entity.level() && field.reaches(entity.position()) && which.test(field) && (found == null || field.abilities < found.abilities)) found = field;
        return found;
    }

    /** The field that counts for something 'by' does to 'to'. */
    private static @Nullable PlainField between(LivingEntity to, @Nullable Entity by, boolean ability) {
        Predicate<PlainField> which = field -> !ability || !(by instanceof LivingEntity caster) || !field.spares.test(caster);
        PlainField one = strongest(to, which), other = strongest(by, which);
        return one == null || other != null && other.abilities < one.abilities ? other : one;
    }

    private static double share(LivingEntity to, LivingEntity by) {
        PlainField field = OPEN.isEmpty() ? null : between(to, by, true);
        return field == null ? 1 : field.abilities;
    }

    private void wither() {
        Weathering.wear(level, centre, radius, one -> !spares.test(one), withers);
        int ticks = Math.round(withers * WITHER_LIFE);
        AABB box = new AABB(centre.x - radius, centre.y - BELOW, centre.z - radius, centre.x + radius, centre.y + height, centre.z + radius);
        for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, box, one -> one.isAlive() && reaches(one.position()) && !spares.test(one))) {
            if (Construct.isBuilt(one)) Construct.age(one, ticks);
            else if (Marionette.isSummoned(one)) Marionette.ageSummon(one, ticks);
        }
    }

    private void tick(long now) {
        long open = now - began;
        if (open >= lasts || !owner.isAlive() || owner.isRemoved() || owner.level() != level) {
            end();
            return;
        }
        if (open == 0 || open % BEAT != 0) return;
        if (withers > 0) wither();
        if (onPulse != null) onPulse.accept((int) (lasts - open));
    }

    private void fizzle(LivingEntity at) {
        long now = level.getGameTime();
        if (onFizzle == null || now - fizzled < FIZZLE_GAP) return;
        fizzled = now;
        onFizzle.accept(at.getBoundingBox().getCenter());
    }

    private void end() {
        if (OPEN.remove(this) && onEnd != null) onEnd.run();
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onPlainFieldLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (OPEN.isEmpty() || !(event.level() instanceof ServerLevel sl)) return;
        for (PlainField field : List.copyOf(OPEN)) {
            if (field.level != sl) continue;
            try {
                field.tick(sl.getGameTime());
            } catch (Exception e) {
                CircleOfInevitability.LOGGER.error("A plain field failed", e);
                OPEN.remove(field);
            }
        }
    }

    @SubscribeEvent
    public static void onPlainFieldHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        DamageSource source = event.getSource();
        if (OPEN.isEmpty() || victim.level().isClientSide() || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        boolean ability = Spells.isSpellHit(victim) || source.is(DamageTypes.MAGIC) || source.is(DamageTypes.INDIRECT_MAGIC);
        PlainField field = between(victim, source.getEntity(), ability);
        if (field == null) return;
        if (ability) {
            event.setAmount(event.getAmount() * field.abilities);
            field.fizzle(victim);
        } else if (source.getEntity() != null || source.is(DamageTypeTags.IS_PROJECTILE) || source.is(DamageTypeTags.IS_FALL)) {
            event.setAmount(event.getAmount() * field.blows);
        }
    }

    @SubscribeEvent
    public static void onPlainFieldLevelUnload(LevelEvent.Unload event) {
        OPEN.removeIf(field -> field.level == event.getLevel());
    }

    @SubscribeEvent
    public static void onPlainFieldServerStops(ServerStoppingEvent event) {
        OPEN.clear();
    }
}
