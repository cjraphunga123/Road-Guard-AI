package za.co.roadguardai

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.graphics.Color
import android.graphics.Typeface
import android.util.TypedValue
import java.util.Locale
import kotlin.math.roundToInt

class MainActivity : Activity(), LocationListener {
    private lateinit var locationManager: LocationManager
    private lateinit var speedView: TextView
    private lateinit var detailView: TextView
    private lateinit var statusView: TextView
    private var activeProvider: String? = null
    private var permissionRequestInProgress = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        render()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()

    private fun render() {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(28))
            setBackgroundColor(Color.rgb(9, 22, 38))
        }
        fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
            TextView(this).apply {
                text = value
                setTextColor(color)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
                gravity = Gravity.CENTER
                setPadding(dp(8), dp(8), dp(8), dp(8))
                if (bold) setTypeface(typeface, Typeface.BOLD)
            }

        content.addView(label("ROADGUARD AI", 25f, Color.WHITE, true))
        content.addView(label("Vehicle awareness • milestone build", 14f, Color.LTGRAY))
        content.addView(label("LIVE GPS MONITOR", 13f, Color.rgb(68, 220, 165), true))
        speedView = label("-- km/h", 48f, Color.rgb(68, 220, 165), true)
        content.addView(speedView)
        detailView = label("Waiting for GPS location…", 14f, Color.WHITE)
        content.addView(detailView)
        statusView = label("Location sharing is OFF", 14f, Color.rgb(255, 210, 110))
        content.addView(statusView)
        content.addView(Button(this).apply {
            text = "Enable / refresh GPS"
            setOnClickListener { requestLocationAccess() }
        })
        content.addView(sectionHeading("ROADGUARD MILESTONES"))
        content.addView(moduleCard(
            "1. Driver account & secure login",
            "Registration, sign-in and protected sessions.",
            "BACKEND REQUIRED",
            false
        ))
        content.addView(moduleCard(
            "2. Vehicle registration & ownership",
            "Register a vehicle and verify that it belongs to the signed-in driver.",
            "BACKEND REQUIRED",
            false
        ))
        content.addView(moduleCard(
            "3. GPS speed & position",
            "Read device location, speed, accuracy and update time.",
            "DEVICE FEATURE",
            true
        ))
        content.addView(moduleCard(
            "4. Location-sharing consent",
            "Explicit opt-in, visible sharing state and server-side revocation.",
            "BACKEND REQUIRED",
            false
        ))
        content.addView(moduleCard(
            "5. Nearby vehicle awareness",
            "Discover opted-in vehicles nearby using fresh location data.",
            "BACKEND REQUIRED",
            false
        ))
        content.addView(moduleCard(
            "6. Road hazard reports",
            "Submit and view road hazards with location and expiry controls.",
            "BACKEND REQUIRED",
            false
        ))
        content.addView(moduleCard(
            "7. Emergency / SOS reporting",
            "Prepare an emergency report and share it with an enabled service.",
            "BACKEND & SAFETY REVIEW",
            false
        ))
        content.addView(moduleCard(
            "8. Privacy & security controls",
            "Account access, data minimisation, consent history and deletion.",
            "BACKEND REQUIRED",
            false
        ))
        content.addView(label(
            "This build does not upload location or connect to other vehicles. Backend-dependent modules are shown as milestones, not working live services.",
            12f, Color.rgb(255, 210, 110)
        ))
        content.addView(label(
            "Experimental assistance only. It cannot guarantee collision prevention or emergency response. Never handle the phone while driving.",
            12f, Color.LTGRAY
        ))
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(content)
            setBackgroundColor(Color.rgb(9, 22, 38))
        }
        setContentView(scroll)
    }

    private fun sectionHeading(title: String) = TextView(this).apply {
        text = title
        setTextColor(Color.WHITE)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        setTypeface(typeface, Typeface.BOLD)
        setPadding(0, dp(22), 0, dp(8))
    }

    private fun moduleCard(title: String, description: String, status: String, available: Boolean): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(10), dp(14), dp(10))
            setBackgroundColor(Color.rgb(20, 39, 59))
        }
        val heading = TextView(this).apply {
            text = title
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTypeface(typeface, Typeface.BOLD)
        }
        val detail = TextView(this).apply {
            text = description
            setTextColor(Color.LTGRAY)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setPadding(0, dp(4), 0, dp(4))
        }
        val state = TextView(this).apply {
            text = status
            setTextColor(if (available) Color.rgb(68, 220, 165) else Color.rgb(255, 210, 110))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setTypeface(typeface, Typeface.BOLD)
        }
        val action = Button(this).apply {
            text = if (available) "Open GPS monitor" else "View milestone"
            setOnClickListener {
                val message = if (available) {
                    "GPS monitoring is available on this device when location permission and phone Location are enabled. Location sharing remains OFF."
                } else {
                    "This module is included in the RoadGuard AI plan, but it is not active yet. It needs the secured live backend and verification before it can be used."
                }
                AlertDialog.Builder(this@MainActivity)
                    .setTitle(title)
                    .setMessage(message)
                    .setPositiveButton("OK", null)
                    .show()
                if (available) requestLocationAccess()
            }
        }
        card.addView(heading)
        card.addView(detail)
        card.addView(state)
        card.addView(action)
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(10) }
        card.layoutParams = params
        return card
    }

    private fun hasLocationPermission(): Boolean =
        checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    private fun requestLocationAccess() {
        if (hasLocationPermission()) {
            startGps()
        } else if (!permissionRequestInProgress) {
            permissionRequestInProgress = true
            requestPermissions(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ),
                LOCATION_PERMISSION_REQUEST
            )
        }
    }

    private fun startGps() {
        if (!hasLocationPermission()) {
            statusView.text = "Location permission is required."
            return
        }
        try {
            locationManager.removeUpdates(this)
            val provider = when {
                locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ->
                    LocationManager.GPS_PROVIDER
                locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ->
                    LocationManager.NETWORK_PROVIDER
                else -> null
            }
            if (provider == null) {
                activeProvider = null
                speedView.text = "-- km/h"
                detailView.text = "No location provider is enabled."
                statusView.text = "Turn on Location in your phone settings."
                return
            }
            activeProvider = provider
            locationManager.requestLocationUpdates(provider, 2000L, 3f, this)
            val lastKnown = locationManager.getLastKnownLocation(provider)
            if (lastKnown != null) onLocationChanged(lastKnown)
            statusView.text = if (provider == LocationManager.GPS_PROVIDER) {
                "GPS active • location sharing OFF"
            } else {
                "Network location active • location sharing OFF"
            }
        } catch (_: SecurityException) {
            statusView.text = "Location permission is required. Check app permissions."
        } catch (e: Exception) {
            statusView.text = "Location unavailable: ${e.localizedMessage ?: "try again"}"
        }
    }

    override fun onLocationChanged(location: Location) {
        speedView.text = if (location.hasSpeed()) {
            "${(location.speed * 3.6f).roundToInt()} km/h"
        } else {
            "-- km/h"
        }
        val accuracy = if (location.hasAccuracy()) "${location.accuracy.roundToInt()} m" else "unknown"
        val source = location.provider ?: activeProvider ?: "unknown"
        val time = java.text.SimpleDateFormat("HH:mm:ss", Locale.getDefault())
            .format(java.util.Date(location.time))
        detailView.text = String.format(
            Locale.US,
            "Source: %s\nAccuracy: %s\nLat: %.5f  Lon: %.5f\nUpdated: %s",
            source, accuracy, location.latitude, location.longitude, time
        )
    }

    override fun onProviderEnabled(provider: String) {
        statusView.text = "Location provider enabled. Waiting for a fresh reading…"
    }

    override fun onProviderDisabled(provider: String) {
        speedView.text = "-- km/h"
        statusView.text = "Location provider disabled. Turn on phone Location."
    }

    @Suppress("DEPRECATION")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == LOCATION_PERMISSION_REQUEST) {
            permissionRequestInProgress = false
            if (hasLocationPermission()) startGps()
            else {
                speedView.text = "-- km/h"
                detailView.text = "GPS readings are unavailable until permission is granted."
                statusView.text = "Location permission denied."
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::locationManager.isInitialized) requestLocationAccess()
    }

    override fun onPause() {
        super.onPause()
        if (::locationManager.isInitialized) locationManager.removeUpdates(this)
    }

    companion object {
        private const val LOCATION_PERMISSION_REQUEST = 410
    }
}
