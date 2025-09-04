package in.Welove;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Log;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.mlkit.vision.face.FaceDetection;
import com.google.mlkit.vision.face.FaceDetector;
import com.google.mlkit.vision.face.FaceDetectorOptions;
import com.google.mlkit.vision.common.InputImage;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdView;
import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.FirebaseApp;
import com.google.firebase.messaging.FirebaseMessaging;
import com.squareup.picasso.Picasso;
import java.io.File;
import de.hdodenhof.circleimageview.CircleImageView;
import in.Welove.Authentication.LoginActivity1;
import in.Welove.Fragments.HomeFragment;
import in.Welove.Fragments.MatchedFragment;
import in.Welove.Fragments.NotificationFragment;
import in.Welove.Fragments.ProfileFragment;
import in.Welove.Message.MessageActivity;
import in.Welove.Model.User;
import in.Welove.Profile.EditImageActivity;
import in.Welove.Profile.PreferenceActivity;

public class HomeActivity extends BaseActivity {

    private static final String TAG = "HomeActivity";
    private BottomNavigationView bottomNavigationView;
    private DatabaseReference userRef;
    private CircleImageView profileimage;
    private FirebaseUser currentUser;
    private ImageView preferences, searchoption;
    private ImageButton notification;
    private CustomDialog customDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        loadBannerAd();

        FirebaseApp.initializeApp(this);
        profileimage = findViewById(R.id.profileimage);
        preferences = findViewById(R.id.preferences);
        notification = findViewById(R.id.notification);
        searchoption = findViewById(R.id.search_option);

