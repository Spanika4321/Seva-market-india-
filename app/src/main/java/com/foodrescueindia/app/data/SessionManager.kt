package com.foodrescueindia.app.data

import android.content.Context
import android.content.SharedPreferences
import com.foodrescueindia.app.model.Role
import com.foodrescueindia.app.model.User
import org.json.JSONObject

/** Keeps the signed-in Food Rescue India user on-device. */
class SessionManager private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("food_rescue_session", Context.MODE_PRIVATE)

    fun save(user: User) {
        val json = JSONObject()
            .put("name", user.name)
            .put("email", user.email)
            .put("phone", user.phone)
            .put("city", user.city)
            .put("role", user.role.name)
            .put("memberSince", user.memberSince)
            .put("verified", user.verified)
        prefs.edit().putString(KEY_SESSION, json.toString()).apply()
    }

    fun get(): User? {
        val raw = prefs.getString(KEY_SESSION, null) ?: return null
        return runCatching {
            val o = JSONObject(raw)
            User(
                name = o.getString("name"),
                email = o.getString("email"),
                phone = o.optString("phone", ""),
                city = o.optString("city", ""),
                role = runCatching { Role.valueOf(o.getString("role")) }.getOrDefault(Role.DONOR),
                memberSince = o.optLong("memberSince", System.currentTimeMillis()),
                verified = o.optBoolean("verified", false)
            )
        }.getOrNull()
    }

    fun clear() {
        prefs.edit().remove(KEY_SESSION).apply()
    }

    companion object {
        private const val KEY_SESSION = "session_user"

        @Volatile
        private var instance: SessionManager? = null

        fun get(context: Context): SessionManager =
            instance ?: synchronized(this) {
                instance ?: SessionManager(context.applicationContext).also { instance = it }
            }
    }
}
