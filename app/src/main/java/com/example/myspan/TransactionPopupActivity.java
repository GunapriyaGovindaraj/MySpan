package com.example.myspan;

import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class TransactionPopupActivity extends AppCompatActivity {

    private DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        db = new DatabaseHelper(this);

        String sms = getIntent().getStringExtra("sms_text");
        if (sms == null) {
            finish();
            return;
        }

        double amount = TransactionParser.extractAmount(sms);
        String type = TransactionParser.detectType(sms);

        TransactionCategoryDialog.show(
                this,
                type,
                amount,
                category -> {
                    // 1. Save Transaction to History (Using correct 6-param signature)
                    String timestamp = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(new Date());
                    db.insertNotification(category + " Alert", sms, type, category, amount, timestamp);
                    
                    // 2. Process based on Credit/Debit with automatic fetching
                    if (type.equals("CREDIT")) {
                        if (category.equalsIgnoreCase("Lab") || category.equalsIgnoreCase("Investment") || category.equalsIgnoreCase("Investment Return") || category.equalsIgnoreCase("Lab Return")) {
                            db.processLabCredit(amount);
                        } else {
                            db.processIncome(amount, category);
                        }
                    } else {
                        String bucket = getBucketColumn(category);
                        if (!bucket.isEmpty()) {
                            db.processExpense(amount, bucket);
                        }
                    }

                    Toast.makeText(this, category + " recorded", Toast.LENGTH_SHORT).show();
                    finish();
                });
    }

    private String getBucketColumn(String category) {
        switch (category) {
            case "Self": return "self";
            case "Family": return "family";
            case "Emergency": return "emergency";
            case "Investment": return "lab";
            case "Lab": return "lab";
            case "Others": return "other_bucket";
            case "Custody Return": return "custody";
            default: return "";
        }
    }
}
