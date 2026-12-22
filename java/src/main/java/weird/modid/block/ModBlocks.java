package weird.modid.block;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import weird.modid.WeirdMod;

/**
 * Registers custom mod blocks.
 */
public final class ModBlocks {
	private static final ResourceKey<Block> FIRE_TNT_KEY =
			ResourceKey.create(Registries.BLOCK, WeirdMod.id("fire_tnt"));

	public static final Block FIRE_TNT = Registry.register(
			BuiltInRegistries.BLOCK,
			FIRE_TNT_KEY,
			new FireTntBlock(
					BlockBehaviour.Properties.of()
							.setId(FIRE_TNT_KEY)
							.mapColor(MapColor.COLOR_ORANGE)
							.instabreak()
							.sound(BlockSoundSets.GRASS)
							.lightLevel(state -> 7)
			)
	);

	private ModBlocks() {
	}

	public static void register() {
		// Triggers static block registration.
	}
}
