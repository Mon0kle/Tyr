package com.monokle.tyr;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.monokle.tyr.databinding.ActivityHomeBinding;
import com.monokle.tyr.ui.home.HomeFragment;
import com.monokle.tyr.ui.news.NewsFragment;
import com.monokle.tyr.ui.settings.SettingsFragment;

public class MainActivity extends AppCompatActivity {

    private ActivityHomeBinding binding;

    private HomeFragment homeFragment;
    private NewsFragment newsFragment;
    private SettingsFragment settingsFragment;
    private Fragment activeFragment;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SharedPreferences prefs = getSharedPreferences("tyr_prefs", MODE_PRIVATE);
        if (prefs.getBoolean("is_first_launch", true)) {
            prefs.edit().putBoolean("is_first_launch", false).apply();
            startActivity(new Intent(this, WelcomeActivity.class));
            finish();
            return;
        }

        binding = ActivityHomeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        boolean isRooted = Utils.requestMagiskRoot();
        Utils.saveBool(getApplicationContext(), "isrooted", isRooted);

        setupFragments(savedInstanceState);
        setupBottomNav();
    }

    private void setupFragments(Bundle savedInstanceState) {
        if (savedInstanceState == null) {
            homeFragment = new HomeFragment();
            newsFragment = new NewsFragment();
            settingsFragment = new SettingsFragment();

            getSupportFragmentManager().beginTransaction()
                    .add(R.id.nav_container, homeFragment, "home")
                    .add(R.id.nav_container, newsFragment, "news").hide(newsFragment)
                    .add(R.id.nav_container, settingsFragment, "settings").hide(settingsFragment)
                    .commit();

            activeFragment = homeFragment;
        } else {
            homeFragment = (HomeFragment) getSupportFragmentManager().findFragmentByTag("home");
            newsFragment = (NewsFragment) getSupportFragmentManager().findFragmentByTag("news");
            settingsFragment = (SettingsFragment) getSupportFragmentManager().findFragmentByTag("settings");

            int selectedId = binding.bottomNav.getSelectedItemId();
            if (selectedId == R.id.nav_news) activeFragment = newsFragment;
            else if (selectedId == R.id.nav_settings) activeFragment = settingsFragment;
            else activeFragment = homeFragment;
        }
    }

    private void setupBottomNav() {
        binding.bottomNav.setOnItemSelectedListener(item -> {
            Fragment target;
            int id = item.getItemId();
            if (id == R.id.nav_home) target = homeFragment;
            else if (id == R.id.nav_news) target = newsFragment;
            else if (id == R.id.nav_settings) target = settingsFragment;
            else return false;

            if (target == activeFragment) return true;

            getSupportFragmentManager().beginTransaction()
                    .hide(activeFragment)
                    .show(target)
                    .commit();
            activeFragment = target;
            return true;
        });
    }
}
