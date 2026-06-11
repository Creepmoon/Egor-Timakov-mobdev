package io.github.mobdev.ui.login

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import io.github.mobdev.databinding.FragmentLoginBinding
import io.github.mobdev.ui.MainViewModel
import kotlinx.coroutines.launch

class LoginFragment : Fragment() {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!

    private val loginViewModel: LoginViewModel by activityViewModels()
    private val mainViewModel: MainViewModel by activityViewModels()

    override fun onCreateView(
        inflater: android.view.LayoutInflater,
        container: android.view.ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val storage = io.github.mobdev.data.SessionStorage(requireContext())
        binding.loginInput.setText(storage.getUsername().orEmpty())
        binding.passwordInput.setText(storage.getPassword().orEmpty())
        binding.loginButton.setOnClickListener {
            loginViewModel.login(
                username = binding.loginInput.text?.toString().orEmpty(),
                password = binding.passwordInput.text?.toString().orEmpty(),
                onSuccess = { mainViewModel.onLoginSuccess() },
            )
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                loginViewModel.uiState.collect { state ->
                    binding.progress.visibility = if (state.isLoading) View.VISIBLE else View.GONE
                    binding.loginButton.isEnabled = !state.isLoading
                    state.errorMessage?.let { message ->
                        showError(message)
                        loginViewModel.clearError()
                    }
                }
            }
        }
    }

    private fun showError(message: String) {
        AlertDialog.Builder(requireContext())
            .setTitle(io.github.mobdev.R.string.error_title)
            .setMessage(message)
            .setPositiveButton(io.github.mobdev.R.string.ok, null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val TAG = "LoginFragment"

        fun newInstance(): LoginFragment = LoginFragment()
    }
}
