package com.foodrescueindia.app.ui.screens

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.foodrescueindia.app.R
import com.foodrescueindia.app.data.SessionManager
import com.foodrescueindia.app.databinding.ActivityMainBinding
import com.foodrescueindia.app.model.Role
import com.foodrescueindia.app.model.User
import com.foodrescueindia.app.ui.screens.DiscoverFragment
import com.foodrescueindia.app.ui.screens.HomeFragment
import com.foodrescueindia.app.ui.screens.ImpactFragment
import com.foodrescueindia.app.ui.screens.ProfileFragment
import com.foodrescueindia.app.ui.screens.RescuesFragment

/**
 * Main shell: role-aware dashboard, discovery, rescues, impact and profile.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    var sessionUser: User? = null
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionUser = SessionManager.get(this).get() ?: User(
            name = "Friend", email = "", phone = "", city = "Chennai", role = Role.DONOR
        )

        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> { show(HomeFragment()); true }
                R.id.nav_discover -> { show(DiscoverFragment()); true }
                R.id.nav_rescues -> { show(RescuesFragment()); true }
                R.id.nav_impact -> { show(ImpactFragment()); true }
                R.id.nav_profile -> { show(ProfileFragment()); true }
                else -> false
            }
        }

        if (savedInstanceState == null) {
            binding.bottomNav.selectedItemId = R.id.nav_home
        }
    }

    private fun show(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }

    fun goToDiscover() {
        binding.bottomNav.selectedItemId = R.id.nav_discover
    }

    fun goToRescues() {
        binding.bottomNav.selectedItemId = R.id.nav_rescues
    }
}
