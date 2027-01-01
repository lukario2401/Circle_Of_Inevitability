package net.lukario.circleofinevitability.item.spirit_forge.station;

import net.lukario.circleofinevitability.item.spirit_forge.ForgedWeapon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Step 3: water, if they like (and are a Paragon) a Beyonder Characteristic of the blade's Sequence, then the glowing blade, and the smith holds it straight by turning their head
 * (QuenchGame). The server reads the turn from the player itself.
 */
public class BasinBlockEntity extends StationBlockEntity {

    private ItemStack characteristic = ItemStack.EMPTY;
    private int water;
    private final QuenchGame game = new QuenchGame();
    private float lastX, lastY, yaw, pitch;

    public BasinBlockEntity(BlockPos pos, BlockState state) { super(ForgeStations.BASIN_ENTITY.get(), pos, state); }

    // ---- what everybody may ask

    public int water() { return water; }
    public boolean quenching() { return game.running; }
    public float quenchProgress() { return game.progress(Math.max(0, sequence())); }
    /** -1 to 1, smooth between two ticks. */
    public float leanX(float partial) { return lastX + (game.x - lastX) * partial; }
    public float leanY(float partial) { return lastY + (game.y - lastY) * partial; }
    public ItemStack characteristic() { return characteristic; }

    // ---- hands

    @Override public boolean takes(ItemStack stack) { return game.running || Billet.of(stack) != null || stack.is(Items.WATER_BUCKET) || ForgeHooks.isCharacteristic(stack); }

    @Override
    protected void clicked(ServerPlayer player, ItemStack held) {
        if (game.running || handsRest()) return;
        if (held.is(Items.WATER_BUCKET)) fills(player, held);
        else if (Billet.of(held) instanceof Billet billet) lowers(player, held, billet);
        else if (ForgeHooks.isCharacteristic(held)) {
            if (!characteristic.isEmpty() || !piece.isEmpty()) hint(player, "basin_full");
            else if (ForgeHooks.temper(held) == null) hint(player, "no_temper");
            else if (!ForgeHooks.isParagon(player)) hint(player, "temper_not_paragon");
            else drops(take(held, 1), player);
        } else if (!piece.isEmpty()) givePiece(player);
        else if (player.isShiftKeyDown() && !characteristic.isEmpty()) {
            if (give(player, characteristic)) characteristic = ItemStack.EMPTY;
            changed();
        } else hint(player, water > 0 ? "needs_blade" : "needs_water");
    }

    private void fills(ServerPlayer player, ItemStack held) {
        if (water >= ForgeTuning.WATER_MOST) {
            hint(player, "water_full");
            return;
        }
        if (take(held, 1).isEmpty()) return;
        water = ForgeTuning.WATER_MOST;
        ItemStack bucket = new ItemStack(Items.BUCKET);
        if (player.getMainHandItem().isEmpty()) player.setItemInHand(InteractionHand.MAIN_HAND, bucket);
        else if (!player.getInventory().add(bucket)) player.drop(bucket, false);
        sound(SoundEvents.BUCKET_EMPTY, 1, 1);
        changed();
    }

