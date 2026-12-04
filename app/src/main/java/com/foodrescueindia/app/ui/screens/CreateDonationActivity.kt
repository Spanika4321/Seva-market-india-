package com.foodrescueindia.app.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.view.View
import android.view.ViewGroup.LayoutParams
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.foodrescueindia.app.R
import com.foodrescueindia.app.data.DataStore
import com.foodrescueindia.app.data.SessionManager
import com.foodrescueindia.app.databinding.ActivityCreateDonationBinding
import com.foodrescueindia.app.ui.common.formatDateTime
import com.foodrescueindia.app.model.Donation
import com.foodrescueindia.app.model.FoodCategory
import com.foodrescueindia.app.ui.common.toast
import java.util.Calendar

/**
 * Post surplus food: category, quantity, freshness and pickup details.
 */
class CreateDonationActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCreateDonationBinding
    private var selectedCategory: FoodCategory = FoodCategory.COOKED
    private var freshUntil: Long = System.currentTimeMillis() + 6 * 60 * 60 * 1000
    private var pickupBy: Long = System.currentTimeMillis() + 5 * 60 * 60 * 1000

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCreateDonationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }

        val session = SessionManager.get(this).get()
        binding.inputCity.setText(session?.city ?: "")
        binding.inputContact.setText(session?.name ?: "")

        binding.inputFreshUntil.setText(formatDateTime(freshUntil))
        binding.inputPickupBy.setText(formatDateTime(pickupBy))

        buildCategoryChips()

        binding.inputFreshUntil.setOnClickListener { pickDateTime(isFreshUntil = true) }
        binding.inputPickupBy.setOnClickListener { pickDateTime(isFreshUntil = false) }

        binding.btnPost.setOnClickListener { postDonation() }
    }

    private fun buildCategoryChips() {
        binding.categoryRow.removeAllViews()
        val density = resources.displayMetrics.density
        FoodCategory.entries.forEach { category ->
            val chip = TextView(this)
            chip.text = getString(category.labelRes())
            chip.textSize = 12.5f
            chip.typeface = ResourcesCompat.getFont(this, R.font.inter_semibold)
            chip.setPadding((16 * density).toInt(), (9 * density).toInt(), (16 * density).toInt(), (9 * density).toInt())
            styleChip(chip, category == selectedCategory)
            chip.setOnClickListener {
                selectedCategory = category
                buildCategoryChips()
            }
            val params = LinearLayout.LayoutParams(
                LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT
            )
            params.marginEnd = (10 * density).toInt()
            binding.categoryRow.addView(chip, params)
        }
    }

    private fun styleChip(chip: TextView, selected: Boolean) {
        chip.setBackgroundResource(
            if (selected) R.drawable.bg_chip_green else R.drawable.bg_card_soft
        )
        chip.setTextColor(
            ContextCompat.getColor(
                this,
                if (selected) R.color.on_pri else R.color.ink_muted
            )
        )
    }

    private fun pickDateTime(isFreshUntil: Boolean) {
        val current = Calendar.getInstance().apply {
            timeInMillis = if (isFreshUntil) freshUntil else pickupBy
        }
        DatePickerDialog(
            this,
            { _, year, month, day ->
                TimePickerDialog(
                    this,
                    { _, hour, minute ->
                        val picked = Calendar.getInstance().apply {
                            set(year, month, day, hour, minute, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        if (isFreshUntil) {
                            freshUntil = picked.timeInMillis
                            binding.inputFreshUntil.setText(formatDateTime(freshUntil))
                        } else {
                            pickupBy = picked.timeInMillis
                            binding.inputPickupBy.setText(formatDateTime(pickupBy))
                        }
                    },
                    current.get(Calendar.HOUR_OF_DAY),
                    current.get(Calendar.MINUTE),
                    true
                ).show()
            },
            current.get(Calendar.YEAR),
            current.get(Calendar.MONTH),
            current.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun postDonation() {
        val title = binding.inputTitle.text.toString().trim()
        val quantity = binding.inputQuantity.text.toString().trim()
        val address = binding.inputAddress.text.toString().trim()
        val contact = binding.inputContact.text.toString().trim()

        if (title.isEmpty()) {
            binding.inputTitle.error = getString(R.string.donation_error_title)
            return
        }
        if (quantity.isEmpty()) {
            binding.inputQuantity.error = getString(R.string.donation_error_quantity)
            return
        }
        if (address.isEmpty()) {
            binding.inputAddress.error = getString(R.string.donation_error_address)
            return
        }
        if (contact.isEmpty()) {
            binding.inputContact.error = getString(R.string.donation_error_contact)
            return
        }

        val session = SessionManager.get(this).get()
        val meals = binding.inputMeals.text.toString().trim().toIntOrNull() ?: 10
        val city = binding.inputCity.text.toString().trim().ifBlank { "Chennai" }
        val area = binding.inputAddress.text.toString().trim().split(",").firstOrNull() ?: city

        val donation = Donation(
            id = DataStore.newId(),
            title = title,
            description = binding.inputDescription.text.toString().trim(),
            category = selectedCategory,
            quantity = quantity,
            meals = meals.coerceAtLeast(1),
            freshUntil = freshUntil,
            pickupBy = pickupBy,
            address = address,
            city = city,
            area = area,
            distanceKm = 1.0 + (System.currentTimeMillis() % 60) / 10.0,
            donorName = session?.name ?: "Food Donor",
            contactPhone = session?.phone ?: ""
        )
        DataStore.addDonation(donation)
        toast(getString(R.string.donation_success))
        finish()
    }
}
