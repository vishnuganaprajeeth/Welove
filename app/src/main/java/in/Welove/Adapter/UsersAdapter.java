package in.Welove.Adapter;

import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import in.Welove.CustomDialog;
import in.Welove.Message.messagingActivity;
import in.Welove.Model.Chat;
import in.Welove.Model.User;
import in.Welove.R;
import in.Welove.SubscriptionActivity;

public class UsersAdapter extends RecyclerView.Adapter<UsersAdapter.ViewHolder> {

    private final Context mContext;
    private final List<User> mUsers;
    private final boolean isChat;

    public UsersAdapter(Context mContext, List<User> mUsers, boolean isChat) {
        this.mContext = mContext;
        this.mUsers = mUsers;
        this.isChat = isChat;

        // No need to sort users by last message anymore
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(mContext).inflate(R.layout.users_item, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        User user = mUsers.get(position);

        Glide.with(mContext).load(user.getImageurl()).into(holder.profile_image);
        holder.username.setText(user.getName());

        if (isChat) {
            holder.last_msg.setVisibility(View.VISIBLE);
            lastMessage(user.getId(), holder.last_msg, holder.lastmsgdate, holder.lastmsgTime, holder.unseenMessages);
            holder.img_on.setVisibility(user.getStatus() ? View.VISIBLE : View.GONE);
            holder.img_off.setVisibility(user.getStatus() ? View.GONE : View.VISIBLE);
        } else {
            holder.last_msg.setVisibility(View.GONE);
            holder.img_on.setVisibility(View.GONE);
            holder.lastmsgdate.setVisibility(View.GONE);
            holder.lastmsgTime.setVisibility(View.GONE);
            holder.img_off.setVisibility(View.VISIBLE);
            holder.unseenMessages.setVisibility(View.GONE);
        }
        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();
                DatabaseReference userRef = FirebaseDatabase.getInstance().getReference()
                        .child("users")
                        .child(currentUserId);

                userRef.addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                        if (dataSnapshot.exists()) {
                            Boolean isPremium =  dataSnapshot.child("p").getValue(Boolean.class);
                            Boolean isPremiumPlus =dataSnapshot.child("pp").getValue(Boolean.class);
                            Boolean isHot =dataSnapshot.child("hot").getValue(Boolean.class);

                            if ((isPremium != null && isPremium) || (isPremiumPlus != null && isPremiumPlus)|| (isHot != null && isHot)) {
                                Intent intent = new Intent(mContext, messagingActivity.class);
                                intent.putExtra("userid", user.getId());
                                mContext.startActivity(intent);
                            }
                            else {
                                DatabaseReference matchRef = FirebaseDatabase.getInstance().getReference()
                                        .child("users")
                                        .child(user.getId())
                                        .child("matches");

                                matchRef.child(currentUserId).addListenerForSingleValueEvent(new ValueEventListener() {
                                    @Override
                                    public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                                        // If the current user is in the other user's liked list
                                        if (dataSnapshot.exists()) {
                                            Intent intent = new Intent(mContext, messagingActivity.class);
                                            intent.putExtra("userid", user.getId());
                                            mContext.startActivity(intent);
                                        }
                                        else {
                                            CustomDialog customDialog = new CustomDialog(mContext);
                                            customDialog.show(
                                                    "Subscription Required",
                                                    "You must subscribe to a plan to message this user. Would you like to subscribe now?",
                                                    v -> {
                                                        Intent intent = new Intent(mContext, SubscriptionActivity.class);
                                                        mContext.startActivity(intent);
                                                        customDialog.dismiss();
                                                    },
                                                    false // Show the cancel button
                                            );
                                            customDialog.setNegativeButton("Cancel", v -> customDialog.dismiss());
                                        }
                                    }
                                    @Override
                                    public void onCancelled(@NonNull DatabaseError databaseError) {
                                        Toast.makeText(mContext, "Error checking liked list.", Toast.LENGTH_SHORT).show();
                                    }
                                });
                            }
                        } else {
                            Toast.makeText(mContext, "Unable to check premium status. Please try again later.", Toast.LENGTH_SHORT).show();
                        }
                    }
                    @Override
                    public void onCancelled(@NonNull DatabaseError databaseError) {
                        Toast.makeText(mContext, "Error checking premium status.", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    @Override
    public int getItemCount() {
        return mUsers.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        public TextView username, last_msg, lastmsgdate, lastmsgTime, unseenMessages;
        public ImageView profile_image;
        public View img_on, img_off;

        public ViewHolder(View itemView) {
            super(itemView);
            username = itemView.findViewById(R.id.username);
            profile_image = itemView.findViewById(R.id.profile_image);
            lastmsgdate = itemView.findViewById(R.id.Date);
            last_msg = itemView.findViewById(R.id.last_msg);
            lastmsgTime = itemView.findViewById(R.id.time);
            img_on = itemView.findViewById(R.id.img_on);
            img_off = itemView.findViewById(R.id.img_off);
            unseenMessages = itemView.findViewById(R.id.unseenMessages);
        }
    }

    private void lastMessage(String userid, TextView last_msg, TextView lastmsgdate, TextView lastmsgTime, TextView unseenMessages) {
        FirebaseUser firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        DatabaseReference reference = FirebaseDatabase.getInstance()
                .getReference("users")
                .child(firebaseUser.getUid())
                .child("Chatlist")
                .child(userid)
                .child("Chats");

        reference.orderByChild("timestamp").limitToLast(1).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (dataSnapshot.exists()) {
                    for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                        Chat chat = snapshot.getValue(Chat.class);
                        if (chat != null) {
                            String latestMessage;
                            switch (chat.getType()) {
                                case "text":
                                    latestMessage = chat.getMessage();
                                    break;
                                case "image":
                                    latestMessage = "\uD83D\uDCF7 Image";
                                    break;
                                case "audio":
                                    latestMessage = "\uD83C\uDF99\uFE0F Audio";
                                    break;
                                default:
                                    latestMessage = "New Message";
                            }
                            last_msg.setText(latestMessage);
                            lastmsgTime.setText(formatTimestamp(chat.getTimestamp()));
                            lastmsgdate.setText(formatDate(chat.getTimestamp()));
                        }
                    }
                } else {
                    last_msg.setText("");
                    lastmsgTime.setText("");
                    lastmsgdate.setText("");
                }
                fetchUnseenMessagesCount(userid, unseenMessages);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("lastMessage", "Error fetching last message: " + error.getMessage());
            }
        });
    }

    private String formatTimestamp(Long timestamp) {
        if (timestamp != null) {
            Date date = new Date(timestamp);
            SimpleDateFormat timeFormat = new SimpleDateFormat("hh:mm a", Locale.getDefault());
            return timeFormat.format(date);
        }
        return "";
    }

    private String formatDate(Long timestamp) {
        if (timestamp != null) {
            Date date = new Date(timestamp);
            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            return dateFormat.format(date);
        }
        return "";
    }

    private void fetchUnseenMessagesCount(String userid, TextView unseenMessages) {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) return;

        DatabaseReference reference = FirebaseDatabase.getInstance()
                .getReference("users")
                .child(currentUser.getUid())
                .child("Chatlist")
                .child(userid)
                .child("Chats");

        reference.orderByChild("isseen").equalTo(false).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                int unseenCount = 0;
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    Chat chat = snapshot.getValue(Chat.class);
                    if (chat != null && !chat.getSender().equals(currentUser.getUid())) {
                        unseenCount++;
                    }
                }
                if (unseenCount > 0) {
                    unseenMessages.setText(String.valueOf(unseenCount));
                    unseenMessages.setVisibility(View.VISIBLE);
                } else {
                    unseenMessages.setVisibility(View.GONE);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("unseenMessages", "Error fetching unseen messages count: " + error.getMessage());
            }
        });
    }

}
