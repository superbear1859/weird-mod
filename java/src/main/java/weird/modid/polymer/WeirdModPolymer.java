package weird.modid.polymer;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import eu.pb4.polymer.core.api.item.PolymerCreativeModeTabUtils;
import eu.pb4.polymer.core.api.item.PolymerItem;
import eu.pb4.polymer.core.api.item.PolymerItemUtils;
import eu.pb4.polymer.core.impl.ui.CreativeTabUi;
import eu.pb4.polymer.networking.api.server.PolymerServerNetworking;
import eu.pb4.polymer.resourcepack.api.PolymerResourcePackUtils;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.ByteTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;

import weird.modid.WeirdMod;
import weird.modid.item.InvisibleArmorHelper;
import weird.modid.item.ModItems;
import weird.modid.mixin.ServerCommonPacketListenerImplAccessor;

/**
 * Coordinates Polymer server-side compatibility so 100% vanilla Minecraft 26.4.1 clients can join
 * dedicated servers while local singleplayer sessions keep native modded rendering and controls.
 */
public final class WeirdModPolymer {
	public static final Identifier CLIENT_SYNC_METADATA = WeirdMod.id("client_present");
	public static final ResourceKey<EquipmentAsset> INVISIBLE_ARMOR_ASSET =
			ResourceKey.create(EquipmentAssets.ROOT_ID, WeirdMod.id("invisible"));
	public static final ResourceKey<EquipmentAsset> JETPACK_ARMOR_ASSET =
			ResourceKey.create(EquipmentAssets.ROOT_ID, WeirdMod.id("jetpack"));

	/**
	 * Silent, particle-free long-hold consumable component attached to Polymer client stacks for
	 * Nerf Gun rapid-fire so vanilla clients keep sending continuous hold-use state.
	 */
	public static final Consumable HOLD_NONE_CONSUMABLE = Consumable.builder()
			.consumeSeconds(3600.0F)
			.animation(ItemUseAnimation.NONE)
			.noSound()
			.hasConsumeParticles(false)
			.build();

	/**
	 * Silent, particle-free bow-pose hold consumable attached to Polymer client stacks for
	 * Warden Gloves and Blaze Gauntlets so vanilla clients charge smoothly on hold right-click.
	 */
	public static final Consumable HOLD_BOW_CONSUMABLE = Consumable.builder()
			.consumeSeconds(3600.0F)
			.animation(ItemUseAnimation.BOW)
			.noSound()
			.hasConsumeParticles(false)
			.build();

	private static final java.util.Set<String> CLOAKED_BADGE_ITEM_PATHS = java.util.Set.of(
			"leather_helmet", "leather_chestplate", "leather_leggings", "leather_boots",
			"chainmail_helmet", "chainmail_chestplate", "chainmail_leggings", "chainmail_boots",
			"iron_helmet", "iron_chestplate", "iron_leggings", "iron_boots",
			"golden_helmet", "golden_chestplate", "golden_leggings", "golden_boots",
			"diamond_helmet", "diamond_chestplate", "diamond_leggings", "diamond_boots",
			"netherite_helmet", "netherite_chestplate", "netherite_leggings", "netherite_boots",
			"copper_helmet", "copper_chestplate", "copper_leggings", "copper_boots",
			"turtle_helmet", "elytra",
			"weird_helmet", "weird_chestplate", "weird_leggings", "weird_boots",
			"jetpack", "warden_gloves", "blaze_gauntlets"
	);

	private static boolean registered;
	private static CreativeModeTab weirdModTab;

	private WeirdModPolymer() {
	}

	/**
	 * Returns true only for an integrated singleplayer client in the same JVM, where raw modded
	 * registries and custom client renderers are guaranteed to match identically.
	 */
	public static boolean isSingleplayer(PacketContext context) {
		if (context == null) {
			return false;
		}
		Connection connection = context.get(PacketContext.CONNECTION);
		return connection != null && connection.isMemoryConnection();
	}

	public static boolean isSingleplayer(ServerGamePacketListenerImpl connection) {
		if (connection == null) {
			return false;
		}
		Connection net = ((ServerCommonPacketListenerImplAccessor) connection).weirdMod$getConnection();
		return net != null && net.isMemoryConnection();
	}

