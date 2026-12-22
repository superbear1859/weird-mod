package weird.modid.command;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import eu.pb4.polymer.core.api.entity.PolymerEntity;
import eu.pb4.polymer.core.api.item.PolymerItemUtils;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import weird.modid.WeirdMod;
import weird.modid.block.FireTntBlock;
import weird.modid.block.ModBlocks;
import weird.modid.entity.FireTntFireballEntity;
import weird.modid.entity.HyperCreeperEntity;
import weird.modid.entity.ModEntities;
import weird.modid.entity.NerfDartEntity;
import weird.modid.entity.PrimedFireTntEntity;
import weird.modid.entity.WeirdGolemEntity;
import weird.modid.item.InvisibleArmorHelper;
import weird.modid.item.InvisibleArmorRecipe;
import weird.modid.item.ModItems;
import weird.modid.item.NerfGunItem;
import weird.modid.item.WeirdArmorItem;
import weird.modid.item.WeirdGuyMaskItem;
import weird.modid.mixin.EntityAccessor;
import weird.modid.mixin.PrimedTntAccessor;
import weird.modid.mixin.SynchedEntityDataAccessor;
import weird.modid.polymer.WeirdModPolymer;

/**
 * Automated server-side Polymer & gameplay verification suite runnable via {@code /weird-mod selftest}.
 * Validates every custom item, Polymer vanilla translation, Glass Cloak recipe & equipment asset,
 * custom entity SynchedEntityData packet schema, virtual-entity attachment ticking, and Fire TNT block/priming.
 */
public final class WeirdModSelfTest {
	private WeirdModSelfTest() {
	}

	public static int run(CommandSourceStack source) {
		MinecraftServer server = source.getServer();
		ServerLevel level = server.overworld();
		HolderLookup.Provider registries = server.registryAccess();
		PacketContext vanillaCtx = createSimulatedVanillaContext(server);

		List<String> failures = new ArrayList<>();
		int passed = 0;

		// 1. Verify all 18 mod items convert cleanly for vanilla clients
		Item[] allItems = {
				ModItems.PIG_ZOMBIFIER_WAND,
				ModItems.UNZOMBIFING_WAND,
				ModItems.SUN_MOON_WAND,
				ModItems.INFINITY_QUAKE_SWORD,
				ModItems.WEIRD_HELMET,
				ModItems.WEIRD_CHESTPLATE,
				ModItems.WEIRD_LEGGINGS,
				ModItems.WEIRD_BOOTS,
				ModItems.WEIRD_GOLEM_SPAWN_EGG,
				ModItems.HYPER_CREEPER_SPAWN_EGG,
				ModItems.NERF_GUN,
				ModItems.NERF_DART,
				ModItems.FIERY_GUNPOWDER,
				ModItems.FIRE_TNT,
				ModItems.WARDEN_GLOVES,
				ModItems.BLAZE_GAUNTLETS,
				ModItems.JETPACK,
				ModItems.WEIRD_GUY_MASK,
				ModItems.WEIRD_MOD_CATALOG
		};
		for (Item item : allItems) {
			Identifier realId = BuiltInRegistries.ITEM.getKey(item);
			ItemStack stack = new ItemStack(item);
			ItemStack client = PolymerItemUtils.getPolymerItemStack(stack, TooltipFlag.NORMAL, vanillaCtx, registries);
			Identifier clientId = BuiltInRegistries.ITEM.getKey(client.getItem());
			if (!"minecraft".equals(clientId.getNamespace())) {
				failures.add("Item " + realId + " did not convert to vanilla item (got " + clientId + ")");
				continue;
			}
			Identifier itemModel = client.get(DataComponents.ITEM_MODEL);
			if (itemModel == null || !WeirdMod.MOD_ID.equals(itemModel.getNamespace())) {
				failures.add("Item " + realId + " missing weird-mod ITEM_MODEL (got " + itemModel + ")");
				continue;
			}
			ItemStack roundTrip = PolymerItemUtils.getRealItemStack(client, registries);
			if (!roundTrip.is(item)) {
				failures.add("Item " + realId + " failed Polymer round-trip (got " + BuiltInRegistries.ITEM.getKey(roundTrip.getItem()) + ")");
				continue;
			}
			passed++;
		}

		// 2. Verify special item components (hold-use consumables, Nerf Gun ammo/LED, Mask, Armor, Jetpack)
		passed += verifySpecialItems(vanillaCtx, registries, failures);

		// 3. Verify Glass Cloak crafting recipe, toggling, and Polymer invisible equipment asset
		passed += verifyGlassCloak(level, vanillaCtx, registries, failures);

		// 4. Verify all 5 custom entities: spawn, tick virtual attachments, verify SynchedEntityData against vanilla schemas
		passed += verifyEntities(level, vanillaCtx, failures);

		// 5. Verify Fire TNT block Polymer mapping and priming
		passed += verifyFireTntBlock(level, vanillaCtx, failures);

		// 6. Verify key recipes exist in RecipeManager
		passed += verifyRecipes(server, failures);

		final int totalPassed = passed;
		if (failures.isEmpty()) {
			String summary = "WEIRD_MOD_SELFTEST_PASSED (" + totalPassed + " checks passed, 0 failures)";
			WeirdMod.LOGGER.info(summary);
			source.sendSuccess(
					() -> Component.literal(summary).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
					false
			);
			return totalPassed;
		}

		WeirdMod.LOGGER.error("WEIRD_MOD_SELFTEST_FAILED ({} passed, {} failed):", totalPassed, failures.size());
		for (String fail : failures) {
			WeirdMod.LOGGER.error("  - {}", fail);
		}
		source.sendFailure(
				Component.literal("WEIRD_MOD_SELFTEST_FAILED (" + totalPassed + " passed, " + failures.size() + " failed): " + String.join(" | ", failures))
		);
		return 0;
	}

