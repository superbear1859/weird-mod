package weird.modid;

/**
 * Runtime toggle for The Weird Guy character skin.
 */
public final class SkinConfig {
	private static volatile boolean weirdGuySkinEnabled = true;

	private SkinConfig() {
	}

	public static boolean isWeirdGuySkinEnabled() {
		return weirdGuySkinEnabled;
	}

	public static void setWeirdGuySkinEnabled(boolean enabled) {
		weirdGuySkinEnabled = enabled;
	}
}
