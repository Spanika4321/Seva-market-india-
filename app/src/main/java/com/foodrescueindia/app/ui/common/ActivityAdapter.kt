package com.foodrescueindia.app.ui.common

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.foodrescueindia.app.R
import com.foodrescueindia.app.databinding.ItemActivityRowBinding
import com.foodrescueindia.app.ui.common.formatDayMonth
import com.foodrescueindia.app.model.Donation
import com.foodrescueindia.app.model.DonationStatus

/**
 * Compact history row for the "My Rescues" screen.
 */
class ActivityAdapter(
    private val onClick: (Donation) -> Unit
) : RecyclerView.Adapter<ActivityAdapter.ViewHolder>() {

    private val items = mutableListOf<Donation>()

    fun submitList(list: List<Donation>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    class ViewHolder(val binding: ItemActivityRowBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemActivityRowBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val context = holder.binding.root.context
        val d = items[position]
        with(holder.binding) {
            imageCategory.setImageResource(d.category.iconRes())
            textTitle.text = d.title

            val subtitle = when {
                d.volunteerBy.isNotEmpty() ->
                    context.getString(R.string.detail_volunteer) + ": " + d.volunteerBy
                d.claimedBy.isNotEmpty() ->
                    context.getString(R.string.detail_claimed_by) + " " + d.claimedBy
                else -> "${d.donorName} · ${d.areaLine()}"
            }
            textSubtitle.text = subtitle

            textStatus.text = context.getString(d.status.labelRes())
            val colorRes = when (d.status) {
                DonationStatus.AVAILABLE -> R.color.pri_green
                DonationStatus.CLAIMED -> R.color.amber
                DonationStatus.PICKED_UP -> R.color.info
                DonationStatus.DELIVERED -> R.color.success
                DonationStatus.EXPIRED, DonationStatus.CANCELLED -> R.color.danger
            }
            textStatus.setTextColor(ContextCompat.getColor(context, colorRes))

            textDate.text = formatDayMonth(
                when (d.status) {
                    DonationStatus.DELIVERED -> d.deliveredAt
                    DonationStatus.PICKED_UP -> d.pickedUpAt
                    DonationStatus.CLAIMED -> d.claimedAt
                    else -> d.createdAt
                }
            )
            root.setOnClickListener { onClick(d) }
        }
    }

    override fun getItemCount(): Int = items.size
}
