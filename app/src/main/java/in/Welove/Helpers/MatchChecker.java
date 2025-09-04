package in.Welove.Helpers;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.bumptech.glide.Glide;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.makeramen.roundedimageview.RoundedImageView;

import in.Welove.HomeActivity;
import in.Welove.Message.messagingActivity;
import in.Welove.R;

public class MatchChecker {

    private Context context;

    public MatchChecker(Context context) {
        this.context = context;
    }
    public void checkForMatch(String otherUserId, String currentUserId) {
        DatabaseReference likesRef = FirebaseDatabase.getInstance().getReference()
                .child("users")
                .child(otherUserId)
                .child("likedList");

        likesRef.child(currentUserId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    // Notify both users about the match
                    NotificationHelper.sendUserActionNotification((Activity) context, otherUserId, "match");
                    NotificationHelper.addNotification(otherUserId, "match", "It's a match!", "You have found a match");
                    NotificationHelper.matchNotification(otherUserId, "match", "It's a match!", "You have found a match");

                    // Show match dialog
                    showMatchDialog(currentUserId, otherUserId);
                    saveMatchesToFirebase(currentUserId, otherUserId);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("MatchCheck", "Database error: " + error.getMessage());
            }
        });
    }
    private void showMatchDialog(String currentUserId, String otherUserId) {
        LayoutInflater inflater = LayoutInflater.from(context);
        View dialogView = inflater.inflate(R.layout.dialog_custom_match, null);

        // Find the RoundedImageView within the inflated view
        RoundedImageView currentUserImage = dialogView.findViewById(R.id.currentuserimage);
        RoundedImageView otherUserImage = dialogView.findViewById(R.id.otheruserimage);
        Button startChatButton = dialogView.findViewById(R.id.startchat);
        TextView keepSearchingText = dialogView.findViewById(R.id.keepsearching);

        loadUserImage(currentUserId, currentUserImage);
        loadUserImage(otherUserId, otherUserImage);

        if (context instanceof Activity && !((Activity) context).isFinishing()) {
            AlertDialog.Builder builder = new AlertDialog.Builder(context);
            builder.setView(dialogView);
            AlertDialog dialog = builder.create();
            if (dialog.getWindow() != null) {
                dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            }
            dialog.show();

            keepSearchingText.setOnClickListener(v -> {
                Intent intent = new Intent(context, HomeActivity.class);
                context.startActivity(intent);
                dialog.dismiss();
            });

            startChatButton.setOnClickListener(v -> {
                Intent intent = new Intent(context, messagingActivity.class);
                intent.putExtra("userid", otherUserId);
                context.startActivity(intent);
                dialog.dismiss();
            });
        }
    }
    private void loadUserImage(String userId, RoundedImageView imageView) {
        DatabaseReference userRef = FirebaseDatabase.getInstance().getReference()
                .child("users")
                .child(userId)
                .child("imageurl");

        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    String imageUrl = snapshot.getValue(String.class);
                    if (imageUrl != null) {
                        Glide.with(context)
                                .load(imageUrl)
                                .into(imageView);
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("ImageLoad", "Database error: " + error.getMessage());
            }
        });
    }
    private void saveMatchesToFirebase(String currentUserId, String otherUserId) {
        DatabaseReference currentUserRef = FirebaseDatabase.getInstance().getReference()
                .child("users")
                .child(currentUserId)
                .child("matches");
        DatabaseReference otherUserRef = FirebaseDatabase.getInstance().getReference()
                .child("users")
                .child(otherUserId)
                .child("matches");

        currentUserRef.child(otherUserId).setValue(true);
        otherUserRef.child(currentUserId).setValue(true);
    }
}
