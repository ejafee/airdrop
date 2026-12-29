package my.edu.um.fsktm.airdrop.sync;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.util.Log;
import androidx.annotation.NonNull;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Monitors connectivity changes and immediately triggers OfflineSyncWorker when signal returns
 * to meet NFR 2 (auto-sync queued drafts within <= 5 seconds of reconnection).
 */
public class NetworkMonitor {

    private static final String TAG = "NetworkMonitor";

    private final Context appContext;
    private final ConnectivityManager connectivityManager;
    private final AtomicBoolean registered = new AtomicBoolean(false);
    private final AtomicBoolean online = new AtomicBoolean(false);

    private final ConnectivityManager.NetworkCallback networkCallback = new ConnectivityManager.NetworkCallback() {
        @Override
        public void onAvailable(@NonNull Network network) {
            boolean wasOffline = !online.getAndSet(true);
            Log.d(TAG, "Network available (wasOffline=" + wasOffline + "); triggering immediate offline sync.");
            OfflineSyncWorker.enqueueImmediateSync(appContext);
        }

        @Override
        public void onCapabilitiesChanged(@NonNull Network network, @NonNull NetworkCapabilities capabilities) {
            boolean hasInternet = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
            if (hasInternet) {
                boolean wasOffline = !online.getAndSet(true);
                if (wasOffline) {
                    OfflineSyncWorker.enqueueImmediateSync(appContext);
                }
            }
        }

        @Override
        public void onLost(@NonNull Network network) {
            online.set(isOnline());
            Log.d(TAG, "Network lost; online=" + online.get());
        }
    };

    public NetworkMonitor(@NonNull Context context) {
        this.appContext = context.getApplicationContext();
        this.connectivityManager = (ConnectivityManager) appContext.getSystemService(Context.CONNECTIVITY_SERVICE);
        this.online.set(isOnline());
    }

    public void register() {
        if (connectivityManager == null) return;
        if (!registered.compareAndSet(false, true)) return;
        try {
            NetworkRequest request = new NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .build();
            connectivityManager.registerNetworkCallback(request, networkCallback);
        } catch (Throwable t) {
            registered.set(false);
            Log.w(TAG, "Unable to register NetworkCallback", t);
        }
    }

    public void unregister() {
        if (connectivityManager == null) return;
        if (!registered.compareAndSet(true, false)) return;
        try {
            connectivityManager.unregisterNetworkCallback(networkCallback);
        } catch (Throwable t) {
            Log.w(TAG, "Unable to unregister NetworkCallback", t);
        }
    }

    public boolean isOnline() {
        if (connectivityManager == null) return false;
        try {
            Network active = connectivityManager.getActiveNetwork();
            if (active == null) return false;
            NetworkCapabilities caps = connectivityManager.getNetworkCapabilities(active);
            return caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
        } catch (Throwable ignored) {
            return false;
        }
    }
}
