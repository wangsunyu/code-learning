package com.example.newsjetpack;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.example.newsjetpack.databinding.FragmentNewsDetailBinding;

public class NewsDetailFragment extends Fragment {

    private FragmentNewsDetailBinding binding;
    private NewsViewModel viewModel;
    private int newsId = -1;
    private boolean isFavorite = false;

    private ImageView imageView;
    private TextView titleText;
    private TextView categoryText;
    private TextView authorText;
    private TextView dateText;
    private TextView contentText;
    private Button favoriteButton;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentNewsDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        imageView = binding.detailImage;
        titleText = binding.detailTitle;
        categoryText = binding.detailCategory;
        authorText = binding.detailAuthor;
        dateText = binding.detailDate;
        contentText = binding.detailContent;
        favoriteButton = binding.btnFavorite;

        if (getArguments() != null) {
            newsId = getArguments().getInt("newsId", -1);
        }

        viewModel = new ViewModelProvider(requireActivity()).get(NewsViewModel.class);

        if (newsId != -1) {
            viewModel.getNewsById(newsId).observe(getViewLifecycleOwner(), news -> {
                if (news != null) {
                    bindNews(news);
                }
            });
        }

        favoriteButton.setOnClickListener(v -> {
            isFavorite = !isFavorite;
            viewModel.setFavorite(newsId, isFavorite);
            updateFavoriteButton();
        });
    }

    private void bindNews(News news) {
        titleText.setText(news.getTitle());
        categoryText.setText(news.getCategory());
        authorText.setText(news.getAuthor());
        dateText.setText(news.getPublishDate());
        contentText.setText(news.getContent());
        isFavorite = news.isFavorite();
        updateFavoriteButton();

        Glide.with(requireContext())
                .load(news.getImageUrl())
                .placeholder(R.drawable.placeholder_image)
                .into(imageView);
    }

    private void updateFavoriteButton() {
        if (isFavorite) {
            favoriteButton.setText(R.string.remove_favorite);
        } else {
            favoriteButton.setText(R.string.add_favorite);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
