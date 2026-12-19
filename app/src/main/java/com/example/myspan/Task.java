package com.example.myspan;

public class Task {
    private int id;
    private String taskName;
    private double targetAmount;
    private double savedAmount;
    private double remainingAmount;
    private int progress;
    private int level;
    private String startDate;
    private String completionDate;
    private String description;
    private String animationType;
    private String status;
    private double fetchedAmount;
    private int trophy;
    private int isPinned;

    public Task() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getTaskName() { return taskName; }
    public void setTaskName(String taskName) { this.taskName = taskName; }

    public double getTargetAmount() { return targetAmount; }
    public void setTargetAmount(double targetAmount) { this.targetAmount = targetAmount; }

    public double getSavedAmount() { return savedAmount; }
    public void setSavedAmount(double savedAmount) { this.savedAmount = savedAmount; }

    public double getRemainingAmount() { return remainingAmount; }
    public void setRemainingAmount(double remainingAmount) { this.remainingAmount = remainingAmount; }

    public int getProgress() { return progress; }
    public void setProgress(int progress) { this.progress = progress; }

    public int getLevel() { return level; }
    public void setLevel(int level) { this.level = level; }

    public String getStartDate() { return startDate; }
    public void setStartDate(String startDate) { this.startDate = startDate; }

    public String getEndDate() { return completionDate; }
    public void setEndDate(String endDate) { this.completionDate = endDate; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getAnimationType() { return animationType; }
    public void setAnimationType(String animationType) { this.animationType = animationType; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public double getFetchedAmount() { return fetchedAmount; }
    public void setFetchedAmount(double fetchedAmount) { this.fetchedAmount = fetchedAmount; }

    public int getTrophy() { return trophy; }
    public void setTrophy(int trophy) { this.trophy = trophy; }

    public int isPinned() { return isPinned; }
    public void setPinned(int isPinned) { this.isPinned = isPinned; }
}
