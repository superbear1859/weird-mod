package weird.modid.mixin;

import java.util.function.Consumer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import weird.modid.item.InvisibleArmorHelper;

/**
 * Lets players right-click Glass-Cloaked armor in any inventory slot to toggle visibility
 * and shows the current visibility state in tooltips.
 */
@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
	@Inject(method = "overrideOtherStackedOnMe", at = @At("HEAD"), cancellable = true)
	private void weirdMod$toggleGlassCloak(
			ItemStack other,
			Slot slot,
			ClickAction action,
			Player player,
			SlotAccess access,
			CallbackInfoReturnable<Boolean> cir
	) {
		ItemStack self = (ItemStack) (Object) this;
		if (action == ClickAction.SECONDARY
				&& other.isEmpty()
				&& slot != null
				&& !(slot instanceof ResultSlot)
				&& slot.mayPlace(self)
				&& InvisibleArmorHelper.hasGlassCloak(self)) {
			boolean nowHidden = InvisibleArmorHelper.toggleArmorHidden(self);
			slot.setChanged();
			if (player.level() instanceof ServerLevel serverLevel) {
				serverLevel.playSound(
						null,
						player.getX(),
						player.getY(),
						player.getZ(),
						SoundEvents.AMETHYST_BLOCK_CHIME,
						SoundSource.PLAYERS,
						0.85F,
						nowHidden ? 1.45F : 0.85F
				);
				if (player instanceof ServerPlayer serverPlayer) {
					boolean gauntlet = InvisibleArmorHelper.isParticleCloakableGauntlet(self);
					serverPlayer.sendOverlayMessage(
							Component.literal(
									gauntlet
											? (nowHidden ? "Glass Cloak: Gauntlet Particles HIDDEN" : "Glass Cloak: Gauntlet Particles VISIBLE")
											: (nowHidden ? "Glass Cloak: Armor INVISIBLE" : "Glass Cloak: Armor VISIBLE")
							).withStyle(nowHidden ? ChatFormatting.AQUA : ChatFormatting.GREEN, ChatFormatting.BOLD)
					);
					serverPlayer.containerMenu.sendAllDataToRemote();
				}
			} else {
				player.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.85F, nowHidden ? 1.45F : 0.85F);
			}
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "addDetailsToTooltip", at = @At("TAIL"))
	private void weirdMod$addGlassCloakTooltip(
			Item.TooltipContext context,
			TooltipDisplay tooltipDisplay,
			Player player,
			TooltipFlag flag,
			Consumer<Component> tooltipAdder,
			CallbackInfo ci
	) {
		ItemStack self = (ItemStack) (Object) this;
		if (!InvisibleArmorHelper.hasGlassCloak(self)) {
			return;
		}
		boolean gauntlet = InvisibleArmorHelper.isParticleCloakableGauntlet(self);
		if (InvisibleArmorHelper.isArmorHidden(self)) {
			tooltipAdder.accept(
					Component.translatable(
							gauntlet
									? "tooltip.weird-mod.glass_particles.hidden"
									: "tooltip.weird-mod.invisible_armor.hidden"
					).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
			);
			tooltipAdder.accept(
					Component.translatable(
							gauntlet
									? "tooltip.weird-mod.glass_particles.hint_show"
									: "tooltip.weird-mod.invisible_armor.hint_show"
					).withStyle(ChatFormatting.GRAY)
			);
		} else {
			tooltipAdder.accept(
					Component.translatable(
							gauntlet
									? "tooltip.weird-mod.glass_particles.visible"
									: "tooltip.weird-mod.invisible_armor.visible"
					).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)
			);
			tooltipAdder.accept(
					Component.translatable(
							gauntlet
									? "tooltip.weird-mod.glass_particles.hint_hide"
									: "tooltip.weird-mod.invisible_armor.hint_hide"
					).withStyle(ChatFormatting.GRAY)
			);
		}
	}
}
