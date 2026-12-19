package com.example.myspan;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "MySpan.db";
    private static final int DATABASE_VERSION = 302; 

    public static final String TABLE_USERS = "users";
    public static final String TABLE_TASKS = "tasks";
    public static final String TABLE_TRANSACTIONS = "transactions";
    public static final String TABLE_BUCKETS = "buckets";
    public static final String TABLE_NOTIFICATIONS = "notifications";

    // Notification Types
    public static final String TYPE_PENDING_SMS = "DEBIT_PROMPT"; // Legacy match
    public static final String TYPE_CREDIT_PROMPT = "CREDIT_PROMPT";
    public static final String TYPE_TASK_SAVINGS = "TASK_SAVINGS";
    public static final String TYPE_MANUAL_GAIN = "MANUAL_GAIN";
    public static final String TYPE_MANUAL_LOSS = "MANUAL_LOSS";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_USERS + "(id INTEGER PRIMARY KEY AUTOINCREMENT, full_name TEXT, email TEXT UNIQUE, username TEXT UNIQUE, password TEXT, mobile TEXT, occupation TEXT, date_joined TEXT, profile_image TEXT)");
        db.execSQL("CREATE TABLE " + TABLE_TASKS + "(id INTEGER PRIMARY KEY AUTOINCREMENT, task_name TEXT, target_amount REAL, saved_amount REAL, remaining_amount REAL, progress INTEGER, level INTEGER, start_date TEXT, end_date TEXT, satisfied_date TEXT, description TEXT, animation_type TEXT, status TEXT, trophy INTEGER, is_pinned INTEGER DEFAULT 0, fetched_amount REAL DEFAULT 0)");
        
        db.execSQL("CREATE TABLE " + TABLE_TRANSACTIONS + "(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "type TEXT," + 
                "category TEXT," + 
                "amount REAL," +
                "date TEXT," + 
                "details TEXT)"); 

        db.execSQL("CREATE TABLE " + TABLE_BUCKETS + "(id INTEGER PRIMARY KEY, income REAL, reward REAL, self REAL, family REAL, lab REAL, other_bucket REAL, custody REAL, emergency REAL, savings REAL, opening_balance REAL DEFAULT 0, lab_return REAL DEFAULT 0)");
        db.execSQL("INSERT INTO " + TABLE_BUCKETS + " VALUES (1,0,0,0,0,0,0,0,0,0,0,0)");

        db.execSQL("CREATE TABLE " + TABLE_NOTIFICATIONS + "(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT, message TEXT, type TEXT, category TEXT, amount REAL, date TEXT, is_read INTEGER DEFAULT 0, is_actioned INTEGER DEFAULT 0, is_pinned INTEGER DEFAULT 0)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        try {
            db.execSQL("ALTER TABLE " + TABLE_BUCKETS + " ADD COLUMN lab_return REAL DEFAULT 0;");
        } catch (Exception e) {}
        try {
            db.execSQL("ALTER TABLE " + TABLE_NOTIFICATIONS + " ADD COLUMN is_pinned INTEGER DEFAULT 0;");
        } catch (Exception e) {}
        try {
            db.execSQL("ALTER TABLE " + TABLE_TASKS + " ADD COLUMN is_pinned INTEGER DEFAULT 0;");
        } catch (Exception e) {}
    }

    // --- SETUP & RESET LOGIC ---

    public void updateInitialBalance(double balance) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put("opening_balance", balance);
        v.put("income", 0.0);
        db.update(TABLE_BUCKETS, v, "id=1", null);
    }

    public boolean performManualReset(String startDate, String endDate) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            Cursor cursor = db.rawQuery("SELECT * FROM buckets WHERE id = 1", null);
            if (cursor.moveToFirst()) {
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
                double emergency = cursor.getDouble(cursor.getColumnIndexOrThrow("emergency"));
                double savings = cursor.getDouble(cursor.getColumnIndexOrThrow("savings"));
                
                double totalExpense = self + family + lab + others + emergency;
                double currentClosingBalance = (opening + income + reward) - totalExpense - savings;
                
                String timestamp = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(new Date());
                String details = startDate + "|" + endDate + "|" + income + "|" + totalExpense + "|" + reward + "|" + savings + "|" + self + "|" + family + "|" + lab + "|" + labReturn + "|" + others + "|" + emergency + "|" + currentClosingBalance + "|" + opening + "|" + timestamp;

                // 1. Save Summary Record
                ContentValues v = new ContentValues();
                v.put("type", "RESET_SUMMARY");
                v.put("category", "Summary");
                v.put("amount", 0);
                v.put("date", timestamp);
                v.put("details", details);
                long result = db.insert(TABLE_TRANSACTIONS, null, v);

                if (result != -1) {
                    // 2. Reset Buckets for New Period (preserve outstanding 'lab', reset lab_return, income, reward, expenses, savings)
                    ContentValues bucketUpdate = new ContentValues();
                    bucketUpdate.put("income", 0.0);
                    bucketUpdate.put("reward", 0.0);
                    bucketUpdate.put("self", 0.0);
                    bucketUpdate.put("family", 0.0);
                    bucketUpdate.put("lab_return", 0.0);
                    bucketUpdate.put("other_bucket", 0.0);
                    bucketUpdate.put("emergency", 0.0);
                    bucketUpdate.put("savings", 0.0);
                    bucketUpdate.put("opening_balance", currentClosingBalance);
                    
                    db.update(TABLE_BUCKETS, bucketUpdate, "id=1", null);
                    db.setTransactionSuccessful();
                    return true;
                }
            }
            cursor.close();
            return false;
        } catch (Exception e) {
            return false;
        } finally {
            db.endTransaction();
        }
    }

    public boolean hasFinancialActivity() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT income, reward, self, family, lab, lab_return, other_bucket, emergency, savings FROM buckets WHERE id = 1", null);
        boolean hasActivity = false;
        if (cursor.moveToFirst()) {
            double income = cursor.getDouble(0);
            double reward = cursor.getDouble(1);
            double self = cursor.getDouble(2);
            double family = cursor.getDouble(3);
            double lab = cursor.getDouble(4);
            double labReturn = cursor.getDouble(5);
            double others = cursor.getDouble(6);
            double emergency = cursor.getDouble(7);
            double savings = cursor.getDouble(8);

            if (income > 0 || reward > 0 || self > 0 || family > 0 || lab > 0 || labReturn > 0 || others > 0 || emergency > 0 || savings > 0) {
                hasActivity = true;
            }
        }
        cursor.close();
        return hasActivity;
    }

    // --- FINANCE PROCESSING ---

    public void processLabCredit(double amount) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            Cursor cursor = db.rawQuery("SELECT lab, lab_return FROM buckets WHERE id = 1", null);
            double currentLab = 0;
            double currentLabReturn = 0;
            if (cursor.moveToFirst()) {
                currentLab = cursor.getDouble(0);
                currentLabReturn = cursor.getDouble(1);
            }
            cursor.close();

            double recoveredCapital = Math.min(amount, currentLab);
            double newLab = Math.max(0, currentLab - recoveredCapital);
            double newLabReturn = currentLabReturn + amount;

            db.execSQL("UPDATE buckets SET income = income + " + amount + ", lab = " + newLab + ", lab_return = " + newLabReturn + " WHERE id = 1");
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public void processIncome(double amount, String category) {
        SQLiteDatabase db = getWritableDatabase();
        if (category.equalsIgnoreCase("Income")) {
            db.execSQL("UPDATE buckets SET income = income + " + amount + " WHERE id = 1");
        } else if (category.equalsIgnoreCase("Reward")) {
            db.execSQL("UPDATE buckets SET reward = reward + " + amount + " WHERE id = 1");
        } else if (category.equalsIgnoreCase("Custody")) {
            db.execSQL("UPDATE buckets SET custody = custody + " + amount + " WHERE id = 1");
        } else if (category.equalsIgnoreCase("Lab") || category.equalsIgnoreCase("Investment") || category.equalsIgnoreCase("Investment Return") || category.equalsIgnoreCase("Lab Return")) {
            processLabCredit(amount);
        }
    }

    public void processExpense(double amount, String bucket) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            double currentAvailable = calculateCurrentAvailableBalance();
            if (currentAvailable < amount) fetchShortageFromTasks(amount - currentAvailable);
            
            String col = "other_bucket";
            if (bucket.equalsIgnoreCase("Self")) col = "self";
            else if (bucket.equalsIgnoreCase("Family")) col = "family";
            else if (bucket.equalsIgnoreCase("Lab")) col = "lab";
            else if (bucket.equalsIgnoreCase("Emergency")) col = "emergency";

            db.execSQL("UPDATE buckets SET " + col + " = " + col + " + " + amount + " WHERE id = 1");
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
    }

    public void processDebitCategorized(double amount, String category) {
        if (category.equalsIgnoreCase("Custody")) {
            SQLiteDatabase db = getWritableDatabase();
            db.execSQL("UPDATE buckets SET custody = custody - " + amount + " WHERE id = 1");
        } else {
            processExpense(amount, category);
        }
    }

    public double calculateCurrentAvailableBalance() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cr = db.rawQuery("SELECT income, reward, self, family, lab, other_bucket, emergency, savings, opening_balance FROM buckets WHERE id=1", null);
        double bal = 0;
        if (cr.moveToFirst()) {
            double income = cr.getDouble(0);
            double reward = cr.getDouble(1);
            double expense = cr.getDouble(2) + cr.getDouble(3) + cr.getDouble(4) + cr.getDouble(5) + cr.getDouble(6);
            double savings = cr.getDouble(7);
            double opening = cr.getDouble(8);
            bal = (opening + income + reward) - expense - savings;
        }
        cr.close();
        return bal;
    }

    private void fetchShortageFromTasks(double shortage) {
        SQLiteDatabase db = getWritableDatabase();
        while (shortage > 0) {
            Cursor c = db.rawQuery("SELECT id, saved_amount FROM tasks WHERE saved_amount > 0 AND (status='ACTIVE' OR status='COMPLETED') ORDER BY progress ASC LIMIT 1", null);
            if (c.moveToFirst()) {
                int id = c.getInt(0);
                double saved = c.getDouble(1);
                double take = Math.min(shortage, saved);
                c.close();
                updateTaskSavingsInternal(id, take, false);
                db.execSQL("UPDATE buckets SET savings = savings - " + take + " WHERE id = 1");
                shortage -= take;
            } else {
                c.close();
                break;
            }
        }
    }

    // --- TASK LOGIC ---

    public boolean insertTask(String name, double target, double saved, String start, String desc, String anim, String status) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put("task_name", name);
        v.put("target_amount", target);
        v.put("saved_amount", saved);
        v.put("remaining_amount", target - saved);
        v.put("progress", (int)((saved * 100) / target));
        v.put("level", (int)((saved/target)*10));
        v.put("start_date", start);
        v.put("description", desc);
        v.put("animation_type", anim);
        v.put("status", status);
        v.put("trophy", 0);
        return db.insert(TABLE_TASKS, null, v) != -1;
    }

    private void updateTaskSavingsInternal(int taskId, double amount, boolean add) {
        SQLiteDatabase db = getWritableDatabase();
        Cursor c = db.rawQuery("SELECT target_amount, saved_amount, fetched_amount, status FROM tasks WHERE id = " + taskId, null);
        if (c.moveToFirst()) {
            double target = c.getDouble(0);
            double saved = c.getDouble(1);
            double fetched = c.getDouble(2);
            String currentStatus = c.getString(3);
            c.close();

            double newSaved;
            double newFetched = fetched;

            if (add) {
                // Adding money (either fresh savings or returning fetched money)
                newSaved = saved + amount;
                if (newFetched > 0) {
                    newFetched = Math.max(0, newFetched - amount);
                }
            } else {
                // Shortage handling: fetching money from task
                newSaved = saved - amount;
                newFetched = fetched + amount;
            }

            if (newSaved < 0) newSaved = 0;

            int progress = (int) ((newSaved * 100) / target);
            if (progress > 100) progress = 100;

            String status = currentStatus;
            // Only change status if it's not already satisfied
            if (!"SATISFIED".equals(currentStatus)) {
                status = (newSaved >= target) ? "COMPLETED" : "ACTIVE";
            }

            ContentValues v = new ContentValues();
            v.put("saved_amount", newSaved);
            v.put("remaining_amount", Math.max(0, target - newSaved));
            v.put("progress", progress);
            v.put("level", progress / 10);
            v.put("status", status);
            v.put("fetched_amount", newFetched);

            if ("COMPLETED".equals(status)) {
                String today = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(new Date());
                v.put("end_date", today);
            } else if ("ACTIVE".equals(status)) {
                v.putNull("end_date");
            }

            db.update(TABLE_TASKS, v, "id=?", new String[]{String.valueOf(taskId)});
        } else c.close();
    }

    public boolean canSatisfyTask(int taskId, double actualSpent) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT saved_amount FROM tasks WHERE id = " + taskId, null);
        double reserved = 0;
        if (c.moveToFirst()) reserved = c.getDouble(0);
        c.close();

        double currentAvailable = calculateCurrentAvailableBalance();
        
        double otherTasksSavings = 0;
        Cursor c2 = db.rawQuery("SELECT SUM(saved_amount) FROM tasks WHERE id != " + taskId + " AND (status='ACTIVE' OR status='COMPLETED')", null);
        if (c2.moveToFirst()) {
            otherTasksSavings = c2.getDouble(0);
        }
        c2.close();

        double totalAvailableFunds = reserved + currentAvailable + otherTasksSavings;
        return totalAvailableFunds >= actualSpent;
    }

    public boolean markTaskAchieved(int id, double actualSpent) {
        if (!canSatisfyTask(id, actualSpent)) {
            return false;
        }
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            Cursor c = db.rawQuery("SELECT saved_amount FROM tasks WHERE id = " + id, null);
            if (c.moveToFirst()) {
                double reserved = c.getDouble(0);
                c.close();

                if (actualSpent > reserved) {
                    double shortage = actualSpent - reserved;
                    double currentAvailable = calculateCurrentAvailableBalance();
                    if (currentAvailable < shortage) {
                        double remainingShortage = shortage - currentAvailable;
                        fetchShortageFromTasks(remainingShortage);
                    }
                }

                ContentValues v = new ContentValues();
                v.put("status", "SATISFIED");
                v.put("trophy", 1);
                v.put("remaining_amount", 0);
                v.put("progress", 100);
                String today = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(new Date());
                v.put("satisfied_date", today);
                v.put("end_date", today);
                db.update(TABLE_TASKS, v, "id=?", new String[]{String.valueOf(id)});
                db.execSQL("UPDATE buckets SET savings = savings - " + reserved + ", other_bucket = other_bucket + " + actualSpent + " WHERE id = 1");

                db.setTransactionSuccessful();
                return true;
            } else {
                c.close();
                return false;
            }
        } catch (Exception e) {
            return false;
        } finally { db.endTransaction(); }
    }

    // Overload for manual fulfillment without a specific debit transaction
    public boolean markTaskAchieved(int id) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT saved_amount FROM tasks WHERE id = " + id, null);
        double saved = 0;
        if (c.moveToFirst()) saved = c.getDouble(0);
        c.close();
        return markTaskAchieved(id, saved);
    }

    public void moveMoneyToTask(int taskId, double amount) {
        SQLiteDatabase db = getWritableDatabase();
        db.execSQL("UPDATE buckets SET savings = savings + " + amount + " WHERE id = 1");
        updateTaskSavingsInternal(taskId, amount, true);
        
        // Log to Notification Page
        Cursor c = db.rawQuery("SELECT task_name FROM tasks WHERE id = " + taskId, null);
        String taskName = "Unknown Task";
        if (c.moveToFirst()) taskName = c.getString(0);
        c.close();
        
        insertNotification("Savings Added", "Task: " + taskName, TYPE_TASK_SAVINGS, "Task Completion", amount, String.valueOf(System.currentTimeMillis()));
        // Mark as actioned immediately as it's a log, not a prompt
        Cursor last = db.rawQuery("SELECT id FROM notifications ORDER BY id DESC LIMIT 1", null);
        if (last.moveToFirst()) {
            markNotificationActioned(last.getInt(0), "Savings Added", "Task Completion");
        }
        last.close();
    }

    public boolean moveMoneyToCustody(double amount) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            Cursor cursor = db.rawQuery("SELECT income, reward, opening_balance FROM buckets WHERE id = 1", null);
            if (cursor.moveToFirst()) {
                double income = cursor.getDouble(0);
                double reward = cursor.getDouble(1);
                double opening = cursor.getDouble(2);
                cursor.close();

                double available = income + reward + opening;
                if (amount > available) {
                    return false;
                }

                double remaining = amount;

                // Priority 1: Income
                double takeFromIncome = Math.min(income, remaining);
                income -= takeFromIncome;
                remaining -= takeFromIncome;

                // Priority 2: Reward
                if (remaining > 0) {
                    double takeFromReward = Math.min(reward, remaining);
                    reward -= takeFromReward;
                    remaining -= takeFromReward;
                }

                // Priority 3: Opening Amount
                if (remaining > 0) {
                    double takeFromOpening = Math.min(opening, remaining);
                    opening -= takeFromOpening;
                    remaining -= takeFromOpening;
                }

                ContentValues v = new ContentValues();
                v.put("income", income);
                v.put("reward", reward);
                v.put("opening_balance", opening);
                db.execSQL("UPDATE buckets SET income = ?, reward = ?, opening_balance = ?, custody = custody + ? WHERE id = 1",
                        new Object[]{income, reward, opening, amount});

                db.setTransactionSuccessful();
                return true;
            } else {
                cursor.close();
                return false;
            }
        } finally {
            db.endTransaction();
        }
    }

    // --- CURSOR METHODS ---

    public Cursor getAllTasks() { return getReadableDatabase().rawQuery("SELECT * FROM tasks ORDER BY is_pinned DESC, id DESC", null); }
    public Cursor getActiveTasks() { return getReadableDatabase().rawQuery("SELECT * FROM tasks WHERE (status='ACTIVE' OR status='COMPLETED') ORDER BY is_pinned DESC, id DESC", null); }
    public Cursor getCompletedTasks() { return getReadableDatabase().rawQuery("SELECT * FROM tasks WHERE status = 'COMPLETED' ORDER BY is_pinned DESC, id DESC", null); }
    public Cursor getDashboardData() { return getReadableDatabase().rawQuery("SELECT * FROM buckets WHERE id = 1", null); }
    public Cursor getResetSummaries() { return getReadableDatabase().rawQuery("SELECT * FROM transactions WHERE type = 'RESET_SUMMARY' ORDER BY id DESC", null); }
    public Cursor getAllNotifications() { return getReadableDatabase().rawQuery("SELECT * FROM notifications ORDER BY is_pinned DESC, id DESC", null); }

    public void updateTaskPin(int taskId, int isPinned) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put("is_pinned", isPinned);
        db.update(TABLE_TASKS, v, "id=?", new String[]{String.valueOf(taskId)});
    }

    public void deleteTask(int taskId) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            Cursor c = db.rawQuery("SELECT saved_amount FROM tasks WHERE id = " + taskId, null);
            double saved = 0;
            if (c.moveToFirst()) {
                saved = c.getDouble(0);
            }
            c.close();

            if (saved > 0) {
                db.execSQL("UPDATE buckets SET savings = savings - " + saved + " WHERE id = 1");
            }

            db.delete(TABLE_TASKS, "id=?", new String[]{String.valueOf(taskId)});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public void updateNotificationPin(int notifId, int isPinned) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put("is_pinned", isPinned);
        db.update(TABLE_NOTIFICATIONS, v, "id=?", new String[]{String.valueOf(notifId)});
    }

    public void deleteNotification(int notifId) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_NOTIFICATIONS, "id=?", new String[]{String.valueOf(notifId)});
    }

    // --- STATISTICS & PROFILE METHODS ---

    public double[] getLifetimeTotals() {
        double income = 0, expense = 0, savings = 0, reward = 0;
        SQLiteDatabase db = getReadableDatabase();

        // 1. Current Bucket Totals
        Cursor current = db.rawQuery("SELECT income, reward, self+family+lab+other_bucket+emergency, savings FROM buckets WHERE id=1", null);
        if (current.moveToFirst()) {
            income += current.getDouble(0);
            reward += current.getDouble(1);
            expense += current.getDouble(2);
            savings += current.getDouble(3);
        }
        current.close();

        // 2. Archive Totals (from RESET_SUMMARY details)
        Cursor cursor = getResetSummaries();
        if (cursor != null && cursor.moveToFirst()) {
            do {
                String details = cursor.getString(cursor.getColumnIndexOrThrow("details"));
                String[] parts = details.split("\\|");
                income += parseSummaryIncome(parts);
                expense += parseSummaryExpense(parts);
                reward += parseSummaryReward(parts);
                savings += parseSummarySavings(parts);
            } while (cursor.moveToNext());
            cursor.close();
        }

        return new double[]{income, expense, savings, reward};
    }

    private double parseSummaryIncome(String[] parts) {
        if (parts.length >= 15) return parseSafe(parts[2]);
        if (parts.length >= 14) return parseSafe(parts[3]);
        if (parts.length >= 13) return parseSafe(parts[3]);
        return 0;
    }
    private double parseSummaryExpense(String[] parts) {
        if (parts.length >= 15) return parseSafe(parts[3]);
        if (parts.length >= 14) return parseSafe(parts[4]);
        if (parts.length >= 13) return parseSafe(parts[4]);
        return 0;
    }
    private double parseSummaryReward(String[] parts) {
        if (parts.length >= 15) return parseSafe(parts[4]);
        if (parts.length >= 14) return parseSafe(parts[5]);
        if (parts.length >= 13) return parseSafe(parts[5]);
        return 0;
    }
    private double parseSummarySavings(String[] parts) {
        if (parts.length >= 15) return parseSafe(parts[5]);
        if (parts.length >= 14) return parseSafe(parts[6]);
        if (parts.length >= 13) return parseSafe(parts[6]);
        return 0;
    }

    private double parseSafe(String s) {
        try { return Double.parseDouble(s); } catch (Exception e) { return 0; }
    }

    public int[] getTaskStats() {
        SQLiteDatabase db = getReadableDatabase();
        int created = 0, completed = 0, satisfied = 0, active = 0;

        Cursor c = db.rawQuery("SELECT status FROM tasks", null);
        created = c.getCount();
        while (c.moveToNext()) {
            String status = c.getString(0);
            if ("COMPLETED".equals(status)) completed++;
            else if ("SATISFIED".equals(status)) { satisfied++; completed++; }
            else if ("ACTIVE".equals(status)) active++;
        }
        c.close();
        return new int[]{created, completed, satisfied, active};
    }

    public String[] getPersonalRecords() {
        String highestSavingsMonth = "N/A";
        double biggestSingleSaving = 0;
        String fastestGoal = "N/A";
        String largestGoal = "N/A";

        SQLiteDatabase db = getReadableDatabase();

        // Biggest Single Saving (Top single movement to task or reward)
        Cursor c1 = db.rawQuery("SELECT amount, title FROM notifications WHERE is_actioned=1 AND (type='TASK_SAVINGS' OR type='MANUAL_GAIN') ORDER BY amount DESC LIMIT 1", null);
        if (c1.moveToFirst()) {
            biggestSingleSaving = c1.getDouble(0);
        }
        c1.close();

        // Highest Savings Month (From archives)
        double maxM = -1;
        Cursor cursor = getResetSummaries();
        if (cursor != null && cursor.moveToFirst()) {
            do {
                String details = cursor.getString(cursor.getColumnIndexOrThrow("details"));
                String[] parts = details.split("\\|");
                double s = parseSummarySavings(parts);
                if (s > maxM) {
                    maxM = s;
                    highestSavingsMonth = parts[1]; // End date of that period
                }
            } while (cursor.moveToNext());
            cursor.close();
        }

        // Largest Goal Completed
        Cursor c2 = db.rawQuery("SELECT task_name FROM tasks WHERE status='COMPLETED' OR status='SATISFIED' ORDER BY target_amount DESC LIMIT 1", null);
        if (c2.moveToFirst()) largestGoal = c2.getString(0);
        c2.close();

        // Highest Monthly Income
        double maxI = 0;
        Cursor c3 = getResetSummaries();
        if (c3 != null && c3.moveToFirst()) {
            do {
                String details = c3.getString(c3.getColumnIndexOrThrow("details"));
                String[] parts = details.split("\\|");
                double i = parseSummaryIncome(parts);
                if (i > maxI) maxI = i;
            } while (c3.moveToNext());
            c3.close();
        }

        return new String[]{highestSavingsMonth, "₹" + (int)biggestSingleSaving, fastestGoal, largestGoal, "₹" + (int)maxI};
    }

    public int getPendingNotificationCount() {
        SQLiteDatabase db = getReadableDatabase();
        // Only count Pending SMS transactions (DEBIT_PROMPT or CREDIT_PROMPT)
        Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM notifications WHERE is_actioned = 0 AND (type = 'DEBIT_PROMPT' OR type = 'CREDIT_PROMPT')", null);
        int count = 0;
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }
        cursor.close();
        return count;
    }

    // --- NOTIFICATION LOGIC ---

    public long insertNotification(String title, String message, String type, String category, double amount, String date) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put("title", title); v.put("message", message); v.put("type", type); v.put("category", category);
        v.put("amount", amount); v.put("date", date != null ? date : String.valueOf(System.currentTimeMillis()));
        v.put("is_read", 0); v.put("is_actioned", 0);
        return db.insert(TABLE_NOTIFICATIONS, null, v);
    }

    public void markNotificationActioned(int id, String newTitle, String newCategory) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put("title", newTitle);
        v.put("category", newCategory);
        v.put("is_actioned", 1);
        db.update(TABLE_NOTIFICATIONS, v, "id=?", new String[]{String.valueOf(id)});
    }
}
