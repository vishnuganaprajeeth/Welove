package in.Welove.Authentication;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.Nullable;
import com.google.firebase.auth.FirebaseAuth;
import in.Welove.BaseActivity;
import in.Welove.CustomDialog;
import in.Welove.R;

public class EmailRegistrationActivity extends BaseActivity {

    private EditText emailEditText, passwordEditText, confirmPasswordEditText;
    private Button nextButton;
    private TextView loginTextView;
    private FirebaseAuth firebaseAuth;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_email_registration);

        // Initialize Firebase Auth
        firebaseAuth = FirebaseAuth.getInstance();

        // Bind views
        emailEditText = findViewById(R.id.email);
        passwordEditText = findViewById(R.id.password);
        confirmPasswordEditText = findViewById(R.id.confirmpassword);
        nextButton = findViewById(R.id.next_button);
        loginTextView = findViewById(R.id.txt_Login);

        // Set click listeners
        nextButton.setOnClickListener(v -> validateInputAndProceed());
        loginTextView.setOnClickListener(v -> navigateToLogin());
    }

    private void navigateToLogin() {
        Intent intent = new Intent(EmailRegistrationActivity.this, LoginActivity1.class);
        startActivity(intent);
        finish();
    }

    private void validateInputAndProceed() {
        String email = emailEditText.getText().toString().trim();
        String password = passwordEditText.getText().toString().trim();
        String confirmPassword = confirmPasswordEditText.getText().toString().trim();

        if (!isValidInput(email, password, confirmPassword)) return;

        checkIfEmailExists(email, password);
    }

    private boolean isValidInput(String email, String password, String confirmPassword) {
        if (TextUtils.isEmpty(email)) {
            emailEditText.setError("Email is required");
            return false;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailEditText.setError("Enter a valid email address");
            return false;
        }
        if (TextUtils.isEmpty(password)) {
            passwordEditText.setError("Password is required");
            return false;
        }
        if (password.length() < 8) {
            passwordEditText.setError("Password must be at least 8 characters");
            return false;
        }
        if (TextUtils.isEmpty(confirmPassword)) {
            confirmPasswordEditText.setError("Confirm password is required");
            return false;
        }
        if (!password.equals(confirmPassword)) {
            confirmPasswordEditText.setError("Passwords do not match");
            return false;
        }
        return true;
    }

    private void checkIfEmailExists(String email, String password) {
        firebaseAuth.fetchSignInMethodsForEmail(email).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                boolean isNewUser = task.getResult().getSignInMethods().isEmpty();
                if (isNewUser) {
                    navigateToDOBActivity(email, password);
                } else {
                    showEmailAlreadyRegisteredDialog();
                }
            } else {
                Toast.makeText(EmailRegistrationActivity.this, "Failed to check email. Please try again.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void navigateToDOBActivity(String email, String password) {
        Intent dobIntent = new Intent(EmailRegistrationActivity.this, DOBActivity.class);
        dobIntent.putExtra("email", email);
        dobIntent.putExtra("password", password);
        startActivity(dobIntent);
    }

    private void showEmailAlreadyRegisteredDialog() {
        CustomDialog customDialog = new CustomDialog(EmailRegistrationActivity.this);
        customDialog.show(
                "Email Already Registered",
                "This email is already registered. Please log in instead.",
                v -> customDialog.dismiss(),
                true
        );
    }
}