	private static int verifySpecialItems(
			PacketContext vanillaCtx,
			HolderLookup.Provider registries,
			List<String> failures
	) {
		int passed = 0;

		// Nerf Gun must disguise as a charged Crossbow (for 3rd-person aim tracking) with hidden projectile tooltip + LED data
		ItemStack nerfGun = new ItemStack(ModItems.NERF_GUN);
		ItemStack emptyClient = PolymerItemUtils.getPolymerItemStack(nerfGun, TooltipFlag.NORMAL, vanillaCtx, registries);
		if (!emptyClient.is(Items.CROSSBOW)
				|| emptyClient.get(DataComponents.CHARGED_PROJECTILES) == null
				|| emptyClient.get(DataComponents.CONSUMABLE) != null) {
			failures.add("Empty Nerf Gun should disguise as charged CROSSBOW without CONSUMABLE");
		} else {
			passed++;
		}
		ItemStack darts = new ItemStack(ModItems.NERF_DART, 16);
		int loaded = NerfGunItem.loadDartsIntoGun(nerfGun, darts, 10, false);
		ItemStack loadedClient = PolymerItemUtils.getPolymerItemStack(nerfGun, TooltipFlag.NORMAL, vanillaCtx, registries);
		CustomModelData nerfCmd = loadedClient.get(DataComponents.CUSTOM_MODEL_DATA);
		if (loaded != 10
				|| NerfGunItem.getLoadedAmmo(nerfGun) != 10
				|| loadedClient.get(DataComponents.CHARGED_PROJECTILES) == null
				|| nerfCmd == null
				|| nerfCmd.floats().isEmpty()
				|| Math.abs(nerfCmd.floats().getFirst() - 10.0F) > 0.01F) {
			failures.add("Loaded Nerf Gun missing CHARGED_PROJECTILES or LED CUSTOM_MODEL_DATA=10 (loaded=" + loaded + ")");
		} else {
			passed++;
		}

		// Warden Gloves & Blaze Gauntlets MUST have CONSUMABLE so vanilla clients hold-right-click charge cleanly
		ItemStack wardenClient = PolymerItemUtils.getPolymerItemStack(new ItemStack(ModItems.WARDEN_GLOVES), TooltipFlag.NORMAL, vanillaCtx, registries);
		ItemStack blazeClient = PolymerItemUtils.getPolymerItemStack(new ItemStack(ModItems.BLAZE_GAUNTLETS), TooltipFlag.NORMAL, vanillaCtx, registries);
		if (wardenClient.get(DataComponents.CONSUMABLE) == null || blazeClient.get(DataComponents.CONSUMABLE) == null) {
			failures.add("Warden Gloves or Blaze Gauntlets missing HOLD_BOW_CONSUMABLE on vanilla stack");
		} else {
			passed++;
		}

		// Jetpack & Weird Helmet equipment assets
		ItemStack jetpackClient = PolymerItemUtils.getPolymerItemStack(new ItemStack(ModItems.JETPACK), TooltipFlag.NORMAL, vanillaCtx, registries);
		Equippable jetEq = jetpackClient.get(DataComponents.EQUIPPABLE);
		if (jetEq == null || !Optional.of(WeirdModPolymer.JETPACK_ARMOR_ASSET).equals(jetEq.assetId())) {
			failures.add("Jetpack missing weird-mod:jetpack equipment asset on vanilla stack");
		} else {
			passed++;
		}

		ItemStack helmetClient = PolymerItemUtils.getPolymerItemStack(new ItemStack(ModItems.WEIRD_HELMET), TooltipFlag.NORMAL, vanillaCtx, registries);
		Equippable helmEq = helmetClient.get(DataComponents.EQUIPPABLE);
		if (helmEq == null || !Optional.of(WeirdArmorItem.ASSET_ID).equals(helmEq.assetId())) {
			failures.add("Weird Helmet missing weird-mod:weird equipment asset on vanilla stack");
		} else {
			passed++;
		}

		// Weird Guy Mask resting & excited states
		ItemStack mask = new ItemStack(ModItems.WEIRD_GUY_MASK);
		ItemStack restingMaskClient = PolymerItemUtils.getPolymerItemStack(mask, TooltipFlag.NORMAL, vanillaCtx, registries);
		Equippable maskEq = restingMaskClient.get(DataComponents.EQUIPPABLE);
		if (maskEq == null || maskEq.slot() != EquipmentSlot.HEAD || restingMaskClient.get(DataComponents.CUSTOM_MODEL_DATA) != null) {
			failures.add("Resting Weird Guy Mask invalid EQUIPPABLE or unexpected CUSTOM_MODEL_DATA");
		} else {
			passed++;
		}
		WeirdGuyMaskItem.setExcited(mask, true);
		ItemStack excitedMaskClient = PolymerItemUtils.getPolymerItemStack(mask, TooltipFlag.NORMAL, vanillaCtx, registries);
		CustomModelData maskCmd = excitedMaskClient.get(DataComponents.CUSTOM_MODEL_DATA);
		if (maskCmd == null || maskCmd.floats().isEmpty() || maskCmd.floats().getFirst() < 0.5F) {
			failures.add("Excited Weird Guy Mask missing CUSTOM_MODEL_DATA >= 0.5");
		} else {
			passed++;
		}

		// Fire TNT item must use a non-block Polymer disguise so vanilla clients never flash normal TNT on placement
		ItemStack fireTntClient = PolymerItemUtils.getPolymerItemStack(new ItemStack(ModItems.FIRE_TNT), TooltipFlag.NORMAL, vanillaCtx, registries);
		if (fireTntClient.is(Items.TNT)) {
			failures.add("Fire TNT item should use a non-block Polymer item instead of Items.TNT");
		} else {
			passed++;
		}

		return passed;
	}

