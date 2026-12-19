package com.example.myspan;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import java.util.concurrent.Executor;

public class AppLockActivity extends AppCompatActivity {

    private View[] dots;
    private final StringBuilder pinInput = new StringBuilder();
    private String savedPin;
    private SharedPreferences prefs;
    private int pinLength = 4;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_app_lock);

        prefs = getSharedPreferences("MySpanPrefs", MODE_PRIVATE);
        savedPin = prefs.getString("appLockPin", "");
        pinLength = savedPin.length();
        boolean isFingerprintEnabled = prefs.getBoolean("fingerprintEnabled", false);

        initViews();
        setupKeypad();

        if (isFingerprintEnabled) {
            showBiometricPrompt();
        }
    }

    private void initViews() {
        dots = new View[6];
        dots[0] = findViewById(R.id.dot1);
        dots[1] = findViewById(R.id.dot2);
        dots[2] = findViewById(R.id.dot3);
        dots[3] = findViewById(R.id.dot4);
        dots[4] = findViewById(R.id.dot5);
        dots[5] = findViewById(R.id.dot6);

        if (pinLength == 6) {
            dots[4].setVisibility(View.VISIBLE);
            dots[5].setVisibility(View.VISIBLE);
        }

        findViewById(R.id.txtForgotPin).setOnClickListener(v -> showForgotPinFlow());
        
        ImageButton btnFingerprint = findViewById(R.id.btnFingerprint);
        if (!prefs.getBoolean("fingerprintEnabled", false)) {
            btnFingerprint.setVisibility(View.INVISIBLE);
        } else {
            btnFingerprint.setOnClickListener(v -> showBiometricPrompt());
        }
    }

    private void setupKeypad() {
        int[] buttonIds = {R.id.btn0, R.id.btn1, R.id.btn2, R.id.btn3, R.id.btn4, R.id.btn5, R.id.btn6, R.id.btn7, R.id.btn8, R.id.btn9};
        for (int id : buttonIds) {
            Button btn = findViewById(id);
            btn.setOnClickListener(v -> appendPin(btn.getText().toString()));
        }

        findViewById(R.id.btnBackspace).setOnClickListener(v -> deleteLastDigit());
    }

    private void appendPin(String digit) {
        if (pinInput.length() < pinLength) {
            pinInput.append(digit);
            updateDots();
            if (pinInput.length() == pinLength) {
                checkPin();
            }
        }
    }

    private void deleteLastDigit() {
        if (pinInput.length() > 0) {
            pinInput.deleteCharAt(pinInput.length() - 1);
            updateDots();
        }
    }

    private void updateDots() {
        for (View dot : dots) {
            dot.setBackgroundTintList(ContextCompat.getColorStateList(this, android.R.color.white));
        }
        for (int i = 0; i < dots.length; i++) {
            dots[i].setAlpha(i < pinInput.length() ? 1.0f : 0.3f);
        }
    }

    private void checkPin() {
        if (pinInput.toString().equals(savedPin)) {
            onSuccess();
        } else {
            onFailure();
        }
    }

    private void onSuccess() {
        startActivity(new Intent(this, DashboardActivity.class));
        finish();
    }

    private void onFailure() {
        Vibrator vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        if (vibrator != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(300, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                vibrator.vibrate(300);
            }
        }

        Animation shake = AnimationUtils.loadAnimation(this, R.anim.shake); 
        findViewById(R.id.pinIndicatorLayout).startAnimation(shake);
        
        Toast.makeText(this, "❌ Incorrect PIN", Toast.LENGTH_SHORT).show();
        pinInput.setLength(0);
        updateDots();
    }

    private void showBiometricPrompt() {
        Executor executor = ContextCompat.getMainExecutor(this);
        BiometricPrompt biometricPrompt = new BiometricPrompt(AppLockActivity.this,
                executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                super.onAuthenticationError(errorCode, errString);
            }

            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
                onSuccess();
            }

            @Override
            public void onAuthenticationFailed() {
                super.onAuthenticationFailed();
            }
        });

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Unlock MySpan")
                .setSubtitle("Use your fingerprint to access your financial data")
                .setNegativeButtonText("Use PIN")
                .build();

        biometricPrompt.authenticate(promptInfo);
    }

    private void showForgotPinFlow() {
        String question = prefs.getString("securityQuestion", "No question set");
        String answer = prefs.getString("securityAnswer", "");

        EditText etAnswer = new EditText(this);
        new AlertDialog.Builder(this)
                .setTitle("Security Question")
                .setMessage(question)
                .setView(etAnswer)
                .setPositiveButton("Verify", (dialog, which) -> {
                    if (etAnswer.getText().toString().trim().equalsIgnoreCase(answer)) {
                        Intent intent = new Intent(this, AppLockSetupActivity.class);
                        intent.putExtra("isReset", true);
                        startActivity(intent);
                        finish();
                    } else {
                        Toast.makeText(this, "❌ Incorrect Answer", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
