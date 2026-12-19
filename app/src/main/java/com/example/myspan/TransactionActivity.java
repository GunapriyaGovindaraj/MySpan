package com.example.myspan;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.annotation.OptIn;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.media3.common.util.UnstableApi;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.io.File;
import java.util.ArrayList;

public class TransactionActivity extends AppCompatActivity {

    RecyclerView recyclerTransactions;
    TextView txtNoTransactions, txtUserNameHeader;
    ArrayList<TransactionModel> list;
    TransactionAdapter adapter;
    ImageView imgMenu, profileImageHeader;
    SearchView searchView;
    DatabaseHelper db;
    SharedPreferences preferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transaction);

        db = new DatabaseHelper(this);
        preferences = getSharedPreferences("MySpanPrefs", MODE_PRIVATE);
        recyclerTransactions = findViewById(R.id.recyclerTransactions);
        txtNoTransactions = findViewById(R.id.txtNoTransactions);
        imgMenu = findViewById(R.id.imgMenu);
        searchView = findViewById(R.id.searchView);
        profileImageHeader = findViewById(R.id.profileImageHeader);
        txtUserNameHeader = findViewById(R.id.txtUserNameHeader);

        list = new ArrayList<>();
        adapter = new TransactionAdapter(list);

        recyclerTransactions.setLayoutManager(new LinearLayoutManager(this));
        recyclerTransactions.setAdapter(adapter);

        imgMenu.setOnClickListener(this::showMenu);

        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                return false;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                adapter.getFilter().filter(newText, count -> {
                    if (count > 0) {
                        txtNoTransactions.setVisibility(View.GONE);
                        recyclerTransactions.setVisibility(View.VISIBLE);
                    } else {
                        txtNoTransactions.setVisibility(View.VISIBLE);
                        recyclerTransactions.setVisibility(View.GONE);
                        if (newText.isEmpty()) {
                            txtNoTransactions.setText("No Monthly Summaries Available");
                        } else {
                            txtNoTransactions.setText("No Matching Summary Found");
                        }
                    }
                });
                return true;
            }
        });

        loadData();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Clear search to show all fresh data
        if (searchView != null) {
            searchView.setQuery("", false);
            searchView.clearFocus();
        }
        loadData();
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

    private void showMenu(View v) {
        PopupMenu popup = new PopupMenu(this, v);
        popup.getMenuInflater().inflate(R.menu.nav_menu, popup.getMenu());
        popup.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.menuTransactions) return true;

            Intent intent = null;
            if (id == R.id.menuDashboard) intent = new Intent(this, DashboardActivity.class);
            else if (id == R.id.menuTasks) intent = new Intent(this, TaskListActivity.class);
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

    private void loadData() {
        list.clear();
        // Spec: The Transaction Summary Page must ONLY contain period summaries (RESET_SUMMARY)
        Cursor cursor = db.getResetSummaries();
        
        if (cursor != null && cursor.moveToFirst()) {
            do {
                int id = cursor.getInt(cursor.getColumnIndexOrThrow("id"));
                String details = cursor.getString(cursor.getColumnIndexOrThrow("details"));
                list.add(new TransactionModel(id, details));
            } while (cursor.moveToNext());
            cursor.close();
        }

        if(list.isEmpty()) {
            txtNoTransactions.setVisibility(View.VISIBLE);
            txtNoTransactions.setText("No Monthly Summaries Available");
            recyclerTransactions.setVisibility(View.GONE);
        } else {
            txtNoTransactions.setVisibility(View.GONE);
            recyclerTransactions.setVisibility(View.VISIBLE);
        }
        adapter.updateList(list);
    }
}
