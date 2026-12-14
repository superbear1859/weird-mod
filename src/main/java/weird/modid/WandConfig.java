package weird.modid;

/**
 * Runtime-tunable configuration values for the Pig Zombifier Wand.
 */
public final class WandConfig {
	public static final double DEFAULT_RANGE = 32.0;
	public static final double MIN_RANGE = 4.0;
	public static final double MAX_RANGE = 128.0;

	public static final int DEFAULT_COOLDOWN = 10;
	public static final int MIN_COOLDOWN = 0;
	public static final int MAX_COOLDOWN = 200;

	public static final double DEFAULT_RADIUS = 0.0;
	public static final double MIN_RADIUS = 0.0;
	public static final double MAX_RADIUS = 32.0;

	public static final int DEFAULT_SPARKLES = 35;
	public static final int MIN_SPARKLES = 5;
	public static final int MAX_SPARKLES = 200;

	private static volatile double range = DEFAULT_RANGE;
	private static volatile int cooldown = DEFAULT_COOLDOWN;
	private static volatile double radius = DEFAULT_RADIUS;
	private static volatile int sparkles = DEFAULT_SPARKLES;

	private WandConfig() {
	}

	public static double getRange() {
		return range;
	}

	public static double setRange(double value) {
		range = Math.clamp(value, MIN_RANGE, MAX_RANGE);
		return range;
	}

	public static int getCooldown() {
		return cooldown;
	}

	public static int setCooldown(int value) {
		cooldown = Math.clamp(value, MIN_COOLDOWN, MAX_COOLDOWN);
		return cooldown;
	}

	public static double getRadius() {
		return radius;
	}

	public static double setRadius(double value) {
		radius = Math.clamp(value, MIN_RADIUS, MAX_RADIUS);
		return radius;
	}

	public static int getSparkles() {
		return sparkles;
	}

	public static int setSparkles(int value) {
		sparkles = Math.clamp(value, MIN_SPARKLES, MAX_SPARKLES);
		return sparkles;
	}

	public static void reset() {
		range = DEFAULT_RANGE;
		cooldown = DEFAULT_COOLDOWN;
		radius = DEFAULT_RADIUS;
		sparkles = DEFAULT_SPARKLES;
	}
}
