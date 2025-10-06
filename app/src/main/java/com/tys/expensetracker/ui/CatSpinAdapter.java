package com.tys.expensetracker.ui;

import android.content.Context;
import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import com.tys.expensetracker.R;
import com.tys.expensetracker.model.Models.Category;

import java.util.List;

public class CatSpinAdapter extends ArrayAdapter<Category> {
    LayoutInflater inf;
    public CatSpinAdapter(@NonNull Context ctx, List<Category> data){
        super(ctx, 0, data); inf = LayoutInflater.from(ctx);
    }
    @NonNull @Override public View getView(int pos, View v, @NonNull ViewGroup p){ return row(pos, v, p); }
    @Override public View getDropDownView(int pos, View v, @NonNull ViewGroup p){ return row(pos, v, p); }

    private View row(int pos, View v, ViewGroup p){
        if(v==null) v = inf.inflate(R.layout.item_spinner_category, p, false);
        TextView tvName = v.findViewById(R.id.tvName);
        TextView tvType = v.findViewById(R.id.tvType);
        Category c = getItem(pos);
        if(c!=null){
            tvName.setText(c.name);
            tvType.setText("income".equalsIgnoreCase(c.type) ? "Thu" : "Chi");
        }
        return v;
    }
}
