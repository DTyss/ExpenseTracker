package com.tys.expensetracker.ui;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.tys.expensetracker.R;
import com.tys.expensetracker.api.ApiClient;
import com.tys.expensetracker.api.ApiService;
import com.tys.expensetracker.model.Models;

import java.util.*;

public class HomeFragment extends Fragment {
    private RecyclerView rv;
    private FloatingActionButton fab;
    private TextView tvMonth, tvBalanceBig, tvExpenseLine, tvIncomeLine, tvEmpty;
    private ApiService api;
    private HomeSectionAdapter adapter;
    private SectionSpacingDecoration spacingDeco;
    private float density;
    private retrofit2.Call<Models.BaseRes<List<Models.Transaction>>> pendingCall;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inf, @Nullable ViewGroup c, @Nullable Bundle b){
        View v = inf.inflate(R.layout.fragment_home, c, false);
        rv = v.findViewById(R.id.rvHome);
        fab = v.findViewById(R.id.fabAdd);
        tvMonth = v.findViewById(R.id.tvMonth);
        tvBalanceBig = v.findViewById(R.id.tvBalanceBig);
        tvExpenseLine = v.findViewById(R.id.tvExpenseLine);
        tvIncomeLine = v.findViewById(R.id.tvIncomeLine);
        tvEmpty = v.findViewById(R.id.tvEmpty);
        density = v.getResources().getDisplayMetrics().density;

        rv.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new HomeSectionAdapter(new java.util.ArrayList<>());
        adapter.setOnItemClickListener(row -> {
            if (!row.isHeader) {
                Intent i = new Intent(requireContext(), TransactionDetailActivity.class);
                i.putExtra("transaction_id", row.originId );
                startActivity(i);
            }
        });
        rv.setAdapter(adapter);

        // Add decoration ONCE
        spacingDeco = new SectionSpacingDecoration(adapter, dp(8), dp(0), dp(2));
        rv.addItemDecoration(spacingDeco);

        api = ApiClient.get(requireContext()).create(ApiService.class);
        fab.setOnClickListener(view -> {
            Intent i = new Intent(requireContext(), AddTransactionActivity.class);
            i.putExtra(AddTransactionActivity.EXTRA_SHOW_PICKER, true);
            startActivityForResult(i, 101);
        });

        load(); // gọi lần đầu
        return v;
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 101 && resultCode == Activity.RESULT_OK) {
            load(); // hoặc gọi lại hàm load() hiện có của bạn
        }
    }

    @Override public void onResume(){ super.onResume(); load(); }

    @Override public void onDestroyView(){
        super.onDestroyView();
        if (pendingCall != null) pendingCall.cancel();
        // THẬN TRỌNG: clear tham chiếu view để tránh callback đụng view null
        rv = null; fab = null; tvMonth = tvBalanceBig = tvExpenseLine = tvIncomeLine = tvEmpty = null;
    }

    private int dp(int v){ return Math.round(density * v); }

    private void load(){
        // Hủy call cũ nếu còn
        if (pendingCall != null) pendingCall.cancel();
        pendingCall = api.transactions();
        pendingCall.enqueue(new retrofit2.Callback<Models.BaseRes<List<Models.Transaction>>>() {
            @Override public void onResponse(retrofit2.Call<Models.BaseRes<List<Models.Transaction>>> call,
                                             retrofit2.Response<Models.BaseRes<List<Models.Transaction>>> r) {
                pendingCall = null;
                if (!isAdded() || rv == null) return;
                if (!r.isSuccessful() || r.body()==null || !r.body().ok){ showEmpty(true); return; }

                List<Models.Transaction> list = r.body().data;
                if (list == null) list = new java.util.ArrayList<>();

                double inc=0, exp=0;
                for (Models.Transaction t: list){
                    if ("income".equalsIgnoreCase(t.category_type)) inc += t.amount; else exp += t.amount;
                }
                tvMonth.setText(new java.text.SimpleDateFormat("yyyy-MM", java.util.Locale.US).format(new java.util.Date()) + " Số dư");
                tvBalanceBig.setText(com.tys.expensetracker.util.Fmt.money(inc - exp));
                tvExpenseLine.setText("Chi tiêu: " + com.tys.expensetracker.util.Fmt.money(exp));
                tvIncomeLine.setText("Thu nhập: " + com.tys.expensetracker.util.Fmt.money(inc));

                java.util.Collections.sort(list, (a,b)-> {
                    String da = a.trans_date==null? "" : a.trans_date;
                    String db = b.trans_date==null? "" : b.trans_date;
                    return db.compareTo(da);
                });
                java.util.LinkedHashMap<String, java.util.List<Models.Transaction>> byDate = new java.util.LinkedHashMap<>();
                for (Models.Transaction t: list){
                    String d;
                    if (t.trans_date == null || t.trans_date.isEmpty()) {
                        d = "(không ngày)";
                    } else {
                        String s = t.trans_date.trim();
                        d = s.length() >= 10 ? s.substring(0, 10) : s; // yyyy-MM-dd
                    }
                    byDate.computeIfAbsent(d, k-> new java.util.ArrayList<>()).add(t);
                }

                java.util.List<UiRow> rows = new java.util.ArrayList<>();
                for (java.util.Map.Entry<String, java.util.List<Models.Transaction>> e : byDate.entrySet()){
                    double dayExp=0, dayInc=0;
                    for (Models.Transaction t: e.getValue()){
                        if ("income".equalsIgnoreCase(t.category_type)) dayInc += t.amount; else dayExp += t.amount;
                    }
                    UiRow h = new UiRow();
                    h.isHeader = true; h.date = com.tys.expensetracker.util.Fmt.isoToUi(e.getKey()); h.dateIso = e.getKey();
                    h.dayExpense = dayExp; h.dayIncome = dayInc;
                    rows.add(h);

                    for (Models.Transaction t: e.getValue()){
                        UiRow it = new UiRow();
                        it.isHeader = false;
                        it.title = (t.category_name!=null && !t.category_name.isEmpty())
                                ? t.category_name : ("#" + t.category_id);
                        it.note = t.note;
                        it.amount = "income".equalsIgnoreCase(t.category_type) ? t.amount : -Math.abs(t.amount);
                        it.categoryType = t.category_type;

                        it.originId = t.id;

                        rows.add(it);
                    }
                }

                adapter.setData(rows);          // <-- chỉ update data, không set adapter/decoration lại
                showEmpty(rows.isEmpty());
            }
            @Override public void onFailure(retrofit2.Call<Models.BaseRes<List<Models.Transaction>>> call, Throwable t) {
                pendingCall = null;
                if (!isAdded() || rv == null) return;
                showEmpty(true);
            }
        });
    }

    private void showEmpty(boolean empty){
        if (tvEmpty != null) tvEmpty.setVisibility(empty? View.VISIBLE : View.GONE);
    }
}
