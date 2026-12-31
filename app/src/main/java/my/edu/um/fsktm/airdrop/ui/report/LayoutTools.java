package my.edu.um.fsktm.airdrop.ui.report;

import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * Layout helpers that rely only on the agreed view IDs. The boxes around those views belong to the
 * UI branch and can change, so nothing here assumes what they look like.
 */
public final class LayoutTools {

    private LayoutTools() { }

    /** The biggest box around a view that contains none of the others, for example its whole card. */
    public static View sectionOf(View view, View root, View... others) {
        View section = view;
        while (section.getParent() != root) {
            ViewGroup parent = (ViewGroup) section.getParent();
            for (View other : others) {
                if (parent.findViewById(other.getId()) != null) return section;
            }
            section = parent;
        }
        return section;
    }

    /** Puts extra directly above anchor. */
    static void insertAbove(View anchor, View extra) {
        ViewGroup parent = (ViewGroup) anchor.getParent();
        int index = parent.indexOfChild(anchor);
        boolean isColumn = parent instanceof LinearLayout
                && ((LinearLayout) parent).getOrientation() == LinearLayout.VERTICAL;
        if (isColumn) {
            parent.addView(extra, index);
            return;
        }
        // Any other parent positions its children by itself, so both go in one column that takes the
        // anchor's place. It also takes the anchor's ID, because neighbours may be placed relative to it.
        LinearLayout column = new LinearLayout(anchor.getContext());
        column.setOrientation(LinearLayout.VERTICAL);
        column.setId(anchor.getId());
        anchor.setSaveEnabled(false); // two views with one ID would restore each other's state and crash
        ViewGroup.LayoutParams place = anchor.getLayoutParams();
        parent.removeView(anchor);
        column.addView(extra);
        column.addView(anchor, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, place.height));
        parent.addView(column, index, place);
    }

    /** Changes the text of a button. One that shows only an icon keeps it, and TalkBack reads the label. */
    static void relabel(View button, String label) {
        button.setContentDescription(label);
        if (button instanceof TextView && ((TextView) button).length() > 0) ((TextView) button).setText(label);
    }

    /** Android 15 draws the app behind the status bar, so push the content below it. */
    public static void padForStatusBar(View view) {
        int original = view.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            int statusBar = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
            v.setPadding(v.getPaddingLeft(), original + statusBar, v.getPaddingRight(), v.getPaddingBottom());
            return insets;
        });
        ViewCompat.requestApplyInsets(view);
    }

    /** Same, and also keeps the text box being typed in above the keyboard. */
    static void padForStatusBarAndKeyboard(View scroller) {
        int top = scroller.getPaddingTop();
        int bottom = scroller.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(scroller, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.statusBars());
            Insets keyboard = insets.getInsets(WindowInsetsCompat.Type.ime());
            int[] position = new int[2];
            v.getLocationInWindow(position);
            int spaceBelow = v.getRootView().getHeight() - position[1] - v.getHeight(); // the navigation bar
            v.setPadding(v.getPaddingLeft(), top + bars.top, v.getPaddingRight(),
                    bottom + Math.max(0, keyboard.bottom - spaceBelow));
            View focused = v.findFocus();
            if (keyboard.bottom > 0 && focused != null) {
                v.post(() -> focused.requestRectangleOnScreen(new Rect(0, 0, focused.getWidth(), focused.getHeight())));
            }
            return insets;
        });
        ViewCompat.requestApplyInsets(scroller);
    }
}
