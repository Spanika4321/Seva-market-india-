package com.foodrescueindia.app.ui.screens

import android.os.Bundle
import android.widget.CheckBox
import android.widget.LinearLayout
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.foodrescueindia.app.R
import com.foodrescueindia.app.databinding.ActivitySafetyChecklistBinding
import com.foodrescueindia.app.ui.common.toast

/**
 * Standalone food safety checklist — required reading for every rescue.
 */
class SafetyChecklistActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySafetyChecklistBinding
    private val checks = mutableListOf<CheckBox>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySafetyChecklistBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }

        val items = listOf(
            R.string.safety_item_1,
            R.string.safety_item_2,
            R.string.safety_item_3,
            R.string.safety_item_4,
            R.string.safety_item_5,
            R.string.safety_item_6
        )
        val density = resources.displayMetrics.density
        items.forEachIndexed { index, textRes ->
            val box = CheckBox(this)
            box.setText(textRes)
            box.textSize = 13.5f
            box.typeface = ResourcesCompat.getFont(this, R.font.inter_regular)
            box.setTextColor(ContextCompat.getColor(this, R.color.ink))
            box.setPadding(0, (10 * density).toInt(), 0, (10 * density).toInt())
            box.buttonTintList = android.content.res.ColorStateList.valueOf(
                ContextCompat.getColor(this, R.color.pri_green)
            )
            box.setOnCheckedChangeListener { _, _ -> refreshButton() }
            binding.checkList.addView(
                box,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
            checks.add(box)
        }

        refreshButton()
        binding.btnConfirmSafety.setOnClickListener {
            toast(getString(R.string.safety_confirmed_toast))
            finish()
        }
    }

    private fun refreshButton() {
        val allChecked = checks.all { it.isChecked }
        binding.btnConfirmSafety.isEnabled = allChecked
        binding.btnConfirmSafety.alpha = if (allChecked) 1f else 0.5f
    }
}
