package net.lukario.circleofinevitability.item.revolver;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Headshot;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.ModDataComponents;
import net.lukario.circleofinevitability.item.ModItems;
import net.lukario.circleofinevitability.item.accessory.Accessories;
import net.lukario.circleofinevitability.item.accessory.Accessory;
import net.lukario.circleofinevitability.item.backpack.BackpackItem;
import net.lukario.circleofinevitability.network.CRevolverShotPacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * The revolvers: revolver_1, revolver_2, ... Right click fires (the bullet is there at once), sneak + right click or an empty
 * cylinder reloads round by round from bullets (the item tag revolver_ammo) in the inventory or the worn backpack. A reload
 * goes on by itself while the gun is in a hand; firing breaks it off and keeps the rounds already in.
 *
 * <p>By hand: right click it in the inventory to open its cylinder (CylinderMenu), or right click it with a bullet on the cursor.
 * The bullets are fired in the order of the chambers. The order reloads should follow is set there too (ReloadOrder).
 *
 * <p>Any item in the tag is a bullet, and kinds can be mixed. One that does something special implements RevolverRound.
 * <p>To add a tier: a line in TIERS, its name in lang, its item model, a recipe.
 * What it looks like is client/revolver/RevolverClient and RevolverFx.
 */
public final class RevolverItem extends Item implements Accessory {

    /**
     * @param damage      health points a bullet takes (2 = a heart)
     * @param chambers    rounds in the cylinder
     * @param cooldown    ticks between shots
     * @param range       blocks a bullet flies
     * @param roundTicks  ticks to put one round in
     */
    public record Tier(float damage, int chambers, int cooldown, double range, int roundTicks) {}

    public static final List<Tier> TIERS = List.of(
            new Tier(8f, 6, 10, 32, 8),
            new Tier(12f, 6, 8, 48, 6),
            new Tier(18f, 6, 6, 64, 4));

    /** Ticks from the start of a reload until the first round is in, and from the last round until it can fire. */
    public static final int RELOAD_OPEN_TICKS = 14, RELOAD_CLOSE_TICKS = 6;

    /** What a bullet in the head multiplies the gun's damage by (a special bullet's own effect stays as it is). */
    public static final float HEADSHOT = 1.5f;

