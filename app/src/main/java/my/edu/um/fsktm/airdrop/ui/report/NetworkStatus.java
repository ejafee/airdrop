package my.edu.um.fsktm.airdrop.ui.report;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;

public final class NetworkStatus {

    /** Shown after saving without internet (NFR 2). */
    public static final String SAVED_OFFLINE = "Saved offline. Will auto-sync when connected.";

    private NetworkStatus() { }

    /** VALIDATED means the internet really answers, not just that Wi-Fi is on (think campus login pages). */
    public static boolean isOnline(Context context) {
        ConnectivityManager manager = context.getSystemService(ConnectivityManager.class);
        NetworkCapabilities network = manager.getNetworkCapabilities(manager.getActiveNetwork());
        return network != null
                && network.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                && network.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
    }
}
