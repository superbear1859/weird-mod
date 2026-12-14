package weird.modid;

/**
 * Runtime toggles for The Weird Guy character skin and facial expression mode.
 */
public final class SkinConfig {
	public enum FaceMode {
		AUTO,
		RESTING,
		EXCITED
	}

	private static volatile boolean weirdGuySkinEnabled = true;
	private static volatile FaceMode faceMode = FaceMode.AUTO;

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
}
