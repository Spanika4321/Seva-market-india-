package com.foodrescueindia.app.ui.screens

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import com.foodrescueindia.app.R
import com.foodrescueindia.app.databinding.ActivityOnboardingBinding
import com.foodrescueindia.app.databinding.ItemOnboardingPageBinding

/**
 * Four-slide introduction to Food Rescue India.
 */
class OnboardingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOnboardingBinding
    private val dotViews = mutableListOf<View>()

    private val pages = listOf(
        Page(R.drawable.login_illustration, R.string.onboarding_1_title, R.string.onboarding_1_body),
        Page(R.drawable.onboarding_1, R.string.onboarding_2_title, R.string.onboarding_2_body),
        Page(R.drawable.onboarding_2, R.string.onboarding_3_title, R.string.onboarding_3_body),
        Page(R.drawable.onboarding_3, R.string.onboarding_4_title, R.string.onboarding_4_body)
    )

    private data class Page(val imageRes: Int, val titleRes: Int, val bodyRes: Int)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOnboardingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.viewPager.adapter = PagerAdapter()
        buildDots()
        updateDots(0)

        binding.viewPager.registerOnPageChangeCallback(object :
            androidx.viewpager2.widget.ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                updateDots(position)
                binding.btnNext.text =
                    if (position == pages.lastIndex) getString(R.string.onboarding_get_started)
                    else getString(R.string.onboarding_next)
            }
        })

        binding.btnSkip.setOnClickListener { finishOnboarding() }
        binding.btnNext.setOnClickListener {
            val current = binding.viewPager.currentItem
            if (current < pages.lastIndex) {
                binding.viewPager.currentItem = current + 1
            } else {
                finishOnboarding()
            }
        }
    }

    private fun buildDots() {
        binding.dotIndicator.removeAllViews()
        dotViews.clear()
        val density = resources.displayMetrics.density
        repeat(pages.size) {
            val dot = View(this)
            val size = (8 * density).toInt()
            val params = ViewGroup.MarginLayoutParams(size, size)
            params.marginEnd = (6 * density).toInt()
            binding.dotIndicator.addView(dot, params)
            dotViews.add(dot)
        }
    }

    private fun updateDots(position: Int) {
        dotViews.forEachIndexed { index, dot ->
            dot.setBackgroundResource(
                if (index == position) R.drawable.bg_dot_selected else R.drawable.bg_dot_normal
            )
        }
    }

    private fun finishOnboarding() {
        getSharedPreferences("food_rescue_session", MODE_PRIVATE)
            .edit().putBoolean("seen_onboarding", true).apply()
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }

    private inner class PagerAdapter : RecyclerView.Adapter<PageViewHolder>() {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PageViewHolder {
            val binding = ItemOnboardingPageBinding.inflate(
                LayoutInflater.from(parent.context), parent, false
            )
            return PageViewHolder(binding)
        }

        override fun onBindViewHolder(holder: PageViewHolder, position: Int) {
            val page = pages[position]
            with(holder.binding) {
                imageSlide.setImageResource(page.imageRes)
                textSlideTitle.setText(page.titleRes)
                textSlideBody.setText(page.bodyRes)
            }
        }

        override fun getItemCount(): Int = pages.size
    }

    private class PageViewHolder(val binding: ItemOnboardingPageBinding) :
        RecyclerView.ViewHolder(binding.root)
}
