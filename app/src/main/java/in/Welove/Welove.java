package in.Welove;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import in.Welove.Model.ChatList;
import in.Welove.Model.User;

import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public class Welove extends Application implements Application.ActivityLifecycleCallbacks {

    private int activityReferences = 0;
    private boolean isActivityChangingConfigurations = false;
    private static final String TAG = "WeloveApp";
    private static List<User> cachedChatUsers = new ArrayList<>();
    private static boolean isDataLoaded = false;
    private static Welove instance;
    private InterstitialAd mInterstitialAd;
    private Handler handler;
    private Runnable showAdRunnable;
    private Activity currentActivity;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        FirebaseApp.initializeApp(this);
        registerActivityLifecycleCallbacks(this);
        FirebaseDatabase.getInstance().setPersistenceEnabled(true);
        FirebaseUser firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        if (firebaseUser != null) {
            MobileAds.initialize(this, initializationStatus -> {});
            loadChatList(() -> Log.d(TAG, "Chat list successfully loaded in Application class."));
           // loadInterstitialAd();
            checkPremiumStatus();
            PeriodicWorkRequest subscriptionExpiryRequest =
                    new PeriodicWorkRequest.Builder(SubscriptionExpiryWorker.class, 12, TimeUnit.HOURS)
                            .build();
            WorkManager.getInstance(this).enqueue(subscriptionExpiryRequest);
            PeriodicWorkRequest hotSubscriptionExpiryRequest =
                    new PeriodicWorkRequest.Builder(HotSubscriptionExpiryWorker.class, 12, TimeUnit.HOURS)
                            .build();
            WorkManager.getInstance(this).enqueue(hotSubscriptionExpiryRequest);
        }
    }

    @Override
    public void onTerminate() {
        super.onTerminate();
        if (handler != null) {
            handler.removeCallbacks(showAdRunnable);
        }
        updateStatus(false);
    }

    @Override
    public void onActivityStarted(@NonNull Activity activity) {
        currentActivity = activity;
        if (activityReferences == 0 && !isActivityChangingConfigurations) {
            updateStatus(true); // App enters foreground
            checkPremiumStatus();
        }
        activityReferences++;
    }

    @Override
    public void onActivityStopped(@NonNull Activity activity) {
        activityReferences--;
        isActivityChangingConfigurations = activity.isChangingConfigurations();
        if (activityReferences == 0 && !isActivityChangingConfigurations) {
            updateStatus(false); // App goes to background
        }
    }

    @Override
    public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle savedInstanceState) {}

    @Override
    public void onActivityResumed(@NonNull Activity activity) {}

    @Override
    public void onActivityPaused(@NonNull Activity activity) {}

    @Override
    public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle outState) {}

    @Override
    public void onActivityDestroyed(@NonNull Activity activity) {
        if (activity == currentActivity) {
            currentActivity = null;
        }
    }
    private void updateStatus(boolean status) {
        FirebaseUser firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        if (firebaseUser != null) {
            DatabaseReference reference = FirebaseDatabase.getInstance()
                    .getReference("users")
                    .child(firebaseUser.getUid());
            if (status) {
                reference.child("status").setValue(true);
                reference.child("lastSeen").setValue("");
            } else {
                reference.child("status").setValue(false);
                String lastSeenString = formatTimestampToString(System.currentTimeMillis());
                reference.child("lastSeen").setValue(lastSeenString);
            }
        }
    }
    private String formatTimestampToString(long timestamp) {
        Instant instant = Instant.ofEpochMilli(timestamp);
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        return formatter.format(instant.atZone(ZoneId.systemDefault()));
    }
    public static void loadChatList(Runnable callback) {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) return;
        DatabaseReference reference = FirebaseDatabase.getInstance()
                .getReference("users")
                .child(currentUser.getUid())
                .child("Chatlist");
        ValueEventListener chatListListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                List<ChatList> chatLists = new ArrayList<>();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    ChatList chatlist = snapshot.getValue(ChatList.class);
                    if (chatlist != null) {
                        chatLists.add(chatlist);
                    }
                }
                loadUserDetails(chatLists, callback);
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Error loading chat list: " + error.getMessage());
            }
        };
        reference.addValueEventListener(chatListListener);
    }
    private static void loadUserDetails(List<ChatList> chatLists, Runnable callback) {
        DatabaseReference usersRef = FirebaseDatabase.getInstance().getReference("users");
        usersRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<User> tempUsers = new ArrayList<>();
                for (DataSnapshot userSnapshot : snapshot.getChildren()) {
                    User user = userSnapshot.getValue(User.class);
                    if (user != null) {
                        for (ChatList chatlist : chatLists) {
                            if (user.getId() != null && chatlist.getId() != null
                                    && user.getId().equals(chatlist.getId())) {
                                Long timestamp1 = chatlist.getTimestamp1();
                                if (timestamp1 != null && timestamp1 != 0L) {
                                    user.setTimestamp1(timestamp1);
                                } else {
                                    user.setTimestamp1(System.currentTimeMillis());
                                }
                                tempUsers.add(user);
                                break;
                            }
                        }
                    }
                }
                tempUsers.sort((u1, u2) -> Long.compare(u2.getTimestamp1(), u1.getTimestamp1()));
                cachedChatUsers.clear();
                cachedChatUsers.addAll(tempUsers);
                isDataLoaded = true;
                callback.run();
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Error loading user details: " + error.getMessage());
            }
        });
    }
    public static void clearCacheOnLogout() {
        cachedChatUsers.clear();
        isDataLoaded = false;
    }
    public static List<User> getCachedChatUsers() {
        return cachedChatUsers;
    }
    public static boolean isDataLoaded() {
        return isDataLoaded;
    }

    private void checkPremiumStatus() {
        FirebaseAuth firebaseAuth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = firebaseAuth.getCurrentUser();

        if (currentUser != null) {
            String currentUserId = currentUser.getUid();
            DatabaseReference currentUserRef = FirebaseDatabase.getInstance()
                    .getReference("users")
                    .child(currentUserId);

            currentUserRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    Boolean pp = snapshot.child("pp").getValue(Boolean.class);
                    Boolean p = snapshot.child("p").getValue(Boolean.class);
                    Boolean hot = snapshot.child("hot").getValue(Boolean.class);

                    // If any of pp, p, or hot is true, don't show ads
                    if ((pp != null && pp) || (p != null && p) || (hot != null && hot)) {
                        Log.d("Subscription", "User has premium or hot subscription, skipping ads.");
                        return;  // Exit and do not show ads
                    }else {
                        Log.d("Subscription", "User nothave any premium or hot subscription, skipping ads.");
                        if (NetworkUtil.isNetworkAvailable(getApplicationContext())) {
                            scheduleAdDisplay();
                        } else {
                            showNoInternetDialog();
                        }
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    Log.e("LocationFragment", "Error checking current user's subscription status: " + error.getMessage());
                }
            });
        } else {
            Log.e("LocationFragment", "User not authenticated.");
            // Optionally redirect to login screen
        }
    }

    private void scheduleAdDisplay() {
        handler = new Handler();
        showAdRunnable = new Runnable() {
            @Override
            public void run() {
                String currentTime = new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date());

                if (mInterstitialAd != null) {
                    Log.d("ADD", "Ad displayed at: " + currentTime);
                    showInterstitialAd();
                } else {
                    Log.d("ADD", "Ad not ready at: " + currentTime);
                    loadInterstitialAd(); // Attempt to reload the ad
                }
                String nextScheduleTime = new SimpleDateFormat("HH:mm:ss", Locale.getDefault())
                        .format(new Date(System.currentTimeMillis() + 60 * 1000));
                Log.d("ADD", "Next ad scheduled at: " + nextScheduleTime);

                handler.postDelayed(this, 60 * 1000);
            }
        };
        handler.postDelayed(showAdRunnable, 60 * 1000);
    }
    private void showNoInternetDialog() {
       CustomDialog  customDialog = new CustomDialog(getApplicationContext());
        customDialog.show(
                "No Internet Connection",
                "Please check your internet connectivity and try again.",
                v -> customDialog.dismiss(),
                true // Hide the cancel button
        );
    }
    public void loadInterstitialAd() {
        AdRequest adRequest = new AdRequest.Builder().build();
        InterstitialAd.load(this, "ca-app-pub-2676604629524489/7709702731", adRequest,
                new InterstitialAdLoadCallback() {
                    @Override
                    public void onAdLoaded(@NonNull InterstitialAd interstitialAd) {
                        mInterstitialAd = interstitialAd;
                        Log.d("ADD", "Ad successfully loaded");
                        mInterstitialAd.setFullScreenContentCallback(new FullScreenContentCallback() {
                            @Override
                            public void onAdDismissedFullScreenContent() {
                                loadInterstitialAd();  // Load the next ad after the current one is dismissed
                            }

                            @Override
                            public void onAdFailedToShowFullScreenContent(AdError adError) {
                                Log.d("ADD", "Ad failed to show: " + adError.getMessage());
                            }

                            @Override
                            public void onAdShowedFullScreenContent() {
                                Log.d("ADD", "Ad showed successfully.");
                            }
                        });
                    }

                    @Override
                    public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                        mInterstitialAd = null;
                        Log.d("ADD", "Ad failed to load: " + loadAdError.getMessage());
                    }
                });
    }
    private void showInterstitialAd() {
        if (mInterstitialAd != null) {
            mInterstitialAd.show(currentActivity);
        } else {
            Log.d("ADD", "Ad is not ready to be shown.");
        }
    }

}
