package org.relay.mesh.sdk.internal.permissions

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.location.LocationManager
import android.net.wifi.WifiManager
import android.provider.Settings
import androidx.core.location.LocationManagerCompat

object RadioStateManager {

    fun isBluetoothEnabled(context: Context): Boolean {
        return try {
            val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            bm?.adapter?.isEnabled == true
        } catch (_: Exception) {
            false
        }
    }

    fun isWifiEnabled(context: Context): Boolean {
        return try {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            wm?.isWifiEnabled == true
        } catch (_: Exception) {
            false
        }
    }

    fun isLocationEnabled(context: Context): Boolean {
        return try {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            lm?.let { LocationManagerCompat.isLocationEnabled(it) } ?: false
        } catch (_: Exception) {
            false
        }
    }

    fun autoEnableRadios(context: Context): Boolean {
        var btEnabled = isBluetoothEnabled(context)
        if (!btEnabled) {
            try {
                val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
                val adapter = bm?.adapter ?: @Suppress("DEPRECATION") BluetoothAdapter.getDefaultAdapter()
                @Suppress("DEPRECATION")
                if (adapter != null && !adapter.isEnabled) {
                    adapter.enable()
                }
            } catch (e: Exception) {
                android.util.Log.w("RadioState", "Failed to auto-enable Bluetooth: ${e.message}")
            }
            btEnabled = isBluetoothEnabled(context)
        }

        var wifiEnabled = isWifiEnabled(context)
        if (!wifiEnabled) {
            try {
                val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                if (wm != null && !wm.isWifiEnabled) {
                    @Suppress("DEPRECATION")
                    wm.isWifiEnabled = true
                }
            } catch (e: Exception) {
                android.util.Log.w("RadioState", "Failed to auto-enable Wi-Fi: ${e.message}")
            }
            wifiEnabled = isWifiEnabled(context)
        }

        return btEnabled && wifiEnabled
    }

    fun areRadiosReady(context: Context): Boolean {
        return isBluetoothEnabled(context) && isWifiEnabled(context) && isLocationEnabled(context)
    }

    fun createBluetoothSettingsIntent(): Intent {
        return Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
    }

    fun createWifiSettingsIntent(): Intent {
        return Intent(Settings.ACTION_WIFI_SETTINGS)
    }

    fun createLocationSettingsIntent(): Intent {
        return Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
    }

    fun createAppSettingsIntent(context: Context): Intent {
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = android.net.Uri.fromParts("package", context.packageName, null)
        }
    }
}

