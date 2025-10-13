package com.tys.expensetracker.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.tys.expensetracker.api.ApiClient;
import com.tys.expensetracker.api.ApiService;
import com.tys.expensetracker.model.Models;
import com.tys.expensetracker.ui.AddTransactionActivity;
import com.tys.expensetracker.util.Fmt;
import com.tys.expensetracker.R;

public class TransactionDetailActivity extends AppCompatActivity {

    private TextView tvCategoryName, tvAmount, tvType, tvDateTime, tvNote;
    private ImageView ivCategory;
    private long transactionId = -1;
    private Models.Transaction transaction;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transaction_detail);

        // ---- Toolbar (title + back + delete) ----
        com.google.android.material.appbar.MaterialToolbar tb = findViewById(R.id.toolbar);
        tb.setNavigationOnClickListener(v -> finish());
        tb.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_delete) {
                confirmDelete();
                return true;
            }
            return false;
        });

        // ---- Views ----
        ivCategory     = findViewById(R.id.ivCategory);
        tvCategoryName = findViewById(R.id.tvCategoryName);
        tvAmount       = findViewById(R.id.tvAmount);
        tvType         = findViewById(R.id.tvType);
        tvDateTime     = findViewById(R.id.tvDateTime);
        tvNote         = findViewById(R.id.tvNote);

        findViewById(R.id.btnEdit).setOnClickListener(v -> {
            if (transaction == null) return;
            Intent i = new Intent(this, AddTransactionActivity.class);
            i.putExtra("edit_mode", true);
            i.putExtra("transaction_data", transaction); // Transaction implements Serializable
            startActivityForResult(i, 101);
        });

        // ---- Data ----
        transactionId = getIntent().getLongExtra("transaction_id", -1);
        transaction   = (Models.Transaction) getIntent().getSerializableExtra("transaction_data");
        if (transaction != null) {
            bindData(transaction);
        } else if (transactionId > 0) {
            loadTransaction(transactionId);
        } else {
            Toast.makeText(this, "Thiếu dữ liệu giao dịch", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    // ---------- API ----------
    private void loadTransaction(long id) {
        ApiService api = ApiClient.get(this).create(ApiService.class);
        api.getTransaction(id).enqueue(new retrofit2.Callback<Models.BaseRes<Models.Transaction>>() {
            @Override public void onResponse(retrofit2.Call<Models.BaseRes<Models.Transaction>> call,
                                             retrofit2.Response<Models.BaseRes<Models.Transaction>> r) {
                if (r.isSuccessful() && r.body()!=null && r.body().ok) {
                    transaction = r.body().data;
                    bindData(transaction);
                } else {
                    Toast.makeText(TransactionDetailActivity.this, "Không tải được chi tiết", Toast.LENGTH_SHORT).show();
                    finish();
                }
            }
            @Override public void onFailure(retrofit2.Call<Models.BaseRes<Models.Transaction>> call, Throwable t) {
                Toast.makeText(TransactionDetailActivity.this, "Lỗi mạng", Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    private void confirmDelete() {
        if (transaction == null) return;
        new AlertDialog.Builder(this)
                .setMessage("Xóa giao dịch này?")
                .setPositiveButton("Xóa", (d,w) -> doDelete(transaction.id))
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void doDelete(int id) {
        ApiService api = ApiClient.get(this).create(ApiService.class);
        api.deleteTransaction(id).enqueue(new retrofit2.Callback<Models.BaseRes<Object>>() {
            @Override public void onResponse(retrofit2.Call<Models.BaseRes<Object>> call,
                                             retrofit2.Response<Models.BaseRes<Object>> r) {
                if (r.isSuccessful() && r.body()!=null && r.body().ok) {
                    Toast.makeText(TransactionDetailActivity.this, "Đã xóa", Toast.LENGTH_SHORT).show();
                    setResult(RESULT_OK);
                    finish();
                } else {
                    Toast.makeText(TransactionDetailActivity.this, "Xóa thất bại", Toast.LENGTH_SHORT).show();
                }
            }
            @Override public void onFailure(retrofit2.Call<Models.BaseRes<Object>> call, Throwable t) {
                Toast.makeText(TransactionDetailActivity.this, "Lỗi mạng", Toast.LENGTH_SHORT).show();
            }
        });
    }

    // ---------- UI bind ----------
    private void bindData(Models.Transaction t) {
        // icon danh mục: nếu bạn có mapping icon theo category, set ở đây
        // ivCategory.setImageResource(...);

        tvCategoryName.setText(notEmpty(t.category_name) ? t.category_name : ("#" + t.category_id));

        // màu tiền theo loại
        int color = "income".equalsIgnoreCase(t.category_type)
                ? getColor(R.color.amountIncome)
                : getColor(R.color.amountExpense);
        tvAmount.setText(Fmt.money("income".equalsIgnoreCase(t.category_type) ? t.amount : -Math.abs(t.amount)));
        tvAmount.setTextColor(color);

        tvType.setText("income".equalsIgnoreCase(t.category_type) ? "Thu nhập" : "Chi tiêu");

        tvDateTime.setText(formatDateTimeFlexible(t.trans_date));
        tvNote.setText(notEmpty(t.note) ? t.note : "");
    }

    private String formatDateTimeFlexible(String iso) {
        if (iso == null || iso.trim().isEmpty()) return "—";
        // Thử định dạng DATETIME trước: yyyy-MM-dd HH:mm:ss
        try {
            java.text.SimpleDateFormat in = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US);
            java.util.Date d = in.parse(iso.trim());
            return new java.text.SimpleDateFormat("HH:mm, dd/MM/yyyy", java.util.Locale.getDefault()).format(d);
        } catch (Exception ignored) { }
        // Fallback: chỉ có ngày yyyy-MM-dd
        try {
            java.text.SimpleDateFormat in = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US);
            java.util.Date d = in.parse(iso.trim());
            return new java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault()).format(d);
        } catch (Exception e) {
            return iso; // cuối cùng trả nguyên chuỗi nếu parse thất bại
        }
    }


    private boolean notEmpty(String s){ return s!=null && !s.trim().isEmpty(); }

    private String formatDateTime(String isoDate){ // yyyy-MM-dd
        if (!notEmpty(isoDate)) return "—";
        try {
            java.text.SimpleDateFormat in = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US);
            java.util.Date d = in.parse(isoDate);
            String date = new java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.US).format(d);
            return "—, " + date; // hiện thời chưa lưu giờ → hiển thị “—, dd/MM/yyyy”
        } catch (Exception e){ return isoDate; }
    }
}
