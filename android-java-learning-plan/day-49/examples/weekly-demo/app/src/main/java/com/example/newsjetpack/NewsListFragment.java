package com.example.newsjetpack;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.newsjetpack.databinding.FragmentNewsListBinding;

import java.util.ArrayList;

public class NewsListFragment extends Fragment {

    private FragmentNewsListBinding binding;
    private NewsViewModel viewModel;
    private NewsAdapter adapter;
    private SwipeRefreshLayout swipeRefreshLayout;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentNewsListBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        swipeRefreshLayout = binding.swipeRefresh;
        RecyclerView recyclerView = binding.recyclerView;

        adapter = new NewsAdapter();
        adapter.setOnItemClickListener(news -> {
            Bundle args = new Bundle();
            args.putInt("newsId", news.getId());
            Navigation.findNavController(view)
                    .navigate(R.id.action_newsListFragment_to_newsDetailFragment, args);
        });

        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);

        viewModel = new ViewModelProvider(requireActivity()).get(NewsViewModel.class);

        viewModel.getAllNews().observe(getViewLifecycleOwner(), newsList -> {
            adapter.setNewsList(newsList != null ? newsList : new ArrayList<>());
        });

        viewModel.getIsLoading().observe(getViewLifecycleOwner(), isLoading -> {
            if (isLoading != null) {
                swipeRefreshLayout.setRefreshing(isLoading);
            }
        });

        swipeRefreshLayout.setOnRefreshListener(() -> {
            viewModel.refreshNews(() -> {
                // onComplete runs on background thread; UI updates via LiveData
            });
        });

        // Initial load if empty
        viewModel.refreshNews(null);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
