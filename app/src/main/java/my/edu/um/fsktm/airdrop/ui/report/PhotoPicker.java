package my.edu.um.fsktm.airdrop.ui.report;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.util.Log;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.resource.bitmap.DownsampleStrategy;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Gets one photo from the camera or the gallery and copies it into the app's own storage as a
 * smaller JPEG. The copy matters: the app may read a gallery photo only for a short time, but an
 * offline report can be uploaded hours later.
 */
public final class PhotoPicker {

    private static final ExecutorService BACKGROUND = Executors.newSingleThreadExecutor();
    private static final Handler MAIN_THREAD = new Handler(Looper.getMainLooper());
    private static final String CAMERA_URI = "camera_uri_";
    private static final int JPEG_QUALITY = 85;

    private final Fragment fragment;
    private final String folder;
    private final int longestSidePx;
    private final Consumer<File> onPhoto;
    private final ActivityResultLauncher<PickVisualMediaRequest> gallery;
    private final ActivityResultLauncher<Uri> camera;
    private final ActivityResultLauncher<String> askCamera;
    @Nullable private Uri cameraUri; // where the camera app is writing right now

    /** Create this as a field of the fragment: Android wants launchers registered before it starts. */
    public PhotoPicker(Fragment fragment, String folder, int longestSidePx, Consumer<File> onPhoto) {
        this.fragment = fragment;
        this.folder = folder;
        this.longestSidePx = longestSidePx;
        this.onPhoto = onPhoto;
        gallery = fragment.registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
            if (uri != null) copy(uri, false);
        });
        camera = fragment.registerForActivityResult(new TakePhoto(), this::cameraClosed);
        askCamera = fragment.registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
            if (granted) {
                openCamera();
            } else {
                Notice.showOnTop(fragment.requireContext(),
                        "Camera is off for Airdrop. Choose a photo from your gallery instead.");
                openGallery();
            }
        });
    }

    /** Offers camera or gallery. */
    public void choose() {
        // Before Android 10 the camera can only save through storage access this app does not ask for.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            openGallery();
            return;
        }
        new MaterialAlertDialogBuilder(fragment.requireContext())
                .setItems(new String[] {"Take a photo", "Choose from gallery"}, (dialog, choice) -> {
                    if (choice == 0) {
                        askCamera.launch(Manifest.permission.CAMERA); // answers at once if already allowed
                    } else {
                        openGallery();
                    }
                })
                .show();
    }

    public void openGallery() {
        gallery.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
    }

    private void openCamera() {
        ContentValues details = new ContentValues();
        details.put(MediaStore.Images.Media.DISPLAY_NAME, "airdrop_" + UUID.randomUUID() + ".jpg");
        details.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
        cameraUri = resolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, details);
        if (cameraUri == null) { // the phone's photo storage failed
            openGallery();
            return;
        }
        try {
            camera.launch(cameraUri);
        } catch (ActivityNotFoundException noCameraApp) {
            cameraClosed(false);
            openGallery();
        }
    }

    private void cameraClosed(boolean photoTaken) {
        if (cameraUri == null) return;
        if (photoTaken) {
            copy(cameraUri, true);
        } else {
            resolver().delete(cameraUri, null, null);
        }
        cameraUri = null;
    }

    // Glide shrinks the photo and turns it upright. JPEG re-encoding also drops the hidden GPS tag.
    private void copy(Uri source, boolean deleteSource) {
        Context app = fragment.requireContext().getApplicationContext();
        File target = new File(new File(app.getNoBackupFilesDir(), folder), UUID.randomUUID() + ".jpg");
        BACKGROUND.execute(() -> {
            boolean copied = false;
            try {
                Bitmap photo = Glide.with(app).asBitmap().load(source)
                        .downsample(DownsampleStrategy.CENTER_INSIDE)
                        .diskCacheStrategy(DiskCacheStrategy.NONE) // no second copy that nobody deletes
                        .submit(longestSidePx, longestSidePx).get();
                File parent = target.getParentFile();
                if (!parent.isDirectory() && !parent.mkdirs()) throw new IOException("Cannot create " + parent);
                try (OutputStream out = new FileOutputStream(target)) {
                    copied = photo.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out);
                }
            } catch (ExecutionException | InterruptedException | IOException e) {
                Log.w("PhotoPicker", "Could not copy the photo", e);
            }
            if (deleteSource) app.getContentResolver().delete(source, null, null);
            boolean done = copied;
            MAIN_THREAD.post(() -> {
                if (done) {
                    onPhoto.accept(target);
                } else if (fragment.isAdded()) {
                    Notice.show(fragment, "That photo could not be opened. Try another one.");
                }
            });
        });
    }

    /** Lets the camera app write into our file. Android 18 stops giving this permission by itself. */
    private static final class TakePhoto extends ActivityResultContracts.TakePicture {
        @NonNull
        @Override
        public Intent createIntent(@NonNull Context context, @NonNull Uri target) {
            Intent intent = super.createIntent(context, target);
            intent.setClipData(ClipData.newRawUri("", target));
            return intent.addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        }
    }

    private ContentResolver resolver() {
        return fragment.requireContext().getContentResolver();
    }

    /** Android may close the app while the camera is open, so the fragment saves this too. */
    public void saveState(Bundle out) {
        out.putParcelable(CAMERA_URI + folder, cameraUri);
    }

    @SuppressWarnings("deprecation") // the replacement needs Android 13
    public void restoreState(@Nullable Bundle saved) {
        if (saved != null) cameraUri = saved.getParcelable(CAMERA_URI + folder);
    }
}
