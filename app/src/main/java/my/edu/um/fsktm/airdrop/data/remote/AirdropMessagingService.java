package my.edu.um.fsktm.airdrop.data.remote;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;
import java.util.Map;

/**
 * Handles FR 2.3 ticket status notifications (SUBMITTED, ASSIGNED, RESOLVED) via FCM
 * and exposes a local notification fallback when FCM is not configured.
 */
public class AirdropMessagingService extends FirebaseMessagingService {

    private static final String TAG = "AirdropMessagingService";
    public static final String CHANNEL_ID_TICKET_UPDATES = "airdrop_ticket_updates";
    public static final String CHANNEL_NAME_TICKET_UPDATES = "Repair Ticket Updates";

    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
        Log.d(TAG, "FCM registration token refreshed.");
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage message) {
        super.onMessageReceived(message);
        Map<String, String> data = message.getData();
        String ticketId = data.get("ticketId");
        String status = data.get("status");
        String detail = data.get("body");

        if (message.getNotification() != null) {
            if (detail == null || detail.isEmpty()) {
                detail = message.getNotification().getBody();
            }
            if (ticketId == null || ticketId.isEmpty()) {
                ticketId = message.getNotification().getTitle();
            }
        }

        showLocalTicketStatusNotification(
                getApplicationContext(),
                ticketId != null ? ticketId : "Airdrop Ticket",
                status != null ? status : "UPDATED",
                detail != null ? detail : "Your water dispenser repair report has a new status update."
        );
    }

    public static void ensureNotificationChannel(@NonNull Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager == null) return;
            if (manager.getNotificationChannel(CHANNEL_ID_TICKET_UPDATES) == null) {
                NotificationChannel channel = new NotificationChannel(
                        CHANNEL_ID_TICKET_UPDATES,
                        CHANNEL_NAME_TICKET_UPDATES,
                        NotificationManager.IMPORTANCE_DEFAULT
                );
                channel.setDescription("Status updates for submitted UM water dispenser fault reports.");
                manager.createNotificationChannel(channel);
            }
        }
    }

    public static void showLocalTicketStatusNotification(
            @Nullable Context context,
            @NonNull String ticketId,
            @NonNull String status,
            @NonNull String detail
    ) {
        if (context == null) return;
        try {
            Context appContext = context.getApplicationContext();
            ensureNotificationChannel(appContext);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                int granted = ContextCompat.checkSelfPermission(
                        appContext,
                        Manifest.permission.POST_NOTIFICATIONS
                );
                if (granted != PackageManager.PERMISSION_GRANTED) {
                    Log.d(TAG, "POST_NOTIFICATIONS not granted; skipping notification for " + ticketId);
                    return;
                }
            }

            String title = "Ticket " + ticketId + " - " + status;
            NotificationCompat.Builder builder = new NotificationCompat.Builder(appContext, CHANNEL_ID_TICKET_UPDATES)
                    .setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setContentTitle(title)
                    .setContentText(detail)
                    .setStyle(new NotificationCompat.BigTextStyle().bigText(detail))
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    .setAutoCancel(true);

            int notificationId = Math.abs((ticketId + ":" + status).hashCode());
            NotificationManagerCompat.from(appContext).notify(notificationId, builder.build());
        } catch (Throwable t) {
            Log.w(TAG, "Unable to show local notification for ticket " + ticketId, t);
        }
    }
}
