package com.example.todoapp.data.local

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import org.json.JSONObject

object TokenManager {
    private const val PREFS_NAME = "auth_prefs"
    private const val TOKEN_KEY = "jwt_token"

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun saveToken(context: Context, token: String) {
        val sharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        sharedPreferences.edit().putString(TOKEN_KEY, token).apply()
    }

    fun getToken(context: Context): String? {
        return getPrefs(context).getString(TOKEN_KEY, null)
    }

    fun clearToken(context: Context) {
        getPrefs(context).edit().remove(TOKEN_KEY).apply()
    }

    // Decode JWT payload to get user information
    fun getUserIdFromToken(context: Context): Int? {
        val token = getToken(context) ?: return null

        return try {
            // JWT structure: header.payload.signature
            val parts = token.split(".")
            if (parts.size != 3) return null

            // Decode payload (base64)
            val payload = String(Base64.decode(parts[1], Base64.URL_SAFE))
            val jsonPayload = JSONObject(payload)

            // Extract user_id from payload
            jsonPayload.getInt("user_id")
        } catch (e: Exception) {
            null
        }
    }
}
