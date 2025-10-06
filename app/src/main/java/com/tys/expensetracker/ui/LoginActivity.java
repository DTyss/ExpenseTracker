package com.tys.expensetracker.ui;
import androidx.appcompat.app.AppCompatActivity;
import android.os.Bundle; import android.widget.*; import android.content.Intent;
import com.tys.expensetracker.R;
import com.tys.expensetracker.api.*;
import com.tys.expensetracker.model.Models.*;
import com.tys.expensetracker.util.Prefs;
import retrofit2.*; import retrofit2.converter.gson.GsonConverterFactory;


public class LoginActivity extends AppCompatActivity {
    EditText etEmail, etPass; Button btnLogin, btnGoRegister;
    ApiService api;
    @Override protected void onCreate(Bundle b){
        super.onCreate(b); setContentView(R.layout.activity_login);
        etEmail=findViewById(R.id.etEmail); etPass=findViewById(R.id.etPass);
        btnLogin=findViewById(R.id.btnLogin); btnGoRegister=findViewById(R.id.btnGoRegister);
        api = ApiClient.get(this).create(ApiService.class);


        btnLogin.setOnClickListener(v-> doLogin());
        btnGoRegister.setOnClickListener(v ->
                startActivity(new Intent(LoginActivity.this, RegisterActivity.class))
        );
    }
    void doLogin(){
        String e=etEmail.getText().toString().trim(); String p=etPass.getText().toString();
        api.login(new LoginReq(e,p)).enqueue(new Callback<LoginRes>(){
            @Override public void onResponse(Call<LoginRes> call, Response<LoginRes> r){
                if(r.isSuccessful() && r.body()!=null && r.body().ok){
                    Prefs.saveToken(LoginActivity.this, r.body().data.token);
                    ApiClient.reset();
                    startActivity(new Intent(LoginActivity.this, MainActivity.class)); finish();
                } else Toast.makeText(LoginActivity.this, "Sai thông tin", Toast.LENGTH_SHORT).show();
            }
            @Override public void onFailure(Call<LoginRes> call, Throwable t){ Toast.makeText(LoginActivity.this, "Lỗi mạng", Toast.LENGTH_SHORT).show(); }
        });
    }
    void doRegister(){
        String e=etEmail.getText().toString().trim(); String p=etPass.getText().toString();
        if(e.isEmpty()||p.length()<6){ Toast.makeText(this,"Nhập email & pass ≥6",Toast.LENGTH_SHORT).show(); return; }
        RegisterReq req = new RegisterReq(e, "New User", p);
        api.register(req).enqueue(new Callback<BaseRes<Object>>(){
            @Override public void onResponse(Call<BaseRes<Object>> call, Response<BaseRes<Object>> r){
                if(r.isSuccessful() && r.body()!=null && r.body().ok){ Toast.makeText(LoginActivity.this,"Đăng ký OK, đăng nhập lại",Toast.LENGTH_SHORT).show(); }
                else Toast.makeText(LoginActivity.this,"Đăng ký thất bại",Toast.LENGTH_SHORT).show();
            }
            @Override public void onFailure(Call<BaseRes<Object>> call, Throwable t){ Toast.makeText(LoginActivity.this,"Lỗi mạng",Toast.LENGTH_SHORT).show(); }
        });
    }
}