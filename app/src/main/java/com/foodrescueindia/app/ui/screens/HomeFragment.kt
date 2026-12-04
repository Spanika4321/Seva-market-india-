package com.foodrescueindia.app.ui.screens

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.foodrescueindia.app.R
import com.foodrescueindia.app.data.DataStore
import com.foodrescueindia.app.databinding.FragmentHomeBinding
import com.foodrescueindia.app.model.ImpactStats
import com.foodrescueindia.app.model.Role
import com.foodrescueindia.app.ui.common.toKgString
import com.foodrescueindia.app.ui.common.toLocaleString
import com.foodrescueindia.app.model.NgoVerifyStatus
import com.foodrescueindia.app.ui.common.toast
import com.foodrescueindia.app.ui.common.DonationAdapter
import com.foodrescueindia.app.ui.common.NgoVerifyAdapter
import com.foodrescueindia.app.ui.common.StatCardView

/**
 * Role-aware Food Rescue India dashboard.
 */
class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.recyclerFeed.layoutManager = LinearLayoutManager(requireContext())
        render()
        setupActions()
    }

    override fun onStart() {
        super.onStart()
        render()
    }

    private fun render() {
        val user = (activity as? MainActivity)?.sessionUser ?: return
        val context = requireContext()

        binding.textGreeting.text = getString(R.string.home_greeting, user.name)
        binding.textGreetingSub.text = getString(R.string.brand_tagline)
        binding.textDashTitle.text = getString(
            when (user.role) {
                Role.DONOR -> R.string.home_title_donor
                Role.NGO -> R.string.home_title_receiver
                Role.VOLUNTEER -> R.string.home_title_volunteer
                Role.ADMIN -> R.string.home_title_admin
            }
        )

        val impact = DataStore.impactFor(user)
        val activeCount = DataStore.rescuesFor(user).count { d ->
            d.status == com.foodrescueindia.app.model.DonationStatus.AVAILABLE ||
                d.status == com.foodrescueindia.app.model.DonationStatus.CLAIMED ||
                d.status == com.foodrescueindia.app.model.DonationStatus.PICKED_UP
        }
        bindStat(binding.statMeals, R.drawable.ic_heart, impact.mealsRescued.toLocaleString(), R.string.home_stat_meals)
        bindStat(binding.statKg, R.drawable.ic_scale, impact.foodSavedKg.toKgString(), R.string.home_stat_kg)
        bindStat(binding.statCo2, R.drawable.ic_leaf, impact.co2AvoidedKg.toKgString(), R.string.home_stat_co2)
        bindStat(binding.statActive, R.drawable.ic_clock, activeCount.toLocaleString(), R.string.home_stat_active)

        // Role-adaptive quick actions
        if (user.role == Role.ADMIN) {
            binding.actionPostIcon.setImageResource(R.drawable.ic_shield)
            binding.actionPostLabel.setText(R.string.home_action_verify)
        } else if (user.role != Role.DONOR) {
            // NGOs and volunteers don't post; nudge them to discover instead
            binding.actionPostIcon.setImageResource(R.drawable.ic_discover)
            binding.actionPostLabel.setText(R.string.home_action_nearby)
        }

        // Feed / verification queue
        if (user.role == Role.ADMIN) {
            binding.textFeedTitle.setText(R.string.verify_title)
            binding.textEmptyFeed.setText(R.string.verify_empty)
            val adapter = NgoVerifyAdapter(
                onApprove = { ngo ->
                    DataStore.setNgoStatus(ngo.id, NgoVerifyStatus.VERIFIED)
                    context.toast(getString(R.string.verify_approved_toast))
                    render()
                },
                onReject = { ngo ->
                    DataStore.setNgoStatus(ngo.id, NgoVerifyStatus.REJECTED)
                    context.toast(getString(R.string.verify_rejected_toast))
                    render()
                }
            )
            binding.recyclerFeed.adapter = adapter
            val pending = DataStore.ngoVerifications()
            adapter.submitList(pending)
            binding.textEmptyFeed.visibility =
                if (pending.isEmpty()) View.VISIBLE else View.GONE
        } else {
            val adapter = DonationAdapter { d ->
                DonationDetailActivity.start(requireContext(), d.id)
            }
            binding.recyclerFeed.adapter = adapter
            val feed = DataStore.availableDonations()
            adapter.submitList(feed)
            binding.textEmptyFeed.visibility =
                if (feed.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun bindStat(stat: StatCardView, iconRes: Int, value: String, labelRes: Int) {
        stat.setStat(iconRes, value, labelRes)
    }

    private fun setupActions() {
        val user = (activity as? MainActivity)?.sessionUser ?: return

        binding.actionPost.setOnClickListener {
            when (user.role) {
                Role.DONOR -> startActivity(
                    Intent(requireContext(), CreateDonationActivity::class.java)
                )
                Role.ADMIN -> binding.root.post {
                    binding.recyclerFeed.requestFocus()
                }
                else -> (activity as? MainActivity)?.goToDiscover()
            }
        }
        binding.actionNearby.setOnClickListener {
            (activity as? MainActivity)?.goToDiscover()
        }
        binding.actionSafety.setOnClickListener {
            startActivity(Intent(requireContext(), SafetyChecklistActivity::class.java))
        }
        binding.actionHistory.setOnClickListener {
            (activity as? MainActivity)?.goToRescues()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
