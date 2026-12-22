package weird.modid.item;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.ZombifiedPiglin;
import net.minecraft.world.entity.player.Player;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import weird.modid.WandConfig;
import weird.modid.polymer.WeirdPolymerItem;

/**
 * Magic cure wand that sprays glowing blue dust and turns Zombified Piglins back into pigs.
 */
public class UnzombifingWandItem extends Item implements WeirdPolymerItem {
	public UnzombifingWandItem(Properties properties) {
		super(properties);
	}

	@Override
	public Item getPolymerItem(ItemStack itemStack, PacketContext context) {
		return Items.STICK;
	}

	@Override
	public boolean isFoil(ItemStack stack) {
		return true;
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
				Component.translatable("item.weird-mod.unzombifing_wand.tooltip").withStyle(ChatFormatting.AQUA)
		);
	}

	@Override
	public InteractionResult interactLivingEntity(
			ItemStack stack,
			Player player,
			LivingEntity entity,
			InteractionHand hand
	) {
		if (!(entity instanceof ZombifiedPiglin piglin)) {
			return InteractionResult.PASS;
		}
		if (player.getCooldowns().isOnCooldown(stack)) {
			return InteractionResult.PASS;
		}
		if (player.level().isClientSide()) {
			return InteractionResult.SUCCESS;
		}

		ServerLevel serverLevel = (ServerLevel) player.level();
		triggerSpray(serverLevel, player, stack);
		BlueDustSprayManager.cureZombifiedPiglin(serverLevel, piglin);
		return InteractionResult.SUCCESS;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.getCooldowns().isOnCooldown(stack)) {
			return InteractionResult.PASS;
		}
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}

		triggerSpray((ServerLevel) level, player, stack);
		return InteractionResult.SUCCESS;
	}

	private static void triggerSpray(ServerLevel level, Player player, ItemStack stack) {
		Vec3 look = player.getLookAngle();
		Vec3 origin = player.getEyePosition().add(look.scale(0.9)).add(0.0, -0.2, 0.0);

		level.playSound(
				null,
				player.getX(),
				player.getY(),
				player.getZ(),
				SoundEvents.BREEZE_SHOOT,
				SoundSource.PLAYERS,
				0.55F,
				1.45F
		);
		level.playSound(
				null,
				player.getX(),
				player.getY(),
				player.getZ(),
				SoundEvents.AMETHYST_BLOCK_CHIME,
				SoundSource.PLAYERS,
				0.7F,
				1.5F
		);

		BlueDustSprayManager.spawnSpray(
				level,
				player,
				origin,
				look,
				WandConfig.getDustRange(),
				WandConfig.getDustWidth()
		);

		int cooldown = WandConfig.getDustCooldown();
		if (cooldown > 0) {
			player.getCooldowns().addCooldown(stack, cooldown);
		}
	}
}
