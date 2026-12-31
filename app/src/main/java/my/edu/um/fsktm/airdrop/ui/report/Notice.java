package my.edu.um.fsktm.airdrop.ui.report;

import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.widget.Toast;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import com.google.android.material.snackbar.Snackbar;
import my.edu.um.fsktm.airdrop.R;

/** Short messages at the bottom of the screen. */
public final class Notice {

    private Notice() { }

    /** Shows the message where the user is looking: inside a pop-up sheet, or on the screen. */
    public static void show(Fragment fragment, String message) {
        if (fragment instanceof DialogFragment) {
            create(fragment.requireView(), message).show();
        } else {
            show(fragment.requireActivity(), message);
        }
    }

    /** Shows the message just above the bottom navigation bar. */
    public static void show(Activity activity, String message) {
        Snackbar bar = create(activity.findViewById(android.R.id.content), message);
        View navigation = activity.findViewById(R.id.bottomNavView);
        if (navigation != null && navigation.isShown()) bar.setAnchorView(navigation);
        bar.show();
    }

    /** For when a sheet or another app may cover this screen, which would hide a snackbar. */
    public static void showOnTop(Context context, String message) {
        Toast.makeText(context, message, Toast.LENGTH_LONG).show();
    }

    private static Snackbar create(View view, String message) {
        return Snackbar.make(view, message, Snackbar.LENGTH_LONG).setTextMaxLines(4);
    }
}
