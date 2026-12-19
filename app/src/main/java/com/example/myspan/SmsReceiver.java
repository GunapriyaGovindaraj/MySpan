package com.example.myspan;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.telephony.SmsMessage;
import android.util.Log;

import androidx.core.app.NotificationCompat;

public class SmsReceiver extends BroadcastReceiver {

    private static final String CHANNEL_ID = "transaction_alerts";
    private static final String TAG = "MySpan_SMS";

    @Override
    public void onReceive(Context context, Intent intent) {
        Log.d(TAG, "SMS Broadcast Received");

        Bundle bundle = intent.getExtras();
        if (bundle == null) return;

        try {
            Object[] pdus = (Object[]) bundle.get("pdus");
            String format = bundle.getString("format");

            if (pdus != null) {
                for (Object pdu : pdus) {
                    SmsMessage sms;
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && format != null) {
                        sms = SmsMessage.createFromPdu((byte[]) pdu, format);
                    } else {
                        sms = SmsMessage.createFromPdu((byte[]) pdu);
                    }

                    String messageBody = sms.getMessageBody();
                    Log.d(TAG, "Parsing: " + messageBody);

                    if (isTransactionSMS(messageBody)) {
                        processTransaction(context, messageBody);
                    }
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Parsing Error", e);
        }
    }

    private boolean isTransactionSMS(String body) {
        String lower = body.toLowerCase();
        return (lower.contains("credited") || lower.contains("debited") || 
                lower.contains("withdrawn") || lower.contains("spent") || 
                lower.contains("paid") || lower.contains("received")) && 
                !lower.contains("otp") && !lower.contains("offer");
    }

    private void processTransaction(Context context, String message) {
        double amount = TransactionParser.extractAmount(message);
        String type = TransactionParser.detectType(message);

        if (amount <= 0) return;

        DatabaseHelper db = new DatabaseHelper(context);
        
        // Spec requirements:
        // Debit: Type = DEBIT_PROMPT, Title = Expense Alert
        // Credit: Type = CREDIT_PROMPT, Title = Income Alert
        String promptType = type.equals("CREDIT") ? "CREDIT_PROMPT" : "DEBIT_PROMPT";
        String title = type.equals("CREDIT") ? "Income Alert" : "Expense Alert";
        String category = "Pending";

        long notificationId = db.insertNotification(
                title,
                message,
                promptType,
                category,
                amount,
                String.valueOf(System.currentTimeMillis())
        );

        sendStatusBarNotification(context, title, amount, (int) notificationId, promptType);
    }

    private void sendStatusBarNotification(Context context, String title, double amount, int notificationId, String type) {
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "MySpan Alerts", NotificationManager.IMPORTANCE_HIGH);
            nm.createNotificationChannel(channel);
        }

        Intent intent = new Intent(context, TransactionDecisionActivity.class);
        intent.putExtra("amount", amount);
        intent.putExtra("notification_id", notificationId);
        intent.putExtra("type", type);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent pi = PendingIntent.getActivity(context, (int)System.currentTimeMillis(), 
                intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String contentText = "₹" + amount + (type.equals("DEBIT_PROMPT") ? " debited." : " credited.") + " Choose category.";

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(contentText)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pi);

        nm.notify((int) System.currentTimeMillis(), builder.build());
    }
}
