package com.example.myspan;

import android.app.AlertDialog;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

public class TransactionCategoryDialog {

    public interface CategoryListener {
        void onCategorySelected(String category);
    }

    public static void show(
            Context context,
            String transactionType,
            double amount,
            CategoryListener listener) {

        View view = LayoutInflater.from(context)
                .inflate(R.layout.dialog_transaction_category,
                        null);

        TextView txtAmount =
                view.findViewById(R.id.txtAmount);

        RadioGroup radioGroup =
                view.findViewById(
                        R.id.radioGroupCategories);

        Button btnConfirm =
                view.findViewById(R.id.btnConfirm);

        txtAmount.setText("₹" + amount);

        String[] categories;

        if(transactionType.equals("CREDIT")) {

            categories = new String[]{
                    "Income",
                    "Custody",
                    "Investment Return",
                    "Reward"
            };

        } else {

            categories = new String[]{
                    "Self",
                    "Family",
                    "Emergency",
                    "Custody Return",
                    "Investment",
                    "Others",
                    "Task Complete"
            };
        }

        for(String category : categories) {

            RadioButton rb =
                    new RadioButton(context);

            rb.setText(category);

            radioGroup.addView(rb);
        }

        AlertDialog dialog =
                new AlertDialog.Builder(context)
                        .setView(view)
                        .create();

        btnConfirm.setOnClickListener(v -> {

            int id =
                    radioGroup.getCheckedRadioButtonId();

            if(id != -1) {

                RadioButton selected =
                        radioGroup.findViewById(id);

                listener.onCategorySelected(
                        selected.getText().toString());

                dialog.dismiss();
            }
        });

        dialog.show();
    }
}