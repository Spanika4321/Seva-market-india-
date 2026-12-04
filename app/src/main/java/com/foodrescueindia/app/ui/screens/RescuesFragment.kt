package com.foodrescueindia.app.ui.screens

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.foodrescueindia.app.R
import com.foodrescueindia.app.data.DataStore
import com.foodrescueindia.app.databinding.FragmentRescuesBinding
import com.foodrescueindia.app.model.DonationStatus
import com.foodrescueindia.app.ui.common.ActivityAdapter
import com.foodrescueindia.app.ui.common.todayEndMillis

/**
 * "My Rescues" — donation history and rescue progress for the signed-in
 * role, filterable by status.
 */
class RescuesFragment : Fragment() {

    private var _binding: FragmentRescuesBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: ActivityAdapter
    private var statusFilter: DonationStatus? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRescuesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        adapter = ActivityAdapter { d ->
            DonationDetailActivity.start(requireContext(), d.id)
        }
        binding.recyclerRescues.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerRescues.adapter = adapter
        buildStatusChips()
        render()
    }

    override fun onStart() {
        super.onStart()
        render()
    }

    private fun buildStatusChips() {
        binding.statusChipRow.removeAllViews()
        val entries = listOf<DonationStatus?>(
            null,
            DonationStatus.AVAILABLE,
            DonationStatus.CLAIMED,
            DonationStatus.PICKED_UP,
            DonationStatus.DELIVERED,
            DonationStatus.EXPIRED
        )
        entries.forEach { status ->
            val chip = TextView(requireContext())
            val density = resources.displayMetrics.density
            chip.setPadding((16 * density).toInt(), (9 * density).toInt(), (16 * density).toInt(), (9 * density).toInt())
            chip.textSize = 12.5f
            chip.typeface = androidx.core.content.res.ResourcesCompat.getFont(
                requireContext(), R.font.inter_semibold
            )
            chip.text =
                if (status == null) getString(R.string.discover_filter_all)
                else getString(status.labelRes())
            if ((status == null && statusFilter == null) || status == statusFilter) {
                chip.setBackgroundResource(R.drawable.bg_chip_green)
                chip.setTextColor(ContextCompat.getColor(requireContext(), R.color.on_pri))
            } else {
                chip.setBackgroundResource(R.drawable.bg_chip_pale)
                chip.setTextColor(ContextCompat.getColor(requireContext(), R.color.pri_green_dark))
            }
            chip.setOnClickListener {
                statusFilter = status
                buildStatusChips()
                render()
            }
            val params = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            params.marginEnd = (10 * density).toInt()
            binding.statusChipRow.addView(chip, params)
        }
    }

    private fun render() {
        val user = (activity as? MainActivity)?.sessionUser ?: return
        val all = DataStore.rescuesFor(user)
        val filtered = if (statusFilter == null) all else all.filter { it.status == statusFilter }
        adapter.submitList(filtered)
        binding.textEmpty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
