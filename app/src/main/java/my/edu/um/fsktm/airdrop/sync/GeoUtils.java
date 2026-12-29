package my.edu.um.fsktm.airdrop.sync;

/**
 * Pure-Java geographic distance helpers so JVM JUnit 4 tests can run without Robolectric.
 */
public final class GeoUtils {

    public static final double EARTH_RADIUS_METERS = 6371000.0;
    public static final double DUPLICATE_MERGE_RADIUS_METERS = 5.0;

    private GeoUtils() {}

    /**
     * Computes great-circle distance in meters between two WGS-84 coordinates using the Haversine formula.
     */
    public static double haversineMeters(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double radLat1 = Math.toRadians(lat1);
        double radLat2 = Math.toRadians(lat2);

        double sinHalfLat = Math.sin(dLat / 2.0);
        double sinHalfLng = Math.sin(dLng / 2.0);
        double a = (sinHalfLat * sinHalfLat)
                + Math.cos(radLat1) * Math.cos(radLat2) * (sinHalfLng * sinHalfLng);
        double c = 2.0 * Math.atan2(Math.sqrt(a), Math.sqrt(Math.max(0.0, 1.0 - a)));
        return EARTH_RADIUS_METERS * c;
    }

    public static boolean isWithinMeters(double lat1, double lng1, double lat2, double lng2, double maxMeters) {
        return haversineMeters(lat1, lng1, lat2, lng2) <= maxMeters;
    }

    public static boolean isWithinMergeRadius(double lat1, double lng1, double lat2, double lng2) {
        return isWithinMeters(lat1, lng1, lat2, lng2, DUPLICATE_MERGE_RADIUS_METERS);
    }
}
