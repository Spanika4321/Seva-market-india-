package com.foodrescueindia.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.foodrescueindia.app.R
import com.foodrescueindia.app.data.DataStore
import com.foodrescueindia.app.data.SessionManager
import com.foodrescueindia.app.databinding.ActivityDonationDetailBinding
import com.foodrescueindia.app.ui.common.formatDateTime
import com.foodrescueindia.app.ui.common.formatTime
import com.foodrescueindia.app.model.Donation
import com.foodrescueindia.app.model.DonationStatus
import com.foodrescueindia.app.model.Role
import com.foodrescueindia.app.ui.common.toast
import com.foodrescueindia.app.ui.common.hideKeyboard
import com.foodrescueindia.app.ui.common.timeLeftText
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/**
 * Food details + the complete rescue flow: claim (NGO), volunteer delivery
 * (Volunteer), pickup verification codes and impact tracking.
 */
class DonationDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDonationDetailBinding
    private var donationId: String = ""
    private val safetyChecks = BooleanArray(6)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDonationDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        donationId = intent.getStringExtra(EXTRA_DONATION_ID) ?: ""
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.btnCall.setOnClickListener {
            val phone = donation()?.contactPhone
            if (!phone.isNullOrEmpty()) {
                startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
            }
        }
        binding.btnAction.setOnClickListener { onActionClicked() }
        render()
    }

    private fun donation(): Donation? = DataStore.donation(donationId)

    private fun render() {
        val d = donation() ?: run { finish(); return }
        val user = SessionManager.get(this).get() ?: return

        binding.imageCategory.setImageResource(d.category.iconRes())
        binding.textCategoryName.text = getString(d.category.labelRes())
        binding.textFoodTitle.text = d.title
        binding.textDonorName.text = d.donorName
        binding.textQuantity.text = d.quantity
        binding.textFreshUntil.text = formatDateTime(d.freshUntil)
        binding.textAddress.text = d.address
        binding.textPickupWindow.text =
            getString(R.string.detail_pickup_window_value, formatTime(d.pickupBy))
        binding.textDescription.text = d.description.ifBlank {
            getString(R.string.donation_hint_description)
        }
        binding.textVegBadge.visibility = if (d.isVeg) View.VISIBLE else View.GONE

        val timeLeft = d.timeLeftText()
        binding.textTimeLeft.visibility = if (timeLeft.isEmpty()) View.GONE else View.VISIBLE
        binding.textTimeLeft.text = timeLeft

        // Status pill
        binding.textStatus.text = getString(d.status.labelRes())
        val (bgRes, colorRes) = when (d.status) {
            DonationStatus.AVAILABLE -> R.drawable.bg_chip_pale to R.color.pri_green_dark
            DonationStatus.CLAIMED -> R.drawable.bg_chip_amber to R.color.amber
            DonationStatus.PICKED_UP -> R.drawable.bg_chip_green to R.color.pri_green
            DonationStatus.DELIVERED -> R.drawable.bg_chip_green to R.color.success
            DonationStatus.EXPIRED, DonationStatus.CANCELLED ->
                R.drawable.bg_chip_danger to R.color.danger
        }
        binding.textStatus.setBackgroundResource(bgRes)
        binding.textStatus.setTextColor(ContextCompat.getColor(this, colorRes))

        // Claim / volunteer info
        if (d.claimedBy.isNotEmpty()) {
            binding.cardClaimInfo.visibility = View.VISIBLE
            binding.textClaimedBy.text =
                getString(R.string.detail_claimed_by) + " " + d.claimedBy
            binding.textVolunteer.text =
                if (d.volunteerBy.isNotEmpty()) {
                    getString(R.string.detail_volunteer) + ": " + d.volunteerBy
                } else {
                    getString(R.string.detail_waiting_volunteer)
                }
            binding.imageClaimVerified.visibility =
                if (DataStore.ngoNameVerified(d.claimedBy)) View.VISIBLE else View.GONE
        } else {
            binding.cardClaimInfo.visibility = View.GONE
        }

        // Verification code box (visible from claim onwards)
        val showCode = d.pickupCode.isNotEmpty() &&
            (d.status == DonationStatus.CLAIMED ||
                d.status == DonationStatus.PICKED_UP ||
                d.status == DonationStatus.DELIVERED)
        binding.codeBox.visibility = if (showCode) View.VISIBLE else View.GONE
        binding.textPickupCode.text = d.pickupCode

        buildSafetyList(d)

        // Action button
        updateActionButton(d, user)
    }

    private fun buildSafetyList(d: Donation) {
        val user = SessionManager.get(this).get() ?: return
        val items = listOf(
            R.string.safety_item_1,
            R.string.safety_item_2,
            R.string.safety_item_3,
            R.string.safety_item_4,
            R.string.safety_item_5,
            R.string.safety_item_6
        )
        val canToggle = user.role == Role.NGO && d.status == DonationStatus.AVAILABLE
        binding.safetyList.removeAllViews()
        val density = resources.displayMetrics.density
        items.forEachIndexed { index, textRes ->
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(0, (8 * density).toInt(), 0, (8 * density).toInt())
            if (canToggle) {
                row.isClickable = true
                row.isFocusable = true
                row.background = ContextCompat.getDrawable(this, R.drawable.ripple_soft)
                row.setOnClickListener { toggleSafety(index) }
            }

            val icon = ImageView(this)
            icon.layoutParams = LinearLayout.LayoutParams((20 * density).toInt(), (20 * density).toInt())
            icon.setImageResource(if (safetyChecks[index]) R.drawable.ic_check_circle else R.drawable.ic_check)
            icon.setColorFilter(
                ContextCompat.getColor(
                    this,
                    if (safetyChecks[index]) R.color.success else R.color.ink_faint
                )
            )

            val label = TextView(this)
            val labelParams = LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
            )
            labelParams.leftMargin = (12 * density).toInt()
            label.layoutParams = labelParams
            label.setText(textRes)
            label.textSize = 13f
            label.typeface = ResourcesCompat.getFont(this, R.font.inter_regular)
            label.setTextColor(ContextCompat.getColor(this, R.color.ink_muted))

            row.addView(icon)
            row.addView(label)
            binding.safetyList.addView(row)
        }
    }

    private fun toggleSafety(index: Int) {
        safetyChecks[index] = !safetyChecks[index]
        val d = donation() ?: return
        buildSafetyList(d)
        updateActionButton(d, SessionManager.get(this).get() ?: return)
    }

    private fun updateActionButton(d: Donation, user: com.foodrescueindia.app.model.User) {
        val btn = binding.btnAction
        val allChecked = safetyChecks.all { it }

        when {
            d.status == DonationStatus.AVAILABLE && user.role == Role.NGO -> {
                btn.visibility = View.VISIBLE
                btn.isEnabled = allChecked
                btn.alpha = if (allChecked) 1f else 0.5f
                btn.text = if (allChecked) {
                    getString(R.string.detail_btn_claim)
                } else {
                    getString(R.string.safety_confirm_all)
                }
            }
            d.status == DonationStatus.AVAILABLE && user.role == Role.DONOR &&
                d.donorName == user.name -> {
                btn.visibility = View.VISIBLE
                btn.isEnabled = true
                btn.alpha = 1f
                btn.text = getString(R.string.detail_btn_cancel)
                btn.backgroundTintList = android.content.res.ColorStateList.valueOf(
                    ContextCompat.getColor(this, R.color.tomato)
                )
            }
            d.status == DonationStatus.AVAILABLE && user.role == Role.VOLUNTEER -> {
                btn.visibility = View.VISIBLE
                btn.isEnabled = false
                btn.alpha = 0.5f
                btn.text = getString(R.string.detail_waiting_ngo)
            }
            d.status == DonationStatus.CLAIMED && user.role == Role.VOLUNTEER &&
                d.volunteerBy.isEmpty() -> {
                btn.visibility = View.VISIBLE
                btn.isEnabled = true
                btn.alpha = 1f
                btn.text = getString(R.string.detail_btn_volunteer)
            }
            d.status == DonationStatus.CLAIMED && user.role == Role.VOLUNTEER &&
                d.volunteerBy == user.name -> {
                btn.visibility = View.VISIBLE
                btn.isEnabled = true
                btn.alpha = 1f
                btn.text = getString(R.string.detail_btn_confirm_pickup)
            }
            d.status == DonationStatus.PICKED_UP && user.role == Role.VOLUNTEER &&
                d.volunteerBy == user.name -> {
                btn.visibility = View.VISIBLE
                btn.isEnabled = true
                btn.alpha = 1f
                btn.text = getString(R.string.detail_btn_confirm_delivery)
            }
            d.status == DonationStatus.CLAIMED && user.role == Role.NGO &&
                d.claimedBy == user.name -> {
                btn.visibility = View.VISIBLE
                btn.isEnabled = false
                btn.alpha = 0.5f
                btn.text = getString(R.string.detail_waiting_volunteer)
            }
            else -> btn.visibility = View.GONE
        }
    }

    private fun onActionClicked() {
        val d = donation() ?: return
        val user = SessionManager.get(this).get() ?: return

        when {
            d.status == DonationStatus.AVAILABLE && user.role == Role.NGO -> {
                val updated = DataStore.claimDonation(d.id, user.name)
                if (updated != null) {
                    toast(getString(R.string.detail_claim_success))
                }
                render()
            }
            d.status == DonationStatus.AVAILABLE && user.role == Role.DONOR -> {
                DataStore.updateDonation(d.copy(status = DonationStatus.CANCELLED))
                toast(getString(R.string.detail_cancelled))
                finish()
            }
            d.status == DonationStatus.CLAIMED && user.role == Role.VOLUNTEER &&
                d.volunteerBy.isEmpty() -> {
                DataStore.volunteerForPickup(d.id, user.name)
                toast(getString(R.string.detail_volunteer_success))
                render()
            }
            d.status == DonationStatus.CLAIMED && user.role == Role.VOLUNTEER &&
                d.volunteerBy == user.name -> {
                showPickupCodeDialog()
            }
            d.status == DonationStatus.PICKED_UP && user.role == Role.VOLUNTEER -> {
                DataStore.confirmDelivery(d.id)
                toast(getString(R.string.detail_delivery_success))
                render()
            }
        }
    }

    private fun showPickupCodeDialog() {
        val density = resources.displayMetrics.density
        val container = LinearLayout(this)
        container.orientation = LinearLayout.VERTICAL
        val padding = (20 * density).toInt()
        container.setPadding(padding, padding, padding, 0)

        val message = TextView(this)
        message.text = getString(R.string.detail_pickup_code_prompt)
        message.textSize = 14f
        message.setTextColor(ContextCompat.getColor(this, R.color.ink_muted))
        container.addView(message)

        val input = EditText(this)
        input.hint = "••••"
        input.inputType = android.text.InputType.TYPE_CLASS_NUMBER
        input.maxLines = 1
        val inputParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
        inputParams.topMargin = (12 * density).toInt()
        input.layoutParams = inputParams
        container.addView(input)

        MaterialAlertDialogBuilder(this)
            .setTitle(getString(R.string.detail_btn_confirm_pickup))
            .setView(container)
            .setPositiveButton(getString(R.string.detail_btn_confirm_pickup)) { _, _ ->
                hideKeyboard(input)
                val code = input.text.toString().trim()
                if (DataStore.confirmPickup(donationId, code)) {
                    toast(getString(R.string.detail_pickup_success))
                } else {
                    toast(getString(R.string.detail_wrong_code))
                }
                render()
            }
            .setNegativeButton(getString(R.string.action_close), null)
            .show()
    }

    companion object {
        private const val EXTRA_DONATION_ID = "donation_id"

        fun start(context: android.content.Context, donationId: String) {
            val intent = Intent(context, DonationDetailActivity::class.java)
            intent.putExtra(EXTRA_DONATION_ID, donationId)
            context.startActivity(intent)
        }
    }
}
