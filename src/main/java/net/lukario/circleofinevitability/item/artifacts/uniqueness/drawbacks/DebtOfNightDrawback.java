package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * The Debt of Night (from mode 'fromMode'): every life the wielder ends costs 'heartsPerKill' hearts of maximum health
 * for 'keepTicks', at most 'maxHearts' at once. The debt is paid off with time, worn or not.
 */
public final class DebtOfNightDrawback implements UniquenessDrawback {
    static final String DEBTS = "debt_of_night";
    private static final Identifier DEBT = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "debt_of_night");

    private final int fromMode, keepTicks;
    private final float heartsPerKill, maxHearts;

    public DebtOfNightDrawback(int fromMode, float heartsPerKill, float maxHearts, int keepTicks) {
        this.fromMode = fromMode;
        this.heartsPerKill = heartsPerKill;
        this.maxHearts = maxHearts;
        this.keepTicks = keepTicks;
    }

    @Override
    public int minLevel() { return fromMode; }

    @Override
    public Component describe() {
        return Component.literal("The Debt of Night: every life you end costs " + (int) heartsPerKill + " heart of maximum health for "
                + keepTicks / 20 / 60 + " minutes (at most " + (int) maxHearts + ").");
    }

    @Override
    public void killed(Wielder w, LivingEntity victim) {
        ListTag debts = w.state().getListOrEmpty(DEBTS);
        if (debts.size() * heartsPerKill >= maxHearts) debts.removeFirst();
        debts.add(LongTag.valueOf(w.level().getGameTime() + keepTicks));
        w.state().put(DEBTS, debts);
        apply(w, debts);
        w.reveal(this);
    }

    /** Runs whatever the mode (second() is always called), so the debt is paid off even after it is lulled or taken off. */
    @Override
    public void second(Wielder w) {
        ListTag debts = w.state().getListOrEmpty(DEBTS);
        if (debts.isEmpty()) return;
        long now = w.level().getGameTime();
        int before = debts.size();
        debts.removeIf(tag -> tag instanceof LongTag t && t.longValue() <= now);
        if (debts.size() != before) w.state().put(DEBTS, debts);
        apply(w, w.exempt() ? new ListTag() : debts);              // spared: the lost hearts come back while it lasts
    }

    private void apply(Wielder w, ListTag debts) {
        var health = w.player().getAttribute(Attributes.MAX_HEALTH);
        if (health == null) return;
        if (debts.isEmpty()) health.removeModifier(DEBT);
        else health.addOrUpdateTransientModifier(new AttributeModifier(DEBT, -2 * heartsPerKill * debts.size(), AttributeModifier.Operation.ADD_VALUE));
        if (w.player().getHealth() > w.player().getMaxHealth()) w.player().setHealth(w.player().getMaxHealth());
    }

    @Override
    public void died(Wielder w) {
        w.state().remove(DEBTS);
        var health = w.player().getAttribute(Attributes.MAX_HEALTH);
        if (health != null) health.removeModifier(DEBT);
    }
}
