package com.tys.expensetracker.ui;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.tys.expensetracker.data.ExpenseRepository;

public class TransactionsVMFactory implements ViewModelProvider.Factory {

    private final Context appContext;

    public TransactionsVMFactory(@NonNull Context ctx) {
        this.appContext = ctx.getApplicationContext();
    }

    @NonNull @Override
    @SuppressWarnings("unchecked")
    public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
        if (modelClass.isAssignableFrom(TransactionsViewModel.class)) {
            return (T) new TransactionsViewModel(new ExpenseRepository(appContext));
        }
        throw new IllegalArgumentException("Unknown ViewModel class " + modelClass);
    }
}