	public static boolean isSingleplayer(ServerPlayer player) {
		return player != null && isSingleplayer(player.connection);
	}

	/**
	 * Returns true if the player has Weird Mod installed on their client (either singleplayer or
	 * a modded multiplayer client that advertised {@link #CLIENT_SYNC_METADATA}).
	 */
	public static boolean hasModdedClient(ServerPlayer player) {
		if (player == null || player.connection == null) {
			return false;
		}
		if (isSingleplayer(player)) {
			return true;
		}
		ByteTag tag = PolymerServerNetworking.getMetadata(
				player.connection,
				CLIENT_SYNC_METADATA,
				ByteTag.TYPE
		);
		return tag != null && tag.byteValue() != 0;
	}

	/**
	 * Registers Polymer resource pack assets, packet-level Glass Cloak invisible armor overrides,
	 * and a server-side Polymer Creative tab accessible via {@code /polymer creative}.
	 */
	public static void register() {
		if (registered) {
			return;
		}
		registered = true;

		ensureDedicatedServerAutoHostConfig();

		if (!PolymerResourcePackUtils.addModAssets(WeirdMod.MOD_ID)) {
			WeirdMod.LOGGER.warn("Failed to register Weird Mod assets with Polymer resource pack builder!");
		}

		// Ensure Glass-Cloaked vanilla armor pieces (diamond, netherite, etc.) also flow through Polymer
		// for both ItemStack and ItemStackTemplate so vanilla clients receive invisible worn armor,
		// square GUI indicator badges, and Glass Cloak lore tooltips.
		PolymerItemUtils.CONTEXT_ITEM_CHECK.register((itemInstance, context) ->
				!isSingleplayer(context) && InvisibleArmorHelper.hasGlassCloak(itemInstance)
		);

		PolymerItemUtils.ITEM_MODIFICATION_EVENT.register((original, client, context) -> {
			if (isSingleplayer(context) || original.isEmpty() || client.isEmpty()) {
				return client;
			}
			if (InvisibleArmorHelper.hasGlassCloak(original)) {
				boolean hidden = InvisibleArmorHelper.isArmorHidden(original);
				if (hidden && !InvisibleArmorHelper.isParticleCloakableGauntlet(original)) {
					Equippable equippable = client.get(DataComponents.EQUIPPABLE);
					if (equippable != null) {
						client.set(DataComponents.EQUIPPABLE, withAsset(equippable, INVISIBLE_ARMOR_ASSET));
					}
				}
				String itemPath = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(original.getItem()).getPath();
				if (CLOAKED_BADGE_ITEM_PATHS.contains(itemPath)) {
					client.set(
							DataComponents.ITEM_MODEL,
							WeirdMod.id("cloaked/" + itemPath + (hidden ? "_hidden" : "_visible"))
					);
				}
				if (!(original.getItem() instanceof PolymerItem)) {
					ItemLore existing = client.getOrDefault(DataComponents.LORE, ItemLore.EMPTY);
					List<Component> lines = new ArrayList<>(existing.lines());
					lines.add(
							Component.translatable(
									hidden
											? "tooltip.weird-mod.invisible_armor.hidden"
											: "tooltip.weird-mod.invisible_armor.visible"
							).withStyle(style -> style.withItalic(false).withBold(true).withColor(
									hidden ? ChatFormatting.AQUA : ChatFormatting.GREEN
							))
					);
					lines.add(
							Component.translatable(
									hidden
											? "tooltip.weird-mod.invisible_armor.hint_show"
											: "tooltip.weird-mod.invisible_armor.hint_hide"
							).withStyle(style -> style.withItalic(false).withColor(ChatFormatting.GRAY))
					);
					client.set(DataComponents.LORE, new ItemLore(lines));
				}
			}
			return client;
		});

		CreativeModeTab weirdTab = PolymerCreativeModeTabUtils.builder()
				.title(Component.translatable("itemGroup.weird-mod.weird_mod"))
				.icon(() -> new ItemStack(ModItems.PIG_ZOMBIFIER_WAND))
				.displayItems((params, output) -> {
					output.accept(ModItems.PIG_ZOMBIFIER_WAND);
					output.accept(ModItems.UNZOMBIFING_WAND);
					output.accept(ModItems.SUN_MOON_WAND);
					output.accept(ModItems.INFINITY_QUAKE_SWORD);
					output.accept(ModItems.NERF_GUN);
					output.accept(ModItems.NERF_DART);
					output.accept(ModItems.WARDEN_GLOVES);
					output.accept(ModItems.BLAZE_GAUNTLETS);
					output.accept(ModItems.JETPACK);
					output.accept(ModItems.WEIRD_GUY_MASK);
					output.accept(ModItems.WEIRD_HELMET);
					output.accept(ModItems.WEIRD_CHESTPLATE);
					output.accept(ModItems.WEIRD_LEGGINGS);
					output.accept(ModItems.WEIRD_BOOTS);
					output.accept(ModItems.FIERY_GUNPOWDER);
					output.accept(ModItems.FIRE_TNT);
					output.accept(ModItems.WEIRD_GOLEM_SPAWN_EGG);
					output.accept(ModItems.HYPER_CREEPER_SPAWN_EGG);
					output.accept(ModItems.WEIRD_MOD_CATALOG);
				})
				.build();
		weirdModTab = weirdTab;
		PolymerCreativeModeTabUtils.registerPolymerCreativeModeTab(WeirdMod.id("weird_mod"), weirdTab);
	}

