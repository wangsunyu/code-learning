package com.example.day24

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

/**
 * Fragment collecting StateFlow and SharedFlow safely using repeatOnLifecycle.
 * Use viewLifecycleOwner to avoid leaks across onDestroyView.
 */
class ProfileFragment : Fragment() {

    private lateinit var viewModel: ProfileViewModel

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.uiState.collect { state ->
                        render(state)
                    }
                }
                launch {
                    viewModel.events.collect { message ->
                        Snackbar.make(view, message, Snackbar.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private fun render(state: ProfileUiState) {
        // Update UI: show/hide loading, bind profile data, display error
    }
}
