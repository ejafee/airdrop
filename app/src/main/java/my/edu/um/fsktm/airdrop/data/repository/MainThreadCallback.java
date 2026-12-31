package my.edu.um.fsktm.airdrop.data.repository;

import android.os.Handler;
import android.os.Looper;
import androidx.annotation.Nullable;
import my.edu.um.fsktm.airdrop.model.Callback;

/**
 * Safely delivers repository callbacks on the Android main thread when available,
 * or directly in plain JVM test environments without a Main Looper.
 */
final class MainThreadCallback {

    private MainThreadCallback() {}

    static <T> void success(@Nullable Callback<T> cb, @Nullable T result) {
        if (cb == null) return;
        Looper mainLooper = Looper.getMainLooper();
        if (mainLooper != null && Looper.myLooper() != mainLooper) {
            new Handler(mainLooper).post(() -> cb.onSuccess(result));
        } else {
            cb.onSuccess(result);
        }
    }

    static <T> void error(@Nullable Callback<T> cb, String message) {
        if (cb == null) return;
        String safeMessage = message != null ? message : "Unknown error";
        Looper mainLooper = Looper.getMainLooper();
        if (mainLooper != null && Looper.myLooper() != mainLooper) {
            new Handler(mainLooper).post(() -> cb.onError(safeMessage));
        } else {
            cb.onError(safeMessage);
        }
    }
}
