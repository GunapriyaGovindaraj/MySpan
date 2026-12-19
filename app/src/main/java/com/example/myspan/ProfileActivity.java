package com.example.myspan;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.OptIn;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.media3.common.util.UnstableApi;

import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.MarkerView;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.github.mikephil.charting.highlight.Highlight;
import com.github.mikephil.charting.utils.MPPointF;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ProfileActivity extends AppCompatActivity {

    ImageView profileImage, editProfilePicOverlay, btnEditProfileName, imgMenu, btnBack;
    TextView txtProfileName, txtMemberSince, txtGreeting, txtQuote;

    // Snapshot
    TextView snapIncome, snapExpense, snapSavings, snapReward, snapBalance;

    // Graph
    LineChart financialChart;
    LinearLayout layoutEmptyGraph;
    View cardBestMonth;
    TextView txtBestMonthName, txtBestMonthAmount;

    // Settings
    TextView btnSettingChangeName, btnSettingChangePhoto, btnNotifSettings, btnAbout;
    TextView txtAppLockStatus, btnToggleAppLock, btnChangePin;
    View layoutLockSettings;
    SwitchCompat switchFingerprint;

    DatabaseHelper db;
    SharedPreferences prefs;
    private static final int PICK_IMAGE_REQUEST = 100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.profile_activity);

        db = new DatabaseHelper(this);
        prefs = getSharedPreferences("MySpanPrefs", MODE_PRIVATE);

        initViews();
        setupListeners();
        
        if(!prefs.contains("joined_date")) {
            String currentDate = new SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(new Date());
            prefs.edit().putString("joined_date", currentDate).apply();
        }

        refreshProfileData();
    }

    private void initViews() {
        profileImage = findViewById(R.id.profileImage);
        editProfilePicOverlay = findViewById(R.id.editProfilePicOverlay);
        btnEditProfileName = findViewById(R.id.btnEditProfileName);
        imgMenu = findViewById(R.id.imgMenu);
        btnBack = findViewById(R.id.btnBack);

        txtProfileName = findViewById(R.id.txtProfileName);
        txtMemberSince = findViewById(R.id.txtMemberSince);
        txtGreeting = findViewById(R.id.txtGreeting);
        txtQuote = findViewById(R.id.txtQuote);

        snapIncome = findViewById(R.id.snapIncome);
        snapExpense = findViewById(R.id.snapExpense);
        snapSavings = findViewById(R.id.snapSavings);
        snapReward = findViewById(R.id.snapReward);
        snapBalance = findViewById(R.id.snapBalance);

        financialChart = findViewById(R.id.financialChart);
        layoutEmptyGraph = findViewById(R.id.layoutEmptyGraph);
        cardBestMonth = findViewById(R.id.cardBestMonth);
        txtBestMonthName = findViewById(R.id.txtBestMonthName);
        txtBestMonthAmount = findViewById(R.id.txtBestMonthAmount);

        btnSettingChangeName = findViewById(R.id.btnSettingChangeName);
        btnSettingChangePhoto = findViewById(R.id.btnSettingChangePhoto);
        btnNotifSettings = findViewById(R.id.btnNotifSettings);

        txtAppLockStatus = findViewById(R.id.txtAppLockStatus);
        btnToggleAppLock = findViewById(R.id.btnToggleAppLock);
        btnChangePin = findViewById(R.id.btnChangePin);
        layoutLockSettings = findViewById(R.id.layoutLockSettings);
        switchFingerprint = findViewById(R.id.switchFingerprint);

        btnAbout = findViewById(R.id.btnAbout);
    }

    private void setupListeners() {
        imgMenu.setOnClickListener(this::showMenu);
        btnBack.setOnClickListener(v -> finish());

        View.OnClickListener photoClick = v -> {
            Intent intent = new Intent(Intent.ACTION_PICK);
            intent.setType("image/*");
            startActivityForResult(intent, PICK_IMAGE_REQUEST);
        };
        editProfilePicOverlay.setOnClickListener(photoClick);
        btnSettingChangePhoto.setOnClickListener(photoClick);

        View.OnClickListener nameEditClick = v -> showEditProfileDialog();
        btnEditProfileName.setOnClickListener(nameEditClick);
        btnSettingChangeName.setOnClickListener(nameEditClick);

        btnToggleAppLock.setOnClickListener(v -> {
            if (prefs.getBoolean("appLockEnabled", false)) {
                showDisableAppLockDialog();
            } else {
                startActivity(new Intent(this, AppLockSetupActivity.class));
            }
        });

        btnChangePin.setOnClickListener(v -> {
            Intent intent = new Intent(this, AppLockSetupActivity.class);
            intent.putExtra("isReset", true);
            startActivity(intent);
        });

        switchFingerprint.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean("fingerprintEnabled", isChecked).apply();
        });

        btnNotifSettings.setOnClickListener(v -> showNotifSettingsDialog());
        btnAbout.setOnClickListener(v -> showAboutDialog());
    }

    @OptIn(markerClass = UnstableApi.class)
    private void performLogout() {
        Intent intent = new Intent(this, SplashActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void refreshProfileData() {
        loadIdentity();
        loadGreetingAndQuote();
        loadSnapshot();
        loadFinancialTrendGraph();
        updateAppLockUI();
    }

    private void loadSnapshot() {
        Cursor cursor = db.getDashboardData();
        if (cursor != null && cursor.moveToFirst()) {
            double opening = cursor.getDouble(cursor.getColumnIndexOrThrow("opening_balance"));
            double income = cursor.getDouble(cursor.getColumnIndexOrThrow("income"));
            double reward = cursor.getDouble(cursor.getColumnIndexOrThrow("reward"));
            double self = cursor.getDouble(cursor.getColumnIndexOrThrow("self"));
            double family = cursor.getDouble(cursor.getColumnIndexOrThrow("family"));
            double lab = cursor.getDouble(cursor.getColumnIndexOrThrow("lab"));
            double others = cursor.getDouble(cursor.getColumnIndexOrThrow("other_bucket"));
            double emergency = cursor.getDouble(cursor.getColumnIndexOrThrow("emergency"));
            double savings = cursor.getDouble(cursor.getColumnIndexOrThrow("savings"));
            cursor.close();

            double totalExpense = self + family + lab + others + emergency;
            double balance = (opening + income + reward) - totalExpense - savings;

            snapIncome.setText(String.format(Locale.getDefault(), "₹%.0f", income));
            snapExpense.setText(String.format(Locale.getDefault(), "₹%.0f", totalExpense));
            snapSavings.setText(String.format(Locale.getDefault(), "₹%.0f", savings));
            snapReward.setText(String.format(Locale.getDefault(), "₹%.0f", reward));
            snapBalance.setText(String.format(Locale.getDefault(), "₹%.0f", balance));
        }
    }

    private void loadFinancialTrendGraph() {
        Cursor cursor = db.getResetSummaries();
        if (cursor == null || cursor.getCount() < 2) {
            financialChart.setVisibility(View.GONE);
            layoutEmptyGraph.setVisibility(View.VISIBLE);
            cardBestMonth.setVisibility(View.GONE);

            // Access the message TextViews inside layoutEmptyGraph
            if (layoutEmptyGraph.getChildCount() >= 3) {
                View title = layoutEmptyGraph.getChildAt(1);
                View subtitle = layoutEmptyGraph.getChildAt(2);
                if (title instanceof TextView) ((TextView) title).setText("No Financial History Yet");
                if (subtitle instanceof TextView) ((TextView) subtitle).setText("At least 2 monthly summaries are required to generate a financial trend.");
            }

            if (cursor != null) cursor.close();
            return;
        }

        financialChart.setVisibility(View.VISIBLE);
        layoutEmptyGraph.setVisibility(View.GONE);

        List<String[]> dataList = new ArrayList<>();
        double maxSavings = 0;
        String bestMonth = "";

        while (cursor.moveToNext() && dataList.size() < 5) {
            String details = cursor.getString(cursor.getColumnIndexOrThrow("details"));
            String[] parts = details.split("\\|");
            if (parts.length >= 14) {
                dataList.add(parts);
                
                double s = parseSafe(parts[6]);
                if (s > maxSavings) {
                    maxSavings = s;
                    try {
                        String[] dateParts = parts[1].split(" ");
                        if (dateParts.length >= 3) {
                            bestMonth = getFullMonthName(dateParts[1]) + " " + dateParts[2];
                        } else {
                            bestMonth = parts[1];
                        }
                    } catch (Exception e) {
                        bestMonth = parts[1];
                    }
                }
            }
        }
        cursor.close();
        Collections.reverse(dataList);

        if (maxSavings > 0) {
            cardBestMonth.setVisibility(View.VISIBLE);
            txtBestMonthName.setText(bestMonth);
            txtBestMonthAmount.setText(String.format(Locale.getDefault(), "₹%.0f Saved", maxSavings));
        } else {
            cardBestMonth.setVisibility(View.VISIBLE);
            txtBestMonthName.setText("No Savings Records Yet");
            txtBestMonthAmount.setText("");
        }

        List<String> xLabels = new ArrayList<>();
        List<Entry> incomeEntries = new ArrayList<>();
        List<Entry> expenseEntries = new ArrayList<>();
        List<Entry> savingsEntries = new ArrayList<>();

        for (int i = 0; i < dataList.size(); i++) {
            String[] parts = dataList.get(i);
            try {
                String[] dateParts = parts[1].split(" "); // End date (e.g., "31 Aug 2026")
                if (dateParts.length >= 3) {
                    xLabels.add(dateParts[1] + " " + dateParts[2]); // "Aug 2026"
                } else {
                    xLabels.add(parts[1]);
                }
            } catch (Exception e) {
                xLabels.add("M" + (i + 1));
            }

            incomeEntries.add(new Entry(i, (float) parseSafe(parts[3])));
            expenseEntries.add(new Entry(i, (float) parseSafe(parts[4])));
            savingsEntries.add(new Entry(i, (float) parseSafe(parts[6])));
        }

        LineDataSet incomeSet = createDataSet(incomeEntries, "Income", Color.parseColor("#16A34A"));
        LineDataSet expenseSet = createDataSet(expenseEntries, "Expense", Color.parseColor("#DC2626"));
        LineDataSet savingsSet = createDataSet(savingsEntries, "Savings", Color.parseColor("#D4A96A"));

        LineData lineData = new LineData(incomeSet, expenseSet, savingsSet);
        financialChart.setData(lineData);

        // Setup X-Axis
        XAxis xAxis = financialChart.getXAxis();
        xAxis.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                int index = (int) value;
                return (index >= 0 && index < xLabels.size()) ? xLabels.get(index) : "";
            }
        });
        xAxis.setGranularity(1f);
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setTextColor(Color.parseColor("#94A3B8"));
        xAxis.setLabelRotationAngle(-20);

        // Setup Y-Axis
        financialChart.getAxisLeft().setDrawGridLines(true);
        financialChart.getAxisLeft().setGridColor(Color.parseColor("#F1F5F9"));
        financialChart.getAxisLeft().setTextColor(Color.parseColor("#94A3B8"));
        financialChart.getAxisLeft().setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                if (value >= 1000) return "₹" + (int)(value/1000) + "k";
                return "₹" + (int)value;
            }
        });
        
        financialChart.getAxisRight().setEnabled(false);
        financialChart.getDescription().setEnabled(false);
        financialChart.getLegend().setEnabled(true);
        financialChart.getLegend().setHorizontalAlignment(Legend.LegendHorizontalAlignment.RIGHT);
        financialChart.getLegend().setVerticalAlignment(Legend.LegendVerticalAlignment.TOP);
        
        // Custom Marker
        CustomMarkerView marker = new CustomMarkerView(this, R.layout.layout_chart_marker, dataList);
        marker.setChartView(financialChart);
        financialChart.setMarker(marker);

        financialChart.animateX(1200);
        financialChart.invalidate();
    }

    private LineDataSet createDataSet(List<Entry> entries, String label, int color) {
        LineDataSet set = new LineDataSet(entries, label);
        set.setColor(color);
        set.setCircleColor(color);
        set.setLineWidth(2.5f);
        set.setCircleRadius(4f);
        set.setDrawCircleHole(true);
        set.setCircleHoleRadius(2f);
        set.setCircleHoleColor(Color.WHITE);
        set.setMode(LineDataSet.Mode.CUBIC_BEZIER); // Smooth curved line
        set.setDrawValues(false);
        set.setHighlightEnabled(true);
        set.setHighLightColor(Color.LTGRAY);
        set.setDrawFilled(false);
        return set;
    }

    private static String getFullMonthName(String shortName) {
        switch (shortName.toLowerCase()) {
            case "jan": return "January";
            case "feb": return "February";
            case "mar": return "March";
            case "apr": return "April";
            case "may": return "May";
            case "jun": return "June";
            case "jul": return "July";
            case "aug": return "August";
            case "sep": return "September";
            case "oct": return "October";
            case "nov": return "November";
            case "dec": return "December";
            default: return shortName;
        }
    }

    private double parseSafe(String s) {
        try { return Double.parseDouble(s); } catch (Exception e) { return 0; }
    }

    private void updateAppLockUI() {
        boolean enabled = prefs.getBoolean("appLockEnabled", false);
        txtAppLockStatus.setText("Status: " + (enabled ? "ON" : "OFF"));
        btnToggleAppLock.setText(enabled ? "Disable App Lock >" : "Enable App Lock >");
        layoutLockSettings.setVisibility(enabled ? View.VISIBLE : View.GONE);
        switchFingerprint.setChecked(prefs.getBoolean("fingerprintEnabled", false));
    }

    private void showDisableAppLockDialog() {
        EditText et = new EditText(this);
        et.setHint("Enter Current PIN");
        et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        
        new AlertDialog.Builder(this)
                .setTitle("Disable App Lock")
                .setView(et)
                .setPositiveButton("Disable", (d, w) -> {
                    String pin = et.getText().toString();
                    if (pin.equals(prefs.getString("appLockPin", ""))) {
                        prefs.edit().putBoolean("appLockEnabled", false).apply();
                        updateAppLockUI();
                        Toast.makeText(this, "App Lock Disabled", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Incorrect PIN", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void loadIdentity() {
        String name = prefs.getString("full_name", "User");
        txtProfileName.setText(name);
        txtMemberSince.setText("Member Since " + prefs.getString("joined_date", "August 2026"));
        
        String imagePath = prefs.getString("profile_image", "");
        if(!imagePath.isEmpty()) {
            try {
                File file = new File(imagePath);
                if (file.exists()) {
                    profileImage.setImageURI(Uri.fromFile(file));
                } else {
                    profileImage.setImageResource(R.drawable.ic_person);
                }
            } catch (Exception e) {
                profileImage.setImageResource(R.drawable.ic_person);
            }
        } else {
            profileImage.setImageResource(R.drawable.ic_person);
        }
    }

    private void loadGreetingAndQuote() {
        Calendar c = Calendar.getInstance();
        int hour = c.get(Calendar.HOUR_OF_DAY);
        String name = prefs.getString("full_name", "User");

        String greeting;
        if (hour >= 5 && hour < 12) greeting = "Good Morning, " + name + " ☀️";
        else if (hour >= 12 && hour < 17) greeting = "Good Afternoon, " + name + " 🌤️";
        else greeting = "Good Evening, " + name + " 🌙";
        txtGreeting.setText(greeting);

        int[] tStats = db.getTaskStats();
        if (tStats[2] > 0) txtQuote.setText("\"Success is built one goal at a time.\"");
        else if (tStats[1] > 0) txtQuote.setText("\"You turned a goal into reality.\"");
        else if (tStats[3] > 0) txtQuote.setText("\"Every small saving brings you closer.\"");
        else txtQuote.setText("\"Your future is funded one goal at a time.\"");
    }

    private void showEditProfileDialog() {
        EditText et = new EditText(this);
        et.setText(prefs.getString("full_name", ""));
        et.setPadding(60, 40, 60, 40);
        
        new AlertDialog.Builder(this)
                .setTitle("Edit Username")
                .setView(et)
                .setPositiveButton("Update", (d, w) -> {
                    String n = et.getText().toString().trim();
                    if (!n.isEmpty()) {
                        prefs.edit().putString("full_name", n).apply();
                        refreshProfileData();
                        Toast.makeText(this, "Profile Updated", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showNotifSettingsDialog() {
        boolean[] states = {true, true, true};
        new AlertDialog.Builder(this)
                .setTitle("Notification Settings")
                .setMultiChoiceItems(new String[]{"Task Alerts", "Transaction Alerts", "Reminders"}, states, (d, i, b) -> {})
                .setPositiveButton("Save", null)
                .show();
    }

    private void showAboutDialog() {
        new AlertDialog.Builder(this)
                .setTitle("About MySpan")
                .setMessage("MySpan v1.0\nYour personal finance and achievement journey tracker.\n\nDeveloped with precision for goal-oriented savers.")
                .setPositiveButton("OK", null)
                .show();
    }

    private void showMenu(View v) {
        PopupMenu popup = new PopupMenu(this, v);
        popup.getMenuInflater().inflate(R.menu.nav_menu, popup.getMenu());
        popup.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.menuProfile) return true;

            Intent intent = null;
            if (id == R.id.menuDashboard) intent = new Intent(this, DashboardActivity.class);
            else if (id == R.id.menuTasks) intent = new Intent(this, TaskListActivity.class);
            else if (id == R.id.menuTransactions) intent = new Intent(this, TransactionActivity.class);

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

    private void showLogoutConfirmation() {
        new AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Logout", (d, w) -> performLogout())
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshProfileData();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if(requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri selectedImageUri = data.getData();
            String internalPath = saveImageToInternalStorage(selectedImageUri);
            
            if (internalPath != null) {
                prefs.edit().putString("profile_image", internalPath).apply();
                refreshProfileData();
                Toast.makeText(this, "Profile Photo Updated", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Failed to update photo", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private String saveImageToInternalStorage(Uri uri) {
        try {
            File storageDir = getFilesDir();
            File file = new File(storageDir, "profile_pic.jpg");
            
            InputStream is = getContentResolver().openInputStream(uri);
            OutputStream os = new FileOutputStream(file);
            
            byte[] buffer = new byte[1024];
            int length;
            while ((length = is.read(buffer)) > 0) {
                os.write(buffer, 0, length);
            }
            
            os.flush();
            os.close();
            is.close();
            
            return file.getAbsolutePath();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    // Custom MarkerView for Tooltips
    public static class CustomMarkerView extends MarkerView {
        private final TextView tvContent;
        private final List<String[]> data;

        public CustomMarkerView(Context context, int layoutResource, List<String[]> data) {
            super(context, layoutResource);
            tvContent = findViewById(R.id.tvContent);
            this.data = data;
        }

        @Override
        public void refreshContent(Entry e, Highlight highlight) {
            int index = (int) e.getX();
            if (index >= 0 && index < data.size()) {
                String[] parts = data.get(index);
                // parts[1] is endDate (e.g. "31 Aug 2026")
                String monthYear = parts[1];
                try {
                    String[] dateParts = parts[1].split(" ");
                    if (dateParts.length >= 3) {
                        monthYear = getFullMonthName(dateParts[1]) + " " + dateParts[2];
                    }
                } catch (Exception ignored) {}

                String income = parts[3];
                String expense = parts[4];
                String savings = parts[6];

                tvContent.setText(monthYear + "\n" +
                        "Income: ₹" + (int)Double.parseDouble(income) + "\n" +
                        "Expense: ₹" + (int)Double.parseDouble(expense) + "\n" +
                        "Savings: ₹" + (int)Double.parseDouble(savings));
            }
            super.refreshContent(e, highlight);
        }

        @Override
        public MPPointF getOffset() {
            return new MPPointF(-(getWidth() / 2f), -getHeight());
        }
    }
}
