package com.dextral.toolkit

import android.app.Application
import android.content.Context
import com.dextral.toolkit.ads.AdsManager
import com.dextral.toolkit.billing.BillingManager
import com.dextral.toolkit.sensors.Capabilities

/** Small persisted settings. */
class Prefs(context: Context) {
    private val p = context.getSharedPreferences("toolkit", Context.MODE_PRIVATE)
    var trueNorth: Boolean
        get() = p.getBoolean("true_north", false)
        set(v) = p.edit().putBoolean("true_north", v).apply()
    var vibrateLevel: Boolean
        get() = p.getBoolean("vibrate_level", false)
        set(v) = p.edit().putBoolean("vibrate_level", v).apply()
    var rulerScale: Float
        get() = p.getFloat("ruler_scale", 1f)
        set(v) = p.edit().putFloat("ruler_scale", v).apply()
    var rulerInches: Boolean
        get() = p.getBoolean("ruler_inches", false)
        set(v) = p.edit().putBoolean("ruler_inches", v).apply()
    fun zero(key: String): Float = p.getFloat("zero_$key", 0f)
    fun setZero(key: String, v: Float) = p.edit().putFloat("zero_$key", v).apply()
}

/** Manual DI container: everything is created lazily, once. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val prefs: Prefs by lazy { Prefs(appContext) }
    val caps: Capabilities by lazy { Capabilities(appContext) }
    val billing: BillingManager by lazy { BillingManager(appContext) }
    val ads: AdsManager by lazy { AdsManager(appContext) { billing.adsRemoved.value } }
}

class ToolkitApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
