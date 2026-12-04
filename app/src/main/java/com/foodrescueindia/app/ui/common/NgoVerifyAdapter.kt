package com.foodrescueindia.app.ui.common

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.foodrescueindia.app.R
import com.foodrescueindia.app.databinding.ItemNgoVerifyBinding
import com.foodrescueindia.app.model.NgoVerification
import com.foodrescueindia.app.model.NgoVerifyStatus

/**
 * Admin card for reviewing NGO verification requests.
 */
class NgoVerifyAdapter(
    private val onApprove: (NgoVerification) -> Unit,
    private val onReject: (NgoVerification) -> Unit
) : RecyclerView.Adapter<NgoVerifyAdapter.ViewHolder>() {

    private val items = mutableListOf<NgoVerification>()

    fun submitList(list: List<NgoVerification>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    class ViewHolder(val binding: ItemNgoVerifyBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemNgoVerifyBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val context: Context = holder.binding.root.context
        val ngo = items[position]
        with(holder.binding) {
            textNgoName.text = ngo.ngoName
            textNgoReg.text = context.getString(R.string.verify_field_reg_no) + ": " + ngo.regNo
            textNgoContact.text = context.getString(R.string.verify_field_contact_person) + ": " + ngo.contactPerson
            textNgoKitchen.text = context.getString(R.string.verify_field_kitchen) + ": " + ngo.kitchenAddress

            when (ngo.status) {
                NgoVerifyStatus.PENDING -> {
                    textVerifyStatus.text = context.getString(R.string.verify_pending)
                    textVerifyStatus.setBackgroundResource(R.drawable.bg_chip_amber)
                    textVerifyStatus.setTextColor(ContextCompat.getColor(context, R.color.amber))
                    actionRow.visibility = android.view.View.VISIBLE
                }
                NgoVerifyStatus.VERIFIED -> {
                    textVerifyStatus.text = context.getString(R.string.verify_badge_verified)
                    textVerifyStatus.setBackgroundResource(R.drawable.bg_chip_pale)
                    textVerifyStatus.setTextColor(ContextCompat.getColor(context, R.color.success))
                    actionRow.visibility = android.view.View.GONE
                }
                NgoVerifyStatus.REJECTED -> {
                    textVerifyStatus.text = context.getString(R.string.verify_btn_reject)
                    textVerifyStatus.setBackgroundResource(R.drawable.bg_chip_danger)
                    textVerifyStatus.setTextColor(ContextCompat.getColor(context, R.color.danger))
                    actionRow.visibility = android.view.View.GONE
                }
            }

            btnApprove.setOnClickListener { onApprove(ngo) }
            btnReject.setOnClickListener { onReject(ngo) }
        }
    }

    override fun getItemCount(): Int = items.size
}
