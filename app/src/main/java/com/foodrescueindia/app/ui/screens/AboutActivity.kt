package com.foodrescueindia.app.ui.screens

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.foodrescueindia.app.BuildConfig
import com.foodrescueindia.app.R
import com.foodrescueindia.app.databinding.ActivityAboutBinding

/**
 * About Food Rescue India: mission, how it works, values and contact.
 */
class AboutActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAboutBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAboutBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.textVersion.text = getString(R.string.about_version, BuildConfig.VERSION_NAME)
        binding.textHowItWorks.text = """
            ${getString(R.string.about_how_1)}

            ${getString(R.string.about_how_2)}

            ${getString(R.string.about_how_3)}

            ${getString(R.string.about_how_4)}
        """.trimIndent()
        binding.textValues.text = """
            ${getString(R.string.about_value_1)}

            ${getString(R.string.about_value_2)}

            ${getString(R.string.about_value_3)}

            ${getString(R.string.about_value_4)}
        """.trimIndent()
    }
}
