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

public class SubscriptionExpiryWorker extends Worker {

    private FirebaseUser currentUser;

    public SubscriptionExpiryWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        currentUser = FirebaseAuth.getInstance().getCurrentUser();

        if (currentUser != null) {
            checkAndResetPremiumSubscription();
            return Result.success();
        } else {
            return Result.failure();
        }
    }

    private void checkAndResetPremiumSubscription() {
        String currentUserId = currentUser.getUid();
        DatabaseReference userRef = FirebaseDatabase.getInstance().getReference("users").child(currentUserId);

        userRef.child("premiumEndDate").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    String endDateStr = snapshot.getValue(String.class);
                    if (endDateStr != null && !endDateStr.isEmpty()) {
                        try {
                            long endDate = Long.parseLong(endDateStr);
                            if (System.currentTimeMillis() > endDate) {
                                resetPremiumSubscription(userRef);
                            }
                        } catch (NumberFormatException e) {
                            e.printStackTrace();
                        }
                    }
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                // Handle database read failure
                // Optionally log the error
            }
        });
    }

    private void resetPremiumSubscription(DatabaseReference userRef) {
        // Reset the "Premium" subscription status
        userRef.child("premium").setValue(false);  // Set premium to false
        userRef.child("premiumPlus").setValue(false); // Set premiumPlus to false
        userRef.child("premiumStartDate").setValue(""); // Optionally remove start date
        userRef.child("premiumEndDate").setValue(""); // Optionally remove end date
    }
}
