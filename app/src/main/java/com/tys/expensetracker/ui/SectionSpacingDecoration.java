package com.tys.expensetracker.ui;

import android.graphics.Rect;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

public class SectionSpacingDecoration extends RecyclerView.ItemDecoration {
    private final HomeSectionAdapter adapter;
    private final int hPad;            // padding ngang (left/right)
    private final int spaceInside;     // khoảng giữa item trong 1 ngày
    private final int spaceBetween;    // khoảng giữa các ngày

    public SectionSpacingDecoration(HomeSectionAdapter ad, int hPad, int spaceInside, int spaceBetween) {
        this.adapter = ad; this.hPad = hPad; this.spaceInside = spaceInside; this.spaceBetween = spaceBetween;
    }

    @Override public void getItemOffsets(@NonNull Rect out, @NonNull View view, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
        int pos = parent.getChildAdapterPosition(view);
        if (pos == RecyclerView.NO_POSITION) return;

        out.left = hPad; out.right = hPad;

        int type = adapter.getItemViewTypePublic(pos);
        boolean isHeader = (type == HomeSectionAdapter.H);

        if (isHeader) {
            // Header: thêm khoảng lớn trước section (trên) và một chút dưới
            out.top = spaceBetween;
            out.bottom = spaceInside / 2;
        } else {
            // Item: khoảng nhỏ trên, và nếu sau item là header (chuyển ngày) thì thêm khoảng lớn dưới
            out.top = spaceInside / 2;
            int next = pos + 1;
            if (next < adapter.getItemCount() && adapter.getItemViewTypePublic(next) == HomeSectionAdapter.H) {
                out.bottom = spaceBetween;
            } else {
                out.bottom = spaceInside / 2;
            }
        }
    }
}
