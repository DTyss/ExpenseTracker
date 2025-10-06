package com.tys.expensetracker.ui;

import androidx.annotation.MainThread;
import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.tys.expensetracker.data.ExpenseRepository;
import com.tys.expensetracker.model.Models;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class TransactionsViewModel extends ViewModel {

    private final ExpenseRepository repo;

    public TransactionsViewModel(@NonNull ExpenseRepository repo) {
        this.repo = repo;
    }

    // ---- LiveData ----
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String>  toast   = new MutableLiveData<>(null);
    private final MutableLiveData<List<Models.Transaction>> transactions = new MutableLiveData<>();
    private final MutableLiveData<List<Models.Category>> categories = new MutableLiveData<>();

    public LiveData<Boolean> getLoading() { return loading; }
    public LiveData<String>  getToast()   { return toast; }
    public LiveData<List<Models.Transaction>> getTransactions() { return transactions; }
    public LiveData<List<Models.Category>> getCategories() { return categories; }

    // ---- Actions ----
    @MainThread
    public void fetchTransactions() {
        loading.setValue(true);
        repo.getTransactions().enqueue(new Callback<Models.BaseRes<List<Models.Transaction>>>() {
            @Override public void onResponse(Call<Models.BaseRes<List<Models.Transaction>>> call,
                                             Response<Models.BaseRes<List<Models.Transaction>>> r) {

                loading.postValue(false);
                if (r.isSuccessful() && r.body()!=null && r.body().ok && r.body().data!=null) {
                    transactions.postValue(r.body().data);
                } else {
                    toast.postValue((r.body()!=null && r.body().error!=null && !r.body().error.isEmpty())
                            ? r.body().error : "Không tải được dữ liệu ("+r.code()+")");
                }
            }
            @Override public void onFailure(Call<Models.BaseRes<List<Models.Transaction>>> call, Throwable t) {
                loading.postValue(false);
                toast.postValue("Lỗi mạng");
            }
        });
    }

    @MainThread
    public void fetchCategories() {
        repo.getCategories().enqueue(new Callback<Models.BaseRes<List<Models.Category>>>() {
            @Override public void onResponse(Call<Models.BaseRes<List<Models.Category>>> call,
                                             Response<Models.BaseRes<List<Models.Category>>> r) {
                if (r.isSuccessful() && r.body()!=null && r.body().ok && r.body().data!=null) {
                    categories.postValue(r.body().data);
                } else {
                    toast.postValue("Không tải được danh mục");
                }
            }
            @Override public void onFailure(Call<Models.BaseRes<List<Models.Category>>> call, Throwable t) {
                toast.postValue("Lỗi mạng danh mục");
            }
        });
    }

    @MainThread
    public void createTransaction(Models.Transaction t, Runnable onOk, Runnable onFail) {
        loading.setValue(true);
        repo.createTransaction(t).enqueue(new Callback<Models.BaseRes<Object>>() {
            @Override public void onResponse(Call<Models.BaseRes<Object>> call,
                                             Response<Models.BaseRes<Object>> r) {
                loading.postValue(false);
                if (r.isSuccessful() && r.body()!=null && r.body().ok) {
                    if (onOk != null) onOk.run();
                } else {
                    if (onFail != null) onFail.run();
                    toast.postValue((r.body()!=null && r.body().error!=null && !r.body().error.isEmpty())
                            ? r.body().error : "Thêm thất bại");
                }
            }
            @Override public void onFailure(Call<Models.BaseRes<Object>> call, Throwable t) {
                loading.postValue(false);
                if (onFail != null) onFail.run();
                toast.postValue("Lỗi mạng");
            }
        });
    }

    @MainThread
    public void updateTransaction(Models.Transaction t, Runnable onOk, Runnable onFail) {
        loading.setValue(true);
        repo.updateTransaction(t).enqueue(new Callback<Models.BaseRes<Object>>() {
            @Override public void onResponse(Call<Models.BaseRes<Object>> call,
                                             Response<Models.BaseRes<Object>> r) {
                loading.postValue(false);
                if (r.isSuccessful() && r.body()!=null && r.body().ok) {
                    if (onOk != null) onOk.run();
                } else {
                    if (onFail != null) onFail.run();
                    toast.postValue((r.body()!=null && r.body().error!=null && !r.body().error.isEmpty())
                            ? r.body().error : "Cập nhật thất bại");
                }
            }
            @Override public void onFailure(Call<Models.BaseRes<Object>> call, Throwable t) {
                loading.postValue(false);
                if (onFail != null) onFail.run();
                toast.postValue("Lỗi mạng");
            }
        });
    }

    @MainThread
    public void deleteTransaction(int id, Runnable onOk, Runnable onFail) {
        repo.deleteTransaction(id).enqueue(new Callback<Models.BaseRes<Object>>() {
            @Override public void onResponse(Call<Models.BaseRes<Object>> call,
                                             Response<Models.BaseRes<Object>> r) {
                if (r.isSuccessful() && r.body()!=null && r.body().ok) {
                    if (onOk != null) onOk.run();
                } else {
                    if (onFail != null) onFail.run();
                    toast.postValue("Xóa thất bại trên máy chủ");
                }
            }
            @Override public void onFailure(Call<Models.BaseRes<Object>> call, Throwable t) {
                if (onFail != null) onFail.run();
                toast.postValue("Lỗi mạng khi xóa");
            }
        });
    }
}
