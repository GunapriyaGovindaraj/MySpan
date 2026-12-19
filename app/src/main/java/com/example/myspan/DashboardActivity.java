package com.example.myspan;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.OptIn;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.media3.common.util.UnstableApi;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DashboardActivity extends AppCompatActivity {

    private static final int PERMISSION_CODE = 101;

    TextView txtOpeningAmount, txtIncome, txtExpense, txtReward, txtBalance, txtSavings;
    TextView txtSelfAmount, txtFamilyAmount, txtLabAmount, txtLabReturnAmount, txtOthersAmount, txtCustodyAmount, txtEmergencyAmount;
    TextView txtSelfPercent, txtFamilyPercent, txtLabPercent, txtOthersPercent, txtEmergencyPercent;
    TextView txtBadgeCount, txtDashGreeting, txtDashQuote;
    
    ImageView profileImageDashboard;
    TextView txtUserName;
    
    Button btnMove, btnNoSms;
    ImageView imgNotification, imgMenu;
    View layoutNotification;
    FloatingActionButton fabReset;

    DatabaseHelper db;
    SharedPreferences preferences;
    double currentBalance = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        db = new DatabaseHelper(this);
        preferences = getSharedPreferences("MySpanPrefs", MODE_PRIVATE);

        // Initial Period Start Date if missing
        if(!preferences.contains("period_start_date")) {
            String currentDate = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(new Date());
            preferences.edit().putString("period_start_date", currentDate).apply();
        }

        txtOpeningAmount = findViewById(R.id.txtOpeningAmount);
        txtIncome = findViewById(R.id.txtIncome);
        txtExpense = findViewById(R.id.txtExpense);
        txtReward = findViewById(R.id.txtReward);
        txtBalance = findViewById(R.id.txtBalance);
        txtSavings = findViewById(R.id.txtSavings);
        
        txtSelfAmount = findViewById(R.id.txtSelfAmount);
        txtFamilyAmount = findViewById(R.id.txtFamilyAmount);
        txtLabAmount = findViewById(R.id.txtLabAmount);
        txtLabReturnAmount = findViewById(R.id.txtLabReturnAmount);
        txtOthersAmount = findViewById(R.id.txtOthersAmount);
        txtCustodyAmount = findViewById(R.id.txtCustodyAmount);
        txtEmergencyAmount = findViewById(R.id.txtEmergencyAmount);

        txtSelfPercent = findViewById(R.id.txtSelfPercent);
        txtFamilyPercent = findViewById(R.id.txtFamilyPercent);
        txtLabPercent = findViewById(R.id.txtLabPercent);
        txtOthersPercent = findViewById(R.id.txtOthersPercent);
        txtEmergencyPercent = findViewById(R.id.txtEmergencyPercent);
        txtBadgeCount = findViewById(R.id.txtBadgeCount);
        txtDashGreeting = findViewById(R.id.txtDashGreeting);
        txtDashQuote = findViewById(R.id.txtDashQuote);

        btnMove = findViewById(R.id.btnmove);
        btnNoSms = findViewById(R.id.btnNoSms);
        imgNotification = findViewById(R.id.imgNotification);
        layoutNotification = findViewById(R.id.layoutNotification);
        imgMenu = findViewById(R.id.imgMenu);
        fabReset = findViewById(R.id.fabReset);
        
        profileImageDashboard = findViewById(R.id.profileImageDashboard);
        txtUserName = findViewById(R.id.txtUserName);

        profileImageDashboard.setOnClickListener(v -> {
            startActivity(new Intent(this, ProfileActivity.class));
        });

        requestPermissions();
        loadDashboard();
        loadProfileHeader();

        imgMenu.setOnClickListener(this::showMenu);
        View.OnClickListener notifClick = v -> {
            Intent intent = new Intent(this, NotificationActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            startActivity(intent);
        };
        imgNotification.setOnClickListener(notifClick);
        if (layoutNotification != null) layoutNotification.setOnClickListener(notifClick);

        btnMove.setOnClickListener(v -> showMoveMoneyDialog());
        btnNoSms.setOnClickListener(v -> showNoSmsDialog());
        fabReset.setOnClickListener(v -> handleResetRequest());

        // Expense Card Breakdown Popup
        View cardExpense = findViewById(R.id.cardExpense);
        if (cardExpense != null) {
            cardExpense.setOnClickListener(v -> showExpenseBreakdownPopup());
        }
    }

    private void handleResetRequest() {
        if (!db.hasFinancialActivity()) {
            new AlertDialog.Builder(this)
                    .setTitle("Nothing to Reset")
                    .setMessage("No financial activity is available for this period. There is nothing to reset.")
                    .setPositiveButton("OK", null)
                    .show();
        } else {
            new AlertDialog.Builder(this)
                    .setTitle("Confirm Monthly Reset")
                    .setMessage("Are you sure you want to reset this month's financial records? Your monthly summary will be saved before resetting.")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Reset", (dialog, which) -> performReset())
                    .show();
        }
    }

    private void performReset() {
        String startDate = preferences.getString("period_start_date", "Start");
        String endDate = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(new Date());

        if (db.performManualReset(startDate, endDate)) {
            // Update Period Start Date for New Period
            preferences.edit().putString("period_start_date", endDate).apply();
            loadDashboard();
            new AlertDialog.Builder(this)
                    .setTitle("Reset Successful")
                    .setMessage("Your monthly summary has been saved and the new period has started.")
                    .setPositiveButton("OK", null)
                    .show();
        } else {
            new AlertDialog.Builder(this)
                    .setTitle("Reset Failed")
                    .setMessage("Could not save monthly summary. Please try again.")
                    .setPositiveButton("OK", null)
                    .show();
        }
    }

    private void showExpenseBreakdownPopup() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_expense_breakdown, null);
        TextView popSelf = view.findViewById(R.id.popSelf);
        TextView popFamily = view.findViewById(R.id.popFamily);
        TextView popLab = view.findViewById(R.id.popLab);
        TextView popOther = view.findViewById(R.id.popOther);
        TextView popEmergency = view.findViewById(R.id.popEmergency);
        TextView popTotal = view.findViewById(R.id.popTotal);
        Button btnClose = view.findViewById(R.id.btnPopClose);

        Cursor cursor = db.getDashboardData();
        if (cursor != null && cursor.moveToFirst()) {
            double self = cursor.getDouble(cursor.getColumnIndexOrThrow("self"));
            double family = cursor.getDouble(cursor.getColumnIndexOrThrow("family"));
            double lab = cursor.getDouble(cursor.getColumnIndexOrThrow("lab"));
            double other = cursor.getDouble(cursor.getColumnIndexOrThrow("other_bucket"));
            double emergency = cursor.getDouble(cursor.getColumnIndexOrThrow("emergency"));
            double total = self + family + lab + other + emergency;

            if (total > 0) {
                popSelf.setText(String.format(Locale.getDefault(), "₹%.0f • %.0f%%", self, (self / total) * 100));
                popFamily.setText(String.format(Locale.getDefault(), "₹%.0f • %.0f%%", family, (family / total) * 100));
                popLab.setText(String.format(Locale.getDefault(), "₹%.0f • %.0f%%", lab, (lab / total) * 100));
                popOther.setText(String.format(Locale.getDefault(), "₹%.0f • %.0f%%", other, (other / total) * 100));
                popEmergency.setText(String.format(Locale.getDefault(), "₹%.0f • %.0f%%", emergency, (emergency / total) * 100));
            } else {
                popSelf.setText("₹0 • 0%");
                popFamily.setText("₹0 • 0%");
                popLab.setText("₹0 • 0%");
                popOther.setText("₹0 • 0%");
                popEmergency.setText("₹0 • 0%");
            }
            popTotal.setText(String.format(Locale.getDefault(), "₹%.0f", total));
            cursor.close();
        }

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(view)
                .create();
        
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        btnClose.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private void showMenu(View v) {
        PopupMenu popup = new PopupMenu(this, v);
        popup.getMenuInflater().inflate(R.menu.nav_menu, popup.getMenu());
        popup.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.menuDashboard) return true;
            
            Intent intent = null;
            if (id == R.id.menuTasks) intent = new Intent(this, TaskListActivity.class);
            else if (id == R.id.menuTransactions) intent = new Intent(this, TransactionActivity.class);
            else if (id == R.id.menuProfile) intent = new Intent(this, ProfileActivity.class);
            
            if (intent != null) {
                intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
                return true;
            } else if (id == R.id.menuLogout) {
                showLogoutConfirmation();
                return true;
            }
            return false;
        });
        popup.show();
    }

    @OptIn(markerClass = UnstableApi.class)
    private void showLogoutConfirmation() {
        new AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Logout", (d, w) -> {
                    Intent intent = new Intent(this, SplashActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadDashboard();
        loadProfileHeader();
    }

    private void loadProfileHeader() {
        String name = preferences.getString("full_name", "User");
        String imagePath = preferences.getString("profile_image", "");
        txtUserName.setText(name);

        Calendar c = Calendar.getInstance();
        int hour = c.get(Calendar.HOUR_OF_DAY);
        String greetingText;
        if (hour >= 5 && hour < 12) greetingText = "Good Morning,";
        else if (hour >= 12 && hour < 17) greetingText = "Good Afternoon,";
        else greetingText = "Good Evening,";
        txtDashGreeting.setText(greetingText);

        // Dynamic Quote based on stats
        int[] tStats = db.getTaskStats();
        if (tStats[2] > 0) txtDashQuote.setText("\"Success is built one goal at a time.\"");
        else if (tStats[3] > 0) txtDashQuote.setText("\"Every small saving brings you closer.\"");
        else txtDashQuote.setText("\"Every rupee saved builds tomorrow.\"");

        if (!imagePath.isEmpty()) {
            try {
                File file = new File(imagePath);
                if (file.exists()) {
                    profileImageDashboard.setImageURI(Uri.fromFile(file));
                } else {
                    profileImageDashboard.setImageResource(R.drawable.ic_person);
                }
            } catch (Exception e) {
                profileImageDashboard.setImageResource(R.drawable.ic_person);
            }
        } else {
            profileImageDashboard.setImageResource(R.drawable.ic_person);
        }
    }

    private void showMoveMoneyDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_move_money, null);
        EditText etAmount = view.findViewById(R.id.etMoveAmount);
        RadioGroup rgMoveTo = view.findViewById(R.id.rgMoveTo);
        RadioButton rbTask = view.findViewById(R.id.rbTask);
        LinearLayout layoutTaskSelection = view.findViewById(R.id.layoutTaskSelection);
        Spinner spTasks = view.findViewById(R.id.spTasks);
        Button btnCancel = view.findViewById(R.id.btnCancel);
        Button btnDoMove = view.findViewById(R.id.btnDoMove);

        ArrayList<String> taskNames = new ArrayList<>();
        ArrayList<Integer> taskIds = new ArrayList<>();
        Cursor cursor = db.getActiveTasks();
        if (cursor != null && cursor.moveToFirst()) {
            do {
                taskIds.add(cursor.getInt(cursor.getColumnIndexOrThrow("id")));
                taskNames.add(cursor.getString(cursor.getColumnIndexOrThrow("task_name")));
            } while (cursor.moveToNext());
            cursor.close();
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, taskNames);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spTasks.setAdapter(adapter);

        rgMoveTo.setOnCheckedChangeListener((group, checkedId) -> layoutTaskSelection.setVisibility(checkedId == R.id.rbTask ? View.VISIBLE : View.GONE));

        AlertDialog dialog = new AlertDialog.Builder(this).setView(view).create();
        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnDoMove.setOnClickListener(v -> {
            String amountStr = etAmount.getText().toString().trim();
            if (amountStr.isEmpty()) return;
            double amount = Double.parseDouble(amountStr);

            if (rbTask.isChecked()) {
                if (amount > currentBalance) {
                    Toast.makeText(this, "Insufficient balance!", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (taskIds.isEmpty()) {
                    Toast.makeText(this, "No active tasks", Toast.LENGTH_SHORT).show();
                    return;
                }
                db.moveMoneyToTask(taskIds.get(spTasks.getSelectedItemPosition()), amount);
                loadDashboard();
                dialog.dismiss();
            } else {
                if (db.moveMoneyToCustody(amount)) {
                    loadDashboard();
                    dialog.dismiss();
                } else {
                    Toast.makeText(this, "Insufficient Available Balance", Toast.LENGTH_SHORT).show();
                }
            }
        });
        dialog.show();
    }

    private void showNoSmsDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_no_sms, null);
        EditText etAmount = view.findViewById(R.id.etNoSmsAmount);
        EditText etNote = view.findViewById(R.id.etNoSmsNote);
        RadioButton rbGain = view.findViewById(R.id.rbGain);
        Button btnOk = view.findViewById(R.id.btnNoSmsOk);
        Button btnCancel = view.findViewById(R.id.btnNoSmsCancel);

        AlertDialog dialog = new AlertDialog.Builder(this).setView(view).create();

        btnOk.setOnClickListener(v -> {
            String amountStr = etAmount.getText().toString().trim();
            String note = etNote.getText().toString().trim();
            if (amountStr.isEmpty()) return;
            double amount = Double.parseDouble(amountStr);

            if (rbGain.isChecked()) {
                db.processIncome(amount, "Reward");
                long id = db.insertNotification("Manual Gain", note.isEmpty() ? "Manual Positive Entry" : note, DatabaseHelper.TYPE_MANUAL_GAIN, "Reward", amount, String.valueOf(System.currentTimeMillis()));
                db.markNotificationActioned((int)id, "Manual Gain", "Reward");
            } else {
                db.processExpense(amount, "Other");
                long id = db.insertNotification("Manual Loss", note.isEmpty() ? "Manual Negative Entry" : note, DatabaseHelper.TYPE_MANUAL_LOSS, "Other", amount, String.valueOf(System.currentTimeMillis()));
                db.markNotificationActioned((int)id, "Manual Loss", "Other");
            }
            loadDashboard();
            dialog.dismiss();
        });
        btnCancel.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private void requestPermissions() {
        List<String> permissionsNeeded = new ArrayList<>();
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS) != PackageManager.PERMISSION_GRANTED) permissionsNeeded.add(Manifest.permission.RECEIVE_SMS);
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED) permissionsNeeded.add(Manifest.permission.READ_SMS);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) permissionsNeeded.add(Manifest.permission.POST_NOTIFICATIONS);
        }
        if (!permissionsNeeded.isEmpty()) ActivityCompat.requestPermissions(this, permissionsNeeded.toArray(new String[0]), PERMISSION_CODE);
    }

    private void loadDashboard() {
        // Update Badge Count
        int pendingCount = db.getPendingNotificationCount();
        if (pendingCount > 0) {
            txtBadgeCount.setVisibility(View.VISIBLE);
            txtBadgeCount.setText(String.valueOf(pendingCount));
        } else {
            txtBadgeCount.setVisibility(View.GONE);
        }

        Cursor cursor = db.getDashboardData();
        if (cursor != null && cursor.moveToFirst()) {
            double opening = cursor.getDouble(cursor.getColumnIndexOrThrow("opening_balance"));
            double income = cursor.getDouble(cursor.getColumnIndexOrThrow("income"));
            double reward = cursor.getDouble(cursor.getColumnIndexOrThrow("reward"));
            double self = cursor.getDouble(cursor.getColumnIndexOrThrow("self"));
            double family = cursor.getDouble(cursor.getColumnIndexOrThrow("family"));
            double lab = cursor.getDouble(cursor.getColumnIndexOrThrow("lab"));
            double labReturn = 0;
            try {
                labReturn = cursor.getDouble(cursor.getColumnIndexOrThrow("lab_return"));
            } catch (Exception ignored) {}
            double others = cursor.getDouble(cursor.getColumnIndexOrThrow("other_bucket"));
            double custody = cursor.getDouble(cursor.getColumnIndexOrThrow("custody"));
            double emergency = cursor.getDouble(cursor.getColumnIndexOrThrow("emergency"));
            double savings = cursor.getDouble(cursor.getColumnIndexOrThrow("savings"));

            double totalExpense = self + family + lab + others + emergency;
            
            // Formula: Total Balance = Opening Balance + Income + Reward - Total Expense - Savings
            currentBalance = (opening + income + reward) - totalExpense - savings;

            txtOpeningAmount.setText(String.format(Locale.getDefault(), "₹%.0f", opening));
            txtIncome.setText(String.format(Locale.getDefault(), "₹%.0f", income));
            txtReward.setText(String.format(Locale.getDefault(), "₹%.0f", reward));
            txtExpense.setText(String.format(Locale.getDefault(), "₹%.0f", totalExpense));
            txtBalance.setText(String.format(Locale.getDefault(), "₹%.0f", currentBalance));
            txtSavings.setText(String.format(Locale.getDefault(), "₹%.0f", savings));
            
            txtSelfAmount.setText(String.format(Locale.getDefault(), "₹%.0f", self));
            txtFamilyAmount.setText(String.format(Locale.getDefault(), "₹%.0f", family));
            txtLabAmount.setText(String.format(Locale.getDefault(), "₹%.0f", lab));
            txtLabReturnAmount.setText(String.format(Locale.getDefault(), "₹%.0f", labReturn));
            txtOthersAmount.setText(String.format(Locale.getDefault(), "₹%.0f", others));
            txtCustodyAmount.setText(String.format(Locale.getDefault(), "₹%.0f", custody));
            txtEmergencyAmount.setText(String.format(Locale.getDefault(), "₹%.0f", emergency));

            if (totalExpense > 0) {
                txtSelfPercent.setText(String.format(Locale.getDefault(), "%.0f%%", (self / totalExpense) * 100));
                txtFamilyPercent.setText(String.format(Locale.getDefault(), "%.0f%%", (family / totalExpense) * 100));
                txtLabPercent.setText(String.format(Locale.getDefault(), "%.0f%%", (lab / totalExpense) * 100));
                txtOthersPercent.setText(String.format(Locale.getDefault(), "%.0f%%", (others / totalExpense) * 100));
                txtEmergencyPercent.setText(String.format(Locale.getDefault(), "%.0f%%", (emergency / totalExpense) * 100));
            } else {
                txtSelfPercent.setText("0%");
                txtFamilyPercent.setText("0%");
                txtLabPercent.setText("0%");
                txtOthersPercent.setText("0%");
                txtEmergencyPercent.setText("0%");
            }

            cursor.close();
        }
    }
}
