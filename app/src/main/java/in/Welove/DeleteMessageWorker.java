package in.Welove;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;

public class DeleteMessageWorker extends Worker {

    public static final String MESSAGE_ID = "MESSAGE_ID";
    public static final String RECEIVER_ID = "RECEIVER_ID";

    public DeleteMessageWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        // Get the input data
        String messageId = getInputData().getString(MESSAGE_ID);
        String receiverId = getInputData().getString(RECEIVER_ID);
        String senderId = FirebaseAuth.getInstance().getCurrentUser() != null ? FirebaseAuth.getInstance().getCurrentUser().getUid() : null;

        if (messageId == null || receiverId == null || senderId == null) {
            Log.e("DeleteMessageWorker", "Missing parameters.");
            return Result.failure();
        }

        Log.d("DeleteMessageWorker", "Started deleting message: " + messageId);

        FirebaseDatabase database = FirebaseDatabase.getInstance();

        // Reference to sender and receiver message
        DatabaseReference senderMessageRef = database.getReference("users")
                .child(senderId)
                .child("Chatlist")
                .child(receiverId)
                .child("Chats")
                .child(messageId);

        DatabaseReference receiverMessageRef = database.getReference("users")
                .child(receiverId)
                .child("Chatlist")
                .child(senderId)
                .child("Chats")
                .child(messageId);

        // Perform removal tasks
        Task<Void> deleteSenderMessage = senderMessageRef.removeValue();
        Task<Void> deleteReceiverMessage = receiverMessageRef.removeValue();

        // Use Tasks.whenAll to wait for all tasks to finish
        Task<Void> allTasks = Tasks.whenAll(deleteSenderMessage, deleteReceiverMessage);

        // Add onCompleteListener to handle the result of both deletions
        allTasks.addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                Log.d("DeleteMessageWorker", "Message deleted from both sender and receiver: " + messageId);
            } else {
                Log.e("DeleteMessageWorker", "Failed to delete message: " + messageId);
            }
        });

        // Return success once the deletion is complete
        return Result.success();
    }
}
