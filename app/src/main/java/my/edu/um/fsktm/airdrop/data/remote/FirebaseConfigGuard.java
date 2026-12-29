package my.edu.um.fsktm.airdrop.data.remote;

import android.content.Context;
import androidx.annotation.Nullable;
import com.google.firebase.FirebaseApp;
import java.util.List;
import my.edu.um.fsktm.airdrop.BuildConfig;

/**
 * Runtime guard detecting whether Firebase is configured with real credentials.
 * When google-services.json is missing or still uses "placeholder-project-id",
 * all data operations degrade cleanly to local Jetpack Room storage without crashing.
 */
public final class FirebaseConfigGuard {

    public static final String PLACEHOLDER_PROJECT_ID = "placeholder-project-id";

    private FirebaseConfigGuard() {}

    public static boolean isFirebaseConfigured(@Nullable Context context) {
        if (context == null) {
            return false;
        }
        try {
            Context appContext = context.getApplicationContext();
            List<FirebaseApp> apps = FirebaseApp.getApps(appContext);
            FirebaseApp app = (apps != null && !apps.isEmpty()) ? apps.get(0) : null;
            if (app == null && BuildConfig.FIREBASE_ENABLED) {
                app = FirebaseApp.initializeApp(appContext);
            }
            if (app == null || app.getOptions() == null) {
                return false;
            }
            String projectId = app.getOptions().getProjectId();
            if (projectId == null || projectId.trim().isEmpty()) {
                return false;
            }
            return !PLACEHOLDER_PROJECT_ID.equalsIgnoreCase(projectId.trim());
        } catch (Throwable ignored) {
            return false;
        }
    }
}
