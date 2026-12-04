package com.foodrescueindia.app.ui.common

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.LinearLayout
import com.foodrescueindia.app.databinding.ViewStatCardBinding

/**
 * Compact stat tile used on the Food Rescue India dashboards and the
 * impact tracker: icon + value + label on a white rounded card.
 */
class StatCardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {

    private val binding: ViewStatCardBinding =
        ViewStatCardBinding.inflate(LayoutInflater.from(context), this, true)

    fun setStat(iconRes: Int, value: String, labelRes: Int) {
        binding.statIcon.setImageResource(iconRes)
        binding.statValue.text = value
        binding.statLabel.setText(labelRes)
    }
}
