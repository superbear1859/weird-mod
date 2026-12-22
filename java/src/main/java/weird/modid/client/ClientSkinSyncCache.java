package weird.modid.client;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import weird.modid.SkinConfig;

/**
 * Client-side cache of per-player Weird Guy skin states synchronized from a multiplayer server.
 * Empty in singleplayer (where local {@link SkinConfig} applies directly).
 */
public final class ClientSkinSyncCache {
	public record SyncedSkinState(boolean skinEnabled, SkinConfig.FaceMode faceMode, boolean excited) {
	}

	private static final Map<UUID, SyncedSkinState> STATES = new ConcurrentHashMap<>();
	private static volatile boolean serverSynced;

	private ClientSkinSyncCache() {
	}

	public static void update(UUID playerId, boolean skinEnabled, byte faceModeOrdinal, boolean excited) {
		if (playerId == null) {
			return;
		}
		SkinConfig.FaceMode[] modes = SkinConfig.FaceMode.values();
		SkinConfig.FaceMode mode = (faceModeOrdinal >= 0 && faceModeOrdinal < modes.length)
				? modes[faceModeOrdinal]
				: SkinConfig.FaceMode.AUTO;
		serverSynced = true;
		STATES.put(playerId, new SyncedSkinState(skinEnabled, mode, excited));
	}

	public static boolean isServerSynced() {
		return serverSynced;
	}

	public static SyncedSkinState get(UUID playerId) {
		return playerId != null ? STATES.get(playerId) : null;
	}

	public static void clear() {
		serverSynced = false;
		STATES.clear();
	}
}
