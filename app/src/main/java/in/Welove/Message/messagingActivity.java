package in.Welove.Message;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.media.MediaRecorder;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.PopupWindow;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.work.Data;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import com.airbnb.lottie.LottieAnimationView;
import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.ChildEventListener;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.vanniktech.emoji.EmojiManager;
import com.vanniktech.emoji.EmojiPopup;
import com.vanniktech.emoji.google.GoogleEmojiProvider;

import java.io.ByteArrayOutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import de.hdodenhof.circleimageview.CircleImageView;
import in.Welove.Adapter.MessageAdapter;
import in.Welove.BaseActivity;
import in.Welove.DeleteMessageWorker;
import in.Welove.Model.Chat;
import in.Welove.Model.User;
import in.Welove.Helpers.NotificationHelper;
import in.Welove.Profile.ProfileActivity;
import in.Welove.R;

public class messagingActivity  extends BaseActivity {

    private static final int PICK_IMAGE = 101;
    private static final int REQUEST_IMAGE_CAPTURE = 102;
    CircleImageView profile_image;
    TextView username, blockedText, lastSeen, online;
    CardView Recording;
    EditText editText;
    ImageView more;
    RecyclerView recyclerView_c;
    DatabaseReference reference, typingRef, transactionsRef;
    MessageAdapter messageAdapter;
    LinearLayout msgData;
    List<Chat> mchat;
    LottieAnimationView animation_view;
    FirebaseUser currentUser;
    private String otherUser;
    private Context mContext;
    private MediaRecorder mediaRecorder;
    private String audioFilePath;


    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_messaging);
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> onBackPressed());
        EmojiManager.install(new GoogleEmojiProvider());
        initializeViews();
        SharedPreferences preferences = getSharedPreferences("ChatSettings", MODE_PRIVATE);
        int savedBackground = preferences.getInt("chat_background", R.color.white);
        ConstraintLayout rootView = findViewById(R.id.root_view);
        if (otherUser == null) {
            Log.e("messagingActivity", "UserID is null");
            return;
        } else {
            Log.d("messagingActivity", "UserID: " + otherUser);
        }
        rootView.setBackgroundResource(savedBackground);
        EmojiManager.install(new GoogleEmojiProvider());
        Recording=findViewById(R.id.recordingTextView);
        Recording.setVisibility(View.GONE);
        setOnClicklisteners();
        loadUserData(otherUser);
        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        reference = FirebaseDatabase.getInstance().getReference("users").child(otherUser);
        typingRef = FirebaseDatabase.getInstance().getReference("typing");
        animation_view.setAnimation("animation.json");
    }

    private void setOnClicklisteners() {
        more.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                isUserBlocked(currentUser.getUid(), otherUser, new BlockCheckCallback() {
                    @Override
                    public void onResult(boolean isBlocked) {
                        PopupMenu popupMenu = new PopupMenu(mContext, view);
                        popupMenu.inflate(R.menu.chat_menu);
                        popupMenu.getMenu().findItem(R.id.block).setVisible(!isBlocked);
                        popupMenu.getMenu().findItem(R.id.unblock).setVisible(isBlocked);
                        popupMenu.setOnMenuItemClickListener(item -> {
                            int itemId = item.getItemId();
                            if (itemId == R.id.block) {
                                addToBlockedList(otherUser);
                                Toast.makeText(messagingActivity.this, "You blocked this user", Toast.LENGTH_SHORT).show();
                                return true;
                            } else if (itemId == R.id.unblock) {
                                removeFromBlockedList(otherUser);
                                Toast.makeText(messagingActivity.this, "You unblocked this user", Toast.LENGTH_SHORT).show();
                                return true;
                            } else if (itemId == R.id.back_ground) {
                                showBackgroundSelectionDialog();
                                return true;
                            } else if (itemId == R.id.Report) {
                                Toast.makeText(messagingActivity.this, "Report Clicked", Toast.LENGTH_SHORT).show();
                                sendEmailToAdmin("Reporting User", "Please provide details about the report here .Why you want repor this user.mention user's Username and Dob.");

                                return true;
                            } else {
                                return false;
                            }
                        });
                        popupMenu.show();
                    }
                });
            }
        });

        profile_image.setOnClickListener(v -> {
            Intent intent = new Intent(messagingActivity.this, ProfileActivity.class);
            intent.putExtra("publisherid", otherUser); // Pass the data
            startActivity(intent); // Start the ProfileActivity
        });
    }

    private void initializeViews() {
        mContext = this;
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setTitle("");
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        toolbar.setNavigationOnClickListener(v -> startActivity(new Intent(messagingActivity.this, MessageActivity.class).setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)));

        recyclerView_c = findViewById(R.id.recycler_view_c);
        recyclerView_c.setHasFixedSize(true);
        LinearLayoutManager linearLayoutManager = new LinearLayoutManager(getApplicationContext());
        linearLayoutManager.setStackFromEnd(true);
        recyclerView_c.setLayoutManager(linearLayoutManager);
        online = findViewById(R.id.online);
        lastSeen = findViewById(R.id.lastSeen);
        profile_image = findViewById(R.id.profile_image);
        username = findViewById(R.id.username);
        animation_view = findViewById(R.id.animation_view);
        animation_view.setVisibility(View.GONE);
        editText = findViewById(R.id.send_msg);
        editText.setFocusableInTouchMode(true);
        editText.setFocusable(true);
        editText.setEnabled(true);
        editText.setVisibility(View.VISIBLE);
        more = findViewById(R.id.more);
        blockedText = findViewById(R.id.blockedText);
        msgData = findViewById(R.id.msgData);
        recyclerView_c.setVisibility(View.VISIBLE);
        msgData.setVisibility(View.VISIBLE);
        more.setVisibility(View.VISIBLE);
        blockedText.setVisibility(View.GONE);
        otherUser = getIntent().getStringExtra("userid");
    }

    private void showBackgroundSelectionDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_background_selection, null);
        builder.setView(dialogView);
        AlertDialog dialog = builder.create();
        dialog.getWindow().setBackgroundDrawableResource(R.drawable.background_transparent);
        dialogView.findViewById(R.id.background).setOnClickListener(v -> {
            changeChatBackground(R.drawable.chatbackground);
            dialog.dismiss();
        });
        dialogView.findViewById(R.id.background1).setOnClickListener(v -> {
            changeChatBackground(R.drawable.chatbackground1);
            dialog.dismiss();
        });
        dialogView.findViewById(R.id.background2).setOnClickListener(v -> {
            changeChatBackground(R.drawable.chatbackground2);
            dialog.dismiss();
        });
        dialogView.findViewById(R.id.background3).setOnClickListener(v -> {
            changeChatBackground(R.drawable.chatbackground3);
            dialog.dismiss();
        });
        dialogView.findViewById(R.id.background4).setOnClickListener(v -> {
            changeChatBackground(R.drawable.chatbackground4);
            dialog.dismiss();
        });
        dialogView.findViewById(R.id.background5).setOnClickListener(v -> {
            changeChatBackground(R.drawable.chatbackground5);
            dialog.dismiss();
        });
        dialogView.findViewById(R.id.background6).setOnClickListener(v -> {
            changeChatBackground(R.drawable.chatbackground6);
            dialog.dismiss();
        });
        dialogView.findViewById(R.id.background7).setOnClickListener(v -> {
            changeChatBackground(R.drawable.chatbackground7);
            dialog.dismiss();
        });
        dialogView.findViewById(R.id.background8).setOnClickListener(v -> {
            changeChatBackground(R.color.white);
            dialog.dismiss();
        });
        dialog.show();
    }
    private void changeChatBackground(int backgroundResId) {
        ImageView rootView = findViewById(R.id.backgroundview);
        rootView.setBackgroundResource(backgroundResId);
        SharedPreferences preferences = getSharedPreferences("ChatSettings", MODE_PRIVATE);
        SharedPreferences.Editor editor = preferences.edit();
        editor.putInt("chat_background", backgroundResId);
        editor.apply();
        recreate();
    }
    private void sendEmailToAdmin(String subject, String body) {
        String adminEmail = "vishalods225@gmail.com";
        Intent emailIntent = new Intent(Intent.ACTION_SENDTO);
        emailIntent.setData(Uri.parse("mailto:"));
        emailIntent.putExtra(Intent.EXTRA_EMAIL, new String[]{adminEmail});
        emailIntent.putExtra(Intent.EXTRA_SUBJECT, subject);
        emailIntent.putExtra(Intent.EXTRA_TEXT, body);
        emailIntent.setPackage("com.google.android.gm");

        try {
            startActivity(emailIntent);
        } catch (android.content.ActivityNotFoundException ex) {
            Toast.makeText(this, "Gmail app is not installed", Toast.LENGTH_SHORT).show();
        }
    }
    private void isUserBlocked(String currentUserId, String otherUserId, BlockCheckCallback callback) {
        DatabaseReference databaseReference = FirebaseDatabase.getInstance().getReference().child("users");
        databaseReference.child(currentUserId).child("blocksList").child(otherUserId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                callback.onResult(dataSnapshot.exists());
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                callback.onResult(false);
            }
        });
    }
    private void addToBlockedList(String userId) {
        String currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        DatabaseReference databaseReference = FirebaseDatabase.getInstance().getReference().child("users");
        databaseReference.child(currentUserId).child("blocksList").child(userId).setValue(true);
        databaseReference.child(userId).child("blockedList").child(currentUserId).setValue(true);
    }
    private void removeFromBlockedList(String userId) {
        String currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        DatabaseReference databaseReference = FirebaseDatabase.getInstance().getReference().child("users");
        databaseReference.child(currentUserId).child("blocksList").child(userId).removeValue();
        databaseReference.child(userId).child("blockedList").child(currentUserId).removeValue();
    }
    private void loadUserData(final String userid) {
        DatabaseReference reference = FirebaseDatabase.getInstance().getReference().child("users").child(userid);

        reference.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                User user = dataSnapshot.getValue(User.class);
                if (user != null) {
                    username.setText(user.getName());
                    if (!isFinishing() && !isDestroyed()) {
                        if ("default".equals(user.getImageurl())) {
                            profile_image.setImageResource(R.drawable.defaultimage);
                        } else {
                            Glide.with(messagingActivity.this).load(user.getImageurl()).into(profile_image);
                        }
                    }
                    readMessages(currentUser.getUid(), userid, user.getImageurl());
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Toast.makeText(messagingActivity.this, "Failed to load user data", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void checkBlockingStatus(String currentUserId, String otherUserId) {
        DatabaseReference databaseReference = FirebaseDatabase.getInstance().getReference().child("users");
        databaseReference.child(otherUserId).child("blockedList").child(currentUserId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                boolean isBlockedByOtherUser = dataSnapshot.exists();
                databaseReference.child(currentUserId).child("blockedList").child(otherUserId).addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                        boolean isBlockedByCurrentUser = dataSnapshot.exists();
                        if (isBlockedByOtherUser && isBlockedByCurrentUser) {
                            updateUIForBlockedState(true, true);
                        } else if (isBlockedByOtherUser) {
                            updateUIForBlockedState(true, false);
                        } else updateUIForBlockedState(false, isBlockedByCurrentUser);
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
    private void updateUIForBlockedState(boolean isBlockedByOtherUser, boolean isBlockedByCurrentUser) {
        if (isBlockedByOtherUser && isBlockedByCurrentUser) {
            // Both users have blocked each other
            recyclerView_c.setVisibility(View.GONE);
            msgData.setVisibility(View.GONE);
            blockedText.setVisibility(View.VISIBLE);
            blockedText.setText("You both have blocked each other. Messaging is disabled.");
            editText.setEnabled(false);
        } else if (isBlockedByOtherUser) {
            // The current user is blocked by the other user
            recyclerView_c.setVisibility(View.GONE);
            msgData.setVisibility(View.GONE);
            blockedText.setVisibility(View.VISIBLE);
            blockedText.setText("You have blocked this user. You can't send or receive messages.");
            editText.setEnabled(false);
        } else if (isBlockedByCurrentUser) {
            // The current user has blocked the other user
            recyclerView_c.setVisibility(View.GONE);
            msgData.setVisibility(View.GONE);
            blockedText.setVisibility(View.VISIBLE);
            blockedText.setText("You are blocked by the other user. They can't send or receive messages from you.");
            editText.setEnabled(false);
        } else {
            // No one has blocked anyone
            recyclerView_c.setVisibility(View.VISIBLE);
            msgData.setVisibility(View.VISIBLE);
            blockedText.setVisibility(View.GONE);
            editText.setEnabled(true);
        }
    }

    private void setupSendMessageButton(final String userid) {
        final EditText editText = findViewById(R.id.send_msg);

        editText.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_UP) {
                // Check for clicks on the drawableRight
                int drawableRightWidth = editText.getCompoundDrawables()[2] != null ? editText.getCompoundDrawables()[2].getBounds().width() : 0;
                if (event.getX() >= (editText.getWidth() - drawableRightWidth - editText.getPaddingRight())) {
                    // Handle the send button click
                    String msg = editText.getText().toString().trim();
                    if (!msg.equals("")) {
                        sendMessage(currentUser.getUid(), userid, msg, "text");
                    } else {
                        Toast.makeText(messagingActivity.this, "You can't send an empty message", Toast.LENGTH_SHORT).show();
                    }
                    editText.setText("");
                    typingRef.child(currentUser.getUid()).child(userid).removeValue();
                    return true;
                }
                // Check for clicks on the drawableLeft
                int drawableLeftWidth = editText.getCompoundDrawables()[0] != null ? editText.getCompoundDrawables()[0].getBounds().width() : 0;
                if (event.getX() <= (drawableLeftWidth + editText.getPaddingLeft())) {
                    // Inflate the custom popup layout
                    LayoutInflater inflater = getLayoutInflater();
                    View popupView = inflater.inflate(R.layout.dialog_select_option, null);
                    // Create the PopupWindow
                    PopupWindow popupWindow = new PopupWindow(popupView,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            true);
                    // Set click listeners for the buttons in the popup
                    ImageView cameraOption = popupView.findViewById(R.id.camera);
                    ImageView galleryOption = popupView.findViewById(R.id.gallerys);
                    ImageView emojiOption = popupView.findViewById(R.id.emoji);

                    cameraOption.setOnClickListener(view -> {
                        Intent captureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
                        startActivityForResult(captureIntent, REQUEST_IMAGE_CAPTURE);
                        popupWindow.dismiss();
                    });
                    galleryOption.setOnClickListener(view -> {
                        // Handle gallery option click
                        openGallery();
                        popupWindow.dismiss();
                    });
                    emojiOption.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            EditText editText = findViewById(R.id.send_msg);
                            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                            imm.showSoftInput(editText, InputMethodManager.SHOW_IMPLICIT);
                            View rootView = findViewById(R.id.root_view); // root_view is the parent view of your layout
                            //editText.requestFocus();
                            EmojiPopup emojiPopup = EmojiPopup.Builder.fromRootView(rootView)
                                    .build(editText); // Attach it to your EditText
                            emojiPopup.toggle();

                            if (popupWindow != null && popupWindow.isShowing()) {
                                popupWindow.dismiss();
                            }
                        }
                    });
                    // Show the popup window
                    popupWindow.setElevation(10);
                    popupWindow.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                    int[] location = new int[2];
                    msgData.getLocationOnScreen(location);
                    // Adjust the yOffset to move the popup slightly higher
                    int yOffset = -(msgData.getHeight() + popupWindow.getHeight() + 180); // The 20dp additional offset
                    // Show PopupWindow above msgDataLayout with additional offset
                    popupWindow.showAsDropDown(msgData, 30, yOffset);
                    View container = popupWindow.getContentView().getRootView();
                    if (container != null) {
                        container.setBackgroundResource(android.R.color.transparent);
                    }
                    return true;
                }
            }
            return false;
        });
    }
    private void openGallery() {
         Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.setType("image/*");
        startActivityForResult(intent, PICK_IMAGE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == RESULT_OK) {
            switch (requestCode) {
                case PICK_IMAGE:
                case REQUEST_IMAGE_CAPTURE:
                    handleImageResult(requestCode, data); // Handle the image result without cropping
                    break;
            }
        }
    }

    private void handleImageResult(int requestCode, @Nullable Intent data) {
        Uri fileUri = null;

        if (requestCode == PICK_IMAGE && data != null && data.getData() != null) {
            fileUri = data.getData();
        } else if (requestCode == REQUEST_IMAGE_CAPTURE && data != null && data.getExtras() != null) {
            Bitmap imageBitmap = (Bitmap) data.getExtras().get("data"); // Capture image from camera
            if (imageBitmap != null) {
                fileUri = getImageUri(this, imageBitmap); // Convert the bitmap to URI
            }
        }

        if (fileUri != null) {
             sendOriginalImage(fileUri);
        } else {
            Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show();
        }
    }

    private void sendOriginalImage(Uri fileUri) {
         Intent intent = new Intent(this, SendImage.class);
        intent.putExtra("u", fileUri.toString());
        intent.putExtra("userid", otherUser);
        startActivity(intent);
    }

    private Uri getImageUri(Context context, Bitmap image) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        image.compress(Bitmap.CompressFormat.JPEG, 100, bytes);
        String path = MediaStore.Images.Media.insertImage(context.getContentResolver(), image, "Title", null);
        return Uri.parse(path);
    }
    private void setupTypingStatus(EditText editText, String userid, DatabaseReference typingRef) {
        final int originalMarginBottom = ((ViewGroup.MarginLayoutParams) recyclerView_c.getLayoutParams()).bottomMargin;

        editText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s.toString().isEmpty()) {
                    typingRef.child(currentUser.getUid()).child(userid).removeValue();
                } else {
                    typingRef.child(currentUser.getUid()).child(userid).setValue(true);
                }
            }
            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        typingRef.child(userid).child(currentUser.getUid()).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (dataSnapshot.exists() && Boolean.TRUE.equals(dataSnapshot.getValue(Boolean.class))) {
                    animation_view.setVisibility(View.VISIBLE);
                    animation_view.playAnimation();
                    animation_view.addAnimatorListener(new AnimatorListenerAdapter() {
                        @Override
                        public void onAnimationStart(Animator animation) {
                            ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) recyclerView_c.getLayoutParams();
                            params.bottomMargin = (int) (45 * getResources().getDisplayMetrics().density); // 45dp in pixels
                            recyclerView_c.setLayoutParams(params);
                        }
                        @Override
                        public void onAnimationEnd(Animator animation) {
                            ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) recyclerView_c.getLayoutParams();
                            params.bottomMargin = originalMarginBottom; // Restore original margin
                            recyclerView_c.setLayoutParams(params);
                            if (mchat.size() > 0) {
                                recyclerView_c.smoothScrollToPosition(mchat.size() - 1); // Scroll to last message
                            } else {
                                 Log.e("RecyclerView", "Attempted to scroll to an invalid position: mchat is empty.");
                            }
                        }
                    });
                    online.setVisibility(View.GONE);
                    lastSeen.setVisibility(View.GONE);
                } else {
                    animation_view.setVisibility(View.GONE);
                    animation_view.cancelAnimation();
                    online.setVisibility(View.VISIBLE);
                    lastSeen.setVisibility(View.GONE);
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e("FirebaseError", "Error retrieving typing status", databaseError.toException());
            }
        });
    }
    private void sendMessage(String sender, String receiver, String message, String type) {
        DatabaseReference reference = FirebaseDatabase.getInstance().getReference();
        String messageId = reference.child("users").child(sender).child("Chatlist").child(receiver).child("Chats").push().getKey();

        if (messageId != null) {
            long messageTimestamp = System.currentTimeMillis();
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
            String date = sdf.format(new Date(messageTimestamp));  // Use messageTimestamp here

            // Prepare message details
            HashMap<String, Object> messageData = new HashMap<>();
            messageData.put("sender", sender);
            messageData.put("receiver", receiver);
            messageData.put("message", message);
            messageData.put("type", type);
            messageData.put("isseen", false);
            messageData.put("timestamp", messageTimestamp);
            messageData.put("date", date);
            reference.child("users").child(sender).child("Chatlist").child(receiver).child("Chats").child(messageId).setValue(messageData);
            reference.child("users").child(receiver).child("Chatlist").child(sender).child("Chats").child(messageId).setValue(messageData);

            // Save timestamp1 for both sender and receiver
            reference.child("users").child(sender).child("Chatlist").child(receiver).child("timestamp1").setValue(messageTimestamp);
            reference.child("users").child(receiver).child("Chatlist").child(sender).child("timestamp1").setValue(messageTimestamp);

            // Save id for both sender and receiver
            reference.child("users").child(sender).child("Chatlist").child(receiver).child("id").setValue(receiver);
            reference.child("users").child(receiver).child("Chatlist").child(sender).child("id").setValue(sender);

            // Handle different message types
            String messageText = message;
            if (type.equals("text")) {
                if (editText != null) {
                    messageText = editText.getText().toString();
                }
            } else if (type.equals("image")) {
                messageText = "image";
            } else if (type.equals("audio")) {
                messageText = "audio";
            }

            checkReceiverStatusAndSendNotifications(receiver, messageText);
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
                        NotificationHelper.sendUserActionNotification(messagingActivity.this, receiverId, "message");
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

    private void readMessages(final String myId, final String userId, final String imageUrl) {
        mchat = new ArrayList<>();
        DatabaseReference reference = FirebaseDatabase.getInstance()
                .getReference("users")
                .child(myId)
                .child("Chatlist")
                .child(userId)
                .child("Chats");

        reference.addChildEventListener(new ChildEventListener() {
            @Override
            public void onChildAdded(@NonNull DataSnapshot dataSnapshot, String previousChildName) {
                Chat chat = dataSnapshot.getValue(Chat.class);
                if (chat != null && isRelevantChat(chat, myId, userId) && isValidChatType(chat.getType())) {
                    mchat.add(chat);
                    // Mark as seen if it's received and unseen
                    if (chat.getReceiver().equals(myId) && !chat.isIsseen()) {
                        dataSnapshot.getRef().child("isseen").setValue(true);
                    }
                    updateRecyclerView();
                }
            }
            @Override
            public void onChildChanged(@NonNull DataSnapshot dataSnapshot, String previousChildName) {
                Chat chat = dataSnapshot.getValue(Chat.class);
                if (chat != null && isRelevantChat(chat, myId, userId) && isValidChatType(chat.getType())) {
                    // Find and update the relevant chat in the list
                    for (int i = 0; i < mchat.size(); i++) {
                        if (mchat.get(i).getTimestamp().equals(chat.getTimestamp())) {
                            mchat.set(i, chat);
                            break;
                        }
                    }
                    updateRecyclerView();
                }
            }
            @Override
            public void onChildRemoved(@NonNull DataSnapshot dataSnapshot) {
                Chat chat = dataSnapshot.getValue(Chat.class);
                if (chat != null) {
                    // Remove the chat from the list if necessary
                    mchat.remove(chat);
                    updateRecyclerView();
                }
            }
            @Override
            public void onChildMoved(@NonNull DataSnapshot dataSnapshot, String previousChildName) {
                // Handle any movement if necessary (usually for reordering)
            }
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e("Firebase", "Failed to read messages: " + databaseError.getMessage());
            }
            private void updateRecyclerView() {
                messageAdapter = new MessageAdapter(messagingActivity.this, mchat, imageUrl);
                recyclerView_c.setAdapter(messageAdapter);
                if (mchat.size() > 0) {
                    int lastPosition = mchat.size() - 1; // Last position in the list
                    if (lastPosition >= 0 && lastPosition < recyclerView_c.getAdapter().getItemCount()) {
                        recyclerView_c.scrollToPosition(lastPosition); // Scroll to the last position
                    } else {
                        Log.e("RecyclerView", "Invalid position to scroll");
                    }
                }
            }
            private boolean isRelevantChat(Chat chat, String myId, String userId) {
                return (chat.getReceiver().equals(myId) && chat.getSender().equals(userId)) ||
                        (chat.getReceiver().equals(userId) && chat.getSender().equals(myId));
            }
            private boolean isValidChatType(String type) {
                return "text".equals(type) || "image".equals(type) || "audio".equals(type);
            }
        });
    }
    private void checkOnlineStatus(String userId) {

        DatabaseReference userStatusRef = FirebaseDatabase.getInstance().getReference("users").child(userId);
        userStatusRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                User user = dataSnapshot.getValue(User.class);
                if (user != null) {
                    Boolean status = user.getStatus();
                    if (status != null && status.equals(true)) {
                        online.setVisibility(View.VISIBLE);
                        lastSeen.setVisibility(View.GONE);
                    } else {
                        online.setVisibility(View.GONE);
                        lastSeen.setVisibility(View.VISIBLE);
                        DatabaseReference userlastSeenRef = FirebaseDatabase.getInstance().getReference("users").child(userId);
                        userlastSeenRef.addValueEventListener(new ValueEventListener() {
                            @Override
                            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                                User user = dataSnapshot.getValue(User.class);
                                if (user != null) {
                                    String lastseen = user.getLastSeen();
                                    lastSeen.setText("Last Seen " + lastseen);
                                }
                            }
                            @Override
                            public void onCancelled(@NonNull DatabaseError databaseError) {
                                Log.e("FirebaseError", databaseError.getMessage());
                            }
                        });
                    }
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                // Handle the error
                Log.e("FirebaseError", databaseError.getMessage());
            }
        });
    }
    private void markMessagesAsSeen(String otherUser) {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) return;

        DatabaseReference chatRef = FirebaseDatabase.getInstance()
                .getReference("users")
                .child(otherUser)
                .child("Chatlist")
                .child(currentUser.getUid())
                .child("Chats");

        chatRef.addChildEventListener(new ChildEventListener() {
            @Override
            public void onChildAdded(@NonNull DataSnapshot snapshot, @Nullable String previousChildName) {
                Chat chat = snapshot.getValue(Chat.class);
                if (chat != null && !chat.isIsseen() && chat.getReceiver().equals(currentUser.getUid())) {
                    snapshot.getRef().child("isseen").setValue(true);  // Mark as seen
                    Log.d("processChats", "Marked message as seen: " + snapshot.getKey());
                    scheduleMessageDeletion(snapshot.getKey(), otherUser);
                }
            }

            @Override
            public void onChildChanged(@NonNull DataSnapshot snapshot, @Nullable String previousChildName) {}

            @Override
            public void onChildRemoved(@NonNull DataSnapshot snapshot) {}

            @Override
            public void onChildMoved(@NonNull DataSnapshot snapshot, @Nullable String previousChildName) {}

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }
    private void scheduleMessageDeletion(String messageId, String receiverId) {
        Data inputData = new Data.Builder()
                .putString(DeleteMessageWorker.MESSAGE_ID, messageId)
                .putString(DeleteMessageWorker.RECEIVER_ID, receiverId)
                .build();

        OneTimeWorkRequest workRequest = new OneTimeWorkRequest.Builder(DeleteMessageWorker.class)
                .setInitialDelay(2, TimeUnit.MINUTES)
                .setInputData(inputData)
                .build();
        WorkManager.getInstance(getApplicationContext()).enqueue(workRequest);
        Log.d("scheduleMessageDeletion", "Scheduled deletion for message ID: " + messageId);
    }


    @Override
    protected void onResume() {
        super.onResume();
        checkBlockingStatus(currentUser.getUid(), otherUser);
        markMessagesAsSeen(otherUser);
        checkOnlineStatus(otherUser);
        setupTypingStatus(editText, otherUser, typingRef);
        setupSendMessageButton(otherUser);
    }
    @Override
    protected void onPause() {
        super.onPause();
    }
    @Override
    protected void onDestroy() {
        super.onDestroy();

    }
    public interface BlockCheckCallback {
        void onResult(boolean isBlocked);
    }
}