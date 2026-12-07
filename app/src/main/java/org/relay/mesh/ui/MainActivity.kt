package org.relay.mesh.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import org.relay.mesh.ui.navigation.RelayNavHost
import org.relay.mesh.ui.theme.RelayTheme
import org.relay.mesh.ui.viewmodel.MainViewModel

import androidx.activity.result.contract.ActivityResultContracts
import org.relay.mesh.core.permissions.PermissionManager

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshHardwareState()
        viewModel.autoStartMeshIfReady()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Automatically prompt Location, Bluetooth, and Wi-Fi permissions on first interface
        if (!PermissionManager.isAllPermissionsGranted(this)) {
            permissionLauncher.launch(PermissionManager.getRequiredPermissions().toTypedArray())
        }

        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            android.util.Log.e("RelayCrash", "Uncaught exception in thread ${thread.name}: ${throwable.message}", throwable)
        }

        setContent {
            RelayTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val navController = rememberNavController()
                    RelayNavHost(
                        navController = navController,
                        viewModel = viewModel
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshHardwareState()
        viewModel.autoStartMeshIfReady()
    }
}
