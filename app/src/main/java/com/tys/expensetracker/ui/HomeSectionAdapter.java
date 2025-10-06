package com.tys.expensetracker.ui;

import android.view.*;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.tys.expensetracker.R;
import com.tys.expensetracker.util.Fmt;
import java.util.List;

public class HomeSectionAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    static final int H = 0, I = 1;
    List<UiRow> rows;
    public HomeSectionAdapter(List<UiRow> rows){ this.rows = rows; }
    @Override public int getItemViewType(int pos){ return rows.get(pos).isHeader ? H : I; }

    @NonNull @Override public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup p, int vt){
        LayoutInflater inf = LayoutInflater.from(p.getContext());
        if(vt==H) return new VHHeader(inf.inflate(R.layout.item_section_header, p, false));
        return new VHItem(inf.inflate(R.layout.item_transaction_card, p, false));
    }

    @Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int pos){
        UiRow r = rows.get(pos);
        if(getItemViewType(pos)==H){
            VHHeader vh = (VHHeader) h;
            vh.tvDate.setText(r.date);
            vh.tvSum.setText("Chi tiêu: " + Fmt.money(Math.max(0, r.dayExpense)));
            vh.tvIncome.setText("Thu nhập: " + Fmt.money(Math.max(0, r.dayIncome)));
        } else {
            VHItem vh = (VHItem) h;
            vh.itemView.setOnClickListener(v -> {
                if (listener != null) {
                    int p = vh.getBindingAdapterPosition();
                    if (p != RecyclerView.NO_POSITION && rows != null && p < rows.size()) {
                        listener.onItemClick(rows.get(p));
                    }
                }
            });
            vh.tvTitle.setText(r.title);
            vh.tvNote.setText(r.note==null ? "" : r.note);
            String amt = (r.amount >= 0 ? "+" : "-") + Fmt.money(Math.abs(r.amount));
            vh.tvAmount.setText(amt);
            int color;
            if ("income".equalsIgnoreCase(r.categoryType)) {
                color = ContextCompat.getColor(vh.tvAmount.getContext(), R.color.amountIncome);
            } else if ("expense".equalsIgnoreCase(r.categoryType)) {
                color = ContextCompat.getColor(vh.tvAmount.getContext(), R.color.amountExpense);
            } else {
                // Mặc định: để theme quyết định (không ép màu) hoặc dùng colorOnSurfaceVariant nếu đã có
                color = vh.tvAmount.getCurrentTextColor();
            }
            vh.tvAmount.setTextColor(color);

            // ===== Chọn nền theo vị trí trong nhóm (ngày) =====
            int prevType = (pos-1>=0) ? getItemViewType(pos-1) : -1;
            int nextType = (pos+1<getItemCount()) ? getItemViewType(pos+1) : -1;

            boolean prevIsHeader = (prevType == H);
            boolean nextIsHeaderOrEnd = (nextType == H || nextType == -1);

            if (prevIsHeader && nextIsHeaderOrEnd) {
                // Ngày chỉ có 1 item -> xử như item cuối để dính header (bo 2 góc dưới)
                vh.itemView.setBackgroundResource(R.drawable.bg_item_bottom);
            } else if (nextIsHeaderOrEnd) {
                // Item cuối ngày
                vh.itemView.setBackgroundResource(R.drawable.bg_item_bottom);
            } else {
                // Item giữa ngày
                vh.itemView.setBackgroundResource(R.drawable.bg_item_middle);
            }
        }
    }

    @Override public int getItemCount(){ return rows==null?0:rows.size(); }

    static class VHHeader extends RecyclerView.ViewHolder{
        TextView tvDate, tvSum, tvIncome;
        VHHeader(View v){
            super(v);
            tvDate = v.findViewById(R.id.tvDate);
            tvSum  = v.findViewById(R.id.tvDayExpense);
            tvIncome = v.findViewById(R.id.tvDayIncome);
        }
    }
    static class VHItem extends RecyclerView.ViewHolder{
        TextView tvTitle, tvNote, tvAmount;
        VHItem(View v){
            super(v);
            tvTitle=v.findViewById(R.id.tvTitle);
            tvNote=v.findViewById(R.id.tvNote);
            tvAmount=v.findViewById(R.id.tvAmount);
        }
    }

    public void setData(List<UiRow> newRows){ this.rows = newRows; notifyDataSetChanged(); }
    public int getItemViewTypePublic(int position){ return getItemViewType(position); }
    public List<UiRow> getData(){ return rows; }

    public interface OnItemClickListener { void onItemClick(UiRow row); }
    private OnItemClickListener listener;
    public void setOnItemClickListener(OnItemClickListener l){ this.listener = l; }

}
