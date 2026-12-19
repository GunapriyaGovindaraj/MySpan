package com.example.myspan;

import android.database.Cursor;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;

public class TaskSelectionActivity extends AppCompatActivity {

    Spinner spTask;
    Button btnComplete;

    DatabaseHelper db;

    ArrayList<String> taskNames = new ArrayList<>();
    ArrayList<Integer> taskIds = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_task_selection);

        spTask = findViewById(R.id.spTask);
        btnComplete = findViewById(R.id.btnComplete);

        db = new DatabaseHelper(this);

        loadTasks();

        btnComplete.setOnClickListener(v -> {
            int position = spTask.getSelectedItemPosition();

            if (position >= 0 && !taskIds.isEmpty()) {
                int taskId = taskIds.get(position);

                // Mark the task as achieved and update visual status to grant trophy
                db.markTaskAchieved(taskId);

                Toast.makeText(this, "Congratulations! Task fulfilled and trophy awarded!", Toast.LENGTH_LONG).show();
                
                finish(); // Return to previous screen
            } else {
                Toast.makeText(this, "Please select a completed task", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadTasks() {
        taskNames.clear();
        taskIds.clear();

        // Load tasks that have reached their target (status = 'COMPLETED')
        Cursor cursor = db.getCompletedTasks();

        if (cursor != null) {
            while (cursor.moveToNext()) {
                taskIds.add(cursor.getInt(cursor.getColumnIndexOrThrow("id")));
                taskNames.add(cursor.getString(cursor.getColumnIndexOrThrow("task_name")));
            }
            cursor.close();
        }

        if (taskNames.isEmpty()) {
            taskNames.add("No completed tasks found");
            btnComplete.setEnabled(false);
        } else {
            btnComplete.setEnabled(true);
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                taskNames);

        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spTask.setAdapter(adapter);
    }
}
