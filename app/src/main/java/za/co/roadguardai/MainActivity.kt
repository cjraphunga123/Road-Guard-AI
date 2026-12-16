package za.co.roadguardai

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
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
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(28), dp(24), dp(20))
            setBackgroundColor(Color.rgb(9, 22, 38))
        }
        fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
            TextView(this).apply {
                text = value
                setTextColor(color)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
                gravity = Gravity.CENTER
                setPadding(dp(8), dp(10), dp(8), dp(10))
                if (bold) setTypeface(typeface, Typeface.BOLD)
            }

        root.addView(label("ROADGUARD AI", 24f, Color.WHITE, true))
        root.addView(label("Vehicle awareness • GPS speed", 14f, Color.LTGRAY))
        speedView = label("-- km/h", 48f, Color.rgb(68, 220, 165), true)
        root.addView(speedView)
        detailView = label("Waiting for GPS location…", 15f, Color.WHITE)
        root.addView(detailView)
        statusView = label("Location sharing is OFF", 14f, Color.rgb(255, 210, 110))
        root.addView(statusView)
        root.addView(Button(this).apply {
            text = "Refresh GPS permission"
            setOnClickListener { requestLocationAccess() }
        })
        root.addView(label(
            "Live vehicle networking is not enabled. No location is uploaded.",
            13f, Color.LTGRAY
        ))
        root.addView(label(
            "Experimental assistance only. It cannot guarantee collision prevention or emergency response. Never handle the phone while driving.",
            12f, Color.LTGRAY
        ))
        setContentView(root)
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
        val accuracy = if (location.hasAccuracy()) {
            "${location.accuracy.roundToInt()} m"
        } else {
            "unknown"
        }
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
