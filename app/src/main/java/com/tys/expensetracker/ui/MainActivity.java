package com.tys.expensetracker.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.tys.expensetracker.R;
import com.tys.expensetracker.util.Prefs;
import com.tys.expensetracker.util.ThemePrefs;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle b) {
        ThemePrefs.apply(this);
        super.onCreate(b);
        setContentView(R.layout.activity_main);

        // Cấu hình status bar sáng/tối
        boolean dark = ThemePrefs.isDark(this);
        WindowInsetsControllerCompat wic =
                new WindowInsetsControllerCompat(getWindow(), getWindow().getDecorView());
        wic.setAppearanceLightStatusBars(!dark);

        // Toolbar
        Toolbar tb = findViewById(R.id.toolbar);
        setSupportActionBar(tb);

        // BottomNavigation
        BottomNavigationView bn = findViewById(R.id.bottomNav);
        bn.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_home) {
                swap(new HomeFragment());
            } else if (id == R.id.nav_trans) {
                swap(new TransactionsFragment());
            } else if (id == R.id.nav_cats) {
                swap(new CategoriesFragment());
            }
            return true;
        });

        // Tab mặc định
        bn.setSelectedItemId(R.id.nav_home);
    }

    private void swap(Fragment f) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, f)
                .commit();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        // Đồng bộ trạng thái tick dark mode
        MenuItem darkItem = menu.findItem(R.id.action_dark);
        if (darkItem != null) {
            darkItem.setChecked(ThemePrefs.isDark(this));
        }
        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.action_dark) {
            boolean newDark = !item.isChecked();
            item.setChecked(newDark);
            ThemePrefs.setDark(this, newDark);
            return true;
        }

        if (id == R.id.action_logout) {
            // Xóa token và quay về Login
            Prefs.saveToken(this, "");
            Intent i = new Intent(this, LoginActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            finish();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }
}
