package in.Welove;

import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class CheckActivity extends AppCompatActivity {

    private TextView userListTextView;
    private DatabaseReference usersRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_check2);
        userListTextView = findViewById(R.id.userListTextView);
        usersRef = FirebaseDatabase.getInstance().getReference("users");
        fetchUserData();
    }
    private void fetchUserData() {
        usersRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                StringBuilder userDetails = new StringBuilder();
                for (DataSnapshot userSnapshot : dataSnapshot.getChildren()) {
                    Long deletionRequestedAt = userSnapshot.child("deletionRequestedAt").getValue(Long.class);
                    userDetails.append("\n");
                    userDetails.append(deletionRequestedAt);
                }
                userListTextView.setText(userDetails.toString());
            }

            @Override
            public void onCancelled(DatabaseError databaseError) {
                // Handle any errors
                userListTextView.setText("Failed to load user data: " + databaseError.getMessage());
            }
        });
    }
}
