package com.example.weather;

import android.os.Bundle;
import android.view.MenuItem;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.example.weather.databinding.ActivityMainBinding;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.bottomNavigation.setOnNavigationItemSelectedListener(
                new BottomNavigationView.OnNavigationItemSelectedListener() {
                    @Override
                    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                        Fragment selectedFragment = null;
                        int itemId = item.getItemId();
                        if (itemId == R.id.nav_city_list) {
                            selectedFragment = new CityListFragment();
                        } else if (itemId == R.id.nav_search) {
                            selectedFragment = new SearchFragment();
                        } else if (itemId == R.id.nav_settings) {
                            selectedFragment = new SettingsFragment();
                        }

                        if (selectedFragment != null) {
                            getSupportFragmentManager()
                                    .beginTransaction()
                                    .replace(binding.fragmentContainer.getId(), selectedFragment)
                                    .commit();
                        }
                        return true;
                    }
                });

        // Default tab
        if (savedInstanceState == null) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(binding.fragmentContainer.getId(), new CityListFragment())
                    .commit();
            binding.bottomNavigation.setSelectedItemId(R.id.nav_city_list);
        }
    }
}
