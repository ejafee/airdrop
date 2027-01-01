package my.edu.um.fsktm.airdrop;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;

import android.app.UiAutomation;
import android.os.ParcelFileDescriptor;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.IOException;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * Espresso UI smoke test verifying MainActivity launches cleanly and the bottom navigation bar
 * switches across all 4 tabs (Map, Impact, Report, Admin) without crashing.
 */
@RunWith(AndroidJUnit4.class)
public class MainFlowEspressoTest {

    @Before
    public void grantLocationPermissions() throws IOException {
        String pkg = InstrumentationRegistry.getInstrumentation().getTargetContext().getPackageName();
        UiAutomation ui = InstrumentationRegistry.getInstrumentation().getUiAutomation();
        try (ParcelFileDescriptor fine = ui.executeShellCommand(
                "pm grant " + pkg + " android.permission.ACCESS_FINE_LOCATION")) {
            // Drain/close descriptor so pm grant completes cleanly
        }
        try (ParcelFileDescriptor coarse = ui.executeShellCommand(
                "pm grant " + pkg + " android.permission.ACCESS_COARSE_LOCATION")) {
            // Drain/close descriptor so pm grant completes cleanly
        }
    }

    @Test
    public void bottomNavigationSwitchesAcrossAllFourTabs() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            // Starts on MapFragment
            onView(withId(R.id.bottomNavView)).check(matches(isDisplayed()));
            onView(withId(R.id.osmdroidMapView)).check(matches(isDisplayed()));
            onView(withId(R.id.cardFsktmPreview)).check(matches(isDisplayed()));

            // Switch to Impact tab
            onView(withId(R.id.impactFragment)).perform(click());
            onView(withId(R.id.tvHeroBottlesSaved)).check(matches(isDisplayed()));

            // Switch to Report tab
            onView(withId(R.id.reportFragment)).perform(click());
            onView(withId(R.id.toggleReportMode)).check(matches(isDisplayed()));

            // Switch to Admin tab
            onView(withId(R.id.adminDashboardFragment)).perform(click());
            onView(withId(R.id.cardAiSummary)).check(matches(isDisplayed()));

            // Return to Map tab
            onView(withId(R.id.mapFragment)).perform(click());
            onView(withId(R.id.btnOpenFsktmDetail)).check(matches(isDisplayed()));
        }
    }
}