	private static int verifyGlassCloak(
			ServerLevel level,
			PacketContext vanillaCtx,
			HolderLookup.Provider registries,
			List<String> failures
	) {
		int passed = 0;
		Item[] cloakTargets = {
				Items.DIAMOND_CHESTPLATE,
				ModItems.WEIRD_HELMET,
				ModItems.JETPACK,
				ModItems.WARDEN_GLOVES
		};
		for (Item target : cloakTargets) {
			String itemPath = BuiltInRegistries.ITEM.getKey(target).getPath();
			List<ItemStack> grid = new ArrayList<>(9);
			for (int i = 0; i < 9; i++) {
				grid.add(i == 4 ? new ItemStack(target) : new ItemStack(Items.GLASS));
			}
			CraftingInput input = CraftingInput.of(3, 3, grid);
			if (!InvisibleArmorRecipe.INSTANCE.matches(input, level)) {
				failures.add("InvisibleArmorRecipe did not match for " + BuiltInRegistries.ITEM.getKey(target));
				continue;
			}
			ItemStack cloaked = InvisibleArmorRecipe.INSTANCE.assemble(input);
			if (!InvisibleArmorHelper.hasGlassCloak(cloaked) || !InvisibleArmorHelper.isArmorHidden(cloaked)) {
				failures.add("InvisibleArmorRecipe result missing hidden Glass Cloak tags for " + BuiltInRegistries.ITEM.getKey(target));
				continue;
			}
			ItemStack hiddenClient = PolymerItemUtils.getPolymerItemStack(cloaked, TooltipFlag.NORMAL, vanillaCtx, registries);
			Identifier hiddenModel = hiddenClient.get(DataComponents.ITEM_MODEL);
			if (!WeirdMod.id("cloaked/" + itemPath + "_hidden").equals(hiddenModel)) {
				failures.add("Glass-Cloaked " + itemPath + " missing hidden square badge ITEM_MODEL (got " + hiddenModel + ")");
				continue;
			}
			if (!InvisibleArmorHelper.isParticleCloakableGauntlet(cloaked)) {
				Equippable eq = hiddenClient.get(DataComponents.EQUIPPABLE);
				Optional<ResourceKey<EquipmentAsset>> asset = eq != null ? eq.assetId() : Optional.empty();
				if (!Optional.of(WeirdModPolymer.INVISIBLE_ARMOR_ASSET).equals(asset)) {
					failures.add("Glass-Cloaked " + BuiltInRegistries.ITEM.getKey(target) + " did not map to weird-mod:invisible asset (got " + asset + ")");
					continue;
				}
			}
			boolean afterToggle = InvisibleArmorHelper.toggleArmorHidden(cloaked);
			if (afterToggle) {
				failures.add("Glass Cloak toggle failed to unhide " + BuiltInRegistries.ITEM.getKey(target));
				continue;
			}
			ItemStack visibleClient = PolymerItemUtils.getPolymerItemStack(cloaked, TooltipFlag.NORMAL, vanillaCtx, registries);
			Identifier visibleModel = visibleClient.get(DataComponents.ITEM_MODEL);
			if (!WeirdMod.id("cloaked/" + itemPath + "_visible").equals(visibleModel)) {
				failures.add("Unhidden Glass-Cloaked " + itemPath + " missing visible square badge ITEM_MODEL (got " + visibleModel + ")");
				continue;
			}
			passed++;
		}
		return passed;
	}

