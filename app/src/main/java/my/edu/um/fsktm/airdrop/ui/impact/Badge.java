package my.edu.um.fsktm.airdrop.ui.impact;

import java.util.Arrays;
import java.util.List;

/** One badge on the Impact screen. It unlocks when progress reaches the goal. */
final class Badge {

    final String title;
    final String rule;
    private final int progress;
    private final int goal;

    private Badge(String title, String rule, int progress, int goal) {
        this.title = title;
        this.rule = rule;
        this.progress = progress;
        this.goal = goal;
    }

    static List<Badge> listFor(int bottlesSaved, int streakDays, int fsktmUnitsUsed) {
        return Arrays.asList(
                new Badge("First Refill", "Save your first plastic bottle", bottlesSaved, 1),
                new Badge("Zero-Plastic Week", "Refill 7 days in a row", streakDays, 7),
                new Badge("FSKTM Pioneer", "Refill at 3 different FSKTM dispensers", fsktmUnitsUsed, 3),
                new Badge("Hydration Champion", "Save 100 plastic bottles", bottlesSaved, 100));
    }

    boolean isUnlocked() {
        return progress >= goal;
    }

    String progressText() {
        return Math.min(progress, goal) + "/" + goal;
    }
}
