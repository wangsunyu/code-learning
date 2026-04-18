package com.example.day31

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.asynclayoutinflater.view.AsyncLayoutInflater
import androidx.fragment.app.Fragment
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 演示：Fragment 中安全使用 AsyncLayoutInflater，防止宿主销毁后 attach 视图
 */
class AsyncInflateFragment : Fragment() {

    private val isDestroyed = AtomicBoolean(false)
    private var pendingView: View? = null
    private var asyncInflater: AsyncLayoutInflater? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val placeholder = FrameLayout(requireContext()).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        asyncInflater = AsyncLayoutInflater(requireContext())
        asyncInflater?.inflate(
            R.layout.fragment_detail_complex,
            placeholder
        ) { view, _, parent ->
            pendingView = view
            if (!isDestroyed.get() && parent != null) {
                parent.addView(view)
            }
        }

        return placeholder
    }

    override fun onDestroyView() {
        isDestroyed.set(true)
        pendingView = null
        asyncInflater = null
        super.onDestroyView()
    }
}