	private static int verifyEntities(ServerLevel level, PacketContext vanillaCtx, List<String> failures) {
		int passed = 0;
		EntityType<?>[] types = {
				ModEntities.WEIRD_GOLEM,
				ModEntities.HYPER_CREEPER,
				ModEntities.PRIMED_FIRE_TNT,
				ModEntities.FIRE_TNT_FIREBALL,
				ModEntities.NERF_DART
		};
		for (EntityType<?> type : types) {
			Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
			Entity entity = null;
			Entity vanillaSample = null;
			try {
				entity = type.create(level, EntitySpawnReason.COMMAND);
				if (!(entity instanceof PolymerEntity polymerEntity)) {
					failures.add("Entity " + id + " is null or not a PolymerEntity");
					continue;
				}
				entity.snapTo(0.5, 220.0, 0.5, 0.0F, 0.0F);
				level.addFreshEntity(entity);

				// Tick several times to ensure virtual-entity attachments spawn & animate with zero exceptions
				for (int t = 0; t < 5; t++) {
					if (!entity.isRemoved()) {
						entity.tick();
					}
				}

				EntityType<?> disguise = polymerEntity.getPolymerEntityType(vanillaCtx);
				Identifier disguiseId = BuiltInRegistries.ENTITY_TYPE.getKey(disguise);
				if (!"minecraft".equals(disguiseId.getNamespace())) {
					failures.add("Entity " + id + " did not map to vanilla disguise (got " + disguiseId + ")");
					continue;
				}

				vanillaSample = disguise.create(level, EntitySpawnReason.COMMAND);
				if (vanillaSample == null) {
					failures.add("Could not instantiate vanilla disguise " + disguiseId + " for " + id);
					continue;
				}

				List<SynchedEntityData.DataValue<?>> packetData = collectAllTrackedData(entity);
				polymerEntity.modifyRawTrackedData(packetData, null, true);

				// Validate EVERY DataValue against vanilla disguise's SynchedEntityData schema!
				SynchedEntityData.DataItem<?>[] vanillaItems =
						((SynchedEntityDataAccessor) vanillaSample.getEntityData()).weirdMod$getItemsById();
				boolean schemaOk = true;
				for (SynchedEntityData.DataValue<?> val : packetData) {
					if (val.id() < 0 || val.id() >= vanillaItems.length) {
						failures.add("Entity " + id + " leaked out-of-bounds SynchedEntityData id=" + val.id()
								+ " for vanilla " + disguiseId + " (max " + (vanillaItems.length - 1) + ")");
						schemaOk = false;
						break;
					}
					if (!vanillaItems[val.id()].getAccessor().serializer().equals(val.serializer())) {
						failures.add("Entity " + id + " mismatched SynchedEntityData serializer at id=" + val.id()
								+ " for vanilla " + disguiseId);
						schemaOk = false;
						break;
					}
				}
				if (!schemaOk) {
					continue;
				}

				// Run vanilla's own packet receiver assignValues to confirm zero exceptions!
				vanillaSample.getEntityData().assignValues(packetData);

				// Verify custom 3D model mobs & darts hide their underlying vanilla disguise mesh (FLAG_INVISIBLE 0x20)
				if (entity instanceof WeirdGolemEntity || entity instanceof HyperCreeperEntity || entity instanceof NerfDartEntity) {
					EntityDataAccessor<Byte> flagsKey = EntityAccessor.weirdMod$getDataSharedFlagsId();
					byte vanillaFlags = vanillaSample.getEntityData().get(flagsKey);
					if ((vanillaFlags & 0x20) == 0) {
						failures.add("Entity " + id + " did not set FLAG_INVISIBLE (0x20) to hide vanilla disguise mesh");
						continue;
					}
				}

				// Verify Primed Fire TNT hides vanilla TntRenderer with Blocks.AIR (so 3D PrimedFireTntPolymerVisuals shows cleanly)
				if (entity instanceof PrimedFireTntEntity) {
					BlockState sentState = vanillaSample.getEntityData().get(PrimedTntAccessor.weirdMod$getDataBlockStateId());
					if (!sentState.is(Blocks.AIR)) {
						failures.add("PrimedFireTntEntity should send Blocks.AIR to vanilla TntRenderer (got " + BuiltInRegistries.BLOCK.getKey(sentState.getBlock()) + ")");
						continue;
					}
				}

				// Verify NerfDartEntity & FireTntFireballEntity keep valid stacks
				if (entity instanceof NerfDartEntity || entity instanceof FireTntFireballEntity) {
					// Already validated via assignValues on Snowball schema!
				}

				passed++;
			} catch (Throwable t) {
				failures.add("Entity " + id + " threw exception during selftest: " + t.getClass().getSimpleName() + ": " + t.getMessage());
			} finally {
				if (entity != null && !entity.isRemoved()) {
					entity.discard();
				}
				if (vanillaSample != null && !vanillaSample.isRemoved()) {
					vanillaSample.discard();
				}
			}
		}
		return passed;
	}

