package com.sakina.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.sakina.app.notifications.PrayerScheduler
import com.sakina.app.ui.SakinaRoot
import com.sakina.app.ui.SakinaViewModel
import com.sakina.app.ui.theme.SakinaTheme

class MainActivity : ComponentActivity() {
    private val viewModel: SakinaViewModel by viewModels()

    private val requestNotifPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* regardless, alarms are scheduled; notifications show when allowed */ }

    private val requestLocationPermission = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_FINE_LOCATION] == true
        if (granted) viewModel.onLocationPermissionGranted()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestNotifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            SakinaTheme {
                SakinaRoot(
                    viewModel = viewModel,
                    onRequestLocation = {
                        requestLocationPermission.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                                Manifest.permission.ACCESS_FINE_LOCATION
                            )
                        )
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // FR-1.4: roll over to the new day when the app is reopened after midnight
        viewModel.refreshForToday()
        PrayerScheduler.scheduleNext(this)
    }
}
