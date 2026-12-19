package com.example.myspan;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class TransactionDecisionActivity extends AppCompatActivity {

    TextView txtTitle, txtAmount, txtMsg;
    GridLayout gridDebit, gridCredit;
    LinearLayout layoutTask;
    
    // Debit Buttons
    Button btnSelf, btnFamily, btnLab, btnOther, btnEmergency, btnCustodyDebit;
    
    // Credit Buttons
    Button btnIncome, btnReward, btnInvestment, btnCustodyCredit;
    
    Button btnCompleteTask;
    Spinner spinnerTasks;

    DatabaseHelper db;
    SharedPreferences preferences;
    double amount = 0;
    int notificationId = -1;
    String type = "DEBIT_PROMPT";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transaction_decision);

        db = new DatabaseHelper(this);
        preferences = getSharedPreferences("MySpanPrefs", MODE_PRIVATE);

        // Get data from intent
        amount = getIntent().getDoubleExtra("amount", 0);
        notificationId = getIntent().getIntExtra("notification_id", -1);
        type = getIntent().getStringExtra("type");
        if (type == null) type = "DEBIT_PROMPT";

        // Initialize views
        txtTitle = findViewById(R.id.txtDecisionTitle);
        txtAmount = findViewById(R.id.txtDecisionAmount);
        txtMsg = findViewById(R.id.txtDecisionMsg);
        txtAmount.setText("₹" + amount);

        gridDebit = findViewById(R.id.gridDebitOptions);
        gridCredit = findViewById(R.id.gridCreditOptions);
        layoutTask = findViewById(R.id.layoutTaskCompletion);

        // Debit Buttons
        btnSelf = findViewById(R.id.btnSelf);
        btnFamily = findViewById(R.id.btnFamily);
        btnLab = findViewById(R.id.btnLab);
        btnOther = findViewById(R.id.btnOther);
        btnEmergency = findViewById(R.id.btnEmergency);
        btnCustodyDebit = findViewById(R.id.btnCustodyDebit);

        // Credit Buttons
        btnIncome = findViewById(R.id.btnIncome);
        btnReward = findViewById(R.id.btnReward);
        btnInvestment = findViewById(R.id.btnInvestment);
        btnCustodyCredit = findViewById(R.id.btnCustodyCredit);

        btnCompleteTask = findViewById(R.id.btnCompleteTask);
        spinnerTasks = findViewById(R.id.spinnerTasks);

        setupDecisionFlow();
    }

    private void setupDecisionFlow() {
        if (type.equals("CREDIT_PROMPT")) {
            txtTitle.setText("Income Alert");
            txtMsg.setText("₹" + amount + " credited. Choose category:");
            gridCredit.setVisibility(View.VISIBLE);
            gridDebit.setVisibility(View.GONE);
            layoutTask.setVisibility(View.GONE);

            btnIncome.setOnClickListener(v -> showIncomeResetDialog());
            btnReward.setOnClickListener(v -> processCredit("Reward"));
            btnInvestment.setOnClickListener(v -> processCredit("Lab"));
            btnCustodyCredit.setOnClickListener(v -> processCredit("Custody"));
            
        } else {
            txtTitle.setText("Expense Alert");
            txtMsg.setText("₹" + amount + " debited. Choose where this money went:");
            gridDebit.setVisibility(View.VISIBLE);
            gridCredit.setVisibility(View.GONE);
            layoutTask.setVisibility(View.VISIBLE);

            btnSelf.setOnClickListener(v -> processDebit("Self"));
            btnFamily.setOnClickListener(v -> processDebit("Family"));
            btnLab.setOnClickListener(v -> processDebit("Lab"));
            btnOther.setOnClickListener(v -> processDebit("Other"));
            btnEmergency.setOnClickListener(v -> processDebit("Emergency"));
            btnCustodyDebit.setOnClickListener(v -> processDebit("Custody"));

            btnCompleteTask.setOnClickListener(v -> handleTaskCompletion());
            loadCompletedTasks();
        }
    }

    private void processCredit(String category) {
        if (category.equalsIgnoreCase("Lab") || category.equalsIgnoreCase("Investment") || category.equalsIgnoreCase("Investment Return") || category.equalsIgnoreCase("Lab Return")) {
            db.processLabCredit(amount);
        } else {
            db.processIncome(amount, category);
        }
        db.markNotificationActioned(notificationId, category + " Added", category);
        Toast.makeText(this, "Income stored as " + category, Toast.LENGTH_SHORT).show();
        finish();
    }

    private void showIncomeResetDialog() {
        new AlertDialog.Builder(this)
                .setTitle("New Income Detected")
                .setMessage("If this income belongs to a new financial period, you may reset the current period before adding this income.\n\nChoose an option below.")
                .setPositiveButton("RESET & ADD INCOME", (dialog, which) -> {
                    // Step 1 & 2 & 3 & 4 & 5: Perform Reset
                    String startDate = preferences.getString("period_start_date", "Start");
                    String endDate = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(new Date());
                    
                    db.performManualReset(startDate, endDate);
                    
                    // Update Period Start Date for New Period
                    preferences.edit().putString("period_start_date", endDate).apply();
                    
                    // Step 6: Add the new income amount
                    db.processIncome(amount, "Income");
                    db.markNotificationActioned(notificationId, "Income Added", "Income");
                    
                    Toast.makeText(this, "Period Reset & Income Added", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .setNeutralButton("ADD INCOME ONLY", (dialog, which) -> {
                    processCredit("Income");
                })
                .setNegativeButton("CANCEL", (dialog, which) -> dialog.dismiss())
                .show();
    }

    private void processDebit(String category) {
        db.processDebitCategorized(amount, category);
        db.markNotificationActioned(notificationId, category + " Expense", category);
        Toast.makeText(this, "Expense categorized as " + category, Toast.LENGTH_SHORT).show();
        finish();
    }

    private void loadCompletedTasks() {
        ArrayList<String> taskNames = new ArrayList<>();
        ArrayList<Integer> taskIds = new ArrayList<>();
        
        // FIXED: Changed getTasksForCompletion to getCompletedTasks to match DatabaseHelper
        Cursor cursor = db.getCompletedTasks();
        if (cursor != null && cursor.moveToFirst()) {
            do {
                taskIds.add(cursor.getInt(cursor.getColumnIndexOrThrow("id")));
                taskNames.add(cursor.getString(cursor.getColumnIndexOrThrow("task_name")));
            } while (cursor.moveToNext());
            cursor.close();
        }

        if (taskNames.isEmpty()) {
            taskNames.add("No Completed Tasks Available");
            btnCompleteTask.setEnabled(false);
        } else {
            btnCompleteTask.setEnabled(true);
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, taskNames);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerTasks.setAdapter(adapter);
        spinnerTasks.setTag(taskIds);
    }

    private void handleTaskCompletion() {
        Object tag = spinnerTasks.getTag();
        if (!(tag instanceof ArrayList)) return;
        
        @SuppressWarnings("unchecked")
        ArrayList<Integer> ids = (ArrayList<Integer>) tag;
        if (ids.isEmpty()) return;

        int selectedId = ids.get(spinnerTasks.getSelectedItemPosition());
        String taskName = spinnerTasks.getSelectedItem().toString();
        
        boolean success = db.markTaskAchieved(selectedId, amount);
        if (!success) {
            Toast.makeText(this, "Not enough money to satisfy this task.", Toast.LENGTH_LONG).show();
            return;
        }
        db.markNotificationActioned(notificationId, "Task Achieved: " + taskName, "Task Completion");
        
        Toast.makeText(this, "Task Satisfied Successfully 🏆", Toast.LENGTH_LONG).show();
        finish();
    }
}
