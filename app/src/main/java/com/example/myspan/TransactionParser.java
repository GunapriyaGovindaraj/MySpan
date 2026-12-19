package com.example.myspan;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TransactionParser {

    /**
     * Extracts a monetary value from an SMS message string.
     * Supports formats like "Rs. 500", "₹ 1,200.50", "paid 350", "spent 100", etc.
     */
    public static double extractAmount(String sms) {
        // 1. Primary check: Look for keywords or currency symbols followed by a number
        // Matches: Rs. 500, ₹ 1200, paid 350, spent 100.50, debited 200, withdrawn 800, etc.
        Pattern pattern = Pattern.compile(
                "(?:Rs\\.?|INR|₹|Amt|Amount|for|of|paid|spent|debited|withdrawn|credited|received)\\s?([0-9,]+(?:\\.[0-9]{1,2})?)",
                Pattern.CASE_INSENSITIVE);

        Matcher matcher = pattern.matcher(sms);
        if (matcher.find()) {
            String amountStr = matcher.group(1).replace(",", "");
            try {
                return Double.parseDouble(amountStr);
            } catch (Exception e) {
                // fallback to general number search
            }
        }
        
        // 2. Fallback: Search for any standalone number that looks like a realistic amount
        // We look for numbers with 2 or more digits to avoid matching small account fragments (e.g., 'X1')
        // We also exclude years like 2024, 2025, 2026 to avoid matching dates.
        Pattern fallback = Pattern.compile("(\\d{2,}(?:\\.\\d{1,2})?)");
        Matcher fallbackMatcher = fallback.matcher(sms);
        
        double foundAmount = 0;
        while (fallbackMatcher.find()) {
            try {
                double val = Double.parseDouble(fallbackMatcher.group(1));
                // Realistic amount check: not astronomical and not a common year number
                if (val > foundAmount && val < 1000000 && val != 2024 && val != 2025 && val != 2026) {
                    foundAmount = val;
                }
            } catch (Exception e) {
                // continue
            }
        }
        
        return foundAmount;
    }

    /**
     * Detects if an SMS represents a CREDIT or DEBIT transaction based on specified keywords.
     * Returns "CREDIT", "DEBIT", or "UNKNOWN".
     */
    public static String detectType(String sms) {
        String lower = sms.toLowerCase();
        
        // Debit keywords as per specification: debited, spent, withdrawn, paid
        if (lower.contains("debited") || lower.contains("spent") || 
            lower.contains("withdrawn") || lower.contains("paid") ||
            lower.contains("sent") || lower.contains("payment") || 
            lower.contains("txn") || lower.contains("transaction")) {
            return "DEBIT";
        }
        
        // Credit keywords: credited, received, added, deposit
        if (lower.contains("credited") || lower.contains("received") || 
            lower.contains("added") || lower.contains("deposit") ||
            lower.contains("refund")) {
            return "CREDIT";
        }
        
        return "UNKNOWN";
    }
}
