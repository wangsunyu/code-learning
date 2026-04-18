package com.example.news;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.news.databinding.ActivityMainBinding;

import java.util.List;

/**
 * Main activity displaying the news list with pull-to-refresh and network status bar.
 */
public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private NewsAdapter adapter;
    private NewsRepository repository;
    private Handler networkCheckHandler;
    private Runnable networkCheckRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        adapter = new NewsAdapter();
        binding.recyclerView.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerView.setAdapter(adapter);

        repository = new NewsRepository(this);

        adapter.setOnItemClickListener(new NewsAdapter.OnItemClickListener() {
            @Override
            public void onItemClick(News news) {
                Intent intent = new Intent(MainActivity.this, NewsDetailActivity.class);
                intent.putExtra("news_id", news.getId());
                intent.putExtra("news_title", news.getTitle());
                intent.putExtra("news_content", news.getContent());
                intent.putExtra("news_image", news.getImageUrl());
                intent.putExtra("news_source", news.getSource());
                intent.putExtra("news_time", news.getPublishTime());
                startActivity(intent);
            }
        });

        binding.swipeRefreshLayout.setOnRefreshListener(new SwipeRefreshLayout.OnRefreshListener() {
            @Override
            public void onRefresh() {
                loadNews();
            }
        });

        // Initial load
        binding.swipeRefreshLayout.setRefreshing(true);
        loadNews();

        // Periodic network status check
        networkCheckHandler = new Handler(Looper.getMainLooper());
        networkCheckRunnable = new Runnable() {
            @Override
            public void run() {
                updateNetworkStatus();
                networkCheckHandler.postDelayed(this, 3000);
            }
        };
        networkCheckHandler.post(networkCheckRunnable);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (networkCheckHandler != null && networkCheckRunnable != null) {
            networkCheckHandler.removeCallbacks(networkCheckRunnable);
        }
    }

    private void loadNews() {
        repository.loadNews(new NewsRepository.NewsLoadCallback() {
            @Override
            public void onSuccess(List<News> newsList) {
                binding.swipeRefreshLayout.setRefreshing(false);
                adapter.setNewsList(newsList);
            }

            @Override
            public void onError(String errorMessage) {
                binding.swipeRefreshLayout.setRefreshing(false);
                Toast.makeText(MainActivity.this, errorMessage, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void updateNetworkStatus() {
        if (NetworkUtils.isNetworkAvailable(this)) {
            binding.tvNetworkStatus.setVisibility(View.GONE);
        } else {
            binding.tvNetworkStatus.setVisibility(View.VISIBLE);
        }
    }
}
