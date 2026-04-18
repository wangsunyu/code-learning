package com.example.day28;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

public class NewsListFragment extends Fragment {

    private NewsViewModel viewModel;
    private SwipeRefreshLayout refreshLayout;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_news_list, container, false);
        RecyclerView recyclerView = root.findViewById(R.id.recyclerView);
        refreshLayout = root.findViewById(R.id.refreshLayout);

        viewModel = new ViewModelProvider(this).get(NewsViewModel.class);

        NewsAdapter adapter = new NewsAdapter(article -> {
            Bundle args = new Bundle();
            args.putString("articleId", article.id);
            Navigation.findNavController(root)
                    .navigate(R.id.action_to_detail, args);
        });
        recyclerView.setAdapter(adapter);

        viewModel.articles.observe(getViewLifecycleOwner(), adapter::submitList);
        viewModel.isLoading.observe(getViewLifecycleOwner(), loading ->
                refreshLayout.setRefreshing(loading != null && loading));

        refreshLayout.setOnRefreshListener(() -> viewModel.refresh());
        return root;
    }
}
