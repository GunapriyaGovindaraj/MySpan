package com.example.myspan;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Calendar;

public class AddTaskActivity extends AppCompatActivity {

    EditText etTaskName;
    EditText etTargetAmount;
    EditText etStartDate;
    EditText etDescription;

    Spinner spAnimation;
    ImageView imgPreview, imgMenu;
    Button btnCreateTask;

    DatabaseHelper db;

    String selectedAnimation = "tree";

    String[] animations = {
            "tree",
            "boy",
            "girl",
            "car",
            "bike",
            "house"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_task);

        etTaskName = findViewById(R.id.etTaskName);
        etTargetAmount = findViewById(R.id.etTargetAmount);
        etStartDate = findViewById(R.id.etStartDate);
        etDescription = findViewById(R.id.etDescription);

        spAnimation = findViewById(R.id.spAnimation);
        imgPreview = findViewById(R.id.imgPreview);
        imgMenu = findViewById(R.id.imgMenu);

        btnCreateTask = findViewById(R.id.btnCreateTask);

        db = new DatabaseHelper(this);

        setupSpinner();

        etStartDate.setOnClickListener(v -> showDatePicker());

        btnCreateTask.setOnClickListener(v -> createTask());

        imgMenu.setOnClickListener(this::showMenu);
    }

    private void showMenu(View v) {
        PopupMenu popup = new PopupMenu(this, v);
        popup.getMenuInflater().inflate(R.menu.nav_menu, popup.getMenu());
        popup.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            
            Intent intent = null;
            if (id == R.id.menuDashboard) {
                intent = new Intent(this, DashboardActivity.class);
            } else if (id == R.id.menuTasks) {
                intent = new Intent(this, TaskListActivity.class);
            } else if (id == R.id.menuTransactions) {
                intent = new Intent(this, TransactionActivity.class);
            } else if (id == R.id.menuProfile) {
                intent = new Intent(this, ProfileActivity.class);
            }

            if (intent != null) {
                intent.setFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                startActivity(intent);
                finish();
                return true;
            }
            return false;
        });
        popup.show();
    }

    private void setupSpinner() {

        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        animations);

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);

        spAnimation.setAdapter(adapter);

        spAnimation.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {

                        selectedAnimation =
                                animations[position];

                        updatePreview(position);
                    }

                    @Override
                    public void onNothingSelected(
                            AdapterView<?> parent) {

                    }
                });
    }

    private void updatePreview(int position) {

        switch (position) {

            case 0:
                imgPreview.setImageResource(R.drawable.tree_0);
                break;

            case 1:
                imgPreview.setImageResource(R.drawable.boy_0);
                break;

            case 2:
                imgPreview.setImageResource(R.drawable.girl_0);
                break;

            case 3:
                imgPreview.setImageResource(R.drawable.car_0);
                break;

            case 4:
                imgPreview.setImageResource(R.drawable.bike_0);
                break;

            case 5:
                imgPreview.setImageResource(R.drawable.house_0);
                break;
        }
    }

    private void showDatePicker() {

        Calendar calendar =
                Calendar.getInstance();

        int year =
                calendar.get(Calendar.YEAR);

        int month =
                calendar.get(Calendar.MONTH);

        int day =
                calendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog dialog =
                new DatePickerDialog(
                        this,
                        (view, y, m, d) -> {

                            String date =
                                    d + "/" +
                                            (m + 1) + "/" +
                                            y;

                            etStartDate.setText(date);

                        },
                        year,
                        month,
                        day);

        dialog.show();
    }

    private void createTask() {

        String taskName =
                etTaskName.getText()
                        .toString()
                        .trim();

        String targetAmountStr =
                etTargetAmount.getText()
                        .toString()
                        .trim();

        String startDate =
                etStartDate.getText()
                        .toString()
                        .trim();

        String description =
                etDescription.getText()
                        .toString()
                        .trim();

        if(taskName.isEmpty()) {
            etTaskName.setError("Enter Task Name");
            return;
        }

        if(targetAmountStr.isEmpty()) {
            etTargetAmount.setError("Enter Target Amount");
            return;
        }

        if(startDate.isEmpty()) {
            etStartDate.setError("Select Date");
            return;
        }

        double targetAmount;
        try {
            targetAmount = Double.parseDouble(targetAmountStr);
        } catch (NumberFormatException e) {
            etTargetAmount.setError("Invalid amount");
            return;
        }

        // Using the 7-parameter insertTask method defined in DatabaseHelper
        boolean result =
                db.insertTask(
                        taskName,
                        targetAmount,
                        0.0,
                        startDate,
                        description,
                        selectedAnimation,
                        "ACTIVE");

        if(result) {
            Toast.makeText(this, "Task Created Successfully", Toast.LENGTH_SHORT).show();
            finish();
        } else {
            Toast.makeText(this, "Task Creation Failed", Toast.LENGTH_SHORT).show();
        }
    }
}
