package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MerchantMenu;

import java.util.List;

/**
 * Concealed From the World (Servant of Concealment): the world forgets the wielder. Traders do not know them (no
 * trades, even from the inventory). Worn, every 'petEverySeconds' a tamed pet nearby may forget them ('petChance' by
 * mode) and go wild. From mode 'spawnFrom' on, each nightfall makes the world forget where they sleep (spawn point).
 */
public final class ForgottenDrawback implements UniquenessDrawback {
    static final String NIGHT_SEEN = "forgotten_night";

    private final int petEverySeconds, spawnFrom;
    private final float[] petChance;

    public ForgottenDrawback(int petEverySeconds, float[] petChance, int spawnFrom) {
        this.petEverySeconds = petEverySeconds;
        this.petChance = petChance;
        this.spawnFrom = spawnFrom;
    }

    @Override
    public Component describe() {
        return Component.literal("Concealed From the World: traders do not know you, your pets forget you one by one. "
                + "Active: every nightfall the world forgets where you sleep.");
    }

    @Override
    public boolean refusesMenu(Wielder w, AbstractContainerMenu menu) {
        if (!(menu instanceof MerchantMenu)) return false;
        w.player().sendOverlayMessage(Component.literal("They look straight through you, as if no one were there.").withStyle(ChatFormatting.GRAY));
        w.reveal(this);
        return true;
    }

    @Override
    public void second(Wielder w) {
        if (!w.suffering() || !w.worn()) return;
        var player = w.player();
        boolean night = w.level().isDarkOutside();
        boolean seen = w.state().getBooleanOr(NIGHT_SEEN, false);
        if (night != seen) {
            w.state().putBoolean(NIGHT_SEEN, night);
            if (night && w.corruptionLevel() >= spawnFrom && player.getRespawnConfig() != null) {
                player.setRespawnPosition(null, false);
                player.sendSystemMessage(Component.literal("Night falls, and the world forgets where you sleep.").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
                w.reveal(this);
            }
        }
        if (w.level().getGameTime() % (petEverySeconds * 20L) >= 20 || !w.roll(w.at(petChance))) return;
        List<TamableAnimal> pets = w.level().getEntitiesOfClass(TamableAnimal.class, player.getBoundingBox().inflate(16),
                pet -> pet.isOwnedBy(player));
        if (pets.isEmpty()) return;
        TamableAnimal pet = pets.get(player.getRandom().nextInt(pets.size()));
        pet.setTame(false, true);
        pet.setOwnerReference(null);
        pet.setOrderedToSit(false);
        player.sendSystemMessage(Component.literal(pet.getName().getString() + " looks at you as if at a stranger.").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        w.reveal(this);
    }
}
