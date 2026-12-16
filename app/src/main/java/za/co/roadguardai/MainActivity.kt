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
import kotlin.math.roundToInt

class MainActivity : Activity(), LocationListener {
 private lateinit var locationManager: LocationManager
 private lateinit var speedView: TextView
 private lateinit var detailView: TextView
 private lateinit var statusView: TextView

 override fun onCreate(savedInstanceState: Bundle?) {
  super.onCreate(savedInstanceState)
  locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
  render()
  requestLocationAccess()
 }

 private fun render() {
  val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(28, 36, 28, 24); setBackgroundColor(Color.rgb(9, 22, 38)) }
  fun label(value: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
   text = value; setTextColor(color); setTextSize(TypedValue.COMPLEX_UNIT_SP, size); gravity = Gravity.CENTER; setPadding(8, 10, 8, 10)
   if (bold) setTypeface(typeface, Typeface.BOLD)
  }
  root.addView(label("ROADGUARD AI", 24f, Color.WHITE, true))
  root.addView(label("Vehicle awareness • GPS speed", 14f, Color.LTGRAY))
  speedView = label("-- km/h", 48f, Color.rgb(68, 220, 165), true); root.addView(speedView)
  detailView = label("Waiting for GPS location…", 15f, Color.WHITE); root.addView(detailView)
  statusView = label("Location sharing is OFF", 14f, Color.rgb(255, 210, 110)); root.addView(statusView)
  root.addView(Button(this).apply { text = "Refresh GPS permission"; setOnClickListener { requestLocationAccess() } })
  root.addView(label("Live vehicle networking is not enabled in this prototype. No location is uploaded.", 13f, Color.LTGRAY))
  root.addView(label("Drive safely. This app is experimental and cannot guarantee collision prevention or emergency response.", 12f, Color.LTGRAY))
  setContentView(root)
 }

 private fun hasLocationPermission(): Boolean =
  checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
  checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

 private fun requestLocationAccess() {
  if (hasLocationPermission()) startGps() else requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION), 410)
 }

 private fun startGps() {
  try {
   if (!hasLocationPermission()) return
   val provider = when {
    locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
    locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
    else -> null
   }
   if (provider == null) { statusView.text = "Turn on device location to receive readings."; return }
   locationManager.requestLocationUpdates(provider, 2000L, 3f, this)
   locationManager.getLastKnownLocation(provider)?.let { onLocationChanged(it) }
   statusView.text = "GPS active • location sharing OFF"
  } catch (e: SecurityException) { statusView.text = "Location permission is required." }
    catch (e: Exception) { statusView.text = "GPS unavailable: " + (e.localizedMessage ?: "try again") }
 }

 override fun onLocationChanged(location: Location) {
  val kmh = if (location.hasSpeed()) location.speed * 3.6f else 0f
  speedView.text = "${kmh.roundToInt()} km/h"
  val accuracy = if (location.hasAccuracy()) "${location.accuracy.roundToInt()} m" else "unknown"
  detailView.text = "GPS accuracy: $accuracy\nLat: %.5f  Lon: %.5f".format(location.latitude, location.longitude)
 }

 override fun onProviderEnabled(provider: String) { statusView.text = "GPS provider enabled." }
 override fun onProviderDisabled(provider: String) { statusView.text = "GPS provider disabled. Turn on device location." }
 @Suppress("DEPRECATION")
 override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) { }

 override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
  super.onRequestPermissionsResult(requestCode, permissions, grantResults)
  if (requestCode == 410 && grantResults.any { it == PackageManager.PERMISSION_GRANTED }) startGps()
  else statusView.text = "Location permission denied. Speed display is unavailable."
 }

 override fun onResume() {
  super.onResume()
  if (::locationManager.isInitialized && hasLocationPermission()) startGps()
 }
 override fun onPause() { super.onPause(); if (::locationManager.isInitialized) locationManager.removeUpdates(this) }
}