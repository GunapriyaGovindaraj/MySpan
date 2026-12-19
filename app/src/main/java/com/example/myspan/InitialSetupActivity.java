package com.example.myspan;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class InitialSetupActivity extends AppCompatActivity {

    private EditText etInitialAmount;
    private Button btnStartTracking;
    private DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_initial_setup);

        etInitialAmount = findViewById(R.id.etInitialAmount);
        btnStartTracking = findViewById(R.id.btnStartTracking);
        db = new DatabaseHelper(this);

        btnStartTracking.setOnClickListener(v -> handleStartTracking());
    }

    private void handleStartTracking() {
        String amountStr = etInitialAmount.getText().toString().trim();

        if (amountStr.isEmpty()) {
            etInitialAmount.setError("Please enter an amount");
            return;
        }

        double initialAmount;
        try {
            initialAmount = Double.parseDouble(amountStr);
        } catch (NumberFormatException e) {
            etInitialAmount.setError("Invalid amount");
            return;
        }

        // 1. Initialize Database with starting money
        // Spec: becomes both the Opening Amount and Total Balance
        db.updateInitialBalance(initialAmount);

        // 2. Save Setup Completion Flag and Period Start Date
        SharedPreferences preferences = getSharedPreferences("MySpanPrefs", MODE_PRIVATE);
        SharedPreferences.Editor editor = preferences.edit();
        editor.putBoolean("isSetupCompleted", true);
        
        // Also set the legacy flag to prevent DashboardActivity's old dialog
        editor.putBoolean("first_time", false);
        
        String currentDate = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(new Date());
        editor.putString("period_start_date", currentDate);
        editor.apply();

        // 3. Navigate to Dashboard
        Toast.makeText(this, "Welcome to MySpan!", Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(InitialSetupActivity.this, DashboardActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
