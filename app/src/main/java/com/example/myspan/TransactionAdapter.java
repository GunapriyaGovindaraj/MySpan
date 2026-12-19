package com.example.myspan;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Filter;
import android.widget.Filterable;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.ViewHolder> implements Filterable {

    private ArrayList<TransactionModel> list;
    private ArrayList<TransactionModel> listFull;
    private Set<Integer> expandedPositions = new HashSet<>();
    private DecimalFormat formatter = new DecimalFormat("#,###");

    public TransactionAdapter(ArrayList<TransactionModel> list) {
        this.list = list;
        this.listFull = new ArrayList<>(list);
    }

    public void updateList(ArrayList<TransactionModel> newList) {
        this.list = newList;
        this.listFull = new ArrayList<>(newList);
        this.expandedPositions.clear(); // Clear expanded states when data changes
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_transaction, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        TransactionModel t = list.get(position);
        String details = t.getDetails();

        if (details != null && !details.isEmpty()) {
            String[] parts = details.split("\\|");
            if (parts.length >= 15) {
                
                // Get month name from end date (e.g., "31 Aug 2026" -> "August 2026")
                String endDate = parts[1];
                String monthName = parts[1]; 
                try {
                    String[] dateParts = endDate.split(" ");
                    if (dateParts.length >= 3) {
                        monthName = getFullMonthName(dateParts[1]) + " " + dateParts[2];
                    }
                } catch (Exception e) {}

                holder.txtMonthTitle.setText(monthName);
                holder.txtPeriodDates.setText(parts[0] + " - " + parts[1]);
                
                // Expanded Details with Currency Formatting (e.g., ₹12,000)
                holder.txtSumIncome.setText(formatValue(parts[2]));
                holder.txtSumExpense.setText(formatValue(parts[3]));
                holder.txtSumReward.setText(formatValue(parts[4]));
                holder.txtSumSavings.setText(formatValue(parts[5]));
                
                holder.txtSumSelf.setText(formatValue(parts[6]));
                holder.txtSumFamily.setText(formatValue(parts[7]));
                holder.txtSumLab.setText(formatValue(parts[8]));
                if (holder.txtSumLabReturn != null) {
                    holder.txtSumLabReturn.setText(formatValue(parts[9]));
                }
                holder.txtSumOther.setText(formatValue(parts[10]));
                holder.txtSumEmergency.setText(formatValue(parts[11]));
                
                holder.txtClosingBal.setText(formatValue(parts[12]));
                holder.txtOpAmount.setText(formatValue(parts[13]));
                
                // Spec: Created On \n Date \n Time
                // timestamp is "dd MMM yyyy, hh:mm a"
                String ts = parts[14].replace(", ", "\n");
                holder.txtFooterTS.setText("Created On\n" + ts);
            } else if (parts.length >= 14) {
                // Legacy 14 fields format
                String endDate = parts[1];
                String monthName = parts[1]; 
                try {
                    String[] dateParts = endDate.split(" ");
                    if (dateParts.length >= 3) {
                        monthName = getFullMonthName(dateParts[1]) + " " + dateParts[2];
                    }
                } catch (Exception e) {}

                holder.txtMonthTitle.setText(monthName);
                holder.txtPeriodDates.setText(parts[0] + " - " + parts[1]);
                
                holder.txtOpAmount.setText(formatValue(parts[2]));
                holder.txtSumIncome.setText(formatValue(parts[3]));
                holder.txtSumExpense.setText(formatValue(parts[4]));
                holder.txtSumReward.setText(formatValue(parts[5]));
                holder.txtSumSavings.setText(formatValue(parts[6]));
                
                holder.txtSumSelf.setText(formatValue(parts[7]));
                holder.txtSumFamily.setText(formatValue(parts[8]));
                holder.txtSumLab.setText(formatValue(parts[9]));
                if (holder.txtSumLabReturn != null) {
                    holder.txtSumLabReturn.setText("₹0");
                }
                holder.txtSumOther.setText(formatValue(parts[10]));
                holder.txtSumEmergency.setText(formatValue(parts[11]));
                
                holder.txtClosingBal.setText(formatValue(parts[12]));
                String ts = parts[13].replace(", ", "\n");
                holder.txtFooterTS.setText("Created On\n" + ts);
            }
        }

        boolean isExpanded = expandedPositions.contains(t.getId());
        holder.layoutExpanded.setVisibility(isExpanded ? View.VISIBLE : View.GONE);
        holder.txtToggleAction.setText(isExpanded ? "▼ " + holder.txtMonthTitle.getText() : "▶ " + holder.txtMonthTitle.getText());
        
        // Hide/Show period dates based on state
        holder.txtPeriodDates.setVisibility(isExpanded ? View.VISIBLE : View.GONE);

        holder.itemView.setOnClickListener(v -> {
            if (isExpanded) {
                expandedPositions.remove(t.getId());
            } else {
                expandedPositions.add(t.getId());
            }
            notifyItemChanged(position);
        });
    }

    private String formatValue(String val) {
        try {
            double d = Double.parseDouble(val);
            return "₹" + formatter.format(d);
        } catch (Exception e) {
            return "₹" + val;
        }
    }

    private String getFullMonthName(String shortName) {
        switch (shortName.toLowerCase()) {
            case "jan": return "January";
            case "feb": return "February";
            case "mar": return "March";
            case "apr": return "April";
            case "may": return "May";
            case "jun": return "June";
            case "jul": return "July";
            case "aug": return "August";
            case "sep": return "September";
            case "oct": return "October";
            case "nov": return "November";
            case "dec": return "December";
            default: return shortName;
        }
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    @Override
    public Filter getFilter() {
        return transactionFilter;
    }

    private Filter transactionFilter = new Filter() {
        @Override
        protected FilterResults performFiltering(CharSequence constraint) {
            List<TransactionModel> filteredList = new ArrayList<>();

            if (constraint == null || constraint.length() == 0) {
                filteredList.addAll(listFull);
            } else {
                String filterPattern = constraint.toString().toLowerCase().trim();
                String[] filterTerms = filterPattern.split("\\s+");

                for (TransactionModel item : listFull) {
                    String details = item.getDetails();
                    if (details != null && !details.isEmpty()) {
                        String[] parts = details.split("\\|");
                        if (parts.length >= 14) {
                            String startDate = parts[0].toLowerCase();
                            String endDate = parts[1].toLowerCase();
                            String timestamp = parts[parts.length - 1].toLowerCase();
                            
                            // Derive Month and Year for better search coverage
                            String fullMonthName = "";
                            String shortMonthName = "";
                            String year = "";
                            
                            try {
                                String[] dateParts = parts[1].split(" ");
                                if (dateParts.length >= 3) {
                                    shortMonthName = dateParts[1].toLowerCase(); // e.g., "aug"
                                    fullMonthName = getFullMonthName(dateParts[1]).toLowerCase(); // e.g., "august"
                                    year = dateParts[2].toLowerCase(); // e.g., "2026"
                                }
                            } catch (Exception e) {}

                            // Create a searchable string for this record
                            String searchableContent = startDate + " " + endDate + " " + fullMonthName + " " + shortMonthName + " " + year + " " + timestamp;

                            // All filter terms must be present in the searchable content
                            boolean allTermsMatch = true;
                            for (String term : filterTerms) {
                                if (!searchableContent.contains(term)) {
                                    allTermsMatch = false;
                                    break;
                                }
                            }

                            if (allTermsMatch) {
                                filteredList.add(item);
                            }
                        }
                    }
                }
            }

            FilterResults results = new FilterResults();
            results.values = filteredList;
            results.count = filteredList.size();
            return results;
        }

        @Override
        protected void publishResults(CharSequence constraint, FilterResults results) {
            if (results != null && results.values != null) {
                list.clear();
                list.addAll((List) results.values);
                notifyDataSetChanged();
            }
        }
    };

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView txtMonthTitle, txtPeriodDates, txtToggleAction;
        LinearLayout layoutExpanded;
        TextView txtOpAmount, txtSumIncome, txtSumExpense, txtSumReward, txtSumSavings;
        TextView txtSumSelf, txtSumFamily, txtSumLab, txtSumLabReturn, txtSumOther, txtSumEmergency;
        TextView txtClosingBal, txtFooterTS;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            txtMonthTitle = itemView.findViewById(R.id.txtMonthTitle);
            txtPeriodDates = itemView.findViewById(R.id.txtPeriodDates);
            txtToggleAction = itemView.findViewById(R.id.txtToggleAction);
            layoutExpanded = itemView.findViewById(R.id.layoutExpanded);
            
            txtOpAmount = itemView.findViewById(R.id.txtOpAmount);
            txtSumIncome = itemView.findViewById(R.id.txtSumIncome);
            txtSumExpense = itemView.findViewById(R.id.txtSumExpense);
            txtSumReward = itemView.findViewById(R.id.txtSumReward);
            txtSumSavings = itemView.findViewById(R.id.txtSumSavings);
            
            txtSumSelf = itemView.findViewById(R.id.txtSumSelf);
            txtSumFamily = itemView.findViewById(R.id.txtSumFamily);
            txtSumLab = itemView.findViewById(R.id.txtSumLab);
            txtSumLabReturn = itemView.findViewById(R.id.txtSumLabReturn);
            txtSumOther = itemView.findViewById(R.id.txtSumOther);
            txtSumEmergency = itemView.findViewById(R.id.txtSumEmergency);
            
            txtClosingBal = itemView.findViewById(R.id.txtClosingBal);
            txtFooterTS = itemView.findViewById(R.id.txtFooterTS);
        }
    }
}
