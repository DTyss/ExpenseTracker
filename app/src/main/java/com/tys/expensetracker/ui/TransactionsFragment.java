package com.tys.expensetracker.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.snackbar.BaseTransientBottomBar;
import com.google.android.material.snackbar.Snackbar;
import com.tys.expensetracker.R;
import com.tys.expensetracker.model.Models;
import com.tys.expensetracker.util.Fmt;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicReference;

public class TransactionsFragment extends Fragment {

    // ---- Args & Menu ----
    private static final String ARG_DATE = "arg_date_iso"; // yyyy-MM-dd
    @Nullable private String argDateFilter = null;

    private static final int MENU_FILTER = 1001;
    private static final int MENU_CLEAR  = 1002;
    private static final int MENU_GROUP_TX = 1900;

    // Bộ lọc hiện tại
    @Nullable private String filterFromIso = null;
    @Nullable private String filterToIso   = null;
    @Nullable private String filterType    = null;

    // ---- UI & data ----
    private RecyclerView rv;
    private TransAdapter adapter;
    private View btnAdd;
    private android.widget.TextView tvEmpty;
    private final List<Models.Transaction> data = new ArrayList<>();
    private SwipeRefreshLayout swipe;

    // UNDO delete
    private Models.Transaction pendingDeleteItem = null;
    private int pendingDeletePos = -1;

    // ViewModel
    private TransactionsViewModel vm;

    // ---- Factory ----
    public static TransactionsFragment newInstance(@Nullable String isoDate){
        TransactionsFragment f = new TransactionsFragment();
        Bundle b = new Bundle();
        if (isoDate != null) b.putString(ARG_DATE, isoDate);
        f.setArguments(b);
        return f;
    }

    // ---- Lifecycle ----
    @Override
    public void onCreate(@Nullable Bundle savedInstanceState){
        super.onCreate(savedInstanceState);
        if (getArguments()!=null){
            argDateFilter = getArguments().getString(ARG_DATE, null);
        }
        setHasOptionsMenu(true);

        // Chỉ khởi tạo VM ở đây — KHÔNG observe ở onCreate
        vm = new ViewModelProvider(this, new TransactionsVMFactory(requireContext()))
                .get(TransactionsViewModel.class);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inf, @Nullable ViewGroup c, @Nullable Bundle b) {
        View v = inf.inflate(R.layout.fragment_transactions, c, false);

        swipe = v.findViewById(R.id.swipeRefresh);
        if (swipe != null) {
            swipe.setOnRefreshListener(this::reload); // kéo để load lại
        }

        rv      = v.findViewById(R.id.rv);
        btnAdd  = v.findViewById(R.id.btnAdd);
        tvEmpty = v.findViewById(R.id.tvEmpty);

        rv.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new TransAdapter();
        adapter.setHasStableIds(true);
        rv.setAdapter(adapter);

        // click → edit
        adapter.setOnItemClickListener((pos, t) -> showEditDialog(pos, t));

        // swipe → delete + UNDO
        ItemTouchHelper touchHelper = new ItemTouchHelper(
                new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
                    @Override public boolean onMove(@NonNull RecyclerView recyclerView,
                                                    @NonNull RecyclerView.ViewHolder viewHolder,
                                                    @NonNull RecyclerView.ViewHolder target) { return false; }

                    @Override public void onSwiped(@NonNull RecyclerView.ViewHolder vh, int direction) {
                        int pos = vh.getBindingAdapterPosition();
                        if (pos == RecyclerView.NO_POSITION) return;

                        pendingDeleteItem = data.get(pos);
                        pendingDeletePos  = pos;

                        data.remove(pos);
                        adapter.submitList(new ArrayList<>(data));
                        if (tvEmpty != null) tvEmpty.setVisibility(data.isEmpty() ? View.VISIBLE : View.GONE);

                        Snackbar sb = Snackbar.make(safeAnchor(), "Đã xóa giao dịch", Snackbar.LENGTH_LONG)
                                .setAction("Hoàn tác", v1 -> {
                                    if (pendingDeleteItem != null && pendingDeletePos >= 0 && pendingDeletePos <= data.size()) {
                                        data.add(pendingDeletePos, pendingDeleteItem);
                                        adapter.submitList(new ArrayList<>(data));
                                        if (tvEmpty != null) tvEmpty.setVisibility(View.GONE);
                                    }
                                    pendingDeleteItem = null; pendingDeletePos = -1;
                                });
                        if (btnAdd != null) sb.setAnchorView(btnAdd);
                        sb.addCallback(new BaseTransientBottomBar.BaseCallback<Snackbar>() {
                            @Override public void onDismissed(Snackbar transientBottomBar, int event) {
                                if (event != BaseTransientBottomBar.BaseCallback.DISMISS_EVENT_ACTION) {
                                    if (pendingDeleteItem != null) {
                                        final int delId = (int) pendingDeleteItem.id;
                                        vm.deleteTransaction(delId,
                                                () -> {},
                                                TransactionsFragment.this::reload
                                        );
                                        pendingDeleteItem = null; pendingDeletePos = -1;
                                    }
                                }
                            }
                        }).show();
                    }
                }
        );
        touchHelper.attachToRecyclerView(rv);

