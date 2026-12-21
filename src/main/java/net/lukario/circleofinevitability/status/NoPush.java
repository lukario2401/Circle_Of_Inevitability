package net.lukario.circleofinevitability.status;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

/**
 * Bodies that neither push nor are pushed: they walk straight through crowds, and nobody is shoved aside by them (a
 * walker in the Spirit World, a body turned to mist, a ghost). client/mixin/DoorHiddenPushMixin asks this on both sides
 * (a player moves their own body on their own client), so a rule must answer on the client too: read state the client
 * was told of (a packet), not server-only maps.
 *
 *   NoPush.addRule(MistForm::isMist);          // once, in a static block: while this is true, no pushing either way
 *   NoPush.applies(entity)                     // asked by the mixin; ask it yourself to skip a push of your own
 *
 * Only pushing between bodies (LivingEntity.isPushable / pushEntities) changes: blocks, water, knockback from hits and
 * explosions work as usual. The Door's Spirit World (item/artifacts/door/DoorHidden) is the first rule, kept in the
 * mixin itself.
 */
public final class NoPush {

    private static final List<Predicate<LivingEntity>> RULES = new CopyOnWriteArrayList<>();

    private NoPush() {}

    /** While 'rule' is true of a body, it neither pushes nor is pushed by other bodies. Add it once. */
    public static void addRule(Predicate<LivingEntity> rule) {
        if (rule != null) RULES.add(rule);
    }

    /** True when some rule keeps this body out of all pushing now. Safe on both sides. */
    public static boolean applies(Entity entity) {
        if (!(entity instanceof LivingEntity living) || RULES.isEmpty()) return false;
        for (Predicate<LivingEntity> rule : RULES) {
            try {
                if (rule.test(living)) return true;
            } catch (RuntimeException ignored) {
                // a rule that breaks on this side only loses its nicety
            }
        }
        return false;
    }
}
