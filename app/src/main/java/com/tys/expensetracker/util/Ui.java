package com.tys.expensetracker.util;

import android.view.View;
import com.google.android.material.snackbar.Snackbar;

public class Ui {
    public static void snack(View anchor, String msg) {
        Snackbar.make(anchor, msg, Snackbar.LENGTH_SHORT)
                .setAnchorView(anchor)
                .show();
    }

    public static void retry(View anchor, String msg, Runnable run) {
        Snackbar.make(anchor, msg, Snackbar.LENGTH_INDEFINITE)
                .setAction("Thử lại", v -> { if (run != null) run.run(); })
                .setAnchorView(anchor)
                .show();
    }
}
