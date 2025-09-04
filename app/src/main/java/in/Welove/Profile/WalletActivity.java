package in.Welove.Profile;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.makeramen.roundedimageview.RoundedImageView;
import com.squareup.picasso.Picasso;

import in.Welove.Model.User;
import in.Welove.R;


public class WalletActivity extends AppCompatActivity {

    private static final int UPI_PAYMENT_REQUEST_CODE = 101;
    private static final String GOOGLE_PAY_PACKAGE_NAME = "com.google.android.apps.nbu.paisa.user";

    private RoundedImageView profileImage;
    private TextView name, walletBalance;
    private DatabaseReference userRef;
    private FirebaseUser currentUser;
    private Button addMoney;
    private double currentBalance;
    private ValueEventListener userDetailsListener;
    private Uri uri;

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_wallet);

        Toolbar toolbar = findViewById(R.id.toolbar);
        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        profileImage = findViewById(R.id.profile_pic);
        name = findViewById(R.id.userName);
        walletBalance = findViewById(R.id.walletBalance);
        addMoney = findViewById(R.id.add_Money_to_walletButton);

        if (currentUser != null) {
            fetchUserDetails(currentUser.getUid());
        }
        toolbar.setNavigationOnClickListener(v -> onBackPressed());
        addMoney.setOnClickListener(v -> {
            if (currentUser != null) {
                showAddMoneyDialog(currentUser.getUid());
            } else {
                Toast.makeText(WalletActivity.this, "User not logged in", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void fetchUserDetails(String userId) {
        userRef = FirebaseDatabase.getInstance().getReference().child("users").child(userId);
        userDetailsListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (dataSnapshot.exists()) {
                    User user = dataSnapshot.getValue(User.class);
                    if (user != null) {
                        name.setText(user.getName());

                        currentBalance = user.getWalletBalance();
                        walletBalance.setText("₹ " + currentBalance);
                        Picasso.get().load(user.getImageurl()).placeholder(R.drawable.defaultimage).into(profileImage);
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e("WalletActivity", "Failed to fetch user details: " + databaseError.getMessage());
            }
        };
        userRef.addValueEventListener(userDetailsListener);
    }

    private void showAddMoneyDialog(String userId) {
        LayoutInflater inflater = getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.dialog_add_money, null);
        EditText amountEditText = dialogView.findViewById(R.id.amount_edit_text);
        Button okButton = dialogView.findViewById(R.id.ok_button);
        Button cancelButton = dialogView.findViewById(R.id.cancel_button);

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setView(dialogView);
        AlertDialog dialog = builder.create();

        okButton.setOnClickListener(v -> {
            String amountStr = amountEditText.getText().toString().trim();
            if (!amountStr.isEmpty()) {
                try {
                    int amount = Integer.parseInt(amountStr);
                    if (amount <= 0) {
                        Toast.makeText(WalletActivity.this, "Please enter a valid amount.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    uri = getUpiPaymentUri("IB Mithra", "9398410120@okbizaxis", "Wallet Recharge", amountStr);
                    payWithUpi(uri, "IB Mithra", "9398410120@okbizaxis", amountStr);
                    dialog.dismiss();
                } catch (NumberFormatException e) {
                    Toast.makeText(WalletActivity.this, "Invalid amount entered.", Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(WalletActivity.this, "Please enter an amount.", Toast.LENGTH_SHORT).show();
            }
        });

        cancelButton.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private Uri getUpiPaymentUri(String name, String upiId, String transactionNote, String amount) {
        return new Uri.Builder()
                .scheme("upi")
                .authority("pay")
                .appendQueryParameter("pa", upiId)
                .appendQueryParameter("pn", name)
                .appendQueryParameter("tn", transactionNote)
                .appendQueryParameter("am", amount)
                .appendQueryParameter("cu", "INR")
                .build();
    }

    private void payWithUpi(Uri uri, String name, String upiId, String amount) {
        // Logging the details
        Log.e("WalletActivity", "Name: " + name + ", UPI ID: " + upiId + ", Amount: " + amount);

        // Intent to initiate UPI payment
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setData(uri);
        intent.setPackage(GOOGLE_PAY_PACKAGE_NAME);

        // Check if Google Pay is installed
        if (isAppInstalled(GOOGLE_PAY_PACKAGE_NAME)) {
            try {
                startActivityForResult(intent, UPI_PAYMENT_REQUEST_CODE);
            } catch (Exception e) {
                // Log if any exception occurs
                Log.e("WalletActivity", "Error launching Google Pay", e);
                Toast.makeText(this, "Error launching Google Pay", Toast.LENGTH_SHORT).show();
            }
        } else {
            // If Google Pay is not installed, redirect to Google Play Store
            try {
                Intent intent1 = new Intent(Intent.ACTION_VIEW);
                intent1.setData(Uri.parse("market://details?id=" + GOOGLE_PAY_PACKAGE_NAME));
                startActivity(intent1); // Redirects to Play Store
                Toast.makeText(this, "Google Pay is not installed. Redirecting to Play Store.", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                // Log in case of an error while opening Play Store
                Log.e("WalletActivity", "Error redirecting to Play Store", e);
                Toast.makeText(this, "Failed to open Google Play Store", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private boolean isAppInstalled(String packageName) {
        PackageManager pm = getPackageManager();
        try {
            pm.getPackageInfo(packageName, PackageManager.GET_ACTIVITIES);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == UPI_PAYMENT_REQUEST_CODE) {
            if (data != null) {
                String response = data.getStringExtra("response");
                handlePaymentResult(response);
            } else {
                Toast.makeText(this, "Payment failed or cancelled.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void handlePaymentResult(String response) {
        if (response == null) return;

        String[] responseArray = response.split("&");
        String status = "";
        for (String element : responseArray) {
            String[] splitElement = element.split("=");
            if (splitElement.length >= 2 && splitElement[0].equalsIgnoreCase("Status")) {
                status = splitElement[1];
            }
        }

        if (status.equalsIgnoreCase("Success")) {
            Toast.makeText(WalletActivity.this, "Transaction Successful", Toast.LENGTH_SHORT).show();
            updateWalletBalance();
        } else {
            Toast.makeText(WalletActivity.this, "Transaction Failed", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateWalletBalance() {
        int addedAmount = Integer.parseInt(uri.getQueryParameter("am"));
        double newBalance = currentBalance + addedAmount;
        userRef.child("walletBalance").setValue(newBalance)
                .addOnSuccessListener(aVoid -> {
                    currentBalance = newBalance;
                    walletBalance.setText("₹ " + currentBalance);
                    Toast.makeText(WalletActivity.this, "Wallet balance updated successfully", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> Toast.makeText(WalletActivity.this, "Failed to update wallet balance", Toast.LENGTH_SHORT).show());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (userRef != null && userDetailsListener != null) {
            userRef.removeEventListener(userDetailsListener);
        }
    }
}