    public static final TagKey<Item> AMMO = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "revolver_ammo"));
    public static final ResourceKey<DamageType> BULLET = ResourceKey.create(Registries.DAMAGE_TYPE,
            Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "bullet"));

    public static final List<RegistryObject<Item>> ITEMS = new ArrayList<>();

    public static void register(DeferredRegister<Item> items, Function<String, Item.Properties> properties) {
        for (int i = 0; i < TIERS.size(); i++) {
            int tier = i + 1;
            String name = "revolver_" + tier;
            ITEMS.add(items.register(name, () -> new RevolverItem(tier, properties.apply(name).stacksTo(1)
                    .rarity(tier == TIERS.size() ? Rarity.EPIC : tier == 1 ? Rarity.COMMON : Rarity.RARE))));
        }
    }

    public final int tier;

    public RevolverItem(int tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public Tier stats() {
        return TIERS.get(tier - 1);
    }

    /** Ticks each round after the first takes. */
    public static int reloadRoundTicks(int tier) {
        return TIERS.get(tier - 1).roundTicks();
    }

    public static int rounds(ItemStack gun) {
        return gun.getOrDefault(ModDataComponents.REVOLVER_ROUNDS.get(), 0);
    }

    /** The bullets in the cylinder, the next one first. */
    public static List<Item> loaded(ItemStack gun) {
        List<Item> known = gun.getOrDefault(ModDataComponents.REVOLVER_LOADED.get(), List.of()), all = new ArrayList<>();
        for (int i = 0; i < rounds(gun); i++) all.add(i < known.size() ? known.get(i) : ModItems.REVOLVER_BULLET.get());
        return all;
    }

    static void setLoaded(ItemStack gun, List<Item> rounds) {
        gun.set(ModDataComponents.REVOLVER_LOADED.get(), List.copyOf(rounds));
        gun.set(ModDataComponents.REVOLVER_ROUNDS.get(), rounds.size());
    }

    /** True if a revolver is in the hand that is not 'hand': a bullet there is its ammo, not something to throw. */
    public static boolean inOtherHand(Player player, InteractionHand hand) {
        return player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND).getItem() instanceof RevolverItem;
    }

    public static boolean reloading(ItemStack gun) {
        return gun.getOrDefault(ModDataComponents.REVOLVER_RELOADING.get(), false);
    }

    // ---- the trigger

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack gun = player.getItemInHand(hand);
        if (reloading(gun) && rounds(gun) == 0) return InteractionResult.PASS;       // its first round is not in yet: the other hand may act
        if (!(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer shooter)) return InteractionResult.CONSUME;
        if (shooter.containerMenu instanceof CylinderMenu) return InteractionResult.CONSUME;       // its cylinder is open
        boolean wantsReload = shooter.isSecondaryUseActive() && rounds(gun) < stats().chambers();
        if ((wantsReload || rounds(gun) == 0) && hasAmmo(shooter)) {
            if (!reloading(gun)) startReload(sl, shooter, gun);
        } else if (rounds(gun) == 0) {
            sound(sl, shooter, ModSounds.REVOLVER_EMPTY.get(), 0.6f);
            PacketHandler.sendToTrackingAndSelf(new CRevolverShotPacket(shooter.getId(), hand == InteractionHand.OFF_HAND, shooter.getEyePosition(), 0, false, this), shooter);
            shooter.sendOverlayMessage(Component.translatable("message.circle_of_inevitability.revolver.no_ammo"));
            shooter.getCooldowns().addCooldown(gun, stats().cooldown());
        } else if (!wantsReload) {
            fire(sl, shooter, hand, gun);
        }
        return InteractionResult.CONSUME;
    }

    private void fire(ServerLevel sl, ServerPlayer shooter, InteractionHand hand, ItemStack gun) {
        gun.remove(ModDataComponents.REVOLVER_RELOADING.get());
        List<Item> rounds = loaded(gun);
        Item round = rounds.removeFirst();
        setLoaded(gun, rounds);
        shooter.getCooldowns().addCooldown(gun, stats().cooldown());

        Vec3 from = shooter.getEyePosition(), look = shooter.getLookAngle(), far = from.add(look.scale(stats().range()));
        BlockHitResult wall = sl.clip(new ClipContext(from, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter));
        Vec3 end = wall.getLocation();
        EntityHitResult body = ProjectileUtil.getEntityHitResult(sl, shooter, from, end, new AABB(from, end).inflate(1), target -> canHit(shooter, target), 0.1f);
        if (body != null) end = body.getLocation();

        sound(sl, shooter, ModSounds.REVOLVER_FIRE.get(Math.min(tier, ModSounds.REVOLVER_FIRE.size()) - 1).get(), 1.5f);
        sl.gameEvent(shooter, GameEvent.PROJECTILE_SHOOT, from);
        PacketHandler.sendToTrackingAndSelf(new CRevolverShotPacket(shooter.getId(), hand == InteractionHand.OFF_HAND, end, tier, body != null, round), shooter);
        if (body != null) {
            Entity target = body.getEntity();
            boolean head = target instanceof LivingEntity one && Headshot.isHead(one, end);
            target.invulnerableTime = 0;                 // every bullet counts, however fast they come
            if (target.hurtServer(sl, new DamageSource(sl.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(BULLET), shooter), stats().damage() * (head ? HEADSHOT : 1f))
                    && target instanceof LivingEntity hit) {
                shooter.setLastHurtMob(hit);
                if (head) Headshot.show(shooter, sl, end);
            }
        }
        if (round instanceof RevolverRound special)
            special.landed(shooter, sl, end, body != null && body.getEntity() instanceof LivingEntity hit ? hit : null);
        if (body != null || wall.getType() != HitResult.Type.MISS)
            sl.playSound(null, end.x, end.y, end.z, ModSounds.REVOLVER_HIT.get(), SoundSource.PLAYERS, 0.8f, 1f);
    }

    /** Anything solid that is not a friend, not what they ride, and that they may hurt. */
    private static boolean canHit(ServerPlayer shooter, Entity target) {
        if (!target.isPickable() || target.isSpectator() || target.isPassengerOfSameVehicle(shooter)) return false;
        if (target instanceof Player other && !shooter.canHarmPlayer(other)) return false;
        return !(target instanceof LivingEntity living) || !Spells.isFriend(shooter, living);
    }

    // ---- reloading

    public static boolean isAmmo(ItemStack stack) {
        return stack.is(AMMO);
    }

    private static boolean hasAmmo(Player player) {
        return player.hasInfiniteMaterials() || player.getInventory().contains(RevolverItem::isAmmo) || BackpackItem.wornHas(player, RevolverItem::isAmmo);
    }

    /** Uses up one bullet of this kind: off hand, inventory, worn backpack. In creative nothing is used up. */
    private static boolean takeAmmo(Player player, Item kind) {
        if (player.hasInfiniteMaterials()) return true;
        Inventory inventory = player.getInventory();
        if (inventory.getItem(Inventory.SLOT_OFFHAND).is(kind)) return !inventory.removeItem(Inventory.SLOT_OFFHAND, 1).isEmpty();
        for (int i = 0; i < inventory.getContainerSize(); i++) if (inventory.getItem(i).is(kind)) return !inventory.removeItem(i, 1).isEmpty();
        return !BackpackItem.takeOneFromWorn(player, stack -> stack.is(kind)).isEmpty();
    }

    /** Puts the next round in where the preferred order wants it (ReloadOrder). False: there is none left, or no room. */
    private static boolean loadNext(Player player, ItemStack gun) {
        List<Item> rounds = new ArrayList<>();
        boolean loaded = false;
        for (ReloadOrder.Round round : ReloadOrder.plan(ReloadOrder.of(gun), loaded(gun), ReloadOrder.carried(player), player.hasInfiniteMaterials())) {
            if (round == null || round.fresh() && (loaded || !takeAmmo(player, round.kind()))) continue;
            loaded |= round.fresh();
            rounds.add(round.kind());
        }
        if (loaded) setLoaded(gun, rounds);
        return loaded;
    }

    // ---- loading it by hand

    /** Opens the cylinder of the revolver in this inventory slot, or on the belt (CylinderMenu.ON_BELT). Nothing happens if there is none. */
    public static void openCylinder(ServerPlayer player, int slot) {
        Inventory inventory = player.getInventory();
        if (slot != CylinderMenu.ON_BELT && (slot < 0 || slot >= inventory.getContainerSize())) return;
        Supplier<ItemStack> there = () -> slot == CylinderMenu.ON_BELT ? Accessories.worn(player, Accessories.BELT) : inventory.getItem(slot);
        ItemStack gun = there.get();
        if (!(gun.getItem() instanceof RevolverItem item)) return;
        gun.remove(ModDataComponents.REVOLVER_RELOADING.get());
        gun.remove(ModDataComponents.REVOLVER_NEXT_ROUND.get());
        player.doCloseContainer();      // what is on the cursor goes back into the inventory
        player.openMenu(new SimpleMenuProvider((id, own, p) -> new CylinderMenu(id, own, item.tier, slot, gun, there), gun.getHoverName()));
        sound(player.level(), player, ModSounds.REVOLVER_RELOAD_OPEN.get(), 0.7f);
    }

    /** On the belt: the accessory key and a right click on its slot open the cylinder. */
    @Override
    public boolean hasUse() {
        return true;
    }

    @Override
    public void use(ServerPlayer player, ItemStack gun) {
        openCylinder(player, CylinderMenu.ON_BELT);
    }

    /** Hung on the belt during a reload: it stays as far loaded as it is. */
    @Override
    public void onEquipped(ServerPlayer player, ItemStack gun) {
        gun.remove(ModDataComponents.REVOLVER_RELOADING.get());
        gun.remove(ModDataComponents.REVOLVER_NEXT_ROUND.get());
    }

    /** Right clicked with a bullet on the cursor: that one goes in behind the others. */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack gun, ItemStack held, Slot slot, ClickAction click, Player player, SlotAccess cursor) {
        if (click != ClickAction.SECONDARY || !isAmmo(held) || !slot.allowModification(player)) return false;
        if (rounds(gun) >= stats().chambers()) return true;
        List<Item> rounds = loaded(gun);
        rounds.add(held.getItem());
        setLoaded(gun, rounds);
        held.shrink(1);
        slot.setChanged();
        player.level().playSound(player, player.getX(), player.getEyeY(), player.getZ(), ModSounds.REVOLVER_RELOAD_ROUND.get(), SoundSource.PLAYERS, 0.7f, 1f);
        return true;
    }

    private void startReload(ServerLevel sl, ServerPlayer player, ItemStack gun) {
        gun.set(ModDataComponents.REVOLVER_RELOADING.get(), true);
        gun.set(ModDataComponents.REVOLVER_NEXT_ROUND.get(), sl.getGameTime() + RELOAD_OPEN_TICKS);
        sound(sl, player, ModSounds.REVOLVER_RELOAD_OPEN.get(), 0.7f);
    }

    @Override
    public void inventoryTick(ItemStack gun, ServerLevel sl, Entity owner, EquipmentSlot slot) {
        if (!reloading(gun)) return;
        if (!(owner instanceof ServerPlayer player) || slot != EquipmentSlot.MAINHAND && slot != EquipmentSlot.OFFHAND) {
            gun.remove(ModDataComponents.REVOLVER_RELOADING.get());                  // put away: it stays as far loaded as it is
            return;
        }
        if (sl.getGameTime() < gun.getOrDefault(ModDataComponents.REVOLVER_NEXT_ROUND.get(), 0L)) return;
        boolean loaded = rounds(gun) < stats().chambers() && loadNext(player, gun);
        if (loaded) sound(sl, player, ModSounds.REVOLVER_RELOAD_ROUND.get(), 0.7f);
        if (loaded && rounds(gun) < stats().chambers() && hasAmmo(player)) {
            gun.set(ModDataComponents.REVOLVER_NEXT_ROUND.get(), sl.getGameTime() + stats().roundTicks());
            return;
        }
        gun.remove(ModDataComponents.REVOLVER_RELOADING.get());
        gun.remove(ModDataComponents.REVOLVER_NEXT_ROUND.get());
        player.getCooldowns().addCooldown(gun, RELOAD_CLOSE_TICKS);
        sound(sl, player, ModSounds.REVOLVER_RELOAD_CLOSE.get(), 0.7f);
        sound(sl, player, ModSounds.REVOLVER_SPIN.get(), 0.6f);
    }

    static void sound(ServerLevel sl, Player at, SoundEvent sound, float volume) {
        sl.playSound(null, at.getX(), at.getEyeY(), at.getZ(), sound, SoundSource.PLAYERS, volume, 1f);
    }

    // ---- the item: the bar under it shows the rounds left

    @Override
    public boolean isBarVisible(ItemStack gun) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack gun) {
        return Math.clamp(Math.round(13f * rounds(gun) / stats().chambers()), 0, 13);
    }

    @Override
    public int getBarColor(ItemStack gun) {
        return 0xE3B341;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack now, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(before, now);
    }

    @Override
    public void appendHoverText(ItemStack gun, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        builder.accept(Component.translatable("tooltip.circle_of_inevitability.revolver.rounds", rounds(gun), stats().chambers()).withStyle(net.minecraft.ChatFormatting.GOLD));
        List<Item> rounds = loaded(gun);
        for (int i = 0, run; i < rounds.size(); i += run) {               // "2 x Implosion Bullet", in the order they will be fired
            run = 1;
            while (i + run < rounds.size() && rounds.get(i + run) == rounds.get(i)) run++;
            builder.accept(Component.literal("  " + run + " x ").append(Component.translatable(rounds.get(i).getDescriptionId())).withStyle(net.minecraft.ChatFormatting.GRAY));
        }
        builder.accept(Component.translatable("tooltip.circle_of_inevitability.revolver.stats", (int) stats().damage(), (int) stats().range()).withStyle(net.minecraft.ChatFormatting.GRAY));
        builder.accept(Component.translatable("tooltip.circle_of_inevitability.revolver.headshot", String.valueOf(HEADSHOT)).withStyle(net.minecraft.ChatFormatting.GRAY));
        if (ReloadOrder.isSet(gun)) builder.accept(Component.translatable("tooltip.circle_of_inevitability.revolver.order").withStyle(net.minecraft.ChatFormatting.GRAY));
        builder.accept(Component.translatable("tooltip.circle_of_inevitability.revolver.use").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        builder.accept(Component.translatable("tooltip.circle_of_inevitability.revolver.load").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        builder.accept(Component.translatable("tooltip.circle_of_inevitability.revolver.belt", Component.keybind("key.circle_of_inevitability.belt")).withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
    }
}