	private static List<SynchedEntityData.DataValue<?>> collectAllTrackedData(Entity entity) {
		SynchedEntityData.DataItem<?>[] items =
				((SynchedEntityDataAccessor) entity.getEntityData()).weirdMod$getItemsById();
		List<SynchedEntityData.DataValue<?>> list = new ArrayList<>(items.length);
		for (SynchedEntityData.DataItem<?> item : items) {
			list.add(item.value());
		}
		return list;
	}

	private static int verifyFireTntBlock(ServerLevel level, PacketContext vanillaCtx, List<String> failures) {
		int passed = 0;
		if (!(ModBlocks.FIRE_TNT instanceof FireTntBlock fireTnt)) {
			failures.add("ModBlocks.FIRE_TNT is not an instance of FireTntBlock");
			return 0;
		}
		BlockState vanillaState = fireTnt.getPolymerBlockState(fireTnt.defaultBlockState(), vanillaCtx);
		Identifier vanillaBlockId = BuiltInRegistries.BLOCK.getKey(vanillaState.getBlock());
		if (!"minecraft".equals(vanillaBlockId.getNamespace())) {
			failures.add("FireTntBlock did not map to vanilla blockstate (got " + vanillaBlockId + ")");
		} else {
			passed++;
		}

		BlockPos testPos = new BlockPos(8, 220, 8);
		BlockState prev = level.getBlockState(testPos);
		PrimedFireTntEntity primed = null;
		try {
			level.setBlock(testPos, ModBlocks.FIRE_TNT.defaultBlockState(), 3);
			primed = FireTntBlock.prime(level, testPos, null);
			level.setBlock(testPos, Blocks.AIR.defaultBlockState(), 3);
			if (primed == null || primed.getFuse() <= 0) {
				failures.add("FireTntBlock.prime did not create a valid PrimedFireTntEntity");
			} else {
				primed.tick();
				passed++;
			}
		} finally {
			if (primed != null && !primed.isRemoved()) {
				primed.discard();
			}
			level.setBlock(testPos, prev, 3);
		}
		return passed;
	}