    private void drops(ItemStack one, ServerPlayer player) {
        characteristic = one;
        sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1, .6f);
        ForgedWeapon.Temper temper = ForgeHooks.temper(one);
        if (temper != null) hint(player, "characteristic", temper.pathway(), temper.sequence());
        changed();
    }

    private void lowers(ServerPlayer player, ItemStack held, Billet billet) {
        ForgedWeapon.Temper temper = ForgeHooks.temper(characteristic);
        if (!piece.isEmpty()) hint(player, "basin_full");
        else if (billet.stage() == Billet.Stage.SMELTED) hint(player, "no_shape");
        else if (billet.stage() == Billet.Stage.QUENCHED) hint(player, "is_quenched");
        else if (water <= 0) hint(player, "needs_water");
        else if (billet.heatNow(time()) < ForgeTuning.ORANGE) hint(player, "too_cold");
        else if (temper != null && !ForgeHooks.isParagon(player)) hint(player, "temper_not_paragon");
        else if (temper != null && !ForgeHooks.mayTemper(player, temper.sequence(), billet.sequence())) hint(player, "temper_other_sequence", temper.sequence(), billet.sequence());
        else {
            piece = take(held, 1);
            helpedBy(player);
            water--;
            game.start(player.getRandom().nextLong());
            lastX = lastY = 0;
            yaw = player.getYRot();
            pitch = player.getXRot();
            sound(SoundEvents.FIRE_EXTINGUISH, 1, .6f);
            hintHelped(player, "quench_begins");
            changed();
        }
    }

    // ---- the quench

    @Override
    protected void tick(ServerLevel sl, @Nullable ServerPlayer near) {
        if (!game.running) {
            if (characteristic.isEmpty() && piece.isEmpty() && time() % 5 == 0) catches(sl);
            return;
        }
        Billet billet = work();
        if (near == null || billet == null) {
            giveUp(sl);
            return;
        }
        float turnedX = near.getYRot() - yaw, turnedY = near.getXRot() - pitch;
        yaw = near.getYRot();
        pitch = near.getXRot();
        lastX = game.x;
        lastY = game.y;
        switch (game.tick(billet.sequence(), turnedX, turnedY, help())) {
            case DONE -> {
                ForgedWeapon.Temper temper = ForgeHooks.temper(characteristic);
                boolean lost = temper != null && !ForgeHooks.mayTemper(near, temper.sequence(), billet.sequence());      // their pathway changed meanwhile
                if (lost) temper = null;
                Billet made = billet.quenched(game.score(), temper == null ? "" : temper.pathway(), temper == null ? 9 : temper.sequence(), time());
                if (temper != null) characteristic = ItemStack.EMPTY;
                game.stop();
                setBillet(made);
                sound(SoundEvents.PLAYER_LEVELUP, .6f, 1);
                hint(near, lost ? "temper_lost" : "quench_done", Math.round(made.quench() * 100));
            }
            case SPARED -> {
                sound(SoundEvents.AMETHYST_CLUSTER_BREAK, 1, .7f);
                hint(near, "spared");
                changed();
            }
            case CRACKED -> goesWrong(sl, near, "ruined.leaned");
            case NONE -> {
                if (time() % 4 == 0) particles(sl, ParticleTypes.CLOUD, 2, .2);
                if (time() % 15 == 0) sound(SoundEvents.FIRE_EXTINGUISH, .35f, .7f + game.lean() * .8f);
                changed();
            }
        }
    }

    /** A Characteristic a Paragon tossed in: one of the stack, the rest stays where it lies. So does any that nobody near may use. */
    private void catches(ServerLevel sl) {
        AABB inside = new AABB(worldPosition).deflate(.1, 0, .1).expandTowards(0, .1, 0);
        for (ItemEntity thing : sl.getEntitiesOfClass(ItemEntity.class, inside, one -> one.isAlive() && ForgeHooks.isCharacteristic(one.getItem()))) {
            if (ForgeHooks.temper(thing.getItem()) == null) continue;
            if (smith() != null && thing.getOwner() != null && !thing.getOwner().getUUID().equals(smith())) continue;
            if (!(thing.getOwner() instanceof ServerPlayer player) || !isNear(player)) continue;
            if (!ForgeHooks.isParagon(player)) {
                if (thing.tickCount % 40 < 5) hint(player, "temper_not_paragon");                  // now and then, for as long as it lies there
                continue;
            }
            ItemStack rest = thing.getItem().copy(), one = rest.split(1);
            if (rest.isEmpty()) thing.discard();
            else thing.setItem(rest);
            drops(one, player);
            claim(player);                                                             // it is theirs: nobody else takes it out
            return;
        }
    }

    /** The blade comes out dark and with a flaw. The Characteristic was not used. */
    @Override
    protected void giveUp(ServerLevel sl) {
        game.stop();
        game.x = game.y = lastX = lastY = 0;
        if (work() instanceof Billet billet) setBillet(billet.flawed(ForgeTuning.FLAW, time()));
        sound(SoundEvents.FIRE_EXTINGUISH, 1, .5f);
        changed();
    }
    /** As if it had been given up: only a flaw is left of it. */
    @Override protected void fails(ServerLevel sl) { giveUp(sl); }
    @Override protected boolean isPlaying() { return game.running; }
    @Override protected boolean atWork() { return game.running; }
    @Override protected boolean isEmpty() { return piece.isEmpty() && characteristic.isEmpty(); }

    @Override
    protected List<ItemStack> takeOthers() {
        List<ItemStack> all = List.of(characteristic);
        characteristic = ItemStack.EMPTY;
        game.stop();
        return all;
    }

    // ---- saved

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (!characteristic.isEmpty()) out.store("Characteristic", ItemStack.CODEC, characteristic);
        out.putInt("Water", water);
        out.putBoolean("Quenching", game.running);
        out.putInt("Age", game.age);
        out.putFloat("LeanX", game.x);
        out.putFloat("LeanY", game.y);
        out.putFloat("LastX", lastX);
        out.putFloat("LastY", lastY);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        characteristic = in.read("Characteristic", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        water = in.getIntOr("Water", 0);
        game.running = in.getBooleanOr("Quenching", false);
        game.age = in.getIntOr("Age", 0);
        game.x = in.getFloatOr("LeanX", 0);
        game.y = in.getFloatOr("LeanY", 0);
        lastX = in.getFloatOr("LastX", 0);
        lastY = in.getFloatOr("LastY", 0);
    }
}
