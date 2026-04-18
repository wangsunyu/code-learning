package com.example.myapp;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;

import com.example.myapp.databinding.ActivityHomeBinding;

public class HomeActivity extends AppCompatActivity {

    private ActivityHomeBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityHomeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // 获取从 MainActivity 传递过来的数据
        String username = getIntent().getStringExtra("username");

        if (username != null && !username.isEmpty()) {
            binding.tvWelcome.setText("欢迎，" + username + "！");
        } else {
            binding.tvWelcome.setText("欢迎来到首页");
        }

        // 返回按钮：关闭当前 Activity
        binding.btnBack.setOnClickListener(v -> {
            finish();  // 结束当前 Activity，返回到 MainActivity
        });
    }
}
