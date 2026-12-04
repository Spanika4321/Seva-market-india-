package com.foodrescueindia.app.ui.screens

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.foodrescueindia.app.R
import com.foodrescueindia.app.data.DataStore
import com.foodrescueindia.app.databinding.FragmentDiscoverBinding
import com.foodrescueindia.app.model.Donation
import com.foodrescueindia.app.ui.common.DonationAdapter

/**
 * Nearby surplus food discovery with search and quick filters.
 */
class DiscoverFragment : Fragment() {

    private var _binding: FragmentDiscoverBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: DonationAdapter

    private enum class Filter { ALL, VEG, TODAY, NEARBY }
    private var activeFilter = Filter.ALL

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDiscoverBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        adapter = DonationAdapter { d ->
            DonationDetailActivity.start(requireContext(), d.id)
        }
        binding.recyclerDiscover.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerDiscover.adapter = adapter

        buildFilterChips()

        binding.inputSearch.addTextChangedListener(object :
            android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                binding.btnClear.visibility =
                    if (s.isNullOrBlank()) View.GONE else View.VISIBLE
                applyFilters()
            }
        })
        binding.btnClear.setOnClickListener {
            binding.inputSearch.setText("")
        }

        applyFilters()
    }

    override fun onStart() {
        super.onStart()
        applyFilters()
    }

    private fun buildFilterChips() {
        binding.chipRow.removeAllViews()
        val filters = listOf(
            Filter.ALL to R.string.discover_filter_all,
            Filter.VEG to R.string.discover_filter_veg,
            Filter.TODAY to R.string.discover_filter_today,
            Filter.NEARBY to R.string.discover_filter_nearby
        )
        filters.forEach { (filter, labelRes) ->
            val chip = TextView(requireContext())
            chip.setText(labelRes)
            chip.setChipStyle(activeFilter == filter)
            chip.setPadding(
                dp(16), dp(9), dp(16), dp(9)
            )
            chip.textSize = 12.5f
            chip.typeface = null
            chip.setOnClickListener {
                activeFilter = filter
                buildFilterChips()
                applyFilters()
            }
            val params = LinearLayout.LayoutParams(
                LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT
            )
            params.marginEnd = dp(10)
            binding.chipRow.addView(chip, params)
        }
    }

    private fun TextView.setChipStyle(selected: Boolean) {
        setBackgroundResource(
            if (selected) R.drawable.bg_chip_green else R.drawable.bg_chip_pale
        )
        setTextColor(
            ContextCompat.getColor(
                requireContext(),
                if (selected) R.color.on_pri else R.color.pri_green_dark
            )
        )
        setFont()
    }

    private fun TextView.setFont() {
        typeface = androidx.core.content.res.ResourcesCompat.getFont(requireContext(), R.font.inter_semibold)
    }

    private fun applyFilters() {
        val query = binding.inputSearch.text.toString().trim()
        val todayEnd = com.foodrescueindia.app.ui.common.todayEndMillis()
        val all = DataStore.availableDonations().asSequence()
            .filter { d ->
                query.isEmpty() ||
                    d.title.contains(query, ignoreCase = true) ||
                    d.area.contains(query, ignoreCase = true) ||
                    d.city.contains(query, ignoreCase = true) ||
                    d.category.name.contains(query, ignoreCase = true)
            }
            .filter { d -> if (activeFilter == Filter.VEG) d.isVeg else true }
            .filter { d -> if (activeFilter == Filter.TODAY) d.freshUntil <= todayEnd else true }
            .toList()
            .let { list ->
                if (activeFilter == Filter.NEARBY) list.sortedBy { it.distanceKm } else list
            }
        adapter.submitList(all)
        binding.textEmpty.visibility = if (all.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
