package weird.modid;

/**
 * Runtime toggles for The Weird Guy character skin, facial expression mode, and armor display mode.
 */
public final class SkinConfig {
	public enum FaceMode {
		AUTO,
		RESTING,
		EXCITED
	}

	public enum ArmorMode {
		FITTED,
		HIDDEN
	}

	private static volatile boolean weirdGuySkinEnabled = false;
	private static volatile FaceMode faceMode = FaceMode.AUTO;
	private static volatile ArmorMode armorMode = ArmorMode.FITTED;

	private SkinConfig() {
	}

	public static boolean isWeirdGuySkinEnabled() {
		return weirdGuySkinEnabled;
	}

	public static void setWeirdGuySkinEnabled(boolean enabled) {
		weirdGuySkinEnabled = enabled;
	}

	public static FaceMode getFaceMode() {
		return faceMode;
	}

	public static void setFaceMode(FaceMode mode) {
		faceMode = mode;
	}

	public static ArmorMode getArmorMode() {
		return armorMode;
	}

	public static void setArmorMode(ArmorMode mode) {
		armorMode = mode;
	}
}
