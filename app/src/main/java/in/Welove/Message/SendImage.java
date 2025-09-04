package in.Welove.Message;

import android.content.ContentResolver;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.webkit.MimeTypeMap;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import com.bumptech.glide.Glide;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import in.Welove.BaseActivity;
import in.Welove.Helpers.NotificationHelper;
import in.Welove.R;


public class SendImage extends BaseActivity {

    private ImageView imageView;
    private Button sendButton;
    private FirebaseUser firebaseUser;
    private Uri fileUri;
    private TextView text;
    private ProgressBar progressBar;
    private String userid;
    private static final String TAG = "SendImage";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_send_image);

        userid = getIntent().getStringExtra("userid");
        imageView = findViewById(R.id.iv_sendimage);
        sendButton = findViewById(R.id.btn_send);
        text = findViewById(R.id.tv_dont);
        progressBar = findViewById(R.id.pb_sendImage);

        text.setVisibility(View.GONE);
        progressBar.setVisibility(View.GONE);
        firebaseUser = FirebaseAuth.getInstance().getCurrentUser();

        Intent intent = getIntent();
        if (intent != null) {
            String uriString = intent.getStringExtra("u");
            if (uriString != null) {
                fileUri = Uri.parse(uriString);
                Glide.with(this).load(fileUri).into(imageView);
            } else {
                Log.e(TAG, "No URI received");
                finish();
            }
        }

        sendButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (fileUri != null) {
                    text.setVisibility(View.VISIBLE);
                    progressBar.setVisibility(View.VISIBLE);
                    checkBlockingStatus(firebaseUser.getUid(), userid);
                } else {
                    Toast.makeText(SendImage.this, "No file selected", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void checkBlockingStatus(String currentUserId, String otherUserId) {
        DatabaseReference databaseReference = FirebaseDatabase.getInstance().getReference().child("users");

        databaseReference.child(otherUserId).child("blockedList").child(currentUserId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                        boolean isBlockedByOtherUser = dataSnapshot.exists();

                        databaseReference.child(currentUserId).child("blockedList").child(otherUserId)
                                .addListenerForSingleValueEvent(new ValueEventListener() {
                                    @Override
                                    public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                                        boolean isBlockedByCurrentUser = dataSnapshot.exists();

                                        if (isBlockedByOtherUser && isBlockedByCurrentUser) {
                                            showToast("You cannot send or receive messages from this user");
                                        } else if (isBlockedByOtherUser) {
                                            showToast("You cannot send messages, other user has blocked you");
                                        } else if (isBlockedByCurrentUser) {
                                            showToast("You cannot send messages, you have blocked this user");
                                        } else {
                                            uploadFile("image");
                                        }
                                    }

                                    @Override
                                    public void onCancelled(@NonNull DatabaseError databaseError) {
                                    }
                                });
                    }
                    @Override
                    public void onCancelled(@NonNull DatabaseError databaseError) {
                    }
                });
    }

    private void uploadFile(String type) {
        StorageReference storageReference = FirebaseStorage.getInstance().getReference("uploads");
        final StorageReference fileReference = storageReference.child(System.currentTimeMillis() + "." + getFileExtension(fileUri));

        fileReference.putFile(fileUri).addOnSuccessListener(new OnSuccessListener<UploadTask.TaskSnapshot>() {
            @Override
            public void onSuccess(UploadTask.TaskSnapshot taskSnapshot) {
                fileReference.getDownloadUrl().addOnSuccessListener(new OnSuccessListener<Uri>() {
                    @Override
                    public void onSuccess(Uri uri) {
                        String downloadUrl = uri.toString();
                        sendMessage(firebaseUser.getUid(), userid, downloadUrl, "image");
                        showToast("Image Sent");
                        finish();
                    }
                }).addOnFailureListener(e -> {
                    Log.e(TAG, "Error getting download URL", e);
                    showToast("Failed to get download URL");
                });
            }
        }).addOnFailureListener(e -> {
            Log.e(TAG, "Upload failed", e);
            showToast("Upload failed: " + e.getMessage());
        });
    }

    private String getFileExtension(Uri uri) {
        ContentResolver contentResolver = getContentResolver();
        MimeTypeMap mime = MimeTypeMap.getSingleton();
        return mime.getExtensionFromMimeType(contentResolver.getType(uri));
    }

    private void sendMessage(String sender, String receiver, String message, String type) {
        DatabaseReference reference = FirebaseDatabase.getInstance().getReference();
        String messageId = reference.child("users").child(sender).child("Chatlist").child(receiver).child("Chats").push().getKey();

        if (messageId != null) {
            long messageTimestamp = System.currentTimeMillis();
            long timestamp = System.currentTimeMillis();
            String date = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date(timestamp));

            HashMap<String, Object> hashMap = new HashMap<>();
            hashMap.put("sender", sender);
            hashMap.put("receiver", receiver);
            hashMap.put("message", message);
            hashMap.put("type", type);
            hashMap.put("isseen", false);
            hashMap.put("timestamp", timestamp);
            hashMap.put("date", date);

            reference.child("users").child(sender).child("Chatlist").child(receiver).child("Chats").child(messageId).setValue(hashMap);
            reference.child("users").child(receiver).child("Chatlist").child(sender).child("Chats").child(messageId).setValue(hashMap);

            reference.child("users").child(sender).child("Chatlist").child(receiver).child("timestamp1").setValue(messageTimestamp);
            reference.child("users").child(receiver).child("Chatlist").child(sender).child("timestamp1").setValue(messageTimestamp);
            DatabaseReference chatRef = reference.child("users").child(sender).child("Chatlist").child(receiver);
            chatRef.child("id").setValue(receiver);
            DatabaseReference chatRefReceiver = reference.child("users").child(receiver).child("Chatlist").child(sender);
            chatRefReceiver.child("id").setValue(sender);

            checkReceiverStatusAndSendNotifications(receiver, "image");
        }
    }
    private void checkReceiverStatusAndSendNotifications(String receiverId, String message) {
        DatabaseReference receiverRef = FirebaseDatabase.getInstance().getReference("users").child(receiverId);
        receiverRef.child("status").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (dataSnapshot.exists()) {
                    Boolean status = dataSnapshot.getValue(Boolean.class);
                    if (status == null || !status) {  // If status is false or null, send notification
                        NotificationHelper.sendUserActionNotification(SendImage.this, receiverId, "message");
                        NotificationHelper.addNotification(receiverId, "message", "New Message", "You have a new message.");
                        Log.d("Notification", "User is offline, notification sent.");
                    } else {
                        Log.e("Notification", "User is online, no notification sent.");
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e("Firebase", "Failed to check receiver status: " + databaseError.getMessage());
            }
        });
    }
    private void showToast(String message) {
        Toast.makeText(SendImage.this, message, Toast.LENGTH_SHORT).show();
    }
}
