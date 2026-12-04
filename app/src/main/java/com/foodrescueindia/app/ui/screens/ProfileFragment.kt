package com.foodrescueindia.app.ui.screens

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.foodrescueindia.app.BuildConfig
import com.foodrescueindia.app.R
import com.foodrescueindia.app.data.SessionManager
import com.foodrescueindia.app.databinding.FragmentProfileBinding
import com.foodrescueindia.app.ui.common.formatFullDate
import com.foodrescueindia.app.ui.common.toast

/**
 * Profile screen: identity, role, quick links and sign out.
 */
class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        render()
        setupActions()
    }

    override fun onStart() {
        super.onStart()
        render()
    }

    private fun render() {
        val user = (activity as? MainActivity)?.sessionUser ?: return
        binding.textUserName.text = user.name
        binding.textUserRole.setText(user.role.labelRes())
        binding.textMemberSince.text = getString(
            R.string.profile_member_since, formatFullDate(user.memberSince)
        )
        binding.imageVerified.visibility =
            if (user.verified) View.VISIBLE else View.GONE
        binding.textAppVersion.text =
            getString(R.string.app_name) + " · v" + BuildConfig.VERSION_NAME
    }

    private fun setupActions() {
        binding.btnEditProfile.setOnClickListener {
            startActivity(Intent(requireContext(), ProfileActivity::class.java))
        }
        binding.rowHistory.setOnClickListener {
            (activity as? MainActivity)?.goToRescues()
        }
        binding.rowSafety.setOnClickListener {
            startActivity(Intent(requireContext(), SafetyChecklistActivity::class.java))
        }
        binding.rowAbout.setOnClickListener {
            startActivity(Intent(requireContext(), AboutActivity::class.java))
        }
        binding.rowShare.setOnClickListener {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(
                    Intent.EXTRA_TEXT,
                    getString(R.string.profile_share_text)
                )
            }
            startActivity(Intent.createChooser(send, getString(R.string.action_share)))
        }
        binding.btnLogout.setOnClickListener {
            SessionManager.get(requireContext()).clear()
            requireContext().toast(getString(R.string.profile_logout_toast))
            val intent = Intent(requireContext(), LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            startActivity(intent)
            requireActivity().finish()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
