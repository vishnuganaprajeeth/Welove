package in.Welove;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class HotSubscriptionExpiryWorker extends Worker {

    private FirebaseUser currentUser;

    public HotSubscriptionExpiryWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            checkAndResetHotSubscription();
            return Result.success(); // Return success once done
        } else {
            return Result.failure();
        }
    }
    private void checkAndResetHotSubscription() {
        String currentUserId = currentUser.getUid();
        DatabaseReference userRef = FirebaseDatabase.getInstance().getReference("users").child(currentUserId);

        userRef.child("hotEndDate").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    String endDateStr = snapshot.getValue(String.class);

                    if (endDateStr != null && !endDateStr.trim().isEmpty()) {
                        try {
                             long endDate = Long.parseLong(endDateStr);
                             System.out.println("Retrieved hotEndDate: " + endDate);
                             if (System.currentTimeMillis() > endDate) {
                                resetHotSubscription(userRef);
                            }
                        } catch (NumberFormatException e) {
                            System.err.println("Invalid hotEndDate format: " + endDateStr);
                            e.printStackTrace();
                        }
                    } else {
                        System.out.println("hotEndDate is empty or null, skipping processing.");
                    }
                } else {
                     System.out.println("hotEndDate field does not exist in the database.");
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                // Handle database read failure
                System.err.println("Database read failed: " + error.getMessage());
            }
        });
    }

    private void resetHotSubscription(DatabaseReference userRef) {
        // Reset the "Hot" subscription status
        userRef.child("hotProfile").setValue(false);  // Set hot profile to false
        userRef.child("hot").setValue(false);         // Set hot subscription to false
        userRef.child("hotStartDate").setValue("0");  // Set default value instead of empty string
        userRef.child("hotEndDate").setValue("0");    // Set default value instead of empty string
        userRef.child("hotProfileOrNormalProfile").setValue(false);  // Reset profile status
    }
}
