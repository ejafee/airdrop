package my.edu.um.fsktm.airdrop.data.remote;

import android.content.Context;
import android.net.Uri;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import java.io.File;
import java.io.InputStream;
import java.util.concurrent.TimeUnit;
import my.edu.um.fsktm.airdrop.data.local.AirdropDatabase;
import my.edu.um.fsktm.airdrop.model.Callback;

/**
 * Uploads local verification photos and post-repair photos to Firebase Storage.
 * Falls back cleanly to the local path when Firebase is unconfigured or offline.
 */
public class StorageHelper {

    public static final String PATH_VERIFICATION_PHOTOS = "verification_photos";
    public static final String PATH_POST_REPAIR_PHOTOS = "post_repair_photos";
    public static final String PATH_PANORAMAS = "panoramas";

    private static final long UPLOAD_TIMEOUT_SECONDS = 15L;

    private final Context appContext;

    public StorageHelper(@NonNull Context context) {
        this.appContext = context.getApplicationContext();
    }

    public static boolean isRemoteUrl(@Nullable String pathOrUrl) {
        if (pathOrUrl == null) return false;
        String trimmed = pathOrUrl.trim().toLowerCase();
        return trimmed.startsWith("https://") || trimmed.startsWith("http://");
    }

    @NonNull
    public String uploadVerificationPhotoBlocking(@NonNull String requestId, @Nullable String localPhotoPath) throws Exception {
        return uploadBlocking(PATH_VERIFICATION_PHOTOS + "/" + requestId + ".jpg", localPhotoPath);
    }

    @NonNull
    public String uploadPostRepairPhotoBlocking(@NonNull String ticketId, @Nullable String localPhotoPath) throws Exception {
        return uploadBlocking(PATH_POST_REPAIR_PHOTOS + "/" + ticketId + ".jpg", localPhotoPath);
    }

    @Nullable
    public String uploadOptionalPanoramaBlocking(@NonNull String requestId, @Nullable String localPath) throws Exception {
        if (localPath == null || localPath.trim().isEmpty()) {
            return localPath;
        }
        return uploadBlocking(PATH_PANORAMAS + "/" + requestId + ".jpg", localPath);
    }

    public void uploadVerificationPhotoAsync(
            @NonNull String requestId,
            @Nullable String localPhotoPath,
            @NonNull Callback<String> cb
    ) {
        AirdropDatabase.DATABASE_WRITE_EXECUTOR.execute(() -> {
            try {
                String url = uploadVerificationPhotoBlocking(requestId, localPhotoPath);
                cb.onSuccess(url);
            } catch (Exception e) {
                cb.onError(e.getMessage() != null ? e.getMessage() : "Verification photo upload failed.");
            }
        });
    }

    public void uploadPostRepairPhotoAsync(
            @NonNull String ticketId,
            @Nullable String localPhotoPath,
            @NonNull Callback<String> cb
    ) {
        AirdropDatabase.DATABASE_WRITE_EXECUTOR.execute(() -> {
            try {
                String url = uploadPostRepairPhotoBlocking(ticketId, localPhotoPath);
                cb.onSuccess(url);
            } catch (Exception e) {
                cb.onError(e.getMessage() != null ? e.getMessage() : "Post-repair photo upload failed.");
            }
        });
    }

    @NonNull
    private String uploadBlocking(@NonNull String remotePath, @Nullable String localPathOrUri) throws Exception {
        if (localPathOrUri == null || localPathOrUri.trim().isEmpty()) {
            return "";
        }
        String trimmed = localPathOrUri.trim();
        if (isRemoteUrl(trimmed)) {
            return trimmed;
        }
        if (!FirebaseConfigGuard.isFirebaseConfigured(appContext)) {
            return trimmed;
        }

        StorageReference ref = FirebaseStorage.getInstance().getReference().child(remotePath);
        if (trimmed.startsWith("content://")) {
            Uri contentUri = Uri.parse(trimmed);
            try (InputStream inputStream = appContext.getContentResolver().openInputStream(contentUri)) {
                if (inputStream == null) {
                    return trimmed;
                }
                Tasks.await(ref.putStream(inputStream), UPLOAD_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            }
        } else {
            File file = trimmed.startsWith("file://")
                    ? new File(Uri.parse(trimmed).getPath() != null ? Uri.parse(trimmed).getPath() : trimmed)
                    : new File(trimmed);
            if (!file.exists() || !file.isFile()) {
                return trimmed;
            }
            Tasks.await(ref.putFile(Uri.fromFile(file)), UPLOAD_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        }

        Uri downloadUri = Tasks.await(ref.getDownloadUrl(), UPLOAD_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        return downloadUri != null ? downloadUri.toString() : trimmed;
    }
}
