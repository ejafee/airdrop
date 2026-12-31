package my.edu.um.fsktm.airdrop.ui.report;

/** The part of Universiti Malaya the app covers. Same limits as the main map. */
public final class CampusArea {

    public static final double FSKTM_LATITUDE = 3.1282;
    public static final double FSKTM_LONGITUDE = 101.6505;

    static final double NORTH = 3.140;
    static final double SOUTH = 3.110;
    static final double EAST = 101.670;
    static final double WEST = 101.642;

    private CampusArea() { }

    public static boolean contains(double latitude, double longitude) {
        return latitude >= SOUTH && latitude <= NORTH && longitude >= WEST && longitude <= EAST;
    }
}
