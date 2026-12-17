package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.OnlyInMode;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquePower;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

/**
 * Any downside, bound to one mode: it applies (appliesAt) only while the uniqueness is in 'mode', on top of its own
 * levels; every other hook is the inner downside's, exactly as the uniqueness calls it. Like a downside with its own
 * mode (EchoOfPainDrawback), second() still reaches it in every mode, so what it gave can wear off. Made by
 * UniquenessDrawback.onlyInMode (see OnlyInMode):
 *   .drawback(new EchoOfPainDrawback(-1, 40, .5f, 4).onlyInMode(PROCESS))
 */
public final class InModeDrawback implements UniquenessDrawback, OnlyInMode.Bound {
    private final int mode;
    private final UniquenessDrawback inner;

    public InModeDrawback(int mode, UniquenessDrawback inner) {
        this.mode = mode;
        this.inner = inner;
    }

    @Override public int mode() { return mode; }

    public UniquenessDrawback inner() { return inner; }

    @Override public int minLevel() { return inner.minLevel(); }
    @Override public boolean appliesAt(int level) { return OnlyInMode.at(level, mode) && inner.appliesAt(level); }
    @Override public Component describe() { return inner.describe(); }
    @Override public void second(Wielder w) { inner.second(w); }
    @Override public void cast(Wielder w, UniquePower power) { inner.cast(w, power); }
    @Override public Component blocksCast(Wielder w, UniquePower power) { return inner.blocksCast(w, power); }
    @Override public UniquePower distort(Wielder w, UniquePower power) { return inner.distort(w, power); }
    @Override public boolean piercesProtection(Wielder w, DamageSource source) { return inner.piercesProtection(w, source); }
    @Override public void attacked(Wielder w, DamageSource source) { inner.attacked(w, source); }
    @Override public void lethalHit(Wielder w, DamageSource source) { inner.lethalHit(w, source); }
    @Override public boolean failsTotem(Wielder w) { return inner.failsTotem(w); }
    @Override public boolean refusesToss(Wielder w, ItemStack stack) { return inner.refusesToss(w, stack); }
    @Override public void ate(Wielder w, ItemStack stack) { inner.ate(w, stack); }
    @Override public void killed(Wielder w, LivingEntity victim) { inner.killed(w, victim); }
    @Override public float healed(Wielder w, float amount) { return inner.healed(w, amount); }
    @Override public Component refusesSleep(Wielder w) { return inner.refusesSleep(w); }
    @Override public boolean refusesMenu(Wielder w, AbstractContainerMenu menu) { return inner.refusesMenu(w, menu); }
    @Override public boolean swallows(Wielder w, Entity target) { return inner.swallows(w, target); }
    @Override public Component refusesModeSwitch(Wielder w, int to) { return inner.refusesModeSwitch(w, to); }
    @Override public void modeSwitched(Wielder w, int to) { inner.modeSwitched(w, to); }
    @Override public void turned(Wielder w, int from, int to) { inner.turned(w, from, to); }
    @Override public Component refusesFormSwitch(Wielder w, int to) { return inner.refusesFormSwitch(w, to); }
    @Override public void formSwitched(Wielder w, int from, int to) { inner.formSwitched(w, from, to); }
    @Override public void died(Wielder w) { inner.died(w); }
}
