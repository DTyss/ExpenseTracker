package com.tys.expensetracker.api;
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


    @GET("transactions.php") Call<BaseRes<List<Transaction>>> transactions();
    @POST("transactions.php") Call<BaseRes<Object>> createTransaction(@Body Transaction body);
    @PUT("transactions.php") Call<BaseRes<Object>> updateTransaction(@Body Transaction body);
    @DELETE("transactions.php") Call<BaseRes<Object>> deleteTransaction(@Query("id") int id);
}