package com.greedyworm.snakebattle

import android.content.Context
import android.os.Bundle
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import org.json.JSONObject

// Firebase Analytics for the game's events (godot-snake/game/analytics.gd). Firebase is set up only when the build
// has app/google-services.json; without it FirebaseApp never starts and every call here does nothing, so the game
// runs exactly as before. Analytics must never crash the game: every call is wrapped.
object Analytics {
    private var fa: FirebaseAnalytics? = null

    fun start(context: Context) {
        try {
            if (FirebaseApp.getApps(context).isEmpty()) return
            fa = FirebaseAnalytics.getInstance(context)
        } catch (e: Throwable) {
            Log.w("Analytics", "not started: $e")
        }
    }

    // params: a JSON object of numbers and strings, already cleaned by analytics.gd.
    fun log(name: String, params: String) {
        val a = fa ?: return
        try {
            val json = JSONObject(params)
            val b = Bundle()
            for (k in json.keys()) {
                when (val v = json.get(k)) {
                    is Int -> b.putLong(k, v.toLong())
                    is Long -> b.putLong(k, v)
                    is Double -> b.putDouble(k, v)
                    is Number -> b.putDouble(k, v.toDouble())
                    else -> b.putString(k, v.toString().take(100))
                }
            }
            a.logEvent(name.take(40), b)
        } catch (e: Throwable) {
            Log.w("Analytics", "event $name dropped: $e")
        }
    }
}
