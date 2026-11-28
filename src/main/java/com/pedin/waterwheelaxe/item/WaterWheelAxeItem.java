package com.pedin.waterwheelaxe.item;

import com.pedin.waterwheelaxe.ability.WaterWheelStateManager;
import com.pedin.waterwheelaxe.client.ClientChargeStateStore;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

public class WaterWheelAxeItem extends AxeItem {
    public WaterWheelAxeItem(ResourceKey<Item> itemKey) {
        super(ToolMaterial.NETHERITE, 5.0F, -3.0F, buildProperties(itemKey));
    }

    private static Item.Properties buildProperties(ResourceKey<Item> itemKey) {
        return new Item.Properties()
                .setId(itemKey)
                .stacksTo(1)
                .rarity(Rarity.EPIC)
                .fireResistant()
                .component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
                .delayedComponent(DataComponents.ENCHANTMENTS, WaterWheelAxeItem::buildAllAxeEnchantments);
    }

    public static ItemEnchantments buildAllAxeEnchantments(HolderLookup.Provider registries) {
        HolderLookup.RegistryLookup<Enchantment> lookup = registries.lookupOrThrow(Registries.ENCHANTMENT);
        ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        addEnchant(lookup, mutable, Enchantments.SHARPNESS, 5);
        addEnchant(lookup, mutable, Enchantments.SMITE, 5);
        addEnchant(lookup, mutable, Enchantments.BANE_OF_ARTHROPODS, 5);
        addEnchant(lookup, mutable, Enchantments.EFFICIENCY, 5);
        addEnchant(lookup, mutable, Enchantments.FORTUNE, 3);
        addEnchant(lookup, mutable, Enchantments.SILK_TOUCH, 1);
        addEnchant(lookup, mutable, Enchantments.UNBREAKING, 3);
        addEnchant(lookup, mutable, Enchantments.MENDING, 1);
        return mutable.toImmutable();
    }

    private static void addEnchant(
            HolderLookup.RegistryLookup<Enchantment> lookup,
            ItemEnchantments.Mutable mutable,
            ResourceKey<Enchantment> key,
            int level
    ) {
        lookup.get(key).ifPresent(holder -> mutable.set(holder, level));
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.NONE;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player != null) {
            if (!context.getLevel().isClientSide() && player instanceof ServerPlayer serverPlayer) {
                if (WaterWheelStateManager.isReadyToThrow(serverPlayer)) {
                    WaterWheelStateManager.consumeReadyThrow(serverPlayer, context.getHand());
                    return InteractionResult.SUCCESS;
                }
                if (WaterWheelStateManager.isSlamActive(serverPlayer)) {
                    return InteractionResult.CONSUME;
                }
                if (WaterWheelStateManager.tryTriggerDoubleClickSlam(serverPlayer, context.getHand())) {
                    return InteractionResult.CONSUME;
                }
                InteractionResult superRes = super.useOn(context);
                if (superRes.consumesAction()) {
                    WaterWheelStateManager.recordQuickUseOnTap(serverPlayer);
                }
                return superRes;
            } else if (context.getLevel().isClientSide()) {
                if (ClientChargeStateStore.isReady(player.getUUID())) {
                    return InteractionResult.SUCCESS;
                }
                if (ClientChargeStateStore.isSlamActive(player.getUUID())) {
                    return InteractionResult.CONSUME;
                }
                if (ClientChargeStateStore.consumeLocalDoubleClickForSlam(player.getUUID())) {
                    return InteractionResult.CONSUME;
                }
                InteractionResult superRes = super.useOn(context);
                if (superRes.consumesAction()) {
                    ClientChargeStateStore.recordLocalQuickTap();
                }
                return superRes;
            }
        }
        return super.useOn(context);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            if (WaterWheelStateManager.isReadyToThrow(serverPlayer)) {
                WaterWheelStateManager.consumeReadyThrow(serverPlayer, hand);
                return InteractionResult.SUCCESS;
            }
            if (WaterWheelStateManager.isSlamActive(serverPlayer)) {
                return InteractionResult.CONSUME;
            }
            if (WaterWheelStateManager.tryTriggerDoubleClickSlam(serverPlayer, hand)) {
                return InteractionResult.CONSUME;
            }
            WaterWheelStateManager.startCharging(serverPlayer, hand);
            player.startUsingItem(hand);
            return InteractionResult.CONSUME;
        }
        if (ClientChargeStateStore.isReady(player.getUUID())) {
            return InteractionResult.SUCCESS;
        }
        if (ClientChargeStateStore.isSlamActive(player.getUUID())) {
            return InteractionResult.CONSUME;
        }
        if (ClientChargeStateStore.consumeLocalDoubleClickForSlam(player.getUUID())) {
            return InteractionResult.CONSUME;
        }
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingUseDuration) {
        if (!level.isClientSide() && entity instanceof ServerPlayer serverPlayer) {
            WaterWheelStateManager.tickChargingUse(serverPlayer);
        }
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (!level.isClientSide() && entity instanceof ServerPlayer serverPlayer) {
            WaterWheelStateManager.onReleaseUse(serverPlayer);
        } else if (level.isClientSide() && entity instanceof Player player && player.isLocalPlayer()) {
            int usedTicks = this.getUseDuration(stack, entity) - timeLeft;
            if (usedTicks <= WaterWheelStateManager.QUICK_TAP_MAX_CHARGE_TICKS) {
                ClientChargeStateStore.recordLocalQuickTap();
            }
        }
        return false;
    }

    @Override
    public Component getName(ItemStack stack) {
        return super.getName(stack).copy().withStyle(ChatFormatting.AQUA);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(
            ItemStack stack,
            Item.TooltipContext context,
            TooltipDisplay tooltipDisplay,
            Consumer<Component> tooltipAdder,
            TooltipFlag flag
    ) {
        super.appendHoverText(stack, context, tooltipDisplay, tooltipAdder, flag);
        tooltipAdder.accept(Component.literal("Double Right-Click (5s CD): Ground-Chop Shockwave").withStyle(ChatFormatting.GOLD));
        tooltipAdder.accept(Component.literal("Hold Right-Click (10s): Water Wheel Shield & Charge").withStyle(ChatFormatting.BLUE));
        tooltipAdder.accept(Component.literal("Click Right-Click at 100%: Throw Vertical Water Wheel").withStyle(ChatFormatting.AQUA));
    }
}
