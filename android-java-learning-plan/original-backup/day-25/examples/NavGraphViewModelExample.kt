package com.example.day25

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.navigation.navGraphViewModels
import com.example.day25.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * 演示：导航图作用域共享 ViewModel + DeepLink 参数接收 + 安全导航
 */

class FilterViewModel : ViewModel() {
    private val _category = MutableStateFlow("全部")
    val category: StateFlow<String> = _category.asStateFlow()

    fun setCategory(value: String) {
        _category.value = value
    }
}

class HomeFragment : Fragment() {
    // 绑定到 R.id.nav_graph 作用域的 ViewModel
    private val filterModel: FilterViewModel by navGraphViewModels(R.id.nav_graph)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_home, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                filterModel.category.collect { category ->
                    // 根据分类刷新新闻列表
                    refreshNewsList(category)
                }
            }
        }

        view.findViewById<View>(R.id.btnToDetail).setOnClickListener {
            val action = HomeFragmentDirections.actionHomeToDetail(articleId = "123")
            findNavController().navigate(action)
        }

        view.findViewById<View>(R.id.btnToSettings).setOnClickListener {
            findNavController().navigate(R.id.action_home_to_settings)
        }
    }

    private fun refreshNewsList(category: String) {
        // 实际业务：调用 Repository 刷新列表
    }
}

class SettingsFragment : Fragment() {
    private val filterModel: FilterViewModel by navGraphViewModels(R.id.nav_graph)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_settings, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        // 模拟分类选择
        view.findViewById<View>(R.id.btnTech).setOnClickListener {
            filterModel.setCategory("科技")
        }
        view.findViewById<View>(R.id.btnSports).setOnClickListener {
            filterModel.setCategory("体育")
        }
    }
}

class DetailFragment : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_detail, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        // Safe Args 生成的参数类
        val args = DetailFragmentArgs.fromBundle(requireArguments())
        val articleId = args.articleId
        loadArticleDetail(articleId)
    }

    private fun loadArticleDetail(articleId: String) {
        // 根据 articleId 加载详情
    }
}
