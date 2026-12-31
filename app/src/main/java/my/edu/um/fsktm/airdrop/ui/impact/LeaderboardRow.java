package my.edu.um.fsktm.airdrop.ui.impact;

/** One line of the Leaderboard tab. Rank 0 marks a section heading. */
final class LeaderboardRow {

    final int rank;
    final String name;
    final String score;

    LeaderboardRow(int rank, String name, String score) {
        this.rank = rank;
        this.name = name;
        this.score = score;
    }

    static LeaderboardRow heading(String title) {
        return new LeaderboardRow(0, title, "");
    }

    boolean isHeading() {
        return rank == 0;
    }
}
