package com.tys.expensetracker.ui;

import androidx.appcompat.app.AppCompatActivity;
import android.os.Bundle;
import android.widget.*;
import android.content.Intent;
import android.text.TextUtils;
import android.util.Patterns;

import com.tys.expensetracker.R;
import com.tys.expensetracker.api.ApiClient;
import com.tys.expensetracker.api.ApiService;
import com.tys.expensetracker.model.Models.BaseRes;
import com.tys.expensetracker.model.Models.RegisterReq;

import retrofit2.*;

public class RegisterActivity extends AppCompatActivity {
    EditText etFullName, etEmail, etPass, etPass2;
    Button btnRegister, btnBackLogin;
    ApiService api;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        etFullName = findViewById(R.id.etFullName);
        etEmail    = findViewById(R.id.etEmail);
        etPass     = findViewById(R.id.etPass);
        etPass2    = findViewById(R.id.etPass2);
        btnRegister= findViewById(R.id.btnRegister);
        btnBackLogin = findViewById(R.id.btnBackLogin);

        api = ApiClient.get(this).create(ApiService.class);

        btnRegister.setOnClickListener(v -> doRegister());
        btnBackLogin.setOnClickListener(v -> {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });
    }

    void doRegister() {
        String name = etFullName.getText().toString().trim();
        String email= etEmail.getText().toString().trim();
        String p1   = etPass.getText().toString();
        String p2   = etPass2.getText().toString();

        if (name.isEmpty()) { toast("Nhập họ tên"); return; }
        if (TextUtils.isEmpty(email) || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            toast("Email không hợp lệ"); return;
        }
        if (p1.length() < 6) { toast("Mật khẩu tối thiểu 6 ký tự"); return; }
        if (!p1.equals(p2)) { toast("Mật khẩu nhập lại không khớp"); return; }

        RegisterReq req = new RegisterReq(email, name, p1);

        btnRegister.setEnabled(false);
        api.register(req).enqueue(new Callback<BaseRes<Object>>() {
            @Override public void onResponse(Call<BaseRes<Object>> call, Response<BaseRes<Object>> r) {
                btnRegister.setEnabled(true);
                if (r.isSuccessful() && r.body()!=null && r.body().ok) {
                    toast("Đăng ký thành công. Mời đăng nhập.");
                    startActivity(new Intent(RegisterActivity.this, LoginActivity.class));
                    finish();
                } else {
                    // server có thể trả error như "Email already used"
                    String msg = (r.body()!=null && r.body().error!=null) ? r.body().error : "Đăng ký thất bại";
                    toast(msg);
                }
            }
            @Override public void onFailure(Call<BaseRes<Object>> call, Throwable t) {
                btnRegister.setEnabled(true);
                toast("Lỗi mạng");
            }
        });
    }

    void toast(String s){ Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
}
