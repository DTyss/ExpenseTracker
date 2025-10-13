package com.tys.expensetracker.api;
import com.tys.expensetracker.model.Models;
import com.tys.expensetracker.model.Models.*;
import java.util.List;
import retrofit2.Call;
import retrofit2.http.*;


public interface ApiService {
    @POST("register.php") Call<BaseRes<Object>> register(@Body RegisterReq body);
    @POST("login.php") Call<LoginRes> login(@Body LoginReq body);
    @GET("me.php") Call<BaseRes<User>> me();


    @GET("categories.php") Call<BaseRes<List<Category>>> categories();
    @POST("categories.php") Call<BaseRes<Object>> createCategory(@Body Category body);
    @PUT("categories.php") Call<BaseRes<Object>> updateCategory(@Body Category body);
    @DELETE("categories.php") Call<BaseRes<Object>> deleteCategory(@Query("id") int id);


    // ===== Transactions (PHP) =====
    @GET("transactions.php")
    Call<Models.BaseRes<java.util.List<Models.Transaction>>> transactions();

    // Lấy 1 giao dịch theo id: transactions.php?id=123
    @GET("transactions.php")
    Call<Models.BaseRes<Models.Transaction>> getTransaction(@Query("id") long id);

    // Tạo mới
    @POST("transactions.php")
    Call<Models.BaseRes<Object>> createTransaction(@Body Models.Transaction body);

    // Cập nhật: PHP đọc id từ body (in['id'])
    @PUT("transactions.php")
    Call<Models.BaseRes<Object>> updateTransaction(@Body Models.Transaction body);

    // Xóa: transactions.php?id=123
    @DELETE("transactions.php")
    Call<Models.BaseRes<Object>> deleteTransaction(@Query("id") int id);

}