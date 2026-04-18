package com.example.news;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;

import com.example.news.databinding.ActivityNewsDetailBinding;

/**
 * Detail page showing full news content.
 */
public class NewsDetailActivity extends AppCompatActivity {

    private ActivityNewsDetailBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityNewsDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        String title = getIntent().getStringExtra("news_title");
        String content = getIntent().getStringExtra("news_content");
        String imageUrl = getIntent().getStringExtra("news_image");
        String source = getIntent().getStringExtra("news_source");
        String time = getIntent().getStringExtra("news_time");

        binding.tvDetailTitle.setText(title != null ? title : "");
        binding.tvDetailSource.setText(source != null ? source : "");
        binding.tvDetailTime.setText(time != null ? time : "");
        binding.tvDetailContent.setText(content != null ? content : "");

        Glide.with(this)
                .load(imageUrl)
                .placeholder(R.drawable.placeholder_image)
                .error(R.drawable.placeholder_image)
                .centerCrop()
                .into(binding.ivDetailImage);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("News Detail");
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
