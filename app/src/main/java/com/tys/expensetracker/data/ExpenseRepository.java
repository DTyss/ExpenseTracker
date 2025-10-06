package com.tys.expensetracker.data;

import android.content.Context;

import androidx.annotation.NonNull;

import com.tys.expensetracker.api.ApiClient;
import com.tys.expensetracker.api.ApiService;
import com.tys.expensetracker.model.Models;

import java.util.List;

import retrofit2.Call;

public class ExpenseRepository {

    private final ApiService api;

    public ExpenseRepository(@NonNull Context ctx) {
        this.api = ApiClient.get(ctx).create(ApiService.class);
    }

    // ---- Transactions ----
    public Call<Models.BaseRes<List<Models.Transaction>>> getTransactions() {
        return api.transactions();
    }

    public Call<Models.BaseRes<Object>> createTransaction(Models.Transaction t) {
        return api.createTransaction(t);
    }

    public Call<Models.BaseRes<Object>> updateTransaction(Models.Transaction t) {
        return api.updateTransaction(t);
    }

    public Call<Models.BaseRes<Object>> deleteTransaction(int id) {
        return api.deleteTransaction(id);
    }

    // ---- Categories ----
    public Call<Models.BaseRes<List<Models.Category>>> getCategories() {
        return api.categories();
    }
}
