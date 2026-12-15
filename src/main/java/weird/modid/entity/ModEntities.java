package weird.modid.entity;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import weird.modid.WeirdMod;

/**
 * Registers custom mod entity types and their default attributes.
 */
public final class ModEntities {
	private static final ResourceKey<EntityType<?>> WEIRD_GOLEM_KEY = createKey("weird_golem");

	public static final EntityType<WeirdGolemEntity> WEIRD_GOLEM = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			WEIRD_GOLEM_KEY,
			EntityType.Builder.of(WeirdGolemEntity::new, MobCategory.MISC)
					.sized(1.4F, 2.5F)
					.eyeHeight(2.15F)
					.passengerAttachments(2.75F)
					.clientTrackingRange(10)
					.build(WEIRD_GOLEM_KEY)
	);

	private ModEntities() {
	}

	private static ResourceKey<EntityType<?>> createKey(String name) {
		Identifier id = WeirdMod.id(name);
		return ResourceKey.create(Registries.ENTITY_TYPE, id);
	}

	public static void register() {
		FabricDefaultAttributeRegistry.register(WEIRD_GOLEM, WeirdGolemEntity.createAttributes());
	}
}
