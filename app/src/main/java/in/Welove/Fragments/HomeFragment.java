package in.Welove.Fragments;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import in.Welove.Adapter.PreferredGenderCallback;
import in.Welove.Adapter.UserAdapter;
import in.Welove.Helpers.MatchChecker;
import in.Welove.Helpers.NotificationHelper;
import in.Welove.Model.User;
import in.Welove.R;

public class HomeFragment extends BaseFragment {

    private RecyclerView swipeView;
    private UserAdapter userAdapter;
    private List<User> mUsers;
    private ProgressBar progressBar;
    private Drawable likeIcon;
    private Drawable dislikeIcon;
    private Integer ageRange,minage=1;
    private TextView noUsersTextView;
    //private Double maxDistance;
    private Double latitudeC,longitudeC,latitudeO,longitudeO;

    @SuppressLint("MissingInflatedId")
    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);
        noUsersTextView=view.findViewById(R.id.noUsersTextView);

        swipeView = view.findViewById(R.id.swipe_view);
        progressBar = view.findViewById(R.id.progress_circular);
        swipeView.setHasFixedSize(true);
        swipeView.setLayoutManager(new OneItemLinearLayoutManager(requireContext()));
        mUsers = new ArrayList<>();
        userAdapter = new UserAdapter(requireContext(), mUsers);
        swipeView.setAdapter(userAdapter);

        likeIcon = getResources().getDrawable(R.drawable.liked);
        dislikeIcon = getResources().getDrawable(R.drawable.disliked);
        String currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid(); // Get current user ID
        DatabaseReference userRef = FirebaseDatabase.getInstance().getReference("users").child(currentUserId);

        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (dataSnapshot.exists()) {
                    ageRange = dataSnapshot.child("ageRange").getValue(Integer.class);
                    //maxDistance = Double.valueOf(dataSnapshot.child("maxDistance").getValue(Integer.class));
                    latitudeC=dataSnapshot.child("latitude").getValue(Double.class);
                    longitudeC=dataSnapshot.child("longitude").getValue(Double.class);

                } else {
                    Log.d("UserPreferences", "User not found");
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e("UserPreferences", "Database error: " + databaseError.getMessage());
            }
        });

        setUpItemTouchHelper();

        readUsers();

        return view;
    }
    private double calculateDistance(double lat1, double lon1, double lat2, double lon2) {
        final int R = 6371;
        double latDistance = Math.toRadians(lat2 - lat1);
        double lonDistance = Math.toRadians(lon2 - lon1);
        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                        Math.sin(lonDistance / 2) * Math.sin(lonDistance / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }

    private void readUsers() {
        DatabaseReference reference = FirebaseDatabase.getInstance().getReference("users");

        getCurrentUserPreferredGender(new PreferredGenderCallback() {
            @Override
            public void onPreferredGenderRetrieved(String preferredGender) {
                DatabaseReference currentUserRef = reference.child(FirebaseAuth.getInstance().getCurrentUser().getUid());

                currentUserRef.addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot currentUserSnapshot) {
                        User currentUser = currentUserSnapshot.getValue(User.class);
                        boolean isCurrentUserHotProfile = currentUser != null && currentUser.getHotProfile() != null && currentUser.getHotProfile();
                        boolean hotProfileOrNormalProfile = currentUser != null && currentUser.getHotProfieOrNormalProfile() != null && currentUser.getHotProfieOrNormalProfile();

                        Query query;
                        if (preferredGender != null) {
                            query = reference.orderByChild("gender").equalTo(preferredGender);
                        } else {
                            query = reference;
                        }

                        query.addValueEventListener(new ValueEventListener() {
                            @SuppressLint("NotifyDataSetChanged")
                            @Override
                            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                                mUsers.clear();
                                String currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();

                                fetchLikedUsers(currentUserId, likedUsers -> {
                                    fetchDislikedUsers(currentUserId, dislikedUsers -> {
                                        fetchMatchedUsers(currentUserId, matchedUsers -> {
                                            for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                                                User user = snapshot.getValue(User.class);
                                                boolean isProfileHidden = user != null && (user.getHideProfile() != null ? user.getHideProfile() : false);

                                                if (user != null && !isProfileHidden) {
                                                    String otherUserId = user.getId();
                                                    boolean isOtherUserHotProfile = user.getHotProfile() != null && user.getHotProfile();

                                                    if (!likedUsers.contains(otherUserId) &&
                                                            !dislikedUsers.contains(otherUserId) &&
                                                            !matchedUsers.contains(otherUserId)) {
                                                        Integer otherUserAge = Integer.valueOf(user.getAge());
                                                        longitudeO = user.getLongitude();
                                                        latitudeO = user.getLatitude();

                                                        // Filtering logic based on hotProfile preference
                                                        if (isCurrentUserHotProfile && hotProfileOrNormalProfile) {
                                                            if (isOtherUserHotProfile && otherUserAge >= 18 && otherUserAge <= ageRange) {
                                                                mUsers.add(user);
                                                            }
                                                        } else {
                                                            if (otherUserAge >= 18 && otherUserAge <= ageRange) {
                                                                mUsers.add(user);
                                                            }
                                                        }
                                                        Log.d("HomeFragment", "User added: " + user.getName());
                                                    } else {
                                                        Log.d("HomeFragment", "User skipped (matched/liked/disliked): " + user.getName());
                                                    }
                                                }
                                            }

                                            userAdapter.notifyDataSetChanged();
                                            if (mUsers.isEmpty()) {
                                                noUsersTextView.setVisibility(View.VISIBLE);
                                                swipeView.setVisibility(View.GONE);
                                            } else {
                                                noUsersTextView.setVisibility(View.GONE);
                                                swipeView.setVisibility(View.VISIBLE);
                                            }

                                            progressBar.setVisibility(View.GONE);
                                        });
                                    });
                                });
                            }

                            @Override
                            public void onCancelled(@NonNull DatabaseError error) {
                                Log.e("HomeFragment", "Database error: " + error.getMessage());
                                progressBar.setVisibility(View.GONE);
                            }
                        });
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Log.e("HomeFragment", "Failed to fetch current user data: " + error.getMessage());
                    }
                });
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }


    private void fetchLikedUsers(String userId, OnUsersFetchedListener listener) {

        DatabaseReference likesRef = FirebaseDatabase.getInstance().getReference()
                .child("users")
                .child(userId)
                .child("likedList");
        likesRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                List<String> likedUsers = new ArrayList<>();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    likedUsers.add(snapshot.getKey()); // Assuming the user ID is the key
                }
                listener.onUsersFetched(likedUsers);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("HomeFragment", "Error fetching liked users: " + error.getMessage());
                listener.onUsersFetched(Collections.emptyList());
            }
        });
    }


    // Sample method to fetch disliked users
    private void fetchDislikedUsers(String userId, OnUsersFetchedListener listener) {
        // Implement your logic to fetch disliked users from the database
        DatabaseReference dislikesRef = FirebaseDatabase.getInstance().getReference()
                .child("users")
                .child(userId)
                .child("dislikedList");
        dislikesRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                List<String> dislikedUsers = new ArrayList<>();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    dislikedUsers.add(snapshot.getKey()); // Assuming the user ID is the key
                }
                listener.onUsersFetched(dislikedUsers);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("HomeFragment", "Error fetching disliked users: " + error.getMessage());
                listener.onUsersFetched(Collections.emptyList());
            }
        });
    }

    // Sample method to fetch matched users
    private void fetchMatchedUsers(String userId, OnUsersFetchedListener listener) {
        // Implement your logic to fetch matched users from the database
        DatabaseReference matchesRef = FirebaseDatabase.getInstance().getReference()
                .child("users")
                .child(userId)
                .child("matches");
        matchesRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                List<String> matchedUsers = new ArrayList<>();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    matchedUsers.add(snapshot.getKey()); // Assuming the user ID is the key
                }
                listener.onUsersFetched(matchedUsers);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("HomeFragment", "Error fetching matched users: " + error.getMessage());
                listener.onUsersFetched(Collections.emptyList());
            }
        });
    }

    // Listener interface for fetching users
    interface OnUsersFetchedListener {
        void onUsersFetched(List<String> users);
    }
    private void getCurrentUserPreferredGender(final PreferredGenderCallback callback) {
        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        DatabaseReference userRef = FirebaseDatabase.getInstance().getReference("users").child(userId);
        userRef.child("prefGender").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (dataSnapshot.exists()) {
                    String preferredGender = dataSnapshot.getValue(String.class);
                    callback.onPreferredGenderRetrieved(preferredGender);
                } else {
                    callback.onPreferredGenderRetrieved(null); // Handle the case where preferred gender is not set
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("HomeFragment", "Failed to get preferred gender: " + error.getMessage());
                callback.onPreferredGenderRetrieved(null); // Handle the error case
            }
        });
    }
    private void addToLikedList(String userId) {
        String currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        FirebaseDatabase.getInstance().getReference().child("users")
                .child(currentUserId)
                .child("likedList")
                .child(userId).setValue(true);
        FirebaseDatabase.getInstance().getReference().child("users")
                .child(userId)
                .child("likesList")
                .child(currentUserId).setValue(true);
        MatchChecker matchChecker = new MatchChecker(getContext());
        matchChecker.checkForMatch(userId, currentUserId);
        NotificationHelper.sendUserActionNotification(getContext(),userId, "like");
        NotificationHelper.addNotification(userId, "liked", "You have a new like", "Someone has liked your profile");
    }
    private void addToDislikedList(String userId) {
        String currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        FirebaseDatabase.getInstance().getReference().child("users")
                .child(currentUserId)
                .child("dislikedList")
                .child(userId).setValue(true);
    }
    private static class OneItemLinearLayoutManager extends LinearLayoutManager {
        public OneItemLinearLayoutManager(Context context) {
            super(context);
        }

        @Override
        public boolean canScrollVertically() {
            return false; // Disable scrolling
        }
    }
    private void setUpItemTouchHelper() {
        ItemTouchHelper.SimpleCallback simpleCallback = new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getAdapterPosition();
                User user = mUsers.get(position);
                String userId = user.getId(); // Assuming User model has a method to get user ID

                if (direction == ItemTouchHelper.RIGHT) {
                    addToLikedList(userId);
                } else if (direction == ItemTouchHelper.LEFT) {
                    addToDislikedList(userId);
                }

                mUsers.remove(position);
                userAdapter.notifyItemRemoved(position);
                if (mUsers.isEmpty()) {
                    swipeView.setVisibility(View.GONE);
                }
            }
            @Override
            public void onChildDraw(@NonNull Canvas c, @NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, float dX, float dY, int actionState, boolean isCurrentlyActive) {
                super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive);
                View itemView = viewHolder.itemView;

                float alpha = 1.0f - (Math.abs(dX) / recyclerView.getWidth());
                itemView.setAlpha(alpha);
                itemView.setTranslationX(dX);

                int iconSize = (int) (100 * recyclerView.getContext().getResources().getDisplayMetrics().density);

                if (dX > 0) {
                    int iconLeft = itemView.getLeft() + (int) (dX * 0.5f) - (iconSize / 2);
                    int iconTop = itemView.getTop() + (itemView.getHeight() - iconSize) / 2;
                    int iconRight = iconLeft + iconSize;
                    int iconBottom = iconTop + iconSize;

                    likeIcon.setBounds(iconLeft, iconTop, iconRight, iconBottom);
                    likeIcon.draw(c);
                } else if (dX < 0) {
                    int iconLeft = itemView.getRight() - (int) (Math.abs(dX) * 0.5f) - (iconSize / 2);
                    int iconTop = itemView.getTop() + (itemView.getHeight() - iconSize) / 2;
                    int iconRight = iconLeft + iconSize;
                    int iconBottom = iconTop + iconSize;

                    dislikeIcon.setBounds(iconLeft, iconTop, iconRight, iconBottom);
                    dislikeIcon.draw(c);
                }
            }
        };
        new ItemTouchHelper(simpleCallback).attachToRecyclerView(swipeView);
    }
}