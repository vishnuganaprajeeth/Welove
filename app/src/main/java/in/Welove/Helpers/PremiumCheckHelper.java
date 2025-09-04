package in.Welove.Helpers;

import android.content.Context;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import in.Welove.Model.User;

public class PremiumCheckHelper {

    private final Context context;
    private final FirebaseAuth firebaseAuth;

    public PremiumCheckHelper(Context context) {
        this.context = context;
        this.firebaseAuth = FirebaseAuth.getInstance();
    }

    public void checkPremiumStatus(User user, PremiumStatusCallback callback) {
        if (firebaseAuth.getCurrentUser() == null) {
            Toast.makeText(context, "User not authenticated.", Toast.LENGTH_SHORT).show();
            return;
        }
        String currentUserId = firebaseAuth.getCurrentUser().getUid();

        if (user == null || user.getId() == null) {
            Toast.makeText(context, "Invalid user data.", Toast.LENGTH_SHORT).show();
            return;
        }

        DatabaseReference userRef = FirebaseDatabase.getInstance().getReference()
                .child("users")
                .child(currentUserId);

        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (dataSnapshot.exists()) {
                    Boolean isPremium = dataSnapshot.child("p").getValue(Boolean.class);
                    Boolean isPremiumPlus = dataSnapshot.child("pp").getValue(Boolean.class);
                    Boolean isHot = dataSnapshot.child("hot").getValue(Boolean.class);

                    if ((isPremium != null && isPremium) ||
                            (isPremiumPlus != null && isPremiumPlus) ||
                            (isHot != null && isHot)) {
                        callback.onPremiumUser(user.getId());
                    } else {
                        checkMatchStatus(user, currentUserId, callback);
                    }
                } else {
                    Toast.makeText(context, "Unable to check premium status. Please try again later.", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Toast.makeText(context, "Error checking premium status.", Toast.LENGTH_SHORT).show();
            }
        });
    }
    private void checkMatchStatus(User user, String currentUserId, PremiumStatusCallback callback) {
        if (user == null || user.getId() == null || currentUserId == null) {
            Toast.makeText(context, "Invalid user or authentication state.", Toast.LENGTH_SHORT).show();
            return;
        }

        DatabaseReference matchRef = FirebaseDatabase.getInstance().getReference()
                .child("users")
                .child(user.getId())
                .child("matches");

        matchRef.child(currentUserId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (dataSnapshot.exists()) {
                    callback.onPremiumUser(user.getId());
                } else {
                    callback.onSubscriptionRequired();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Toast.makeText(context, "Error checking liked list.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    public interface PremiumStatusCallback {
        void onPremiumUser(String userId);
        void onSubscriptionRequired();
    }
}
