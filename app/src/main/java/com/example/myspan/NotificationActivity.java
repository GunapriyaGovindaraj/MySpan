package com.example.myspan;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.OptIn;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.media3.common.util.UnstableApi;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class NotificationActivity extends AppCompatActivity {

    TextView txtNoNotifications, txtUserNameHeader;
    ScrollView notificationScroll;
    LinearLayout notificationContainer;
    ImageView imgMenu, profileImageHeader;
    DatabaseHelper db;
    SharedPreferences preferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.notification_activity);

        txtNoNotifications = findViewById(R.id.txtNoNotifications);
        notificationScroll = findViewById(R.id.notificationScroll);
        notificationContainer = findViewById(R.id.notificationContainer);
        imgMenu = findViewById(R.id.imgMenu);
        profileImageHeader = findViewById(R.id.profileImageHeader);
        txtUserNameHeader = findViewById(R.id.txtUserNameHeader);

        db = new DatabaseHelper(this);
        preferences = getSharedPreferences("MySpanPrefs", MODE_PRIVATE);

        imgMenu.setOnClickListener(this::showMenu);

        loadNotifications();
    }

    private void showMenu(View v) {
        PopupMenu popup = new PopupMenu(this, v);
        popup.getMenuInflater().inflate(R.menu.nav_menu, popup.getMenu());
        popup.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            
            Intent intent = null;
            if (id == R.id.menuDashboard) intent = new Intent(this, DashboardActivity.class);
            else if (id == R.id.menuTasks) intent = new Intent(this, TaskListActivity.class);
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
        loadNotifications();
        loadProfileHeader();
    }

    private void loadProfileHeader() {
        String name = preferences.getString("full_name", "User");
        String imagePath = preferences.getString("profile_image", "");
        txtUserNameHeader.setText(name);

        if (!imagePath.isEmpty()) {
            try {
                File file = new File(imagePath);
                if (file.exists()) {
                    profileImageHeader.setImageURI(Uri.fromFile(file));
                } else {
                    profileImageHeader.setImageResource(R.drawable.ic_person);
                }
            } catch (Exception e) {
                profileImageHeader.setImageResource(R.drawable.ic_person);
            }
        } else {
            profileImageHeader.setImageResource(R.drawable.ic_person);
        }
    }

    private void loadNotifications() {
        notificationContainer.removeAllViews();
        Cursor cursor = db.getAllNotifications();

        if (cursor == null || cursor.getCount() == 0) {
            txtNoNotifications.setVisibility(TextView.VISIBLE);
            notificationScroll.setVisibility(ScrollView.GONE);
            if (cursor != null) cursor.close();
            return;
        }

        txtNoNotifications.setVisibility(TextView.GONE);
        notificationScroll.setVisibility(ScrollView.VISIBLE);

        while (cursor.moveToNext()) {
            int id = cursor.getInt(cursor.getColumnIndexOrThrow("id"));
            String titleStr = cursor.getString(cursor.getColumnIndexOrThrow("title"));
            String type = cursor.getString(cursor.getColumnIndexOrThrow("type"));
            String category = cursor.getString(cursor.getColumnIndexOrThrow("category"));
            double amount = cursor.getDouble(cursor.getColumnIndexOrThrow("amount"));
            String message = cursor.getString(cursor.getColumnIndexOrThrow("message"));
            String rawDate = cursor.getString(cursor.getColumnIndexOrThrow("date"));
            int isActioned = cursor.getInt(cursor.getColumnIndexOrThrow("is_actioned"));
            int isPinned = 0;
            try {
                isPinned = cursor.getInt(cursor.getColumnIndexOrThrow("is_pinned"));
            } catch (Exception ignored) {}

            View view = LayoutInflater.from(this).inflate(R.layout.item_notification, notificationContainer, false);
            
            CardView card = view.findViewById(R.id.cardNotification);
            TextView txtNotifTitle = view.findViewById(R.id.txtNotifTitle);
            TextView txtNotifPinned = view.findViewById(R.id.txtNotifPinned);
            TextView txtStatusBadge = view.findViewById(R.id.txtStatusBadge);
            TextView txtNotifAmount = view.findViewById(R.id.txtNotifAmount);
            TextView txtNotifMsg = view.findViewById(R.id.txtNotifMsg);
            TextView txtNotifDate = view.findViewById(R.id.txtNotifDate);

            txtNotifTitle.setText(titleStr);
            if (txtNotifPinned != null) {
                txtNotifPinned.setVisibility(isPinned == 1 ? View.VISIBLE : View.GONE);
            }
            txtNotifAmount.setText("₹" + amount);
            txtNotifMsg.setText(message);

            final int finalIsPinned = isPinned;
            view.setOnLongClickListener(v -> {
                PopupMenu popup = new PopupMenu(this, v);
                popup.getMenu().add(0, 1, 0, finalIsPinned == 1 ? "Unpin" : "Pin");
                popup.getMenu().add(0, 2, 1, "Delete");
                popup.setOnMenuItemClickListener(item -> {
                    if (item.getItemId() == 1) {
                        db.updateNotificationPin(id, finalIsPinned == 1 ? 0 : 1);
                        loadNotifications();
                        return true;
                    } else if (item.getItemId() == 2) {
                        showDeleteNotificationConfirmation(id);
                        return true;
                    }
                    return false;
                });
                popup.show();
                return true;
            });
            
            // Format date if it's a timestamp
            String formattedDate = rawDate;
            try {
                long ts = Long.parseLong(rawDate);
                formattedDate = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(new Date(ts));
            } catch (Exception ignored) {}
            txtNotifDate.setText(formattedDate);

            final String finalDate = formattedDate;

            if (isActioned == 0 && (type.equals("DEBIT_PROMPT") || type.equals("CREDIT_PROMPT"))) {
                // PENDING SMS
                card.setCardBackgroundColor(Color.parseColor("#FFF4E5")); // Light Orange
                txtStatusBadge.setText("Pending");
                txtStatusBadge.setTextColor(Color.parseColor("#FF8C00")); // Orange
                txtStatusBadge.getBackground().setTint(Color.parseColor("#FFE5CC"));
                txtNotifTitle.setTypeface(null, Typeface.BOLD);
                
                view.setOnClickListener(v -> {
                    Intent intent = new Intent(this, TransactionDecisionActivity.class);
                    intent.putExtra("amount", amount);
                    intent.putExtra("notification_id", id);
                    intent.putExtra("type", type);
                    startActivity(intent);
                });
            } else if (type.equals("TASK_SAVINGS")) {
                // TASK SAVINGS (BLUE)
                card.setCardBackgroundColor(Color.parseColor("#E3F2FD")); // Light Blue
                txtStatusBadge.setText("Completed");
                txtStatusBadge.setTextColor(Color.parseColor("#1976D2")); // Blue
                txtStatusBadge.getBackground().setTint(Color.parseColor("#BBDEFB"));
                txtNotifTitle.setTypeface(null, Typeface.NORMAL);
                view.setOnClickListener(v -> showDetailDialog("Savings Added", "Money moved to goal.\n" + message + "\nAmount: ₹" + amount + "\nDate: " + finalDate));
            } else if (type.equals("MANUAL_GAIN")) {
                // MANUAL GAIN (DARK GREEN)
                card.setCardBackgroundColor(Color.parseColor("#F1F8E9")); // Light Lime/Green
                txtStatusBadge.setText("Completed");
                txtStatusBadge.setTextColor(Color.parseColor("#388E3C")); // Dark Green
                txtStatusBadge.getBackground().setTint(Color.parseColor("#DCEDC8"));
                txtNotifTitle.setTypeface(null, Typeface.NORMAL);
                view.setOnClickListener(v -> showDetailDialog("Manual Gain", "Note: " + message + "\nAmount: ₹" + amount + "\nDate: " + finalDate));
            } else if (type.equals("MANUAL_LOSS")) {
                // MANUAL LOSS (RED)
                card.setCardBackgroundColor(Color.parseColor("#FFEBEE")); // Light Red
                txtStatusBadge.setText("Completed");
                txtStatusBadge.setTextColor(Color.parseColor("#D32F2F")); // Red
                txtStatusBadge.getBackground().setTint(Color.parseColor("#FFCDD2"));
                txtNotifTitle.setTypeface(null, Typeface.NORMAL);
                view.setOnClickListener(v -> showDetailDialog("Manual Loss", "Note: " + message + "\nAmount: ₹" + amount + "\nDate: " + finalDate));
            } else {
                // COMPLETED SMS (GREEN)
                card.setCardBackgroundColor(Color.parseColor("#E8F5E9")); // Light Green
                txtStatusBadge.setText("Completed");
                txtStatusBadge.setTextColor(Color.parseColor("#2E7D32")); // Green
                txtStatusBadge.getBackground().setTint(Color.parseColor("#C8E6C9"));
                txtNotifTitle.setTypeface(null, Typeface.NORMAL);
                
                view.setOnClickListener(v -> showCompletedDetail(titleStr, category, amount, finalDate));
            }

            notificationContainer.addView(view);
        }
        cursor.close();
    }

    private void showDetailDialog(String title, String message) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show();
    }

    private void showCompletedDetail(String title, String category, double amount, String date) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage("Status: Completed\n" +
                        "Category: " + category + "\n" +
                        "Amount: ₹" + amount + "\n" +
                        "Date: " + date)
                .setPositiveButton("OK", null)
                .show();
    }

    private void showDeleteNotificationConfirmation(int notifId) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Notification?")
                .setMessage("Are you sure you want to delete this notification?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {
                    db.deleteNotification(notifId);
                    loadNotifications();
                })
                .show();
    }
}