	/**
	 * Opens the server-side Weird Mod Creative item menu directly for a Creative player.
	 */
	public static boolean openWeirdModCatalog(ServerPlayer player) {
		if (player == null) {
			return false;
		}
		if (!player.isCreative()) {
			player.sendSystemMessage(
					Component.literal("The Weird Mod Catalog menu is for Creative mode! In Survival, craft Weird Mod gear at a Crafting Table.")
							.withStyle(ChatFormatting.YELLOW)
			);
			return false;
		}
		if (weirdModTab == null) {
			return false;
		}
		player.level().playSound(
				null,
				player.getX(),
				player.getY(),
				player.getZ(),
				SoundEvents.BOOK_PAGE_TURN,
				SoundSource.PLAYERS,
				0.9F,
				1.15F
		);
		new CreativeTabUi(player, weirdModTab);
		return true;
	}

	/**
	 * On fresh dedicated servers, seeds {@code config/polymer/auto-host.json} with AutoHost enabled
	 * on the main Minecraft server port so vanilla clients receive Weird Mod textures out of the box.
	 * Never overwrites an existing config file created or edited by a server admin.
	 */
	private static void ensureDedicatedServerAutoHostConfig() {
		if (FabricLoader.getInstance().getEnvironmentType() != EnvType.SERVER) {
			return;
		}
		Path configFile = FabricLoader.getInstance().getConfigDir().resolve("polymer").resolve("auto-host.json");
		if (Files.exists(configFile)) {
			return;
		}
		try {
			Files.createDirectories(configFile.getParent());
			String defaultConfig = """
					{
					  "enabled": true,
					  "required": false,
					  "type": "polymer:automatic",
					  "message": "Weird Mod custom textures & 3D models — click Yes to see all custom gear!"
					}
					""";
			Files.writeString(configFile, defaultConfig, StandardCharsets.UTF_8);
			WeirdMod.LOGGER.info("Created default Polymer AutoHost config at {} for vanilla client textures.", configFile);
		} catch (IOException e) {
			WeirdMod.LOGGER.warn("Could not write default Polymer AutoHost config at {}: {}", configFile, e.getMessage());
		}
	}

	public static Equippable withAsset(Equippable base, ResourceKey<EquipmentAsset> assetKey) {
		return new Equippable(
				base.slot(),
				base.equipSound(),
				Optional.of(assetKey),
				base.cameraOverlay(),
				base.allowedEntities(),
				base.dispensable(),
				base.swappable(),
				base.damageOnHurt(),
				base.equipOnInteract(),
				base.canBeSheared(),
				base.shearingSound()
		);
	}
}