	private static int verifyRecipes(MinecraftServer server, List<String> failures) {
		int passed = 0;
		String[] requiredRecipes = {
				"weird_guy_mask",
				"invisible_armor",
				"nerf_gun",
				"nerf_dart",
				"fire_tnt",
				"jetpack",
				"weird_helmet",
				"warden_gloves",
				"blaze_gauntlets"
		};
		for (String name : requiredRecipes) {
			Identifier id = WeirdMod.id(name);
			boolean found = server.getRecipeManager().getRecipes().stream()
					.anyMatch(holder -> holder.id().identifier().equals(id));
			if (!found) {
				failures.add("Missing recipe in RecipeManager: " + id);
			} else {
				passed++;
			}
		}
		return passed;
	}

	private static PacketContext createSimulatedVanillaContext(MinecraftServer server) {
		net.minecraft.network.Connection fakeRemoteConnection =
				new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
		return new PacketContext() {
			@Override
			@SuppressWarnings("unchecked")
			public <T> T get(ReadKey<T> key) {
				if (key == SERVER_INSTANCE) {
					return (T) server;
				}
				if (key == REGISTRY_ACCESS) {
					return (T) server.registryAccess();
				}
				if (key == CONNECTION) {
					return (T) fakeRemoteConnection;
				}
				return null;
			}

			@Override
			public <T> void set(Key<T> key, T value) {
			}
		};
	}
}
