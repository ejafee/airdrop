package my.edu.um.fsktm.airdrop.ui.report;

import android.os.Handler;
import android.os.Looper;
import androidx.annotation.Nullable;
import java.util.function.Consumer;
import my.edu.um.fsktm.airdrop.model.Callback;

/**
 * Moves an answer to the main thread. Room, Firebase and Gemini may call back from a background
 * thread, and Android crashes when a screen is changed from there. Only the first answer counts: a
 * repository may answer after saving and again after syncing, when the user is already doing something else.
 */
public final class UiCallback<T> implements Callback<T> {

    private static final Handler MAIN_THREAD = new Handler(Looper.getMainLooper());

    private final Consumer<T> onSuccess;
    private final Consumer<String> onError;
    private boolean answered; // only used on the main thread

    public UiCallback(Consumer<T> onSuccess, Consumer<String> onError) {
        this.onSuccess = onSuccess;
        this.onError = onError;
    }

    @Override
    public void onSuccess(T result) {
        answer(() -> onSuccess.accept(result));
    }

    @Override
    public void onError(@Nullable String message) {
        answer(() -> onError.accept(message == null ? "Please try again." : message));
    }

    private void answer(Runnable action) {
        MAIN_THREAD.post(() -> {
            if (answered) return;
            answered = true;
            action.run();
        });
    }
}
