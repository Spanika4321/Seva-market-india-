package com.foodrescueindia.app.ui.screens

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import com.foodrescueindia.app.R
import com.foodrescueindia.app.data.DataStore
import com.foodrescueindia.app.data.SessionManager
import com.foodrescueindia.app.databinding.ActivityRegisterBinding
import com.foodrescueindia.app.model.Role
import com.foodrescueindia.app.model.User
import com.foodrescueindia.app.ui.common.toast
import com.foodrescueindia.app.ui.common.hideKeyboard

/**
 * Registration with the four Food Rescue India roles:
 * Food Donor, NGO / Food Receiver, Volunteer and Admin.
 */
class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private var selectedRole: Role? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.roleDonor.setOnClickListener { selectRole(Role.DONOR) }
        binding.roleReceiver.setOnClickListener { selectRole(Role.NGO) }
        binding.roleVolunteer.setOnClickListener { selectRole(Role.VOLUNTEER) }
        binding.roleAdmin.setOnClickListener { selectRole(Role.ADMIN) }

        binding.btnRegister.setOnClickListener {
            hideKeyboard(binding.root)
            attemptRegister()
        }
        binding.textGoLogin.setOnClickListener { finish() }
    }

    private fun selectRole(role: Role) {
        selectedRole = role
        val selectedBg = R.drawable.bg_role_card_selected
        val normalBg = R.drawable.bg_role_card_normal
        binding.roleDonor.setBackgroundResource(if (role == Role.DONOR) selectedBg else normalBg)
        binding.roleReceiver.setBackgroundResource(if (role == Role.NGO) selectedBg else normalBg)
        binding.roleVolunteer.setBackgroundResource(if (role == Role.VOLUNTEER) selectedBg else normalBg)
        binding.roleAdmin.setBackgroundResource(if (role == Role.ADMIN) selectedBg else normalBg)
    }

    private fun attemptRegister() {
        val name = binding.inputName.text.toString().trim()
        val email = binding.inputEmail.text.toString().trim()
        val phone = binding.inputPhone.text.toString().trim()
        val city = binding.inputCity.text.toString().trim()
        val password = binding.inputPassword.text.toString()
        val confirm = binding.inputConfirm.text.toString()

        if (name.isEmpty()) {
            binding.inputName.error = getString(R.string.auth_error_name)
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.inputEmail.error = getString(R.string.auth_error_email)
            return
        }
        if (phone.length != 10) {
            binding.inputPhone.error = getString(R.string.auth_error_phone)
            return
        }
        if (city.isEmpty()) {
            binding.inputCity.error = getString(R.string.auth_error_city)
            return
        }
        if (password.length < 6) {
            binding.inputPassword.error = getString(R.string.auth_error_password)
            return
        }
        if (password != confirm) {
            binding.inputConfirm.error = getString(R.string.auth_error_confirm)
            return
        }
        val role = selectedRole ?: run {
            toast(getString(R.string.auth_error_role))
            return
        }

        val user = User(
            name = name, email = email, phone = phone, city = city, role = role
        )
        DataStore.registerUser(user)
        SessionManager.get(this).save(user)
        toast(getString(R.string.auth_success_register))
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
