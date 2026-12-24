package weird.modid.command;

import net.minecraft.commands.arguments.DoubleArgument;
import net.minecraft.commands.arguments.IntegerArgument;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import weird.modid.SkinConfig;
import weird.modid.WandConfig;
import weird.modid.item.InvisibleArmorHelper;
import weird.modid.item.ModItems;
import weird.modid.item.WeirdCatalogManager;
import weird.modid.item.WeirdGuyMaskManager;
import weird.modid.polymer.WeirdModPolymer;

/**
 * Registers /weird-mod commands so wand settings can be tuned live in chat.
 */
public final class WeirdModCommands {
	private WeirdModCommands() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
				dispatcher.register(
						Commands.literal("weird-mod")
								.then(Commands.literal("set")
										.then(Commands.literal("range")
												.then(Commands.argument(
														"value",
														DoubleArgument.doubleArg(WandConfig.MIN_RANGE, WandConfig.MAX_RANGE)
												).executes(ctx -> {
													double value = WandConfig.setRange(
															DoubleArgument.getDouble(ctx, "value")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Wand beam range set to " + value + " blocks!")
																	.withStyle(ChatFormatting.GREEN),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("cooldown")
												.then(Commands.argument(
														"ticks",
														IntegerArgument.integer(WandConfig.MIN_COOLDOWN, WandConfig.MAX_COOLDOWN)
												).executes(ctx -> {
													int ticks = WandConfig.setCooldown(
															IntegerArgument.getInteger(ctx, "ticks")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Wand cooldown set to " + ticks + " ticks!")
																	.withStyle(ChatFormatting.GREEN),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("radius")
												.then(Commands.argument(
														"value",
														DoubleArgument.doubleArg(WandConfig.MIN_RADIUS, WandConfig.MAX_RADIUS)
												).executes(ctx -> {
													double radius = WandConfig.setRadius(
															DoubleArgument.getDouble(ctx, "value")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal(
																	radius <= 0.0
																			? "Wand splash radius set to 0 (single pig zap)!"
																			: "Wand splash radius set to " + radius + " blocks!"
															).withStyle(ChatFormatting.GREEN),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("sparkles")
												.then(Commands.argument(
														"count",
														IntegerArgument.integer(WandConfig.MIN_SPARKLES, WandConfig.MAX_SPARKLES)
												).executes(ctx -> {
													int count = WandConfig.setSparkles(
															IntegerArgument.getInteger(ctx, "count")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Wand sparkles set to " + count + "!")
																	.withStyle(ChatFormatting.GREEN),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("dust_range")
												.then(Commands.argument(
														"value",
														DoubleArgument.doubleArg(WandConfig.MIN_DUST_RANGE, WandConfig.MAX_DUST_RANGE)
												).executes(ctx -> {
													double value = WandConfig.setDustRange(
															DoubleArgument.getDouble(ctx, "value")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Blue dust spray range set to " + value + " blocks!")
																	.withStyle(ChatFormatting.AQUA),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("dust_width")
												.then(Commands.argument(
														"value",
														DoubleArgument.doubleArg(WandConfig.MIN_DUST_WIDTH, WandConfig.MAX_DUST_WIDTH)
												).executes(ctx -> {
													double value = WandConfig.setDustWidth(
															DoubleArgument.getDouble(ctx, "value")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Blue dust spray width set to " + value + " blocks!")
																	.withStyle(ChatFormatting.AQUA),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("dust_cooldown")
												.then(Commands.argument(
														"ticks",
														IntegerArgument.integer(WandConfig.MIN_DUST_COOLDOWN, WandConfig.MAX_DUST_COOLDOWN)
												).executes(ctx -> {
													int ticks = WandConfig.setDustCooldown(
															IntegerArgument.getInteger(ctx, "ticks")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Unzombifing Wand cooldown set to " + ticks + " ticks!")
																	.withStyle(ChatFormatting.AQUA),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("quake_size")
												.then(Commands.argument(
														"value",
														DoubleArgument.doubleArg(WandConfig.MIN_QUAKE_SIZE, WandConfig.MAX_QUAKE_SIZE)
												).executes(ctx -> {
													double size = WandConfig.setQuakeSize(
															DoubleArgument.getDouble(ctx, "value")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Infinity Quake shockwave size set to " + size + "x" + size + "!")
																	.withStyle(ChatFormatting.LIGHT_PURPLE),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("quake_cooldown")
												.then(Commands.argument(
														"ticks",
														IntegerArgument.integer(WandConfig.MIN_QUAKE_COOLDOWN, WandConfig.MAX_QUAKE_COOLDOWN)
												).executes(ctx -> {
													int ticks = WandConfig.setQuakeCooldown(
															IntegerArgument.getInteger(ctx, "ticks")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Infinity Quake Sword cooldown set to " + ticks + " ticks!")
																	.withStyle(ChatFormatting.LIGHT_PURPLE),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("quake_beam_range")
												.then(Commands.argument(
														"blocks",
														DoubleArgument.doubleArg(WandConfig.MIN_QUAKE_BEAM_RANGE, WandConfig.MAX_QUAKE_BEAM_RANGE)
												).executes(ctx -> {
													double blocks = WandConfig.setQuakeBeamRange(
															DoubleArgument.getDouble(ctx, "blocks")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Cosmic Quake Beam range set to " + blocks + " blocks!")
																	.withStyle(ChatFormatting.LIGHT_PURPLE),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("weird_cooldown")
												.then(Commands.argument(
														"ticks",
														IntegerArgument.integer(WandConfig.MIN_WEIRD_COOLDOWN, WandConfig.MAX_WEIRD_COOLDOWN)
												).executes(ctx -> {
													int ticks = WandConfig.setWeirdCooldown(
															IntegerArgument.getInteger(ctx, "ticks")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Weird Armor cooldown set to " + ticks + " ticks!")
																	.withStyle(ChatFormatting.GOLD),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("weird_power")
												.then(Commands.argument(
														"value",
														DoubleArgument.doubleArg(WandConfig.MIN_WEIRD_POWER, WandConfig.MAX_WEIRD_POWER)
												).executes(ctx -> {
													double power = WandConfig.setWeirdPower(
															DoubleArgument.getDouble(ctx, "value")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Weird Armor power set to " + power + "x!")
																	.withStyle(ChatFormatting.GOLD),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("golem_power")
												.then(Commands.argument(
														"value",
														DoubleArgument.doubleArg(WandConfig.MIN_GOLEM_POWER, WandConfig.MAX_GOLEM_POWER)
												).executes(ctx -> {
													double power = WandConfig.setGolemPower(
															DoubleArgument.getDouble(ctx, "value")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Weird Golem chaos power set to " + power + "x!")
																	.withStyle(ChatFormatting.GOLD),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("golem_speed")
												.then(Commands.argument(
														"value",
														DoubleArgument.doubleArg(WandConfig.MIN_GOLEM_SPEED, WandConfig.MAX_GOLEM_SPEED)
												).executes(ctx -> {
													double speed = WandConfig.setGolemSpeed(
															DoubleArgument.getDouble(ctx, "value")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Weird Golem speed set to " + speed + "x!")
																	.withStyle(ChatFormatting.GOLD),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("golem_health")
												.then(Commands.argument(
														"value",
														DoubleArgument.doubleArg(WandConfig.MIN_GOLEM_HEALTH, WandConfig.MAX_GOLEM_HEALTH)
												).executes(ctx -> {
													double health = WandConfig.setGolemHealth(
															DoubleArgument.getDouble(ctx, "value")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Weird Golem max health set to " + health + "!")
																	.withStyle(ChatFormatting.GOLD),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("golem_laser_cooldown")
												.then(Commands.argument(
														"ticks",
														IntegerArgument.integer(WandConfig.MIN_GOLEM_LASER_COOLDOWN, WandConfig.MAX_GOLEM_LASER_COOLDOWN)
												).executes(ctx -> {
													int ticks = WandConfig.setGolemLaserCooldown(
															IntegerArgument.getInteger(ctx, "ticks")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Weird Golem laser cooldown set to " + ticks + " ticks!")
																	.withStyle(ChatFormatting.GOLD),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("golem_laser_range")
												.then(Commands.argument(
														"blocks",
														DoubleArgument.doubleArg(WandConfig.MIN_GOLEM_LASER_RANGE, WandConfig.MAX_GOLEM_LASER_RANGE)
												).executes(ctx -> {
													double blocks = WandConfig.setGolemLaserRange(
															DoubleArgument.getDouble(ctx, "blocks")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Weird Golem laser range set to " + blocks + " blocks!")
																	.withStyle(ChatFormatting.GOLD),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("nerf_cooldown")
												.then(Commands.argument(
														"ticks",
														IntegerArgument.integer(WandConfig.MIN_NERF_COOLDOWN, WandConfig.MAX_NERF_COOLDOWN)
												).executes(ctx -> {
													int ticks = WandConfig.setNerfCooldown(
															IntegerArgument.getInteger(ctx, "ticks")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Nerf Gun rapid-fire cooldown set to " + ticks + " ticks!")
																	.withStyle(ChatFormatting.AQUA),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("nerf_speed")
												.then(Commands.argument(
														"value",
														DoubleArgument.doubleArg(WandConfig.MIN_NERF_SPEED, WandConfig.MAX_NERF_SPEED)
												).executes(ctx -> {
													double speed = WandConfig.setNerfSpeed(
															DoubleArgument.getDouble(ctx, "value")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Nerf Gun dart speed set to " + speed + "!")
																	.withStyle(ChatFormatting.AQUA),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("nerf_damage")
												.then(Commands.argument(
														"value",
														DoubleArgument.doubleArg(WandConfig.MIN_NERF_DAMAGE, WandConfig.MAX_NERF_DAMAGE)
												).executes(ctx -> {
													double damage = WandConfig.setNerfDamage(
															DoubleArgument.getDouble(ctx, "value")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Nerf Gun dart damage set to " + damage + "!")
																	.withStyle(ChatFormatting.GOLD),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("nerf_knockback")
												.then(Commands.argument(
														"value",
														DoubleArgument.doubleArg(WandConfig.MIN_NERF_KNOCKBACK, WandConfig.MAX_NERF_KNOCKBACK)
												).executes(ctx -> {
													double kb = WandConfig.setNerfKnockback(
															DoubleArgument.getDouble(ctx, "value")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Nerf Gun foam knockback set to " + kb + "x!")
																	.withStyle(ChatFormatting.GOLD),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("nerf_ammo_max")
												.then(Commands.argument(
														"value",
														IntegerArgument.integer(WandConfig.MIN_NERF_AMMO_MAX, WandConfig.MAX_NERF_AMMO_MAX)
												).executes(ctx -> {
													int max = WandConfig.setNerfAmmoMax(
															IntegerArgument.getInteger(ctx, "value")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal(
																	max <= 0
																			? "Nerf Gun max darts set to UNLIMITED!"
																			: "Nerf Gun max darts set to " + max + "!"
															).withStyle(ChatFormatting.AQUA),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("hyper_charge_hits")
												.then(Commands.argument(
														"hits",
														IntegerArgument.integer(WandConfig.MIN_HYPER_CHARGE_HITS, WandConfig.MAX_HYPER_CHARGE_HITS)
												).executes(ctx -> {
													int hits = WandConfig.setHyperChargeHits(
															IntegerArgument.getInteger(ctx, "hits")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Hyper Creeper charge hits set to " + hits + " (explodes on hit #" + (hits + 1) + ")!")
																	.withStyle(ChatFormatting.GOLD),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("hyper_power")
												.then(Commands.argument(
														"value",
														DoubleArgument.doubleArg(WandConfig.MIN_HYPER_POWER, WandConfig.MAX_HYPER_POWER)
												).executes(ctx -> {
													double power = WandConfig.setHyperPower(
															DoubleArgument.getDouble(ctx, "value")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Hyper Creeper boom power set to " + power + "!")
																	.withStyle(ChatFormatting.RED),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("hyper_speed")
												.then(Commands.argument(
														"value",
														DoubleArgument.doubleArg(WandConfig.MIN_HYPER_SPEED, WandConfig.MAX_HYPER_SPEED)
												).executes(ctx -> {
													double speed = WandConfig.setHyperSpeed(
															DoubleArgument.getDouble(ctx, "value")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Hyper Creeper speed set to " + speed + "x!")
																	.withStyle(ChatFormatting.GOLD),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("hyper_damage")
												.then(Commands.argument(
														"value",
														DoubleArgument.doubleArg(WandConfig.MIN_HYPER_DAMAGE, WandConfig.MAX_HYPER_DAMAGE)
												).executes(ctx -> {
													double damage = WandConfig.setHyperDamage(
															DoubleArgument.getDouble(ctx, "value")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Hyper Creeper sword damage set to " + damage + "!")
																	.withStyle(ChatFormatting.RED),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("hyper_health")
												.then(Commands.argument(
														"value",
														DoubleArgument.doubleArg(WandConfig.MIN_HYPER_HEALTH, WandConfig.MAX_HYPER_HEALTH)
												).executes(ctx -> {
													double health = WandConfig.setHyperHealth(
															DoubleArgument.getDouble(ctx, "value")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Hyper Creeper max health set to " + health + "!")
																	.withStyle(ChatFormatting.GOLD),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("sky_spin_ticks")
												.then(Commands.argument(
														"ticks",
														IntegerArgument.integer(WandConfig.MIN_SKY_SPIN_TICKS, WandConfig.MAX_SKY_SPIN_TICKS)
												).executes(ctx -> {
													int ticks = WandConfig.setSkySpinTicks(
															IntegerArgument.getInteger(ctx, "ticks")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal(
																	ticks <= 1
																			? "Sun & Moon Wand set to INSTANT flash!"
																			: "Sun & Moon Wand sky spin set to " + ticks + " ticks!"
															).withStyle(ChatFormatting.GOLD),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("sun_blast_radius")
												.then(Commands.argument(
														"blocks",
														DoubleArgument.doubleArg(WandConfig.MIN_SUN_BLAST_RADIUS, WandConfig.MAX_SUN_BLAST_RADIUS)
												).executes(ctx -> {
													double radius = WandConfig.setSunBlastRadius(
															DoubleArgument.getDouble(ctx, "blocks")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Sun & Moon Wand sunlight blast radius set to " + radius + " blocks!")
																	.withStyle(ChatFormatting.GOLD),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("night_vision_seconds")
												.then(Commands.argument(
														"seconds",
														IntegerArgument.integer(WandConfig.MIN_NIGHT_VISION_SECONDS, WandConfig.MAX_NIGHT_VISION_SECONDS)
												).executes(ctx -> {
													int seconds = WandConfig.setNightVisionSeconds(
															IntegerArgument.getInteger(ctx, "seconds")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Sun & Moon Wand Night Vision set to " + seconds + " seconds!")
																	.withStyle(ChatFormatting.LIGHT_PURPLE),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("time_wand_cooldown")
												.then(Commands.argument(
														"ticks",
														IntegerArgument.integer(WandConfig.MIN_TIME_WAND_COOLDOWN, WandConfig.MAX_TIME_WAND_COOLDOWN)
												).executes(ctx -> {
													int ticks = WandConfig.setTimeWandCooldown(
															IntegerArgument.getInteger(ctx, "ticks")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Sun & Moon Wand cooldown set to " + ticks + " ticks!")
																	.withStyle(ChatFormatting.LIGHT_PURPLE),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("fire_tnt_power")
												.then(Commands.argument(
														"value",
														DoubleArgument.doubleArg(WandConfig.MIN_FIRE_TNT_POWER, WandConfig.MAX_FIRE_TNT_POWER)
												).executes(ctx -> {
													double power = WandConfig.setFireTntPower(
															DoubleArgument.getDouble(ctx, "value")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Fire TNT blast power set to " + power + "!")
																	.withStyle(ChatFormatting.RED),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("fire_tnt_fireballs")
												.then(Commands.argument(
														"count",
														IntegerArgument.integer(WandConfig.MIN_FIRE_TNT_FIREBALLS, WandConfig.MAX_FIRE_TNT_FIREBALLS)
												).executes(ctx -> {
													int count = WandConfig.setFireTntFireballs(
															IntegerArgument.getInteger(ctx, "count")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Fire TNT fireball storm set to " + count + " fireballs!")
																	.withStyle(ChatFormatting.GOLD),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("fire_tnt_fuse")
												.then(Commands.argument(
														"ticks",
														IntegerArgument.integer(WandConfig.MIN_FIRE_TNT_FUSE, WandConfig.MAX_FIRE_TNT_FUSE)
												).executes(ctx -> {
													int ticks = WandConfig.setFireTntFuse(
															IntegerArgument.getInteger(ctx, "ticks")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Fire TNT fuse set to " + ticks + " ticks!")
																	.withStyle(ChatFormatting.GOLD),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("warden_damage")
												.then(Commands.argument(
														"value",
														DoubleArgument.doubleArg(WandConfig.MIN_WARDEN_DAMAGE, WandConfig.MAX_WARDEN_DAMAGE)
												).executes(ctx -> {
													double damage = WandConfig.setWardenDamage(
															DoubleArgument.getDouble(ctx, "value")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Warden Gloves sonic boom damage set to " + damage + "!")
																	.withStyle(ChatFormatting.AQUA),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("warden_range")
												.then(Commands.argument(
														"blocks",
														DoubleArgument.doubleArg(WandConfig.MIN_WARDEN_RANGE, WandConfig.MAX_WARDEN_RANGE)
												).executes(ctx -> {
													double range = WandConfig.setWardenRange(
															DoubleArgument.getDouble(ctx, "blocks")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Warden Gloves sonic boom range set to " + range + " blocks!")
																	.withStyle(ChatFormatting.AQUA),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("warden_charge_ticks")
												.then(Commands.argument(
														"ticks",
														IntegerArgument.integer(WandConfig.MIN_WARDEN_CHARGE_TICKS, WandConfig.MAX_WARDEN_CHARGE_TICKS)
												).executes(ctx -> {
													int ticks = WandConfig.setWardenChargeTicks(
															IntegerArgument.getInteger(ctx, "ticks")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal(
																	ticks <= 1
																			? "Warden Gloves set to INSTANT Sonic Boom!"
																			: "Warden Gloves charge time set to " + ticks + " ticks!"
															).withStyle(ChatFormatting.DARK_AQUA),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("warden_cooldown")
												.then(Commands.argument(
														"ticks",
														IntegerArgument.integer(WandConfig.MIN_WARDEN_COOLDOWN, WandConfig.MAX_WARDEN_COOLDOWN)
												).executes(ctx -> {
													int ticks = WandConfig.setWardenCooldown(
															IntegerArgument.getInteger(ctx, "ticks")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Warden Gloves cooldown set to " + ticks + " ticks!")
																	.withStyle(ChatFormatting.DARK_AQUA),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("warden_knockback")
												.then(Commands.argument(
														"value",
														DoubleArgument.doubleArg(WandConfig.MIN_WARDEN_KNOCKBACK, WandConfig.MAX_WARDEN_KNOCKBACK)
												).executes(ctx -> {
													double kb = WandConfig.setWardenKnockback(
															DoubleArgument.getDouble(ctx, "value")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Warden Gloves knockback set to " + kb + "x!")
																	.withStyle(ChatFormatting.AQUA),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("jetpack_speed")
												.then(Commands.argument(
														"value",
														DoubleArgument.doubleArg(WandConfig.MIN_JETPACK_SPEED, WandConfig.MAX_JETPACK_SPEED)
												).executes(ctx -> {
													double speed = WandConfig.setJetpackSpeed(
															DoubleArgument.getDouble(ctx, "value")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Jetpack cruise speed set to " + speed + "!")
																	.withStyle(ChatFormatting.GOLD),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("jetpack_turbo")
												.then(Commands.argument(
														"value",
														DoubleArgument.doubleArg(WandConfig.MIN_JETPACK_TURBO, WandConfig.MAX_JETPACK_TURBO)
												).executes(ctx -> {
													double turbo = WandConfig.setJetpackTurbo(
															DoubleArgument.getDouble(ctx, "value")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Jetpack HYPER-TURBO multiplier set to " + turbo + "x!")
																	.withStyle(ChatFormatting.AQUA),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("jetpack_climb")
												.then(Commands.argument(
														"value",
														DoubleArgument.doubleArg(WandConfig.MIN_JETPACK_CLIMB, WandConfig.MAX_JETPACK_CLIMB)
												).executes(ctx -> {
													double climb = WandConfig.setJetpackClimb(
															DoubleArgument.getDouble(ctx, "value")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Jetpack blast-off climb speed set to " + climb + "!")
																	.withStyle(ChatFormatting.GOLD),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("blaze_burst_count")
												.then(Commands.argument(
														"count",
														IntegerArgument.integer(WandConfig.MIN_BLAZE_BURST_COUNT, WandConfig.MAX_BLAZE_BURST_COUNT)
												).executes(ctx -> {
													int count = WandConfig.setBlazeBurstCount(
															IntegerArgument.getInteger(ctx, "count")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Blaze Gauntlets volley set to " + count + " Fire Charges!")
																	.withStyle(ChatFormatting.GOLD),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("blaze_speed")
												.then(Commands.argument(
														"value",
														DoubleArgument.doubleArg(WandConfig.MIN_BLAZE_SPEED, WandConfig.MAX_BLAZE_SPEED)
												).executes(ctx -> {
													double speed = WandConfig.setBlazeSpeed(
															DoubleArgument.getDouble(ctx, "value")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Blaze Gauntlets fire charge speed set to " + speed + "!")
																	.withStyle(ChatFormatting.GOLD),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("blaze_charge_ticks")
												.then(Commands.argument(
														"ticks",
														IntegerArgument.integer(WandConfig.MIN_BLAZE_CHARGE_TICKS, WandConfig.MAX_BLAZE_CHARGE_TICKS)
												).executes(ctx -> {
													int ticks = WandConfig.setBlazeChargeTicks(
															IntegerArgument.getInteger(ctx, "ticks")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Blaze Gauntlets heat-up time set to " + ticks + " ticks!")
																	.withStyle(ChatFormatting.YELLOW),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("blaze_cooldown")
												.then(Commands.argument(
														"ticks",
														IntegerArgument.integer(WandConfig.MIN_BLAZE_COOLDOWN, WandConfig.MAX_BLAZE_COOLDOWN)
												).executes(ctx -> {
													int ticks = WandConfig.setBlazeCooldown(
															IntegerArgument.getInteger(ctx, "ticks")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Blaze Gauntlets cooldown set to " + ticks + " ticks!")
																	.withStyle(ChatFormatting.YELLOW),
															true
													);
													return 1;
												}))
										)
										.then(Commands.literal("knockback_stick_power")
												.then(Commands.argument(
														"power",
														IntegerArgument.integer(WandConfig.MIN_KNOCKBACK_STICK_POWER, WandConfig.MAX_KNOCKBACK_STICK_POWER)
												).executes(ctx -> {
													int power = WandConfig.setKnockbackStickPower(
															IntegerArgument.getInteger(ctx, "power")
													);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Knockback Stick power set to " + power + "!")
																	.withStyle(ChatFormatting.AQUA),
															true
													);
													return 1;
												}))
										)
								)
								.then(Commands.literal("skin")
										.then(Commands.literal("weird-guy")
												.executes(ctx -> {
													SkinConfig.setWeirdGuySkinEnabled(true);
													ServerPlayer player = ctx.getSource().getPlayer();
													if (player != null && !WeirdModPolymer.isSingleplayer(player)) {
														WeirdGuyMaskManager.equipMask(player);
														ctx.getSource().sendSuccess(
																() -> Component.literal("You are now The Weird Guy (full 3D stick-figure body + giant comic head)! Press F5 to check yourself out — jump or fly for EXCITED face!")
																		.withStyle(ChatFormatting.GREEN),
																false
														);
													} else {
														ctx.getSource().sendSuccess(
																() -> Component.literal("You are now The Weird Guy! Press F5 to check yourself out!")
																		.withStyle(ChatFormatting.GREEN),
																true
														);
													}
													return 1;
												})
										)
										.then(Commands.literal("normal")
												.executes(ctx -> {
													SkinConfig.setWeirdGuySkinEnabled(false);
													ServerPlayer player = ctx.getSource().getPlayer();
													if (player != null && !WeirdModPolymer.isSingleplayer(player)) {
														WeirdGuyMaskManager.unequipMask(player);
														ctx.getSource().sendSuccess(
																() -> Component.literal("Switched back to your normal Minecraft skin and body!")
																		.withStyle(ChatFormatting.YELLOW),
																false
														);
													} else {
														ctx.getSource().sendSuccess(
																() -> Component.literal("Switched back to your normal Minecraft skin!")
																		.withStyle(ChatFormatting.YELLOW),
																true
														);
													}
													return 1;
												})
										)
								)
								.then(Commands.literal("mask")
										.executes(ctx -> {
											ServerPlayer player = ctx.getSource().getPlayerOrException();
											ItemStack mask = new ItemStack(ModItems.WEIRD_GUY_MASK);
											if (!player.getInventory().add(mask)) {
												player.drop(mask, false, Prediction.SERVER_ONLY);
											}
											ctx.getSource().sendSuccess(
													() -> Component.literal("Gave you the 3D Weird Guy Mask! Right-click to wear, sneak + right-click to switch faces, or run /weird-mod face auto!")
															.withStyle(ChatFormatting.GOLD),
													false
											);
											return 1;
										})
								)
								.then(Commands.literal("cloak")
										.executes(ctx -> {
											ServerPlayer player = ctx.getSource().getPlayerOrException();
											ItemStack held = player.getMainHandItem();
											if (InvisibleArmorHelper.isValidArmor(held) || InvisibleArmorHelper.isParticleCloakableGauntlet(held)) {
												boolean nowHidden;
												if (!InvisibleArmorHelper.hasGlassCloak(held)) {
													InvisibleArmorHelper.setGlassCloak(held, true);
													nowHidden = true;
												} else {
													nowHidden = InvisibleArmorHelper.toggleArmorHidden(held);
												}
												player.getInventory().setChanged();
												player.containerMenu.sendAllDataToRemote();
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
												}
												boolean gauntlet = InvisibleArmorHelper.isParticleCloakableGauntlet(held);
												ctx.getSource().sendSuccess(
														() -> Component.literal(
																gauntlet
																		? (nowHidden ? "Glass Cloak ON: Gauntlet particles HIDDEN! (Sneak + Right-Click or /weird-mod cloak to toggle)" : "Glass Cloak OFF: Gauntlet particles VISIBLE!")
																		: (nowHidden ? "Glass Cloak ON: Held armor is now INVISIBLE when worn! (Sneak + Right-Click or /weird-mod cloak to toggle)" : "Glass Cloak OFF: Held armor is now VISIBLE!")
														).withStyle(nowHidden ? ChatFormatting.AQUA : ChatFormatting.GREEN),
														false
												);
												return 1;
											}
											EquipmentSlot[] armorSlots = {
													EquipmentSlot.HEAD,
													EquipmentSlot.CHEST,
													EquipmentSlot.LEGS,
													EquipmentSlot.FEET
											};
											boolean anyVisible = false;
											int eligible = 0;
											for (EquipmentSlot slot : armorSlots) {
												ItemStack worn = player.getItemBySlot(slot);
												if (InvisibleArmorHelper.isValidArmor(worn)) {
													eligible++;
													if (!InvisibleArmorHelper.isArmorHidden(worn)) {
														anyVisible = true;
													}
												}
											}
											if (eligible == 0) {
												ctx.getSource().sendFailure(
														Component.literal("Hold or wear any armor piece, Jetpack, Warden Gloves, or Blaze Gauntlets to apply/toggle Glass Cloak!")
												);
												return 0;
											}
											boolean targetHidden = anyVisible;
											for (EquipmentSlot slot : armorSlots) {
												ItemStack worn = player.getItemBySlot(slot);
												if (InvisibleArmorHelper.isValidArmor(worn)) {
													InvisibleArmorHelper.setGlassCloak(worn, targetHidden);
												}
											}
											player.getInventory().setChanged();
											player.containerMenu.sendAllDataToRemote();
											if (player.level() instanceof ServerLevel serverLevel) {
												serverLevel.playSound(
														null,
														player.getX(),
														player.getY(),
														player.getZ(),
														SoundEvents.AMETHYST_BLOCK_CHIME,
														SoundSource.PLAYERS,
														0.85F,
														targetHidden ? 1.45F : 0.85F
												);
											}
											final int count = eligible;
											ctx.getSource().sendSuccess(
													() -> Component.literal(
															targetHidden
																	? "Glass Cloak ON: " + count + " worn armor piece(s) are now INVISIBLE! (Full protection kept!)"
																	: "Glass Cloak OFF: " + count + " worn armor piece(s) are now VISIBLE!"
													).withStyle(targetHidden ? ChatFormatting.AQUA : ChatFormatting.GREEN),
													false
											);
											return 1;
										})
								)
								.then(Commands.literal("face")
										.then(Commands.literal("auto")
												.executes(ctx -> {
													SkinConfig.setFaceMode(SkinConfig.FaceMode.AUTO);
													ServerPlayer player = ctx.getSource().getPlayer();
													if (player != null) {
														WeirdGuyMaskManager.setFaceMode(player, SkinConfig.FaceMode.AUTO);
													}
													ctx.getSource().sendSuccess(
															() -> Component.literal("Weird Guy face set to AUTO! Jump or fly to see his mouth and tongue get HUGE!")
																	.withStyle(ChatFormatting.GREEN),
															true
													);
													return 1;
												})
										)
										.then(Commands.literal("resting")
												.executes(ctx -> {
													SkinConfig.setFaceMode(SkinConfig.FaceMode.RESTING);
													ServerPlayer player = ctx.getSource().getPlayer();
													if (player != null) {
														WeirdGuyMaskManager.setFaceMode(player, SkinConfig.FaceMode.RESTING);
													}
													ctx.getSource().sendSuccess(
															() -> Component.literal("Weird Guy face locked to RESTING oval mouth!")
																	.withStyle(ChatFormatting.GREEN),
															true
													);
													return 1;
												})
										)
										.then(Commands.literal("excited")
												.executes(ctx -> {
													SkinConfig.setFaceMode(SkinConfig.FaceMode.EXCITED);
													ServerPlayer player = ctx.getSource().getPlayer();
													if (player != null) {
														WeirdGuyMaskManager.setFaceMode(player, SkinConfig.FaceMode.EXCITED);
													}
													ctx.getSource().sendSuccess(
															() -> Component.literal("Weird Guy face locked to EXCITED giant mouth & tongue!")
																	.withStyle(ChatFormatting.GREEN),
															true
													);
													return 1;
												})
										)
								)
								.then(Commands.literal("armor")
										.then(Commands.literal("fitted")
												.executes(ctx -> {
													SkinConfig.setArmorMode(SkinConfig.ArmorMode.FITTED);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Weird Guy armor set to FITTED! Giant helmet, skinny chestplate, and stick-leg boots!")
																	.withStyle(ChatFormatting.GREEN),
															true
													);
													return 1;
												})
										)
										.then(Commands.literal("hidden")
												.executes(ctx -> {
													SkinConfig.setArmorMode(SkinConfig.ArmorMode.HIDDEN);
													ctx.getSource().sendSuccess(
															() -> Component.literal("Weird Guy armor is now INVISIBLE (you still keep full protection)!")
																	.withStyle(ChatFormatting.YELLOW),
															true
													);
													return 1;
												})
										)
								)
								.then(Commands.literal("status")
										.executes(ctx -> {
											ctx.getSource().sendSuccess(
													() -> Component.literal(
															"Pig Zombifier Wand settings -> range: "
																	+ WandConfig.getRange()
																	+ ", cooldown: "
																	+ WandConfig.getCooldown()
																	+ " ticks, radius: "
																	+ WandConfig.getRadius()
																	+ ", sparkles: "
																	+ WandConfig.getSparkles()
																	+ ", dust_range: "
																	+ WandConfig.getDustRange()
																	+ ", dust_width: "
																	+ WandConfig.getDustWidth()
																	+ ", dust_cooldown: "
																	+ WandConfig.getDustCooldown()
																	+ " ticks, quake_size: "
																	+ WandConfig.getQuakeSize()
																	+ ", quake_cooldown: "
																	+ WandConfig.getQuakeCooldown()
																	+ " ticks, quake_beam_range: "
																	+ WandConfig.getQuakeBeamRange()
																	+ " blocks, weird_cooldown: "
																	+ WandConfig.getWeirdCooldown()
																	+ " ticks, weird_power: "
																	+ WandConfig.getWeirdPower()
																	+ "x, golem_power: "
																	+ WandConfig.getGolemPower()
																	+ "x, golem_speed: "
																	+ WandConfig.getGolemSpeed()
																	+ "x, golem_health: "
																	+ WandConfig.getGolemHealth()
																	+ ", golem_laser_cooldown: "
																	+ WandConfig.getGolemLaserCooldown()
																	+ " ticks, golem_laser_range: "
																	+ WandConfig.getGolemLaserRange()
																	+ " blocks, nerf_cooldown: "
																	+ WandConfig.getNerfCooldown()
																	+ " ticks, nerf_speed: "
																	+ WandConfig.getNerfSpeed()
																	+ ", nerf_damage: "
																	+ WandConfig.getNerfDamage()
																	+ ", nerf_knockback: "
																	+ WandConfig.getNerfKnockback()
																	+ "x, nerf_ammo_max: "
																	+ (WandConfig.getNerfAmmoMax() <= 0 ? "unlimited" : WandConfig.getNerfAmmoMax())
																	+ ", hyper_charge_hits: "
																	+ WandConfig.getHyperChargeHits()
																	+ " (boom on #"
																	+ (WandConfig.getHyperChargeHits() + 1)
																	+ "), hyper_power: "
																	+ WandConfig.getHyperPower()
																	+ ", hyper_speed: "
																	+ WandConfig.getHyperSpeed()
																	+ "x, hyper_damage: "
																	+ WandConfig.getHyperDamage()
																	+ ", hyper_health: "
																	+ WandConfig.getHyperHealth()
																	+ ", sky_spin_ticks: "
																	+ WandConfig.getSkySpinTicks()
																	+ ", sun_blast_radius: "
																	+ WandConfig.getSunBlastRadius()
																	+ ", night_vision_seconds: "
																	+ WandConfig.getNightVisionSeconds()
																	+ "s, time_wand_cooldown: "
																	+ WandConfig.getTimeWandCooldown()
																	+ " ticks, fire_tnt_power: "
																	+ WandConfig.getFireTntPower()
																	+ ", fire_tnt_fireballs: "
																	+ WandConfig.getFireTntFireballs()
																	+ ", fire_tnt_fuse: "
																	+ WandConfig.getFireTntFuse()
																	+ " ticks, warden_damage: "
																	+ WandConfig.getWardenDamage()
																	+ ", warden_range: "
																	+ WandConfig.getWardenRange()
																	+ " blocks, warden_charge_ticks: "
																	+ WandConfig.getWardenChargeTicks()
																	+ ", warden_cooldown: "
																	+ WandConfig.getWardenCooldown()
																	+ " ticks, warden_knockback: "
																	+ WandConfig.getWardenKnockback()
																	+ "x, jetpack_speed: "
																	+ WandConfig.getJetpackSpeed()
																	+ ", jetpack_turbo: "
																	+ WandConfig.getJetpackTurbo()
																	+ "x, jetpack_climb: "
																	+ WandConfig.getJetpackClimb()
																	+ ", blaze_burst_count: "
																	+ WandConfig.getBlazeBurstCount()
																	+ ", blaze_speed: "
																	+ WandConfig.getBlazeSpeed()
																	+ ", blaze_charge_ticks: "
																	+ WandConfig.getBlazeChargeTicks()
																	+ ", blaze_cooldown: "
																	+ WandConfig.getBlazeCooldown()
																	+ " ticks, knockback_stick_power: "
																	+ WandConfig.getKnockbackStickPower()
																	+ ", skin: "
																	+ (SkinConfig.isWeirdGuySkinEnabled() ? "weird-guy" : "normal")
																	+ ", face: "
																	+ SkinConfig.getFaceMode().name().toLowerCase()
																	+ ", armor: "
																	+ SkinConfig.getArmorMode().name().toLowerCase()
													).withStyle(ChatFormatting.AQUA),
													false
											);
											return 1;
										})
								)
								.then(Commands.literal("reset")
										.executes(ctx -> {
											WandConfig.reset();
											ctx.getSource().sendSuccess(
													() -> Component.literal("Reset all Weird Mod settings to defaults!")
															.withStyle(ChatFormatting.YELLOW),
													true
											);
											return 1;
										})
								)
								.then(Commands.literal("items")
										.executes(ctx -> {
											ServerPlayer player = ctx.getSource().getPlayerOrException();
											return WeirdModPolymer.openWeirdModCatalog(player) ? 1 : 0;
										})
								)
								.then(Commands.literal("catalog")
										.executes(ctx -> {
											ServerPlayer player = ctx.getSource().getPlayerOrException();
											if (!player.isCreative()) {
												ctx.getSource().sendFailure(
														Component.literal("The Weird Mod Catalog is for Creative mode! In Survival, craft Weird Mod gear at a Crafting Table.")
												);
												return 0;
											}
											WeirdCatalogManager.giveCatalog(player);
											ctx.getSource().sendSuccess(
													() -> Component.literal("Gave you the Weird Mod Catalog! Right-click it anytime to open all Weird Mod items!")
															.withStyle(ChatFormatting.GOLD),
													false
											);
											return 1;
										})
								)
								.then(Commands.literal("selftest")
										.executes(ctx -> WeirdModSelfTest.run(ctx.getSource()))
								)
				);
				dispatcher.register(
						Commands.literal("weird")
								.executes(ctx -> {
									ServerPlayer player = ctx.getSource().getPlayerOrException();
									return WeirdModPolymer.openWeirdModCatalog(player) ? 1 : 0;
								})
				);
				dispatcher.register(
						Commands.literal("items")
								.executes(ctx -> {
									ServerPlayer player = ctx.getSource().getPlayerOrException();
									return WeirdModPolymer.openWeirdModCatalog(player) ? 1 : 0;
								})
				);
		});
	}
}
