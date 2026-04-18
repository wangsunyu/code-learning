package com.example.day28

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.day28.R
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * 演示：Jetpack 全套新闻列表页（Navigation + ViewModel + StateFlow + SavedStateHandle）
 */

class NewsListFragment : Fragment() {

    private val viewModel: NewsViewModel by viewModels()
    private lateinit var recyclerView: RecyclerView
    private val adapter = NewsAdapter { article ->
        val action = NewsListFragmentDirections.actionListToDetail(article.id)
        findNavController().navigate(action)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_news_list, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        recyclerView = view.findViewById(R.id.recyclerView)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collectLatest { state ->
                    when (state) {
                        is UiState.Loading -> showLoading()
                        is UiState.Success -> {
                            hideLoading()
                            adapter.submitList(state.data)
                            restoreScrollPosition()
                        }
                        is UiState.Error -> showError(state.message)
                    }
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        val layoutManager = recyclerView.layoutManager as LinearLayoutManager
        viewModel.saveScrollPosition(layoutManager.findFirstVisibleItemPosition())
    }

    private fun restoreScrollPosition() {
        val position = viewModel.getScrollPosition()
        if (position > 0) {
            recyclerView.scrollToPosition(position)
        }
    }

    private fun showLoading() {}
    private fun hideLoading() {}
    private fun showError(message: String) {}
}
