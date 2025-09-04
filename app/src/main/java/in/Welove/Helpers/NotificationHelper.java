package in.Welove.Helpers;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import in.Welove.FCM.FcmNotificationSender;
import in.Welove.Model.Notification;
import in.Welove.Model.User;

public class NotificationHelper {

    private static final String TAG = "NotificationHelper";

    // Sends a user action notification
    public static void sendUserActionNotification(Context context, String targetedUserId, String actionType) {
        if (targetedUserId == null) {
            Log.e(TAG, "Targeted user ID is null");
            return;
        }
        String currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        if (currentUserId == null) {
            Log.e(TAG, "Current user ID is null");
            return;
        }
        DatabaseReference currentUserRef = FirebaseDatabase.getInstance().getReference("users").child(currentUserId);
        currentUserRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                User currentUser = dataSnapshot.getValue(User.class);
                if (currentUser == null) {
                    Log.e(TAG, "Current user data is null");
                    return;
                }
                String currentUserName = currentUser.getName();
                String notificationBody = generateNotificationMessage(currentUserName, actionType);
                DatabaseReference targetUserRef = FirebaseDatabase.getInstance().getReference("users").child(targetedUserId);
                targetUserRef.addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        User targetUser = snapshot.getValue(User.class);
                        if (targetUser == null) {
                            Log.e(TAG, "Target user data is null");
                            return;
                        }
                        String userToken = targetUser.getFcmToken();
                        if (userToken != null) {
                            Log.e(TAG, "FCM Token: " + userToken);
                            FcmNotificationSender fcmNotificationSender = new FcmNotificationSender(
                                    userToken,
                                    "Notification",
                                    notificationBody,
                                    context
                            );
                            fcmNotificationSender.sendNotification();
                        } else {
                            Log.e(TAG, "Target user FCM token is null");
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError databaseError) {
                        Log.e(TAG, "Failed to retrieve target user data", databaseError.toException());
                    }
                });
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Failed to retrieve current user data", databaseError.toException());
            }
        });
    }

    // Generates the notification message based on the action type
    private static String generateNotificationMessage(String userName, String actionType) {
        switch (actionType) {
            case "message":
                return "You have a new message from " + userName;
            case "audiocall":
                return "You have an incoming audio call from " + userName;
            case "videocall":
                return "You have a new video call from " + userName;
            case "liked":
                return userName + " has liked your profile";
            case "visited":
                return userName + " has visited your profile";
            case "match":
                return "You and " + userName + " have a new Connection!";
            default:
                return "You have a new notification from " + userName;
        }
    }

    // Adds a notification to Firebase for the targeted user
    public static void addNotification(String targetedUserId, String notificationType, String title, String body) {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            Log.e(TAG, "Current user is null");
            return;
        }

        String currentUserId = currentUser.getUid();
        if (targetedUserId == null || targetedUserId.isEmpty()) {
            Log.e(TAG, "Targeted user ID is invalid");
            return;
        }

        DatabaseReference userReference = FirebaseDatabase.getInstance().getReference("users").child(currentUserId);
        userReference.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                User currentUser = dataSnapshot.getValue(User.class);
                if (currentUser == null) {
                    Log.e(TAG, "Current user data is null");
                    return;
                }
                String currentUsername = currentUser.getName();
                String personalizedBody;
                switch (notificationType) {
                    case "liked":
                        personalizedBody = String.format("%s has liked your profile", currentUsername);
                        break;
                    case "visited":
                        personalizedBody = String.format("%s has visited your profile", currentUsername);
                        break;
                    case "match":
                        personalizedBody = String.format("You and %s have a new Connection!", currentUsername);
                        break;
                    case "message":
                        personalizedBody = String.format("You have a new message from %s", currentUsername);
                        break;
                    case "audiocall":
                        personalizedBody = String.format("You have an incoming audio call from %s", currentUsername);
                        break;
                    case "videocall":
                        personalizedBody = String.format("You have an incoming video call from %s", currentUsername);
                        break;
                    default:
                        personalizedBody = body;
                        break;
                }
                DatabaseReference notificationRef = FirebaseDatabase.getInstance()
                        .getReference("users")
                        .child(targetedUserId)
                        .child("Notifications")
                        .push();

                Notification notification = new Notification();
                notification.setNotificationId(notificationRef.getKey());
                notification.setTitle(title);
                notification.setBody(personalizedBody);
                notification.setNotificationType(notificationType);
                notification.setTimestamp(System.currentTimeMillis());
                notification.setSeen(false);
                notification.setOtheruserid(targetedUserId);
                notification.setCurrentuserid(currentUserId);
                notificationRef.setValue(notification).addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Log.d(TAG, "Notification recorded successfully");
                    } else {
                        Log.e(TAG, "Failed to record notification", task.getException());
                    }
                });
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Failed to fetch current user details", databaseError.toException());
            }
        });
    }
    public static void matchNotification(String targetedUserId, String notificationType, String title, String body) {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();

        if (currentUser == null) {
            Log.e("Notification", "Current user is null");
            return;
        }

        String currentUserId = currentUser.getUid();

        if (targetedUserId == null || targetedUserId.isEmpty()) {
            Log.e("Notification", "Targeted user ID is invalid");
            return;
        }

        DatabaseReference userReference = FirebaseDatabase.getInstance().getReference("users").child(targetedUserId);

        userReference.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                User user = dataSnapshot.getValue(User.class);
                if (currentUser == null) {
                    Log.e("Notification", "Current user data is null");
                    return;
                }

                String otherUsername = user.getName();
                String personalizedBody;

                switch (notificationType) {
                    case "match":
                        personalizedBody = String.format("You have found a new Connection with %s ", otherUsername);
                        break;
                    default:
                        personalizedBody = body; // Use the default body if type doesn't match
                        break;
                }

                DatabaseReference notificationRef = FirebaseDatabase.getInstance()
                        .getReference("users")
                        .child(currentUserId)
                        .child("Notifications")
                        .push(); // Generate a unique ID for the notification

                // Create a Notification object and set properties
                Notification notification = new Notification();
                notification.setNotificationId(notificationRef.getKey());
                notification.setTitle(title);
                notification.setBody(personalizedBody);
                notification.setNotificationType(notificationType);
                notification.setTimestamp(System.currentTimeMillis());
                notification.setSeen(false);
                notification.setOtheruserid(currentUserId);
                notification.setCurrentuserid(targetedUserId);

                // Push the notification to Firebase
                notificationRef.setValue(notification).addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Log.d("Notification", "Notification recorded successfully");
                    } else {
                        Log.e("Notification", "Failed to record notification", task.getException());
                    }
                });
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e("Notification", "Failed to fetch current user details", databaseError.toException());
            }
        });
    }

}
