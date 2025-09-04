package in.Welove.Fragments;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import in.Welove.Adapter.UsersAdapter;
import in.Welove.Model.ChatList;
import in.Welove.Model.User;
import in.Welove.R;
import in.Welove.Welove;

import java.util.ArrayList;
import java.util.List;

public class AllFragment extends BaseFragment {

    private RecyclerView recyclerView;
    private UsersAdapter usersAdapter;
    private List<User> mUsers;
    private List<ChatList> usersList = new ArrayList<>();
    private ImageView messageImage;
    private TextView messageText;

    private static final String TAG = "AllFragment";

    @SuppressLint("MissingInflatedId")
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_all, container, false);

        messageImage = view.findViewById(R.id.messageimage);
        messageText = view.findViewById(R.id.nomessagestxt);
        recyclerView = view.findViewById(R.id.recycler_view_all);
        recyclerView.setHasFixedSize(true);
        recyclerView.setItemViewCacheSize(20);
        recyclerView.setDrawingCacheEnabled(true);
        recyclerView.setDrawingCacheQuality(View.DRAWING_CACHE_QUALITY_HIGH);

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));

        mUsers = new ArrayList<>();
        checkAndDisplayChatUsers();

        return view;
    }

    private void checkAndDisplayChatUsers() {
        if (Welove.isDataLoaded()) {
            mUsers = Welove.getCachedChatUsers(); // Get cached chat users from the application class
            displayUsers();
        } else {
            Log.e(TAG, "Chat users data is not loaded yet.");
            fetchChatList();
        }
    }

    private void fetchChatList() {
        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid(); // Assuming user is logged in
        DatabaseReference reference = FirebaseDatabase.getInstance().getReference("users")
                .child(userId).child("Chatlist");

        reference.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                usersList.clear();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    ChatList chatlist = snapshot.getValue(ChatList.class);
                    if (chatlist != null) {
                        usersList.add(chatlist);
                    }
                }
                readUsersDetails();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Error fetching chat list: " + error.getMessage());
            }
        });
    }

    private void readUsersDetails() {
        DatabaseReference usersRef = FirebaseDatabase.getInstance().getReference("users");

        usersRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                List<User> tempUsers = new ArrayList<>();

                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    User user = snapshot.getValue(User.class);
                    if (user != null) {
                        for (ChatList chatlist : usersList) {
                            // Adding null checks before comparing IDs
                            if (user.getId() != null && chatlist.getId() != null) {
                                Log.d(TAG, "User ID: " + user.getId() + ", Chatlist ID: " + chatlist.getId());
                                if (user.getId().equals(chatlist.getId())) {
                                    long timestamp = chatlist.getTimestamp1();
                                    user.setTimestamp1(timestamp == 0 ? System.currentTimeMillis() : timestamp);
                                    tempUsers.add(user);
                                    break;
                                }
                            } else {
                                Log.e(TAG, "User ID or Chatlist ID is null.");
                            }
                        }
                    }
                }
                tempUsers.sort((u1, u2) -> Long.compare(u2.getTimestamp1(), u1.getTimestamp1()));

                mUsers.clear();
                mUsers.addAll(tempUsers);

                // Cache the loaded users in the Welove application class
                Welove.getCachedChatUsers().clear();
                Welove.getCachedChatUsers().addAll(mUsers);

                usersAdapter = new UsersAdapter(getContext(), mUsers, true);
                recyclerView.setAdapter(usersAdapter);
                updateVisibility();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Error fetching user details: " + error.getMessage());
            }
        });
    }

    private void displayUsers() {
        if (mUsers != null && !mUsers.isEmpty()) {
            usersAdapter = new UsersAdapter(getContext(), mUsers, true);
            recyclerView.setAdapter(usersAdapter);
            updateVisibility();
        } else {
            Log.e(TAG, "No chat users available.");
            updateVisibility();
        }
    }

    private void updateVisibility() {
        if (mUsers.isEmpty()) {
            messageImage.setVisibility(View.VISIBLE);
            messageText.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            messageImage.setVisibility(View.GONE);
            messageText.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }
    }
}