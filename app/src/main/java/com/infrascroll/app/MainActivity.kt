package com.infrascroll.app

import android.Manifest
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.infrascroll.app.reminder.ReminderWorker
import com.infrascroll.app.ui.InfraApp
import com.infrascroll.app.ui.InfraViewModel
import com.infrascroll.app.ui.theme.InfraScrollTheme

class MainActivity : ComponentActivity() {

    private val viewModel: InfraViewModel by viewModels()

    // The reminder checks the permission itself, so the answer isn't needed here.
    private val askForNotifications =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        ReminderWorker.schedule(this)
        if (savedInstanceState == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            askForNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent {
            InfraScrollTheme { InfraApp(viewModel) }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshSummary()
    }
}
