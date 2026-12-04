package com.foodrescueindia.app.ui.screens

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import androidx.appcompat.app.AppCompatActivity
import com.foodrescueindia.app.R
import com.foodrescueindia.app.data.DataStore
import com.foodrescueindia.app.data.SessionManager
import com.foodrescueindia.app.databinding.ActivityLoginBinding
import com.foodrescueindia.app.model.Role
import com.foodrescueindia.app.model.User
import com.foodrescueindia.app.ui.common.toast
import com.foodrescueindia.app.ui.common.hideKeyboard

/**
 * Sign-in screen. Demo mode: any valid email + 6-char password works.
 */
class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnLogin.setOnClickListener {
            hideKeyboard(binding.root)
            attemptLogin()
        }
        binding.textGoRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun attemptLogin() {
        val email = binding.inputEmail.text.toString().trim()
        val password = binding.inputPassword.text.toString()

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.inputEmail.error = getString(R.string.auth_error_email)
            return
        }
        if (password.length < 6) {
            binding.inputPassword.error = getString(R.string.auth_error_password)
            return
        }

        val session = SessionManager.get(this)
        val user = DataStore.findUser(email) ?: User(
            name = email.substringBefore("@").replace(Regex("[._-]"), " ")
                .replaceFirstChar { it.uppercase() },
            email = email,
            phone = "",
            city = "Chennai",
            role = Role.DONOR
        )
        session.save(user)
        toast(getString(R.string.auth_success_login))
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
