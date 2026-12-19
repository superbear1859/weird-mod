package weird.modid.entity;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;

import weird.modid.WeirdMod;

/**
 * Registers custom mod entity types and their default attributes.
 */
public final class ModEntities {
	private static final ResourceKey<EntityType<?>> WEIRD_GOLEM_KEY = createKey("weird_golem");
	private static final ResourceKey<EntityType<?>> NERF_DART_KEY = createKey("nerf_dart");
	private static final ResourceKey<EntityType<?>> HYPER_CREEPER_KEY = createKey("hyper_creeper");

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
					.updateInterval(20)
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

	private ModEntities() {
	}

	private static ResourceKey<EntityType<?>> createKey(String name) {
		Identifier id = WeirdMod.id(name);
		return ResourceKey.create(Registries.ENTITY_TYPE, id);
	}

	public static void register() {
		FabricDefaultAttributeRegistry.register(WEIRD_GOLEM, WeirdGolemEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(HYPER_CREEPER, HyperCreeperEntity.createAttributes());
		SpawnPlacements.register(
				HYPER_CREEPER,
				SpawnPlacementTypes.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				Monster::checkMonsterSpawnRules
		);
		BiomeModifications.addSpawn(
				BiomeSelectors.foundInOverworld(),
				MobCategory.MONSTER,
				HYPER_CREEPER,
				25,
				1,
				1
		);
	}
}
