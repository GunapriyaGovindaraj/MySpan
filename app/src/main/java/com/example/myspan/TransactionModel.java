package com.example.myspan;

public class TransactionModel {
    private int id;
    private String details;

    public TransactionModel(int id, String details) {
        this.id = id;
        this.details = details;
    }

    public int getId() { return id; }
    public String getDetails() { return details; }
}
