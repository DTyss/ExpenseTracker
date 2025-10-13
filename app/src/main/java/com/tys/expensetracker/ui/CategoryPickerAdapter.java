package com.tys.expensetracker.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.tys.expensetracker.R;
import com.tys.expensetracker.model.Models;
import java.util.ArrayList;
import java.util.List;

public class CategoryPickerAdapter extends RecyclerView.Adapter<CategoryPickerAdapter.VH> {
    public interface OnPickListener { void onPick(Models.Category c); }

    private final List<Models.Category> data = new ArrayList<>();
    private long selectedId = -1;
    private OnPickListener listener;

    public void setOnPickListener(OnPickListener l){ listener = l; }
    public void setSelectedId(long id){ selectedId = id; notifyDataSetChanged(); }

    public void submit(List<Models.Category> list){
        data.clear(); if (list!=null) data.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup p, int vt) {
        View v = LayoutInflater.from(p.getContext()).inflate(R.layout.item_category_pick, p, false);
        return new VH(v);
    }
    @Override public void onBindViewHolder(@NonNull VH h, int i) {
        Models.Category c = data.get(i);
        h.tvName.setText(c.name);
        h.ivCheck.setVisibility(c.id == selectedId ? View.VISIBLE : View.GONE);
        h.itemView.setOnClickListener(v -> { if (listener!=null) listener.onPick(c); });
    }
    @Override public int getItemCount(){ return data.size(); }

    static class VH extends RecyclerView.ViewHolder{
        ImageView ivIcon, ivCheck; TextView tvName;
        VH(View v){ super(v);
            ivIcon = v.findViewById(R.id.ivIcon);
            ivCheck = v.findViewById(R.id.ivCheck);
            tvName = v.findViewById(R.id.tvName);
        }
    }
}
