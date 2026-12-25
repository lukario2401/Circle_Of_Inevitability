package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobFriends;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.ModDataComponents;
import net.lukario.circleofinevitability.item.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * An egg: a creature that has not been born yet, and remembers what it was (Unborn). Used on the ground it hatches, whole and as it was: as a
 * child for a Chaos Primogenitor who can have one, as a friend for anybody else. It can be given away.
 */
public class PrimogenitorEggItem extends Item {

    /** What an egg does not remember: where it was, who rode it, that it was hurt, and who it belonged to. */
    private static final List<String> FORGOTTEN = List.of("UUID", "Pos", "Motion", "Passengers", "leash", "Health", "HurtTime", "DeathTime", "Fire", "Owner", "AngryAt", "angry_at", "anger_end_time");

    public PrimogenitorEggItem(Properties properties) {
        super(properties);
    }

    /** The egg of this creature. It still stands there: whoever calls this takes it away. Null for what cannot be saved. */
    static @Nullable ItemStack of(Mob one) {
        if (!one.getType().canSerialize()) return null;
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, one.registryAccess());
        one.saveWithoutId(out);
        CompoundTag tag = out.buildResult();
        FORGOTTEN.forEach(tag::remove);
        tag.putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(one.getType()).toString());
        ItemStack egg = new ItemStack(ModItems.PRIMOGENITOR_EGG.get());
        egg.set(ModDataComponents.PRIMOGENITOR_EGG.get(), CustomData.of(tag));
        return egg;
    }

    private static @Nullable EntityType<?> typeIn(ItemStack egg) {
        CustomData data = egg.get(ModDataComponents.PRIMOGENITOR_EGG.get());
        Identifier id = data == null ? null : Identifier.tryParse(data.copyTag().getStringOr("id", ""));
        return id == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getPlayer() instanceof Player player) || typeIn(context.getItemInHand()) == null) return InteractionResult.PASS;
        if (!(context.getLevel() instanceof ServerLevel sl)) return InteractionResult.SUCCESS;
        Vec3 feet = Vec3.atBottomCenterOf(context.getClickedPos().relative(context.getClickedFace()));
        if (hatch(player, context.getItemInHand(), sl, feet) == null) return InteractionResult.FAIL;
        context.getItemInHand().consume(1, player);
        return InteractionResult.SUCCESS;
    }

    /** What is in it stands there and is theirs. Null, and said why, when that cannot be: the egg waits. */
    static @Nullable Mob hatch(Player player, ItemStack egg, ServerLevel sl, Vec3 feet) {
        boolean child = PrimogenitorChildren.room(player) > 0;
        if (child && PrimogenitorChildren.taken(player) >= PrimogenitorChildren.room(player)) return cannot(player, "You have no room for another child.");
        EntityType<?> type = typeIn(egg);
        if (type == null || !(type.create(sl, EntitySpawnReason.SPAWN_ITEM_USE) instanceof Mob one)) return cannot(player, "Nothing is in it.");
        CompoundTag tag = egg.get(ModDataComponents.PRIMOGENITOR_EGG.get()).copyTag();
        tag.remove("id");
        one.load(TagValueInput.create(ProblemReporter.DISCARDING, sl.registryAccess(), tag));
        one.setUUID(UUID.randomUUID());
        one.snapTo(feet.x, feet.y, feet.z, player.getYRot() + 180, 0);
        one.setYHeadRot(player.getYRot() + 180);
        one.setHealth(one.getMaxHealth());
        one.setPersistenceRequired();
        if (!sl.noCollision(one)) return cannot(player, "It has no room there.");
        if (!sl.addFreshEntity(one)) return cannot(player, "It does not hatch here.");
        if (!(child ? PrimogenitorChildren.adopt(player, one, sl) : befriend(one, player))) {
            one.discard();
            return cannot(player, "It would have nobody: you have too many friends at your side already.");
        }
        PrimogenitorFx.born(one, sl, feet);
        return one;
    }

    private static boolean befriend(Mob one, Player player) {
        if (!(one instanceof TamableAnimal pet)) return MobFriends.befriend(one, player);
        pet.tame(player);
        return true;
    }

    private static @Nullable Mob cannot(LivingEntity player, String why) {
        if (player instanceof ServerPlayer) Spells.tell(player, Component.literal(why));
        return null;
    }

    @Override
    public Component getName(ItemStack stack) {
        EntityType<?> type = typeIn(stack);
        return type == null ? super.getName(stack) : Component.translatable("item.circle_of_inevitability.primogenitor_egg.of", type.getDescription());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, builder, flag);
        if (typeIn(stack) != null) builder.accept(Component.translatable("tooltip.circle_of_inevitability.primogenitor_egg.use").withStyle(ChatFormatting.GRAY));
    }
}
