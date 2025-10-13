package com.tys.expensetracker.ui;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.gridlayout.widget.GridLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.tabs.TabLayout;
import com.tys.expensetracker.R;
import com.tys.expensetracker.api.ApiClient;
import com.tys.expensetracker.api.ApiService;
import com.tys.expensetracker.model.Models;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.Stack;
import java.util.function.BiFunction;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AddTransactionActivity extends AppCompatActivity {

    // ---------- Views ----------
    private TextView tvExpression, tvResult;
    private TextView tvDate, tvTime;
    private EditText etNote;
    private View amountArea, blankSpace, handle;
    private FloatingActionButton fabAction;
    private View iconCircle;

    // ---------- Constants ----------
    public static final String EXTRA_SHOW_PICKER = "show_picker";
    private boolean pendingShowPicker = false;

    // ---------- Edit mode ----------
    private boolean editMode = false;
    private Models.Transaction editingTransaction = null;

    // ---------- Bottom sheet ----------
    private BottomSheetBehavior<View> sheet;

    // ---------- Data ----------
    private final StringBuilder expression = new StringBuilder();
    private List<Models.Category> allCats = new ArrayList<>();
    private long selectedCatId = -1;
    private String selectedCatType = "expense";

    // ---------- Lifecycle ----------
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_transaction);

        // Đọc intent xem có cần mở picker ngay không
        pendingShowPicker = getIntent().getBooleanExtra(EXTRA_SHOW_PICKER, false);
        editMode = getIntent().getBooleanExtra("edit_mode", false);
        editingTransaction = (Models.Transaction) getIntent().getSerializableExtra("transaction_data");

        initViews();
        setupDefaultDateTime();
        setupPickers();
        setupBottomSheet();
        setupKeypad();
        setupBackHandler();
        fetchCategories(); // tải category từ API

        if (editMode && editingTransaction != null) {
            bindEditingData();
        }
    }

    // =========================================================
    // Init & setup
    // =========================================================
    private void initViews() {
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        tvExpression = findViewById(R.id.tvExpression);
        tvResult = findViewById(R.id.tvResult);
        tvDate = findViewById(R.id.tvDate);
        tvTime = findViewById(R.id.tvTime);
        etNote = findViewById(R.id.etNote);

        iconCircle = findViewById(R.id.iconCircle);
        iconCircle.setOnClickListener(v -> showCategoryPicker());

        amountArea = findViewById(R.id.amountArea);
        blankSpace = findViewById(R.id.blankSpace);
        handle = findViewById(R.id.handle);
        fabAction = findViewById(R.id.fabAction);

        View sheetView = findViewById(R.id.bottomSheet);
        sheet = BottomSheetBehavior.from(sheetView);
    }

    private void setupDefaultDateTime() {
        Calendar now = Calendar.getInstance();
        tvDate.setText(new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(now.getTime()));
        tvTime.setText(new SimpleDateFormat("HH:mm", Locale.getDefault()).format(now.getTime()));
    }

    private void setupPickers() {
        findViewById(R.id.rowDate).setOnClickListener(v -> {
            Calendar c = Calendar.getInstance();
            new DatePickerDialog(
                    this,
                    (view, y, m, d) -> {
                        c.set(y, m, d);
                        tvDate.setText(new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(c.getTime()));
                    },
                    c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)
            ).show();
        });

        findViewById(R.id.rowTime).setOnClickListener(v -> {
            Calendar c = Calendar.getInstance();
            new TimePickerDialog(
                    this,
                    (view, h, min) -> tvTime.setText(String.format(Locale.getDefault(), "%02d:%02d", h, min)),
                    c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), true
            ).show();
        });
    }

    private void setupBottomSheet() {
        sheet.setHideable(false);
        sheet.setPeekHeight(dp(72));
        sheet.setState(BottomSheetBehavior.STATE_COLLAPSED);

        amountArea.setOnClickListener(v -> sheet.setState(BottomSheetBehavior.STATE_EXPANDED));
        blankSpace.setOnClickListener(v -> {
            if (sheet.getState() == BottomSheetBehavior.STATE_EXPANDED)
                sheet.setState(BottomSheetBehavior.STATE_COLLAPSED);
        });
        handle.setOnClickListener(v -> toggleSheet());
        fabAction.setOnClickListener(v -> {
            int st = sheet.getState();
            if (st == BottomSheetBehavior.STATE_COLLAPSED)
                sheet.setState(BottomSheetBehavior.STATE_EXPANDED);
            else if (isExpressionValid())
                saveTransaction();
        });
        sheet.addBottomSheetCallback(new BottomSheetBehavior.BottomSheetCallback() {
            @Override public void onStateChanged(@NonNull View bottomSheet, int newState) { updateActionIcon(); }
            @Override public void onSlide(@NonNull View bottomSheet, float slideOffset) {}
        });
        updateActionIcon();
    }

    private int dp(int v) {
        return Math.round(getResources().getDisplayMetrics().density * v);
    }

    private void setupKeypad() {
        GridLayout pad = findViewById(R.id.gridPad);
        for (int i = 0; i < pad.getChildCount(); i++) {
            View v = pad.getChildAt(i);
            if (v instanceof Button) ((Button) v).setOnClickListener(this::onKeyClick);
        }
    }

    private void setupBackHandler() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (sheet.getState() == BottomSheetBehavior.STATE_EXPANDED) {
                    sheet.setState(BottomSheetBehavior.STATE_COLLAPSED);
                } else {
                    setEnabled(false);
                    finish();
                }
            }
        });
    }

    // =========================================================
    // Edit mode bind
    // =========================================================
    private void bindEditingData() {
        tvDate.setText(editingTransaction.trans_date);
        etNote.setText(editingTransaction.note);
        tvResult.setText(String.valueOf((long) editingTransaction.amount));
        selectedCatId = editingTransaction.category_id;
        selectedCatType = editingTransaction.category_type;

        // Gắn expression = amount để có thể chỉnh sửa
        expression.setLength(0);
        expression.append((long) editingTransaction.amount);
        tvExpression.setText(expression.toString());
    }

    // =========================================================
    // UI helpers
    // =========================================================
    private void toggleSheet() {
        int st = sheet.getState();
        sheet.setState(st == BottomSheetBehavior.STATE_EXPANDED
                ? BottomSheetBehavior.STATE_COLLAPSED
                : BottomSheetBehavior.STATE_EXPANDED);
    }

    private void updateActionIcon() {
        fabAction.setImageResource(isExpressionValid()
                ? R.drawable.ic_check_24
                : R.drawable.ic_calculator_24);
    }

    private boolean isExpressionValid() {
        double result;
        try {
            result = evalExpression(tvExpression.getText().toString());
        } catch (Exception e) {
            return false;
        }
        return result > 0;
    }

    // =========================================================
    // Keypad & expression
    // =========================================================
    private void onKeyClick(View v) {
        Button b = (Button) v;
        String t = b.getText().toString();
        if ("⌫".equals(t)) {
            if (expression.length() > 0) expression.deleteCharAt(expression.length() - 1);
        } else expression.append(t);

        tvExpression.setText(expression.toString());
        try {
            double result = evalExpression(expression.toString());
            if (Math.abs(result - Math.round(result)) < 1e-9)
                tvResult.setText(String.valueOf((long) Math.round(result)));
            else
                tvResult.setText(String.format(Locale.US, "%.2f", result));
        } catch (Exception e) {
            tvResult.setText("—");
        }
        updateActionIcon();
    }

    private double evalExpression(String src) {
        if (src == null || src.isEmpty()) return 0;
        String s = src.replace("×", "*").replace("÷", "/").replace(",", ".");
        while (s.endsWith("+") || s.endsWith("-") || s.endsWith("*") || s.endsWith("/"))
            s = s.substring(0, s.length() - 1);
        if (s.isEmpty()) return 0;

        ArrayList<String> out = new ArrayList<>();
        Stack<Character> ops = new Stack<>();
        BiFunction<Character, Character, Boolean> lessEq = (a, b) -> {
            int pa = (a == '+' || a == '-') ? 1 : 2;
            int pb = (b == '+' || b == '-') ? 1 : 2;
            return pa <= pb;
        };
        StringBuilder num = new StringBuilder();
        for (char c : s.toCharArray()) {
            if ((c >= '0' && c <= '9') || c == '.') num.append(c);
            else if (c == '+' || c == '-' || c == '*' || c == '/') {
                if (num.length() > 0) { out.add(num.toString()); num.setLength(0); }
                while (!ops.empty() && lessEq.apply(c, ops.peek())) out.add(String.valueOf(ops.pop()));
                ops.push(c);
            }
        }
        if (num.length() > 0) out.add(num.toString());
        while (!ops.empty()) out.add(String.valueOf(ops.pop()));

        Stack<Double> st = new Stack<>();
        for (String t : out) {
            switch (t) {
                case "+": st.push(st.pop() + st.pop()); break;
                case "-": { double b = st.pop(), a = st.pop(); st.push(a - b); break; }
                case "*": st.push(st.pop() * st.pop()); break;
                case "/": { double b = st.pop(), a = st.pop(); st.push(b == 0 ? 0 : a / b); break; }
                default: st.push(Double.parseDouble(t));
            }
        }
        return st.isEmpty() ? 0 : st.pop();
    }

    // =========================================================
    // Fetch categories & picker
    // =========================================================
    private void fetchCategories() {
        ApiService api = ApiClient.get(this).create(ApiService.class);
        api.categories().enqueue(new Callback<Models.BaseRes<List<Models.Category>>>() {
            @Override public void onResponse(Call<Models.BaseRes<List<Models.Category>>> call,
                                             Response<Models.BaseRes<List<Models.Category>>> r) {
                if (r.isSuccessful() && r.body() != null && r.body().ok) {
                    allCats.clear();
                    allCats.addAll(r.body().data);
                    for (Models.Category c : allCats) {
                        if ("expense".equalsIgnoreCase(c.type)) {
                            selectedCatId = c.id;
                            selectedCatType = "expense";
                            break;
                        }
                    }
                    if (pendingShowPicker) {
                        pendingShowPicker = false;
                        showCategoryPicker();
                    }
                }
            }
            @Override public void onFailure(Call<Models.BaseRes<List<Models.Category>>> call, Throwable t) {}
        });
    }

    private void showCategoryPicker() {
        LayoutInflater inf = LayoutInflater.from(this);
        View content = inf.inflate(R.layout.dialog_category_picker, null, false);
        TabLayout tabs = content.findViewById(R.id.tabType);
        RecyclerView rv = content.findViewById(R.id.rvCats);
        rv.setLayoutManager(new LinearLayoutManager(this));

        CategoryPickerAdapter ad = new CategoryPickerAdapter();
        ad.setSelectedId(selectedCatId);
        rv.setAdapter(ad);

        BottomSheetDialog dlg = new BottomSheetDialog(this);
        dlg.setContentView(content);

        tabs.addTab(tabs.newTab().setText("CHI TIÊU").setTag("expense"));
        tabs.addTab(tabs.newTab().setText("THU NHẬP").setTag("income"));
        tabs.selectTab(tabs.getTabAt("income".equalsIgnoreCase(selectedCatType) ? 1 : 0));

        java.util.function.Consumer<String> applyFilter = (type) -> {
            List<Models.Category> filtered = new ArrayList<>();
            for (Models.Category c : allCats) if (type.equalsIgnoreCase(c.type)) filtered.add(c);
            ad.submit(filtered);
        };

        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab) { applyFilter.accept((String) tab.getTag()); }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });

        applyFilter.accept("income".equalsIgnoreCase(selectedCatType) ? "income" : "expense");

        ad.setOnPickListener(c -> {
            selectedCatId = c.id;
            selectedCatType = c.type;
            dlg.dismiss();
        });

        dlg.show();
    }

    // =========================================================
    // Save transaction
    // =========================================================
    private void saveTransaction() {
        double amt;
        try { amt = Double.parseDouble(tvResult.getText().toString().trim()); }
        catch (Exception e) { amt = 0; }

        if (amt <= 0) {
            toast("Vui lòng nhập số tiền hợp lệ");
            return;
        }

        String note = etNote.getText().toString().trim();
        String dateIso = tvDate.getText().toString().trim();

        Models.Transaction t = new Models.Transaction();
        t.category_id = (int) selectedCatId;
        t.amount = amt;
        t.note = note;
        String date = tvDate.getText().toString().trim(); // yyyy-MM-dd
        String time = tvTime.getText().toString().trim(); // HH:mm
        String dateTimeIso = date + " " + (time.isEmpty() ? "00:00" : time) + ":00"; // yyyy-MM-dd HH:mm:00
        t.trans_date = dateTimeIso;

        ApiService api = ApiClient.get(this).create(ApiService.class);

        if (editMode && editingTransaction != null) {
            // Cập nhật giao dịch
            t.id = editingTransaction.id;
            api.updateTransaction(t).enqueue(new Callback<Models.BaseRes<Object>>() {
                @Override public void onResponse(Call<Models.BaseRes<Object>> call, Response<Models.BaseRes<Object>> r) {
                    if (r.isSuccessful() && r.body() != null && r.body().ok) {
                        toast("Đã cập nhật giao dịch");
                        setResult(RESULT_OK);
                        finish();
                    } else toast("Cập nhật thất bại");
                }
                @Override public void onFailure(Call<Models.BaseRes<Object>> call, Throwable th) { toast("Lỗi mạng"); }
            });
        } else {
            // Thêm mới
            api.createTransaction(t).enqueue(new Callback<Models.BaseRes<Object>>() {
                @Override public void onResponse(Call<Models.BaseRes<Object>> call, Response<Models.BaseRes<Object>> r) {
                    if (r.isSuccessful() && r.body() != null && r.body().ok) {
                        toast("Đã thêm giao dịch");
                        setResult(RESULT_OK);
                        finish();
                    } else toast("Thêm thất bại");
                }
                @Override public void onFailure(Call<Models.BaseRes<Object>> call, Throwable th) { toast("Lỗi mạng"); }
            });
        }
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }
}
