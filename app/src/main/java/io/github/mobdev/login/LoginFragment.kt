package io.github.mobdev.login

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import io.github.mobdev.R
import io.github.mobdev.databinding.FragmentLoginBinding
import io.github.mobdev.session.SessionEvent
import io.github.mobdev.session.SessionViewModel
import kotlinx.coroutines.launch

/** экран входа: POST /login, при успехе MainActivity открывает список чатов */
class LoginFragment : Fragment() {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!

    private val sessionViewModel: SessionViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.buttonLogin.setOnClickListener {
            val login = binding.inputLogin.text?.toString().orEmpty()
            val password = binding.inputPassword.text?.toString().orEmpty()
            sessionViewModel.login(login, password)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    sessionViewModel.state.collect { state ->
                        binding.progress.isVisible = state.isLoading
                        binding.buttonLogin.isEnabled = !state.isLoading
                    }
                }
                launch {
                    sessionViewModel.events.collect { event ->
                        when (event) {
                            SessionEvent.ShowInvalidCredentials -> showErrorDialog(
                                getString(R.string.error_invalid_credentials),
                            )
                            is SessionEvent.ShowError -> showErrorDialog(
                                event.message.ifBlank { getString(R.string.error_generic) },
                            )
                            else -> Unit
                        }
                    }
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            val creds = sessionViewModel.getStoredCredentials()
            if (creds != null) {
                binding.inputLogin.setText(creds.username)
                binding.inputPassword.setText(creds.password)
            }
        }
    }

    // диалог «неверный логин / пароль» вместо сырого 401
    private fun showErrorDialog(message: String) {
        AlertDialog.Builder(requireContext())
            .setMessage(message)
            .setPositiveButton(R.string.dialog_ok, null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
