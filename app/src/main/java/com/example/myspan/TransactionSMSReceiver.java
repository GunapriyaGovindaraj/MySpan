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
import androidx.core.app.NotificationCompat;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TransactionSMSReceiver extends BroadcastReceiver {

    private static final String CHANNEL_ID = "transaction_alerts";

    @Override
    public void onReceive(Context context, Intent intent) {
        Bundle bundle = intent.getExtras();
        if (bundle == null) return;
        Object[] pdus = (Object[]) bundle.get("pdus");
        if (pdus == null) return;
        String format = bundle.getString("format");

        for (Object pdu : pdus) {
            SmsMessage sms;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && format != null) {
                sms = SmsMessage.createFromPdu((byte[]) pdu, format);
            } else {
                sms = SmsMessage.createFromPdu((byte[]) pdu);
            }
            if (sms == null) continue;
            String message = sms.getMessageBody();
            processMessage(context, message);
        }
    }

    private void processMessage(Context context, String message) {
        String lower = message.toLowerCase();

        // Filter OTP/Offers
        if (lower.contains("otp") || lower.contains("offer") || lower.contains("discount")) return;

        // Detect Type using Parser for better accuracy
        String type = TransactionParser.detectType(message);
        boolean isDebit = type.equals("DEBIT");
        boolean isCredit = type.equals("CREDIT");

        if (!isDebit && !isCredit) return;

        // Extract Amount using Parser (robust regex)
        double amount = TransactionParser.extractAmount(message);
        if (amount <= 0) return;

        DatabaseHelper db = new DatabaseHelper(context);
        
        // Spec requirements: Debit -> DEBIT_PROMPT, Credit -> CREDIT_PROMPT
        String typeStr = isDebit ? "DEBIT_PROMPT" : "CREDIT_PROMPT";
        String title = isDebit ? "Expense Alert" : "Income Alert";
        
        // Save notification in database (PENDING status)
        long notificationId = db.insertNotification(
                title,
                message,
                typeStr,
                "Pending",
                amount,
                String.valueOf(System.currentTimeMillis())
        );

        showSystemNotification(context, (int) notificationId, amount, isDebit, typeStr);
    }

    private void showSystemNotification(Context context, int notificationId, double amount, boolean isDebit, String typeStr) {
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "MySpan Alerts", NotificationManager.IMPORTANCE_HIGH);
            nm.createNotificationChannel(channel);
        }

        Intent intent = new Intent(context, TransactionDecisionActivity.class);
        intent.putExtra("amount", amount);
        intent.putExtra("notification_id", notificationId);
        intent.putExtra("type", typeStr);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent pi = PendingIntent.getActivity(context, (int) System.currentTimeMillis(),
                intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String title = isDebit ? "Expense Alert" : "Income Alert";
        String content = "₹" + amount + (isDebit ? " debited." : " credited.") + " Choose where this money went.";

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(content)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pi);

        nm.notify((int) System.currentTimeMillis(), builder.build());
    }
}
