package in.Welove.Adapter;

import androidx.annotation.NonNull;

import com.google.firebase.database.DatabaseError;

public interface PreferredGenderCallback {
    void onPreferredGenderRetrieved(String preferredGender);

    void onCancelled(@NonNull DatabaseError error);
}

