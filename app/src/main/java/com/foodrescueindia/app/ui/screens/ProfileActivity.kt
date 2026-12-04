package com.foodrescueindia.app.ui.screens

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.foodrescueindia.app.R
import com.foodrescueindia.app.data.DataStore
import com.foodrescueindia.app.data.SessionManager
import com.foodrescueindia.app.databinding.ActivityProfileEditBinding
import com.foodrescueindia.app.model.User
import com.foodrescueindia.app.ui.common.toast

/**
 * Edit profile: name, mobile number and city.
 */
class ProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileEditBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileEditBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }

        val user = SessionManager.get(this).get()
        binding.inputName.setText(user?.name ?: "")
        binding.inputPhone.setText(user?.phone ?: "")
        binding.inputCity.setText(user?.city ?: "")

        binding.btnSave.setOnClickListener { save() }
    }

    private fun save() {
        val session = SessionManager.get(this)
        val user = session.get() ?: return
        val name = binding.inputName.text.toString().trim()
        val phone = binding.inputPhone.text.toString().trim()
        val city = binding.inputCity.text.toString().trim()

        if (name.isEmpty()) {
            binding.inputName.error = getString(R.string.auth_error_name)
            return
        }
        if (phone.isNotEmpty() && phone.length != 10) {
            binding.inputPhone.error = getString(R.string.auth_error_phone)
            return
        }
        if (city.isEmpty()) {
            binding.inputCity.error = getString(R.string.auth_error_city)
            return
        }

        val updated = User(
            name = name,
            email = user.email,
            phone = phone,
            city = city,
            role = user.role,
            memberSince = user.memberSince,
            verified = user.verified
        )
        DataStore.updateUser(updated)
        session.save(updated)
        toast(getString(R.string.profile_saved))
        finish()
    }
}
