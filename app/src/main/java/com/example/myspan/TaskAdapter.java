package com.example.myspan;

import android.app.AlertDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.TaskViewHolder> {

    Context context;
    ArrayList<Task> taskList;
    private Set<Integer> expandedPositions = new HashSet<>();

    public TaskAdapter(Context context, ArrayList<Task> taskList) {
        this.context = context;
        this.taskList = taskList;
    }

    @NonNull
    @Override
    public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_task, parent, false);
        return new TaskViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
        Task task = taskList.get(position);

        holder.txtTaskName.setText(task.getTaskName());
        holder.txtTaskDesc.setText(task.getDescription());
        holder.txtTaskDesc.setSelected(true); // Enable Marquee
        
        holder.txtSavedVsTarget.setText(String.format(Locale.getDefault(), "₹%.0f / ₹%.0f", task.getSavedAmount(), task.getTargetAmount()));
        holder.txtAnimType.setText(task.getAnimationType());

        int progress = 0;
        if (task.getTargetAmount() > 0) {
            progress = (int)((task.getSavedAmount() * 100) / task.getTargetAmount());
        }
        if (progress > 100) progress = 100;
        if (progress < 0) progress = 0;
        
        holder.progressTask.setProgress(progress);
        holder.txtProgressPercent.setText(progress + "%");
        
        double remaining = task.getTargetAmount() - task.getSavedAmount();
        holder.txtRemaining.setText(String.format(Locale.getDefault(), "₹%.0f", (remaining > 0 ? remaining : 0)));

        // --- LEVEL & ANIMATION ---
        int level = calculateLevel(progress);
        holder.txtLevel.setText("LVL " + level);
        setAnimationImage(holder.imgAnimation, task.getAnimationType(), level);

        // --- STATUS & LIFECYCLE ---
        String status = task.getStatus(); // ACTIVE, COMPLETED, SATISFIED
        
        if ("SATISFIED".equals(status)) {
            holder.txtStatus.setText("SATISFIED");
            holder.imgStatusIcon.setImageResource(R.drawable.ic_trophy);
            holder.imgStatusIcon.setImageTintList(null); // Keep original trophy colors
            holder.layoutStatusBadge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#FFF8E1"))); // Gold Light
            holder.txtStatus.setTextColor(Color.parseColor("#FF8F00"));
            
            holder.txtEndDate.setText(task.getEndDate());
        } else if ("COMPLETED".equals(status)) {
            holder.txtStatus.setText("COMPLETED");
            holder.imgStatusIcon.setImageResource(R.drawable.ic_person);
            holder.imgStatusIcon.setColorFilter(Color.parseColor("#1565C0"));
            holder.layoutStatusBadge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#E3F2FD"))); // Blue Light
            holder.txtStatus.setTextColor(Color.parseColor("#1565C0"));
            
            holder.txtEndDate.setText("Pending Fulfillment");
        } else {
            holder.txtStatus.setText("ACTIVE");
            holder.imgStatusIcon.setImageResource(R.drawable.ic_person);
            holder.imgStatusIcon.setColorFilter(Color.parseColor("#2E7D32"));
            holder.layoutStatusBadge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#E8F5E9"))); // Green Light
            holder.txtStatus.setTextColor(Color.parseColor("#2E7D32"));
            
            holder.txtEndDate.setText("In Progress");
        }

        holder.txtStartDate.setText(task.getStartDate());

        if (task.isPinned() == 1) {
            holder.txtTaskPinned.setVisibility(View.VISIBLE);
        } else {
            holder.txtTaskPinned.setVisibility(View.GONE);
        }

        holder.itemView.setOnLongClickListener(v -> {
            PopupMenu popup = new PopupMenu(context, v);
            popup.getMenu().add(0, 1, 0, task.isPinned() == 1 ? "Unpin" : "Pin");
            popup.getMenu().add(0, 2, 1, "Delete");
            popup.setOnMenuItemClickListener(item -> {
                if (item.getItemId() == 1) {
                    int newPinned = task.isPinned() == 1 ? 0 : 1;
                    DatabaseHelper db = new DatabaseHelper(context);
                    db.updateTaskPin(task.getId(), newPinned);
                    if (context instanceof TaskListActivity) {
                        ((TaskListActivity) context).loadTasks();
                    }
                    return true;
                } else if (item.getItemId() == 2) {
                    showDeleteTaskConfirmation(task);
                    return true;
                }
                return false;
            });
            popup.show();
            return true;
        });

        // --- FETCHED MARK (Only in Expanded) ---
        double fetched = task.getFetchedAmount();
        if (fetched > 0) {
            holder.lblFetched.setVisibility(View.VISIBLE);
            holder.txtFetched.setVisibility(View.VISIBLE);
            holder.txtFetched.setText(String.format(Locale.getDefault(), "₹%.0f", fetched));
        } else {
            holder.lblFetched.setVisibility(View.GONE);
            holder.txtFetched.setVisibility(View.GONE);
        }

        // --- END DATE DISPLAY ---
        String endDate = task.getEndDate();
        if (endDate != null && !endDate.isEmpty()) {
            holder.lblEndDate.setVisibility(View.VISIBLE);
            holder.txtEndDate.setVisibility(View.VISIBLE);
            holder.txtEndDate.setText(endDate);
        } else {
            holder.lblEndDate.setVisibility(View.GONE);
            holder.txtEndDate.setVisibility(View.GONE);
        }

        // --- EXPANSION LOGIC ---
        boolean isExpanded = expandedPositions.contains(position);
        holder.layoutExpanded.setVisibility(isExpanded ? View.VISIBLE : View.GONE);
        holder.imgExpandArrow.setRotation(isExpanded ? 270 : 180); // Down : Right

        holder.itemView.setOnClickListener(v -> {
            if (isExpanded) {
                expandedPositions.remove(position);
            } else {
                expandedPositions.add(position);
            }
            notifyItemChanged(position);
        });
    }

    private int calculateLevel(int progress) {

        if (progress <= 0)
            return 0;

        if (progress >= 100)
            return 10;

        return progress / 10;
    }

    private void setAnimationImage(ImageView imageView, String animationType, int level) {
        String drawableName = animationType.toLowerCase() + "_" + level;
        int imageRes = context.getResources().getIdentifier(drawableName, "drawable", context.getPackageName());
        if (imageRes != 0) {
            imageView.setImageResource(imageRes);
        }
    }

    private void showDeleteTaskConfirmation(Task task) {
        new AlertDialog.Builder(context)
                .setTitle("Delete Task?")
                .setMessage("Are you sure you want to delete this task?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {
                    DatabaseHelper db = new DatabaseHelper(context);
                    db.deleteTask(task.getId());
                    if (context instanceof TaskListActivity) {
                        ((TaskListActivity) context).loadTasks();
                    }
                })
                .show();
    }

    @Override
    public int getItemCount() {
        return taskList.size();
    }

    public static class TaskViewHolder extends RecyclerView.ViewHolder {
        ImageView imgAnimation, imgStatusIcon, imgExpandArrow;
        TextView txtLevel, txtTaskName, txtTaskDesc, txtSavedVsTarget, txtProgressPercent;
        TextView txtStartDate, txtEndDate, txtRemaining, txtFetched, txtStatus, txtAnimType;
        TextView lblFetched, lblEndDate, txtTaskPinned;
        ProgressBar progressTask;
        View layoutExpanded, layoutStatusBadge;

        public TaskViewHolder(@NonNull View itemView) {
            super(itemView);
            imgAnimation = itemView.findViewById(R.id.imgAnimation);
            imgStatusIcon = itemView.findViewById(R.id.imgStatusIcon);
            imgExpandArrow = itemView.findViewById(R.id.imgExpandArrow);
            
            txtLevel = itemView.findViewById(R.id.txtLevel);
            txtTaskName = itemView.findViewById(R.id.txtTaskName);
            txtTaskDesc = itemView.findViewById(R.id.txtTaskDesc);
            txtSavedVsTarget = itemView.findViewById(R.id.txtSavedVsTarget);
            txtProgressPercent = itemView.findViewById(R.id.txtProgressPercent);
            
            txtStartDate = itemView.findViewById(R.id.txtStartDate);
            txtEndDate = itemView.findViewById(R.id.txtEndDate);
            txtRemaining = itemView.findViewById(R.id.txtRemaining);
            txtFetched = itemView.findViewById(R.id.txtFetched);
            txtStatus = itemView.findViewById(R.id.txtStatus);
            txtAnimType = itemView.findViewById(R.id.txtAnimType);

            lblFetched = itemView.findViewById(R.id.lblFetched);
            lblEndDate = itemView.findViewById(R.id.lblEndDate);
            txtTaskPinned = itemView.findViewById(R.id.txtTaskPinned);
            
            progressTask = itemView.findViewById(R.id.progressTask);
            layoutExpanded = itemView.findViewById(R.id.layoutExpanded);
            layoutStatusBadge = itemView.findViewById(R.id.layoutStatusBadge);
        }
    }
}
