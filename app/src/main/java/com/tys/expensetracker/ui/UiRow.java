package com.tys.expensetracker.ui;

public class UiRow {
    public boolean isHeader;
    public String date;       // header: "29 thg 9, 2025"
    public double dayExpense; // header: tổng chi (>=0)
    public String title;      // item: tên danh mục
    public String note;       // item: ghi chú
    public double amount;     // item: âm = chi, dương = thu
    public String categoryType; // "income"/"expense"
    public double dayIncome;   // header: tổng thu (>=0)
    public String dateIso; // yyyy-MM-dd cho nhóm ngày (header) & item thuộc nhóm đó
    public long originId;
}
