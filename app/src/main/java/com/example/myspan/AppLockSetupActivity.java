package com.example.myspan;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class AppLockSetupActivity extends AppCompatActivity {

    private EditText etNewPin, etConfirmPin, etSecurityAnswer;
    private Spinner spSecurityQuestion;
    private Button btnSavePin;
    private SharedPreferences prefs;
    private boolean isResetFlow = false;

    private String[] questions = {
            "What is your favourite food?",
            "What is your favourite colour?",
            "What is your dream vehicle?",
            "Custom Question"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_app_lock_setup);

        prefs = getSharedPreferences("MySpanPrefs", MODE_PRIVATE);
        isResetFlow = getIntent().getBooleanExtra("isReset", false);

        etNewPin = findViewById(R.id.etNewPin);
        etConfirmPin = findViewById(R.id.etConfirmPin);
        etSecurityAnswer = findViewById(R.id.etSecurityAnswer);
        spSecurityQuestion = findViewById(R.id.spSecurityQuestion);
        btnSavePin = findViewById(R.id.btnSavePin);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, questions);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spSecurityQuestion.setAdapter(adapter);

        btnSavePin.setOnClickListener(v -> savePin());
    }

    private void savePin() {
        String pin = etNewPin.getText().toString().trim();
        String confirm = etConfirmPin.getText().toString().trim();
        String answer = etSecurityAnswer.getText().toString().trim();
        String question = spSecurityQuestion.getSelectedItem().toString();

        if (pin.length() < 4) {
            etNewPin.setError("PIN must be at least 4 digits");
            return;
        }

        if (!pin.equals(confirm)) {
            etConfirmPin.setError("PINs do not match");
            return;
        }

        if (answer.isEmpty()) {
            etSecurityAnswer.setError("Answer is required");
            return;
        }

        prefs.edit()
                .putString("appLockPin", pin)
                .putString("securityQuestion", question)
                .putString("securityAnswer", answer)
                .putBoolean("appLockEnabled", true)
                .apply();

        Toast.makeText(this, isResetFlow ? "✅ PIN Reset Successfully" : "✅ PIN Created Successfully", Toast.LENGTH_SHORT).show();
        finish();
    }
}
