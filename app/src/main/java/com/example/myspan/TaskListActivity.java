package com.example.myspan;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.annotation.OptIn;
import androidx.appcompat.app.AppCompatActivity;
import androidx.media3.common.util.UnstableApi;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.io.File;
import java.util.ArrayList;

public class TaskListActivity extends AppCompatActivity {

    RecyclerView recyclerView;
    TaskAdapter adapter;
    ArrayList<Task> taskList;
    DatabaseHelper db;
    Button btnAdd;
    ImageView imgMenu, profileImageHeader;
    TextView txtUserNameHeader;
    LinearLayout layoutNoTask;
    SharedPreferences preferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_task);

        recyclerView = findViewById(R.id.recyclerTasks);
        btnAdd = findViewById(R.id.btnAddTask);
        layoutNoTask = findViewById(R.id.layoutNoTask);
        imgMenu = findViewById(R.id.imgMenu);
        profileImageHeader = findViewById(R.id.profileImageHeader);
        txtUserNameHeader = findViewById(R.id.txtUserNameHeader);
        
        db = new DatabaseHelper(this);
        preferences = getSharedPreferences("MySpanPrefs", MODE_PRIVATE);
        taskList = new ArrayList<>();
        
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        loadTasks();

        btnAdd.setOnClickListener(v -> {
            startActivity(new Intent(TaskListActivity.this, AddTaskActivity.class));
        });

        imgMenu.setOnClickListener(this::showMenu);
    }

    private void showMenu(View v) {
        PopupMenu popup = new PopupMenu(this, v);
        popup.getMenuInflater().inflate(R.menu.nav_menu, popup.getMenu());
        popup.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.menuTasks) return true;
            
            Intent intent = null;
            if (id == R.id.menuDashboard) intent = new Intent(this, DashboardActivity.class);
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
        loadTasks();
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

    public void loadTasks() {
        taskList.clear();
        Cursor cursor = db.getAllTasks();
        if (cursor != null && cursor.moveToFirst()) {
            do {
                Task task = new Task();
                task.setId(cursor.getInt(cursor.getColumnIndexOrThrow("id")));
                task.setTaskName(cursor.getString(cursor.getColumnIndexOrThrow("task_name")));
                task.setTargetAmount(cursor.getDouble(cursor.getColumnIndexOrThrow("target_amount")));
                task.setSavedAmount(cursor.getDouble(cursor.getColumnIndexOrThrow("saved_amount")));
                task.setStartDate(cursor.getString(cursor.getColumnIndexOrThrow("start_date")));
                task.setDescription(cursor.getString(cursor.getColumnIndexOrThrow("description")));
                task.setAnimationType(cursor.getString(cursor.getColumnIndexOrThrow("animation_type")));
                task.setStatus(cursor.getString(cursor.getColumnIndexOrThrow("status")));
                task.setFetchedAmount(cursor.getDouble(cursor.getColumnIndexOrThrow("fetched_amount")));
                task.setEndDate(cursor.getString(cursor.getColumnIndexOrThrow("end_date")));
                task.setTrophy(cursor.getInt(cursor.getColumnIndexOrThrow("trophy")));
                task.setPinned(cursor.getInt(cursor.getColumnIndexOrThrow("is_pinned")));
                taskList.add(task);
            } while (cursor.moveToNext());
            cursor.close();
        }
        
        if (taskList.isEmpty()) {
            layoutNoTask.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            layoutNoTask.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }

        adapter = new TaskAdapter(this, taskList);
        recyclerView.setAdapter(adapter);
    }
}