        btnAdd.setOnClickListener(x -> showAddDialog());

        // KHÔNG gọi reload ở đây nữa — chuyển sang onViewCreated sau khi đã gắn observers
        return v;
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle b) {
        super.onViewCreated(v, b);
        setupObservers();   // gắn toàn bộ observers sau khi view đã có
        reload();           // gọi load sau khi observers sẵn sàng
    }

    private void setupObservers() {
        // loading -> quay spinner
        vm.getLoading().observe(getViewLifecycleOwner(), isLoading -> {
            if (swipe != null) swipe.setRefreshing(Boolean.TRUE.equals(isLoading));
        });

        // data -> bind list
        vm.getTransactions().observe(getViewLifecycleOwner(), list -> {
            if (!isAdded()) return;
            List<Models.Transaction> working = new ArrayList<>(list != null ? list : new ArrayList<>());

            // sort mới→cũ (null cuối)
            Collections.sort(working, (a, b2) -> {
                String da = a.trans_date, db = b2.trans_date;
                if (da == null && db == null) return 0;
                if (da == null) return 1;
                if (db == null) return -1;
                return db.compareTo(da);
            });

            // argDateFilter
            if (argDateFilter != null && !argDateFilter.isEmpty()) {
                List<Models.Transaction> filtered = new ArrayList<>();
                for (Models.Transaction t : working) {
                    if (argDateFilter.equals(t.trans_date)) filtered.add(t);
                }
                working = filtered;
                snack("Đang xem giao dịch ngày " + Fmt.isoToUi(argDateFilter), Snackbar.LENGTH_SHORT);
            }

            // filter khoảng ngày + loại
            if (filterFromIso != null || filterToIso != null || filterType != null) {
                List<Models.Transaction> filtered = new ArrayList<>();
                for (Models.Transaction t : working) {
                    if (filterType != null) {
                        String ct = t.category_type != null ? t.category_type : "";
                        if (!filterType.equalsIgnoreCase(ct)) continue;
                    }
                    if (filterFromIso != null &&
                            (t.trans_date == null || t.trans_date.compareTo(filterFromIso) < 0)) continue;
                    if (filterToIso != null &&
                            (t.trans_date == null || t.trans_date.compareTo(filterToIso) > 0)) continue;
                    filtered.add(t);
                }
                working = filtered;
            }

            // tóm tắt nhanh
            double sumIncome = 0, sumExpense = 0;
            for (Models.Transaction t : working) {
                if ("income".equalsIgnoreCase(t.category_type)) sumIncome += t.amount;
                else sumExpense += t.amount;
            }
            boolean hasFilter = (argDateFilter!=null && !argDateFilter.isEmpty())
                    || filterFromIso!=null || filterToIso!=null || filterType!=null;
            snack("Tóm tắt" + (hasFilter?" (đang lọc)":"") +
                    ": Thu " + Fmt.money(sumIncome) + " • Chi " + Fmt.money(sumExpense), Snackbar.LENGTH_SHORT);

            // bind ListAdapter
            data.clear();
            data.addAll(working);
            adapter.submitList(new ArrayList<>(data));

            if (swipe != null) swipe.setRefreshing(false);
            if (tvEmpty != null) tvEmpty.setVisibility(data.isEmpty() ? View.VISIBLE : View.GONE);
        });

        // toast từ VM
        vm.getToast().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && isAdded()) {
                Snackbar sb = Snackbar.make(safeAnchor(), msg, Snackbar.LENGTH_SHORT);
                if (btnAdd != null) sb.setAnchorView(btnAdd);
                sb.show();
            }
        });
    }

    private void reload() {
        vm.fetchTransactions();
    }

    // ---- Options menu ----
    @Override
    public void onCreateOptionsMenu(@NonNull Menu menu, @NonNull MenuInflater inflater) {
        super.onCreateOptionsMenu(menu, inflater);
        // chỉ remove group của fragment này
        menu.removeGroup(MENU_GROUP_TX);

        menu.add(MENU_GROUP_TX, MENU_FILTER, 0, "Lọc")
                .setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM);

        boolean hasAnyFilter = (argDateFilter != null && !argDateFilter.isEmpty())
                || (filterFromIso != null || filterToIso != null || filterType != null);
        if (hasAnyFilter) {
            menu.add(MENU_GROUP_TX, MENU_CLEAR, 1, "Bỏ lọc")
                    .setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER);
        }
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == MENU_FILTER) {
            showFilterDialog();
            return true;
        } else if (id == MENU_CLEAR) {
            argDateFilter = null;
            filterFromIso = null;
            filterToIso   = null;
            filterType    = null;
            reload();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    // ---- Add dialog ----
    void showAddDialog(){
        LinearLayout L = new LinearLayout(getContext());
        L.setOrientation(LinearLayout.VERTICAL);
        L.setPadding(32,32,32,0);

        Spinner spCat = new Spinner(getContext());
        EditText etAmt  = new EditText(getContext()); etAmt.setHint("Số tiền"); etAmt.setInputType(8194);
        EditText etNote = new EditText(getContext()); etNote.setHint("Ghi chú");
        EditText etDate = new EditText(getContext()); etDate.setHint("YYYY-MM-DD"); etDate.setFocusable(false);
        android.widget.TextView tvPreview = new android.widget.TextView(getContext());
        tvPreview.setPadding(0,16,0,0);

        etDate.setText(Fmt.todayIso());
        etDate.setOnClickListener(v->{
            java.util.Calendar c=java.util.Calendar.getInstance();
            new android.app.DatePickerDialog(getContext(), (dp,y,m,d)->{
                java.util.Calendar c2=java.util.Calendar.getInstance(); c2.set(y,m,d,0,0,0);
                etDate.setText(Fmt.toIso(c2.getTime()));
            }, c.get(java.util.Calendar.YEAR), c.get(java.util.Calendar.MONTH), c.get(java.util.Calendar.DAY_OF_MONTH)).show();
        });

        L.addView(spCat); L.addView(etAmt); L.addView(etNote); L.addView(etDate); L.addView(tvPreview);

        // Lấy categories qua VM
        vm.fetchCategories();
        vm.getCategories().observe(getViewLifecycleOwner(), cats -> {
            if (cats == null) return;
            List<Models.Category> sorted = new ArrayList<>(cats);
            Collections.sort(sorted, (a,b)->{
                int typeOrder = a.type.equalsIgnoreCase(b.type) ? 0
                        : (a.type.equalsIgnoreCase("income") ? -1 : 1);
                if(typeOrder!=0) return typeOrder;
                return a.name.compareToIgnoreCase(b.name);
            });
            spCat.setAdapter(new com.tys.expensetracker.ui.CatSpinAdapter(requireContext(), sorted));
        });

        android.app.AlertDialog dlg = new android.app.AlertDialog.Builder(getContext())
                .setTitle("Thêm giao dịch")
                .setView(L)
                .setPositiveButton("Lưu", null)
                .setNegativeButton("Hủy", null)
                .create();

        AtomicReference<String> currentType = new AtomicReference<>("expense");

        spCat.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                Models.Category c = (Models.Category) spCat.getSelectedItem();
                currentType.set(c!=null ? c.type : "");
                updatePreview(tvPreview, etAmt, currentType);
            }
            @Override public void onNothingSelected(android.widget.AdapterView<?> parent) { }
        });

        etAmt.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                updatePreview(tvPreview, etAmt, currentType);
            }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });

        dlg.setOnShowListener(d -> {
            final android.widget.Button btn = dlg.getButton(android.app.AlertDialog.BUTTON_POSITIVE);
            btn.setOnClickListener(v -> {
                btn.setEnabled(false);

                Models.Category chosen = (Models.Category) spCat.getSelectedItem();
                double amt = parseAmt(etAmt.getText().toString().trim());
                String date = etDate.getText().toString().trim();

                if(chosen==null || amt<=0 || date.isEmpty()){
                    com.tys.expensetracker.util.Ui.snack(v, "Nhập danh mục, số tiền > 0 và ngày hợp lệ");
                    btn.setEnabled(true);
                    return;
                }

                Models.Transaction t = new Models.Transaction();
                t.category_id = chosen.id;
                t.amount = amt;
                t.note = etNote.getText().toString().trim();
                t.trans_date = date;

                vm.createTransaction(t,
                        () -> { // onOk
                            com.tys.expensetracker.util.Ui.snack(btnAdd, "Đã thêm");
                            btn.setEnabled(true);
                            dlg.dismiss();
                            reload();
                        },
                        () -> { // onFail
                            btn.setEnabled(true);
                        });
            });
        });

        dlg.show();
        updatePreview(tvPreview, etAmt, currentType);
    }

    // ---- Edit dialog ----
    void showEditDialog(int position, Models.Transaction origin) {
        if (origin == null) return;

        LinearLayout L = new LinearLayout(getContext());
        L.setOrientation(LinearLayout.VERTICAL);
        L.setPadding(32,32,32,0);

        Spinner spCat = new Spinner(getContext());
        EditText etAmt  = new EditText(getContext()); etAmt.setHint("Số tiền"); etAmt.setInputType(8194);
        EditText etNote = new EditText(getContext()); etNote.setHint("Ghi chú");
        EditText etDate = new EditText(getContext()); etDate.setHint("YYYY-MM-DD"); etDate.setFocusable(false);
        android.widget.TextView tvPreview = new android.widget.TextView(getContext());
        tvPreview.setPadding(0,16,0,0);

        etAmt.setText(String.valueOf(origin.amount));
        etNote.setText(origin.note != null ? origin.note : "");
        etDate.setText((origin.trans_date != null && !origin.trans_date.isEmpty()) ? origin.trans_date : Fmt.todayIso());
        etDate.setOnClickListener(v->{
            java.util.Calendar c=java.util.Calendar.getInstance();
            java.util.Date parsedDate = parseIsoDate(etDate.getText().toString().trim());
            c.setTime(parsedDate);
            new android.app.DatePickerDialog(getContext(), (dp, y, m, dayOfMonth) -> {
                java.util.Calendar c2 = java.util.Calendar.getInstance();
                c2.set(y, m, dayOfMonth, 0, 0, 0);
                etDate.setText(Fmt.toIso(c2.getTime()));
            }, c.get(java.util.Calendar.YEAR), c.get(java.util.Calendar.MONTH), c.get(java.util.Calendar.DAY_OF_MONTH)).show();
        });

        L.addView(spCat); L.addView(etAmt); L.addView(etNote); L.addView(etDate); L.addView(tvPreview);

        // categories
        vm.fetchCategories();
        vm.getCategories().observe(getViewLifecycleOwner(), cats -> {
            if (cats == null) return;
            List<Models.Category> sorted = new ArrayList<>(cats);
            Collections.sort(sorted, (a,b)->{
                int typeOrder = a.type.equalsIgnoreCase(b.type) ? 0
                        : (a.type.equalsIgnoreCase("income") ? -1 : 1);
                if(typeOrder!=0) return typeOrder;
                return a.name.compareToIgnoreCase(b.name);
            });
            spCat.setAdapter(new com.tys.expensetracker.ui.CatSpinAdapter(requireContext(), sorted));
            // chọn theo category hiện tại
            int sel = 0;
            for (int i=0;i<sorted.size();i++) if (sorted.get(i).id == origin.category_id) { sel=i; break; }
            spCat.setSelection(sel);
        });

        AtomicReference<String> currentType = new AtomicReference<>(
                (origin.category_type != null) ? origin.category_type : ""
        );

        spCat.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> parent, View view, int pos, long id) {
                Models.Category c = (Models.Category) spCat.getSelectedItem();
                currentType.set(c!=null ? c.type : "");
                updatePreview(tvPreview, etAmt, currentType);
            }
            @Override public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        });

        etAmt.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                updatePreview(tvPreview, etAmt, currentType);
            }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });

        android.app.AlertDialog dlg = new android.app.AlertDialog.Builder(getContext())
                .setTitle("Sửa giao dịch")
                .setView(L)
                .setPositiveButton("Lưu", null)
                .setNegativeButton("Hủy", null)
                .create();

        dlg.setOnShowListener(d -> {
            final android.widget.Button btn = dlg.getButton(android.app.AlertDialog.BUTTON_POSITIVE);
            btn.setOnClickListener(v -> {
                btn.setEnabled(false);

                Models.Category chosen = (Models.Category) spCat.getSelectedItem();
                double amt = parseAmt(etAmt.getText().toString().trim());
                String date = etDate.getText().toString().trim();

                if (chosen==null || amt<=0 || date.isEmpty()){
                    com.tys.expensetracker.util.Ui.snack(v, "Nhập danh mục, số tiền > 0 và ngày hợp lệ");
                    btn.setEnabled(true);
                    return;
                }

                Models.Transaction t = new Models.Transaction();
                t.id = origin.id;
                t.category_id = chosen.id;
                t.amount = amt;
                t.note = etNote.getText().toString().trim();
                t.trans_date = date;

                vm.updateTransaction(t,
                        () -> { // onOk
                            com.tys.expensetracker.util.Ui.snack(btnAdd, "Đã cập nhật");
                            btn.setEnabled(true);
                            dlg.dismiss();
                            // cập nhật UI tại chỗ
                            origin.category_id = t.category_id;
                            origin.amount = t.amount;
                            origin.note = t.note;
                            origin.trans_date = t.trans_date;
                            adapter.submitList(new ArrayList<>(data));
                        },
                        () -> { // onFail
                            btn.setEnabled(true);
                        });
            });
        });

        dlg.show();
        updatePreview(tvPreview, etAmt, currentType);
    }

    // ---- Filter dialog ----
    private void showFilterDialog(){
        LinearLayout root = new LinearLayout(getContext());
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32,32,32,0);

        EditText etFrom = new EditText(getContext());
        etFrom.setHint("Từ ngày (YYYY-MM-DD)");
        etFrom.setFocusable(false);
        etFrom.setText(filterFromIso != null ? filterFromIso : "");
        etFrom.setOnClickListener(v -> {
            java.util.Calendar c = java.util.Calendar.getInstance();
            new android.app.DatePickerDialog(getContext(), (dp, y, m, d) -> {
                java.util.Calendar c2 = java.util.Calendar.getInstance(); c2.set(y, m, d, 0, 0, 0);
                etFrom.setText(Fmt.toIso(c2.getTime()));
            }, c.get(java.util.Calendar.YEAR), c.get(java.util.Calendar.MONTH), c.get(java.util.Calendar.DAY_OF_MONTH)).show();
        });

        EditText etTo = new EditText(getContext());
        etTo.setHint("Đến ngày (YYYY-MM-DD)");
        etTo.setFocusable(false);
        etTo.setText(filterToIso != null ? filterToIso : "");
        etTo.setOnClickListener(v -> {
            java.util.Calendar c = java.util.Calendar.getInstance();
            new android.app.DatePickerDialog(getContext(), (dp, y, m, d) -> {
                java.util.Calendar c2 = java.util.Calendar.getInstance(); c2.set(y, m, d, 0, 0, 0);
                etTo.setText(Fmt.toIso(c2.getTime()));
            }, c.get(java.util.Calendar.YEAR), c.get(java.util.Calendar.MONTH), c.get(java.util.Calendar.DAY_OF_MONTH)).show();
        });

        android.widget.ArrayAdapter<String> typeAdapter = new android.widget.ArrayAdapter<>(
                requireContext(), android.R.layout.simple_spinner_dropdown_item,
                new String[]{"Tất cả", "Thu (income)", "Chi (expense)"}
        );
        Spinner spType = new Spinner(getContext());
        spType.setAdapter(typeAdapter);
        int sel = 0;
        if ("income".equalsIgnoreCase(filterType)) sel = 1;
        else if ("expense".equalsIgnoreCase(filterType)) sel = 2;
        spType.setSelection(sel);

        root.addView(etFrom); root.addView(etTo); root.addView(spType);

        android.app.AlertDialog dlg = new android.app.AlertDialog.Builder(getContext())
                .setTitle("Bộ lọc")
                .setView(root)
                .setPositiveButton("Áp dụng", null)
                .setNegativeButton("Hủy", null)
                .create();

        dlg.setOnShowListener(d -> {
            final android.widget.Button btn = dlg.getButton(android.app.AlertDialog.BUTTON_POSITIVE);
            btn.setOnClickListener(v -> {
                String from = etFrom.getText().toString().trim();
                String to   = etTo.getText().toString().trim();
                int tpos    = spType.getSelectedItemPosition();

                filterFromIso = from.isEmpty() ? null : from;
                filterToIso   = to.isEmpty()   ? null : to;
                if (tpos == 1) filterType = "income";
                else if (tpos == 2) filterType = "expense";
                else filterType = null;

                argDateFilter = null;
                dlg.dismiss();
                reload();
            });
        });

        dlg.show();
    }

    // ---- Helpers ----
    private void updatePreview(android.widget.TextView tvPreview, EditText etAmt, AtomicReference<String> currentType){
        double amt = parseAmt(etAmt.getText().toString().trim());
        String type = currentType.get();
        boolean isIncome = "income".equalsIgnoreCase(type);
        String sign = isIncome ? "+" : (amt > 0 ? "-" : "");
        int color = ContextCompat.getColor(requireContext(),
                isIncome ? R.color.amountIncome : R.color.amountExpense);
        String money = Fmt.money(Math.abs(amt));
        tvPreview.setText((amt > 0 ? (sign + money) : money) + (type==null || type.isEmpty() ? "" : "  ("+type+")"));
        tvPreview.setTextColor(color);
    }

    private double parseAmt(String s){
        try { return Double.parseDouble(s.replace(",", ".")); }
        catch (Exception e){ return 0; }
    }

    private java.util.Date parseIsoDate(String s) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            sdf.setLenient(false);
            return sdf.parse(s);
        } catch (Exception e) {
            return new java.util.Date();
        }
    }

    private View safeAnchor() {
        if (btnAdd != null) return btnAdd;
        if (rv != null) return rv;
        return requireView(); // chỉ được gọi khi fragment còn view
    }

    private void snack(String msg, int len){
        if (!isAdded()) return;
        Snackbar sb = Snackbar.make(safeAnchor(), msg, len);
        if (btnAdd != null) sb.setAnchorView(btnAdd);
        sb.show();
    }

    // ---- Adapter ----
    static class TransVH extends RecyclerView.ViewHolder {
        android.widget.TextView tv1, tv2;
        TransVH(@NonNull View v) {
            super(v);
            tv1 = v.findViewById(R.id.tvLine1);
            tv2 = v.findViewById(R.id.tvLine2);
        }
    }

    static class TransAdapter extends ListAdapter<Models.Transaction, TransVH> {

        TransAdapter() { super(DIFF_CALLBACK); }

        private static final DiffUtil.ItemCallback<Models.Transaction> DIFF_CALLBACK =
                new DiffUtil.ItemCallback<Models.Transaction>() {
                    @Override
                    public boolean areItemsTheSame(@NonNull Models.Transaction oldItem,
                                                   @NonNull Models.Transaction newItem) {
                        return oldItem.id == newItem.id;
                    }
                    @Override
                    public boolean areContentsTheSame(@NonNull Models.Transaction oldItem,
                                                      @NonNull Models.Transaction newItem) {
                        if (oldItem.amount != newItem.amount) return false;
                        if (!safeEq(oldItem.note, newItem.note)) return false;
                        if (!safeEq(oldItem.trans_date, newItem.trans_date)) return false;
                        if (oldItem.category_id != newItem.category_id) return false;
                        return safeEq(oldItem.category_name, newItem.category_name)
                                && safeEq(oldItem.category_type, newItem.category_type);
                    }
                    private boolean safeEq(Object a, Object b){
                        return (a == b) || (a != null && a.equals(b));
                    }
                };

        @Override public long getItemId(int position) {
            Models.Transaction t = getItem(position);
            return (t != null) ? (long) t.id : RecyclerView.NO_ID;
        }

        interface OnItemClickListener { void onClick(int position, Models.Transaction t); }
        private OnItemClickListener clickListener;
        void setOnItemClickListener(OnItemClickListener l){ this.clickListener = l; }

        @NonNull @Override
        public TransVH onCreateViewHolder(@NonNull ViewGroup p, int vt) {
            View v = LayoutInflater.from(p.getContext())
                    .inflate(R.layout.item_transaction_simple, p, false);
            return new TransVH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull TransVH h, int i) {
            Models.Transaction t = getItem(i);
            if (t == null) return;

            String catName = (t.category_name != null && !t.category_name.isEmpty())
                    ? t.category_name : ("#" + t.category_id);
            String catType = (t.category_type != null) ? t.category_type : "";
            h.tv1.setText(catName + " - " + catType);

            String dateText  = (t.trans_date == null || t.trans_date.isEmpty())
                    ? "(không ngày)" : Fmt.isoToUi(t.trans_date);
            String moneyText = Fmt.money(t.amount);
            String noteText  = (t.note != null && !t.note.isEmpty()) ? (" • " + t.note) : "";
            h.tv2.setText(dateText + " • " + moneyText + noteText);

            if ("income".equalsIgnoreCase(catType)) {
                h.tv2.setTextColor(ContextCompat.getColor(h.tv2.getContext(), R.color.amountIncome));
            } else if ("expense".equalsIgnoreCase(catType)) {
                h.tv2.setTextColor(ContextCompat.getColor(h.tv2.getContext(), R.color.amountExpense));
            } else {
                h.tv2.setTextColor(h.tv2.getCurrentTextColor());
            }

            h.itemView.setOnClickListener(v -> {
                if (clickListener != null) {
                    int pos = h.getBindingAdapterPosition();
                    if (pos != RecyclerView.NO_POSITION) {
                        Models.Transaction cur = getItem(pos);
                        if (cur != null) clickListener.onClick(pos, cur);
                    }
                }
            });
        }
    }

    public void scrollToTop() {
        if (rv != null) rv.smoothScrollToPosition(0);
    }
}
