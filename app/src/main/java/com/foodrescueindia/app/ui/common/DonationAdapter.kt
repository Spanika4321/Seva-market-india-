package com.foodrescueindia.app.ui.common

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.foodrescueindia.app.R
import com.foodrescueindia.app.databinding.ItemDonationBinding
import com.foodrescueindia.app.model.Donation
import com.foodrescueindia.app.model.DonationStatus

/**
 * Rescue listing card used across the live feed, discovery and rescue lists.
 */
class DonationAdapter(
    private val onClick: (Donation) -> Unit
) : RecyclerView.Adapter<DonationAdapter.ViewHolder>() {

    private val items = mutableListOf<Donation>()

    fun submitList(list: List<Donation>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    class ViewHolder(val binding: ItemDonationBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemDonationBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val context = holder.binding.root.context
        val d = items[position]
        with(holder.binding) {
            imageCategory.setImageResource(d.category.iconRes())
            textFoodTitle.text = d.title
            textDonor.text = "${d.donorName} · ${d.areaLine()}"
            textDescription.text = d.description.ifBlank { d.quantity }
            textQuantity.text = d.quantity
            textArea.text = d.areaLine()

            val timeLeft = d.timeLeftText()
            if (timeLeft.isNotEmpty()) {
                textTimeLeft.visibility = View.VISIBLE
                textTimeLeft.text = timeLeft
            } else {
                textTimeLeft.visibility = View.GONE
            }

            textStatus.text = context.getString(d.status.labelRes())
            val (bgRes, colorRes) = when (d.status) {
                DonationStatus.AVAILABLE -> R.drawable.bg_chip_pale to R.color.pri_green_dark
                DonationStatus.CLAIMED -> R.drawable.bg_chip_amber to R.color.amber
                DonationStatus.PICKED_UP -> R.drawable.bg_chip_green to R.color.pri_green
                DonationStatus.DELIVERED -> R.drawable.bg_chip_green to R.color.success
                DonationStatus.EXPIRED, DonationStatus.CANCELLED ->
                    R.drawable.bg_chip_danger to R.color.danger
            }
            textStatus.setBackgroundResource(bgRes)
            textStatus.setTextColor(ContextCompat.getColor(context, colorRes))

            root.setOnClickListener { onClick(d) }
        }
    }

    override fun getItemCount(): Int = items.size
}
