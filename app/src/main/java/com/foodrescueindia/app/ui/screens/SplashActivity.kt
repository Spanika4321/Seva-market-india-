package com.foodrescueindia.app.ui.screens

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.animation.AlphaAnimation
import android.view.animation.Animation
import android.view.animation.ScaleAnimation
import androidx.appcompat.app.AppCompatActivity
import com.foodrescueindia.app.R
import com.foodrescueindia.app.data.SessionManager
import com.foodrescueindia.app.databinding.ActivitySplashBinding
import com.foodrescueindia.app.ui.screens.MainActivity

/**
 * FOOD RESCUE INDIA splash — animated brand entry.
 * Routes to onboarding (first launch), home (signed in) or login.
 */
class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        animateBrand()

        Handler(Looper.getMainLooper()).postDelayed({
            val session = SessionManager.get(this).get()
            val prefs = getSharedPreferences("food_rescue_session", MODE_PRIVATE)
            val seenOnboarding = prefs.getBoolean("seen_onboarding", false)
            val next = when {
                !seenOnboarding -> OnboardingActivity::class.java
                session != null -> MainActivity::class.java
                else -> LoginActivity::class.java
            }
            startActivity(Intent(this, next))
            finish()
        }, 1600L)
    }

    private fun animateBrand() {
        val scale = ScaleAnimation(
            0.85f, 1.0f, 0.85f, 1.0f,
            ScaleAnimation.RELATIVE_TO_SELF, 0.5f,
            ScaleAnimation.RELATIVE_TO_SELF, 0.5f
        ).apply {
            duration = 700
            fillAfter = true
        }
        val fade = AlphaAnimation(0f, 1f).apply {
            duration = 700
            fillAfter = true
        }
        binding.imageSplashLogo.startAnimation(scale)
        binding.textSplashBrand.startAnimation(fade.apply {
            startOffset = 200
        })
        binding.textSplashTagline.startAnimation(AlphaAnimation(0f, 1f).apply {
            duration = 600
            startOffset = 450
        })
        binding.textSplashPowered.startAnimation(AlphaAnimation(0f, 1f).apply {
            duration = 600
            startOffset = 700
        })
        binding.textSplashLoading.startAnimation(AlphaAnimation(0f, 1f).apply {
            duration = 800
            startOffset = 800
            repeatMode = Animation.REVERSE
            repeatCount = Animation.INFINITE
        })
    }
}
