package weird.modid.entity;

import eu.pb4.polymer.core.api.entity.PolymerEntityUtils;
import eu.pb4.polymer.core.api.utils.PolymerSyncedObject;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.levelgen.Heightmap;

import weird.modid.WeirdMod;
import weird.modid.polymer.WeirdModPolymer;

/**
 * Registers custom mod entity types and their default attributes.
 */
public final class ModEntities {
	private static final ResourceKey<EntityType<?>> WEIRD_GOLEM_KEY = createKey("weird_golem");
	private static final ResourceKey<EntityType<?>> NERF_DART_KEY = createKey("nerf_dart");
	private static final ResourceKey<EntityType<?>> HYPER_CREEPER_KEY = createKey("hyper_creeper");
	private static final ResourceKey<EntityType<?>> PRIMED_FIRE_TNT_KEY = createKey("primed_fire_tnt");
	private static final ResourceKey<EntityType<?>> FIRE_TNT_FIREBALL_KEY = createKey("fire_tnt_fireball");

	public static final EntityType<WeirdGolemEntity> WEIRD_GOLEM = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			WEIRD_GOLEM_KEY,
			EntityType.Builder.of(WeirdGolemEntity::new, MobCategory.MISC)
					.sized(1.4F, 2.5F)
					.eyeHeight(2.15F)
					.passengerAttachments(0.76F)
					.clientTrackingRange(10)
					.build(WEIRD_GOLEM_KEY)
	);

	public static final EntityType<NerfDartEntity> NERF_DART = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			NERF_DART_KEY,
			EntityType.Builder.<NerfDartEntity>of(NerfDartEntity::new, MobCategory.MISC)
					.noLootTable()
					.sized(0.5F, 0.5F)
					.eyeHeight(0.13F)
					.clientTrackingRange(4)
					.updateInterval(10)
					.build(NERF_DART_KEY)
	);

	public static final EntityType<HyperCreeperEntity> HYPER_CREEPER = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			HYPER_CREEPER_KEY,
			EntityType.Builder.of(HyperCreeperEntity::new, MobCategory.MONSTER)
					.sized(0.6F, 1.7F)
					.fireImmune()
					.clientTrackingRange(8)
					.build(HYPER_CREEPER_KEY)
	);

	public static final EntityType<PrimedFireTntEntity> PRIMED_FIRE_TNT = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			PRIMED_FIRE_TNT_KEY,
			EntityType.Builder.<PrimedFireTntEntity>of(PrimedFireTntEntity::new, MobCategory.MISC)
					.fireImmune()
					.noLootTable()
					.sized(0.98F, 0.98F)
					.eyeHeight(0.15F)
					.clientTrackingRange(10)
					.updateInterval(10)
					.build(PRIMED_FIRE_TNT_KEY)
	);

	public static final EntityType<FireTntFireballEntity> FIRE_TNT_FIREBALL = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			FIRE_TNT_FIREBALL_KEY,
			EntityType.Builder.<FireTntFireballEntity>of(FireTntFireballEntity::new, MobCategory.MISC)
					.fireImmune()
					.noLootTable()
					.sized(0.4F, 0.4F)
					.clientTrackingRange(6)
					.updateInterval(10)
					.build(FIRE_TNT_FIREBALL_KEY)
	);

	private ModEntities() {
	}

	private static ResourceKey<EntityType<?>> createKey(String name) {
		Identifier id = WeirdMod.id(name);
		return ResourceKey.create(Registries.ENTITY_TYPE, id);
	}

	private static final SpawnPlacementType NETHER_LAND_OR_LAVA = new SpawnPlacementType() {
		@Override
		public boolean isSpawnPositionOk(LevelReader level, BlockPos pos, EntityType<?> entityType) {
			return SpawnPlacementTypes.IN_LAVA.isSpawnPositionOk(level, pos, entityType)
					|| SpawnPlacementTypes.ON_GROUND.isSpawnPositionOk(level, pos, entityType);
		}

		@Override
		public BlockPos adjustSpawnPosition(LevelReader level, BlockPos pos) {
			if (level.getFluidState(pos).is(FluidTags.LAVA)) {
				BlockPos.MutableBlockPos cursor = pos.mutable();
				while (level.getFluidState(cursor.above()).is(FluidTags.LAVA)) {
					cursor.move(0, 1, 0);
				}
				return cursor.immutable();
			}
			return SpawnPlacementTypes.ON_GROUND.adjustSpawnPosition(level, pos);
		}
	};

	private static void registerPolymerEntityType(EntityType<?> entityType, EntityType<?> vanillaFallback) {
		PolymerEntityUtils.registerType(entityType, new PolymerSyncedObject<>() {
			@Override
			public EntityType<?> getPolymerReplacement(EntityType<?> original, PacketContext context) {
				return WeirdModPolymer.hasModdedClient(context) ? original : vanillaFallback;
			}

			@Override
			public boolean canSyncRawToClient(PacketContext context) {
				return WeirdModPolymer.hasModdedClient(context);
			}
		});
	}

	public static void register() {
		registerPolymerEntityType(WEIRD_GOLEM, EntityTypes.IRON_GOLEM);
		registerPolymerEntityType(NERF_DART, EntityTypes.SNOWBALL);
		registerPolymerEntityType(HYPER_CREEPER, EntityTypes.CREEPER);
		registerPolymerEntityType(PRIMED_FIRE_TNT, EntityTypes.TNT);
		registerPolymerEntityType(FIRE_TNT_FIREBALL, EntityTypes.SNOWBALL);
		FabricDefaultAttributeRegistry.register(WEIRD_GOLEM, WeirdGolemEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(HYPER_CREEPER, HyperCreeperEntity.createAttributes());
		SpawnPlacements.register(
				HYPER_CREEPER,
				NETHER_LAND_OR_LAVA,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				HyperCreeperEntity::checkHyperCreeperSpawnRules
		);
		BiomeModifications.addSpawn(
				BiomeSelectors.foundInTheNether(),
				MobCategory.MONSTER,
				HYPER_CREEPER,
				45,
				1,
				2
		);
	}
}