        preferences.setOnClickListener(v -> {
            Intent intent = new Intent(HomeActivity.this, PreferenceActivity.class);
            startActivity(intent);
        });
        notification.setOnClickListener(v -> {
            NotificationFragment notificationFragment = new NotificationFragment();
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, notificationFragment)
                    .addToBackStack(null)
                    .commit();
        });
        searchoption.setOnClickListener(v -> startActivity(new Intent(HomeActivity.this, SearchActivity.class)));
        FirebaseAuth mAuth = FirebaseAuth.getInstance();
        currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            Log.d(TAG, "User is null, redirecting to LoginActivity");
            Intent intent = new Intent(HomeActivity.this, LoginActivity1.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
            return;
        }

        userRef = FirebaseDatabase.getInstance().getReference().child("users").child(currentUser.getUid());
        if (NetworkUtil.isNetworkAvailable(this)) {
            loadUserProfile();
        } else {
            showNoInternetDialog();
        }
        bottomNavigationView = findViewById(R.id.bottom_navigation);
        bottomNavigationView.setOnNavigationItemSelectedListener(navListener);

        if (getIntent().getExtras() != null && getIntent().hasExtra("publisherid")) {
            String publisher = getIntent().getStringExtra("publisherid");
            SharedPreferences.Editor editor = getSharedPreferences("PREFS", MODE_PRIVATE).edit();
            editor.putString("profileid", publisher);
            editor.apply();
            getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container, new ProfileFragment()).commit();
            bottomNavigationView.setSelectedItemId(R.id.nav_profile); // Set profile as selected in nav
        } else {
            Log.d(TAG, "Navigating to HomeFragment as the default");
            getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container, new HomeFragment()).commit();
            bottomNavigationView.setSelectedItemId(R.id.nav_home); // Set home as the selected item by default
        }

        FirebaseMessaging.getInstance().subscribeToTopic("premiumUsers")
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Log.d(TAG, "Successfully subscribed to topic premiumUsers");
                    }
                });
        getFCMToken();
    }
    private void getFCMToken() {
        FirebaseMessaging.getInstance().getToken()
                .addOnCompleteListener(task -> {
                    if (!task.isSuccessful()) {
                        Log.w(TAG, "Fetching FCM token failed", task.getException());
                        return;
                    }
                    String token = task.getResult();
                    Log.d(TAG, "FCM Token: " + token);
                    saveTokenToDatabase(token);
                });
    }
    private void saveTokenToDatabase(String token) {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            DatabaseReference databaseReference = FirebaseDatabase.getInstance().getReference("users").child(currentUser.getUid());
            databaseReference.child("fcmToken").setValue(token);
        }
    }
    private void loadBannerAd() {
        AdView adView = findViewById(R.id.adView);
        AdRequest adRequest = new AdRequest.Builder().build();
        adView.loadAd(adRequest);
    }
    private final BottomNavigationView.OnNavigationItemSelectedListener navListener = item -> {
        Fragment selectedFragment = null;
        if (item.getItemId() == R.id.nav_home) {
            selectedFragment = new HomeFragment();
        } else if (item.getItemId() == R.id.nav_matched) {
            selectedFragment = new MatchedFragment();
        } else if (item.getItemId() == R.id.nav_mess) {
            // Navigate to MessageActivity
            Intent intent = new Intent(this, MessageActivity.class);
            startActivity(intent);
            return true; // Returning true because navigation is handled
        } else if (item.getItemId() == R.id.nav_profile) {
            SharedPreferences.Editor editor = getSharedPreferences("PREFS", MODE_PRIVATE).edit();
            editor.putString("profileid", FirebaseAuth.getInstance().getCurrentUser().getUid());
            editor.apply();
            selectedFragment = new ProfileFragment();
        } else {
            return false;
        }
        if (selectedFragment != null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, selectedFragment)
                    .addToBackStack(null)
                    .commit();
            return true;
        }
        return false;
    };
    private void loadUserProfile() {
        userRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (dataSnapshot.exists()) {
                    User user = dataSnapshot.getValue(User.class);
                    if (user != null) {
                        Log.e(TAG, "User details fetched ");
                        Picasso.get().load(user.getImageurl()).into(profileimage);
                    } else {
                        Log.e(TAG, "User object is null");
                    }
                } else {
                    Log.e(TAG, "No data available for the user");
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "DatabaseError: " + databaseError.getMessage());
            }
        });
    }
    private void countUnseenNotifications() {
        String userId = currentUser.getUid();
        DatabaseReference notificationsRef = FirebaseDatabase.getInstance()
                .getReference("users")
                .child(userId)
                .child("Notifications");
        notificationsRef.orderByChild("seen").equalTo(false).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                int unseenCount = (int) dataSnapshot.getChildrenCount();
                TextView badge = findViewById(R.id.message_badge);
                if (unseenCount > 0) {
                    badge.setVisibility(View.VISIBLE);
                    badge.setText(String.valueOf(unseenCount));
                } else {
                    badge.setVisibility(View.GONE);
                }

            }
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Error fetching notifications: " + databaseError.getMessage());
            }
        });
    }
    private void countUnreadMessages() {
        DatabaseReference reference = FirebaseDatabase.getInstance()
                .getReference("users")
                .child(currentUser.getUid())
                .child("Chatlist");
        reference.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                int unreadCount = 0;
                for (DataSnapshot userSnapshot : dataSnapshot.getChildren()) {
                    for (DataSnapshot chatSnapshot : userSnapshot.child("Chats").getChildren()) {
                        String receiverId = chatSnapshot.child("receiver").getValue(String.class);
                        if (receiverId != null && receiverId.equals(currentUser.getUid())) {
                            Boolean isSeen = chatSnapshot.child("isseen").getValue(Boolean.class);
                            if (isSeen != null && !isSeen) {
                                unreadCount++;
                            }
                        }
                    }
                }
                if (unreadCount > 0) {
                    BadgeDrawable badgeDrawable = bottomNavigationView.getOrCreateBadge(R.id.nav_mess);
                    badgeDrawable.setVisible(true);
                    badgeDrawable.setBackgroundColor(getResources().getColor(R.color.your_checkbox_color));
                    badgeDrawable.setNumber(unreadCount);
                } else {

                    bottomNavigationView.removeBadge(R.id.nav_mess);
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Error fetching chatlist: " + databaseError.getMessage());
            }
        });
    }
    private void showNoInternetDialog() {
        customDialog = new CustomDialog(this);
        customDialog.show(
                "No Internet Connection",
                "Please check your internet connectivity and try again.",
                v -> customDialog.dismiss(),
                true
        );
    }
    private void checkImageUrl() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            String userId = currentUser.getUid();
            DatabaseReference userRef = FirebaseDatabase.getInstance().getReference().child("users").child(userId);

            userRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(DataSnapshot dataSnapshot) {
                    String imageUrl = dataSnapshot.child("imageurl").getValue(String.class);
                    if (imageUrl == null || imageUrl.isEmpty()) {
                        showImageUploadDialog();
                    } else {
                        checkFaceInImage(imageUrl);
                    }
                }
                @Override
                public void onCancelled(DatabaseError databaseError) {
                    Log.e("Firebase", "Error: " + databaseError.getMessage());
                }
            });
        }
    }
    private void checkFaceInImage(String imageUrl) {

        StorageReference storageReference = FirebaseStorage.getInstance().getReferenceFromUrl(imageUrl);
        File localFile = new File(getCacheDir(), "profile_image.jpg");
        storageReference.getFile(localFile).addOnSuccessListener(taskSnapshot -> {
            Bitmap bitmap = BitmapFactory.decodeFile(localFile.getAbsolutePath());
            detectFaceInImage(bitmap);
        }).addOnFailureListener(e -> {
            Log.e("Firebase", "Image download failed: " + e.getMessage());
            showImageUploadDialog();
        });
    }
    private void detectFaceInImage(Bitmap bitmap) {
        FaceDetectorOptions options = new FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
                .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
                .build();
        FaceDetector detector = FaceDetection.getClient(options);
        InputImage inputImage = InputImage.fromBitmap(bitmap, 0);
        detector.process(inputImage)
                .addOnSuccessListener(faces -> {
                    if (faces.isEmpty()) {
                        showFaceImageUploadDialog();
                    } else {
                        Log.d("FaceDetection", "Face detected!");
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e("FaceDetection", "Face detection failed: " + e.getMessage());
                    showImageUploadDialog();
                });
    }
    private void showImageUploadDialog() {
        customDialog = new CustomDialog(this);
        customDialog.show(
                "No Profile Image Found",
                "Please upload an image. Without an image, you will be unable to proceed further. If not, you'll be logged out.",
                v -> {
                    Intent intent = new Intent(HomeActivity.this, EditImageActivity.class);
                    startActivity(intent);
                    customDialog.dismiss();
                },
                false
        );
        customDialog.setNegativeButton("Cancel", v -> {
            FirebaseAuth.getInstance().signOut();
            Intent intent = new Intent(HomeActivity.this, LoginActivity1.class);
            startActivity(intent);
            finish();
            customDialog.dismiss();
        });
    }
    private void showFaceImageUploadDialog() {
        customDialog = new CustomDialog(this);
        customDialog.show(
                "No Face Detected",
                "To continue, please upload a valid profile image that clearly shows your face. You won't be able to proceed further without an image.",
                v -> {
                    Intent intent = new Intent(HomeActivity.this, EditImageActivity.class);
                    startActivity(intent);
                    customDialog.dismiss();
                },
                false
        );
        customDialog.setNegativeButton("Cancel", v -> {
            FirebaseAuth.getInstance().signOut();
            Intent intent = new Intent(HomeActivity.this, LoginActivity1.class);
            startActivity(intent);
            finish();
            customDialog.dismiss();
        });
    }
    @Override
    public void onBackPressed() {
        FragmentManager fragmentManager = getSupportFragmentManager();
        if (fragmentManager.getBackStackEntryCount() > 0) {
            fragmentManager.popBackStack();
        } else {
            CustomDialog customDialog = new CustomDialog(this);
            customDialog.show(
                    "Exit Confirmation",
                    "Are you sure you want to exit the app?",
                    v -> {
                        finish();
                    },
                    false
            );
            customDialog.setNegativeButton("Cancel", v -> customDialog.dismiss());
        }
        super.onBackPressed();
    }
    @Override
    protected void onResume() {
        super.onResume();
        countUnseenNotifications();
        countUnreadMessages();
        getFCMToken();
        checkImageUrl();
    }
    @Override
    protected void onDestroy() {
        super.onDestroy();
    }
}