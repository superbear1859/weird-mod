package weird.modid.item;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import weird.modid.WandConfig;
import weird.modid.polymer.WeirdPolymerItem;

/**
 * Craftable blue-and-orange foam dart ammunition for the Nerf Gun:
 * right-click to load +1 dart into a Nerf Gun (sneak + right-click to load +10).
 */
public class NerfDartItem extends Item implements WeirdPolymerItem {
	public NerfDartItem(Properties properties) {
		super(properties);
	}

	@Override
	public Item getPolymerItem(ItemStack itemStack, PacketContext context) {
		return Items.ARROW;
	}

	@Override
	public void appendHoverText(
			ItemStack stack,
			TooltipContext context,
			TooltipDisplay tooltipDisplay,
			Consumer<Component> tooltipAdder,
			TooltipFlag flag
	) {
		tooltipAdder.accept(
				Component.translatable("item.weird-mod.nerf_dart.tooltip").withStyle(ChatFormatting.GOLD)
		);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack dartStack = player.getItemInHand(hand);
		ItemStack gunStack = findTargetNerfGun(player);
		if (gunStack.isEmpty()) {
			if (level instanceof ServerLevel) {
				playFailSound(level, player);
				player.sendOverlayMessage(
						Component.literal("Carry a Nerf Gun to load Foam Darts!")
								.withStyle(ChatFormatting.GOLD)
				);
			}
			return InteractionResult.FAIL;
		}

		int current = NerfGunItem.getLoadedAmmo(gunStack);
		int maxAmmo = WandConfig.getNerfAmmoMax();
		if (maxAmmo > 0 && current >= maxAmmo) {
			if (level instanceof ServerLevel) {
				playFailSound(level, player);
				player.sendOverlayMessage(
						Component.literal("Nerf Gun is full! (" + current + "/" + maxAmmo + ")")
								.withStyle(ChatFormatting.GOLD)
				);
			}
			return InteractionResult.FAIL;
		}

		if (level instanceof ServerLevel) {
			int desired = player.isShiftKeyDown() ? 10 : 1;
			int loaded = NerfGunItem.loadDartsIntoGun(gunStack, dartStack, desired, player.hasInfiniteMaterials());
			if (loaded <= 0) {
				return InteractionResult.FAIL;
			}
			player.getInventory().setChanged();
			if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
				serverPlayer.inventoryMenu.broadcastChanges();
			}
			int nextAmmo = NerfGunItem.getLoadedAmmo(gunStack);
			NerfGunItem.playReloadSounds(level, player);
			player.sendOverlayMessage(
					Component.literal("Loaded +" + loaded + "! Nerf Gun: " + nextAmmo + (nextAmmo == 1 ? " dart" : " darts"))
							.withStyle(ChatFormatting.GREEN)
			);
		}
		return InteractionResult.SUCCESS;
	}

	private static ItemStack findTargetNerfGun(Player player) {
		int maxAmmo = WandConfig.getNerfAmmoMax();
		ItemStack fallback = ItemStack.EMPTY;

		ItemStack offhand = player.getOffhandItem();
		if (offhand.is(ModItems.NERF_GUN)) {
			if (maxAmmo <= 0 || NerfGunItem.getLoadedAmmo(offhand) < maxAmmo) {
				return offhand;
			}
			fallback = offhand;
		}

		Inventory inv = player.getInventory();
		int size = inv.getContainerSize();
		for (int i = 0; i < size; i++) {
			ItemStack candidate = inv.getItem(i);
			if (candidate.is(ModItems.NERF_GUN)) {
				if (maxAmmo <= 0 || NerfGunItem.getLoadedAmmo(candidate) < maxAmmo) {
					return candidate;
				}
				if (fallback.isEmpty()) {
					fallback = candidate;
				}
			}
		}
		return fallback;
	}

	private static void playFailSound(Level level, Player player) {
		level.playSound(
				null,
				player.getX(),
				player.getY(),
				player.getZ(),
				SoundEvents.DISPENSER_FAIL,
				SoundSource.PLAYERS,
				0.8F,
				1.35F
		);
	}
}
