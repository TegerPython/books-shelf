package com.example.bookshelf.notifications;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.example.bookshelf.R;

/**
 * NotificationHelper.java — Centralized notification management
 *
 * Android 8.0 (API 26) introduced Notification Channels. ALL notifications
 * must be assigned to a channel. Channels let users control notification
 * behavior per-category in system settings.
 *
 * This helper class:
 *   1. Creates the notification channel once (safe to call multiple times)
 *   2. Provides static methods to show success/error notifications
 *
 * WHY a helper class?
 *   Keeps notification logic in one place — no duplicated code across Fragments.
 *   Easy to expand (add more notification types) without touching Fragment code.
 */
public class NotificationHelper {

    // Channel ID — unique string identifying our notification channel.
    // Users see this in Settings → App Notifications.
    public static final String CHANNEL_ID = "bookshelf_channel";

    // Notification IDs — each notification needs a unique int ID.
    // Using the same ID will UPDATE an existing notification instead of creating a new one.
    public static final int NOTIF_ID_SUCCESS = 1001;
    public static final int NOTIF_ID_ERROR   = 1002;

    /**
     * Creates the Notification Channel.
     * MUST be called before any notification is posted.
     * Safe to call every time the app starts — Android ignores duplicate channel creation.
     *
     * @param context  Application or Activity context
     */
    public static void createNotificationChannel(Context context) {
        // Notification Channels only exist on Android 8.0+ (API 26+)
        // On older devices, notifications work without channels.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = "BookShelf Notifications";
            String description = "Notifications for book loading status";

            // IMPORTANCE_DEFAULT = shows in status bar + makes sound
            // Options: IMPORTANCE_MIN, LOW, DEFAULT, HIGH, MAX
            int importance = NotificationManager.IMPORTANCE_DEFAULT;

            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, name, importance);
            channel.setDescription(description);

            // Register the channel with the system
            NotificationManager manager =
                    context.getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    /**
     * Shows a SUCCESS notification — called when books load successfully.
     *
     * @param context   Context to post the notification from
     * @param bookCount Number of books loaded (shown in the notification body)
     */
    public static void showSuccessNotification(Context context, int bookCount) {
        // Check POST_NOTIFICATIONS permission on Android 13+ (API 33+)
        if (!hasNotificationPermission(context)) return;

        // NotificationCompat.Builder is backwards-compatible with older API levels
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)  // System icon (safe fallback)
                .setContentTitle("Books Loaded!")
                .setContentText("Successfully loaded " + bookCount + " books.")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                // AUTO_CANCEL = notification disappears when the user taps it
                .setAutoCancel(true)
                // Style with BigTextStyle for longer text on expanded notification
                .setStyle(new NotificationCompat.BigTextStyle()
                        .bigText("Successfully fetched " + bookCount +
                                " books from Google Books. Tap a book to see its details."));

        NotificationManagerCompat manager = NotificationManagerCompat.from(context);
        manager.notify(NOTIF_ID_SUCCESS, builder.build());
    }

    /**
     * Shows an ERROR notification — called when the API fetch fails.
     *
     * @param context      Context to post the notification from
     * @param errorMessage The error message to display
     */
    public static void showErrorNotification(Context context, String errorMessage) {
        if (!hasNotificationPermission(context)) return;

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)  // Warning icon
                .setContentTitle("Failed to Load Books")
                .setContentText(errorMessage)
                .setPriority(NotificationCompat.PRIORITY_HIGH) // Higher priority for errors
                .setAutoCancel(true)
                .setStyle(new NotificationCompat.BigTextStyle()
                        .bigText("Error: " + errorMessage +
                                "\n\nPull down to refresh and try again."));

        NotificationManagerCompat manager = NotificationManagerCompat.from(context);
        manager.notify(NOTIF_ID_ERROR, builder.build());
    }

    /**
     * Checks if the app has permission to post notifications.
     * On Android < 13, POST_NOTIFICATIONS is always granted.
     * On Android 13+, the user must explicitly grant it at runtime.
     *
     * @param context  App context
     * @return true if we can post notifications
     */
    private static boolean hasNotificationPermission(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // API 33 (Android 13) introduced runtime notification permission
            return ContextCompat.checkSelfPermission(context,
                    android.Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED;
        }
        // Below Android 13 — permission is implicit
        return true;
    }
}
