package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * What somebody can be made to want. A new desire is one class below and one line in ALL: it works at once with the Craving rules and
 * with every ability that works on Cravings. Its picture over the head is the model "desire_<id>" (tools/model_gen/patriarch/pictures.py).
 */
public abstract class Desire {

    public static final List<Desire> ALL = new ArrayList<>();
    public static final Desire GREED = add(new Greed());
    public static final Desire GLUTTONY = add(new Gluttony());
    public static final Desire INFATUATION = add(new Infatuation());

    public final String id, name;
    public final int color;

    Desire(String id, String name, int color) {
        this.id = id;
        this.name = name;
        this.color = color;
    }

    private static Desire add(Desire desire) {
        ALL.add(desire);
        return desire;
    }

    /** The undead know hunger and nothing else until Sequence 3. */
    boolean theUndeadFeelIt() { return false; }

    /** Where what it wants is, or null when there is nothing to go to. */
    abstract Vec3 wanted(LivingEntity victim, Craving.Want want, ServerLevel sl);

    /** Called when it has got to where wanted() said. True: it gave in. */
    boolean reached(LivingEntity victim, Craving.Want want, ServerLevel sl, Vec3 at) { return false; }

    /** Every tick while the Craving is 50 or more. */
    void pull(LivingEntity victim, Craving.Want want, ServerLevel sl) {}

    private static final class Greed extends Desire {
        Greed() { super("greed", "Greed", 0xD8B04A); }

        @Override Vec3 wanted(LivingEntity victim, Craving.Want want, ServerLevel sl) {
            Bait bait = Bait.nearest(victim, this);
            if (bait != null) return bait.at();
            if (want.amount >= 50) {                                             // anything valuable lying near
                ItemEntity best = Spells.nearest(sl.getEntitiesOfClass(ItemEntity.class, victim.getBoundingBox().inflate(8),
                        item -> Bait.value(item.getItem()) > 0), victim);
                if (best != null) return best.position();
            }
            return want.isLost(sl) ? want.casterAt(sl) : null;
        }

        @Override boolean reached(LivingEntity victim, Craving.Want want, ServerLevel sl, Vec3 at) {
            Bait bait = Bait.nearest(victim, this);
            if (bait == null || bait.at().distanceToSqr(at) > 1) return false;
            bait.takenBy(victim, sl);
            Craving.busy(victim, 30);                                            // bends down for 1.5 seconds
            Spells.sound(sl, victim.position(), SoundEvents.ARMOR_EQUIP_GOLD.value(), 1f, 1.2f);
            return true;
        }
    }

    private static final class Gluttony extends Desire {
        Gluttony() { super("gluttony", "Gluttony", 0xC98A4B); }

        @Override boolean theUndeadFeelIt() { return true; }

        @Override Vec3 wanted(LivingEntity victim, Craving.Want want, ServerLevel sl) {
            Bait bait = Bait.nearest(victim, this);
            if (bait != null) return bait.at();
            return want.isLost(sl) ? want.casterAt(sl) : null;
        }

        @Override void pull(LivingEntity victim, Craving.Want want, ServerLevel sl) {
            if (victim instanceof ServerPlayer player) player.causeFoodExhaustion(0.1f);       // the food runs out
            else if (sl.getGameTime() % 40 == 0 && want.caster(sl) != null) Spells.strike(want.caster(sl), victim, 1f);
        }

        @Override boolean reached(LivingEntity victim, Craving.Want want, ServerLevel sl, Vec3 at) {
            Bait bait = Bait.nearest(victim, this);
            if (bait == null || bait.at().distanceToSqr(at) > 1) return false;
            Craving.busy(victim, 60);                                            // eats for 3 seconds
            bait.eatenBy(victim, sl);
            Craving.slowed(victim, sl, 0.2, 60 + 200);
            return true;
        }
    }

    private static final class Infatuation extends Desire {
        Infatuation() { super("infatuation", "Infatuation", 0xE98BB0); }

        @Override Vec3 wanted(LivingEntity victim, Craving.Want want, ServerLevel sl) {
            LivingEntity caster = want.caster(sl);
            if (caster == null) return null;
            if (want.isLost(sl)) return caster.position();
            return want.amount >= 50 && victim.distanceToSqr(caster) > 36 ? caster.position() : null;   // cannot walk away
        }

        @Override boolean reached(LivingEntity victim, Craving.Want want, ServerLevel sl, Vec3 at) {
            LivingEntity caster = want.caster(sl);
            // a mob gets there when it is Lost; a player gives in by sneaking beside the one they are smitten with
            boolean givesIn = victim instanceof Mob ? want.isLost(sl) && !want.wanders : victim.isShiftKeyDown();
            if (!givesIn || caster == null || victim.distanceToSqr(caster) > 6.25) return false;
            Craving.busy(victim, 60);
            return true;
        }
    }

    /** What a creature would want of its own accord, for Read the Pulse on somebody nobody has worked on. */
    static Desire natureOf(LivingEntity one) {
        String type = one.getType().toShortString();
        if (type.contains("villager") || type.contains("piglin") || type.contains("pillager") || type.contains("witch")) return GREED;
        if (one instanceof net.minecraft.world.entity.animal.Animal || one.getType().getCategory() == net.minecraft.world.entity.MobCategory.MONSTER) return GLUTTONY;
        return INFATUATION;
    }
}
