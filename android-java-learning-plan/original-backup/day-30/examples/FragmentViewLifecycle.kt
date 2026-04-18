package com.example.day30

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment

/**
 * 演示：Fragment 视图生命周期管理，在 onDestroyView() 中释放 View 引用防止泄漏
 */
class SafeFragment : Fragment() {

    private var rootView: View? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        rootView = inflater.inflate(android.R.layout.simple_list_item_1, container, false)
        return rootView
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        // 视图相关初始化
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // 关键：释放引用，防止后台回调持有已分离的 View 层次结构
        rootView = null
    }
}
