package com.infrascroll.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.infrascroll.app.reminder.ReminderWorker
import com.infrascroll.app.ui.InfraViewModel
import com.infrascroll.app.ui.home.PreviewScreen
import com.infrascroll.app.ui.theme.InfraScrollTheme

class MainActivity : ComponentActivity() {

    private val viewModel: InfraViewModel by viewModels()

    // The reminder checks the permission itself, so the answer isn't needed here.
    private val askForNotifications =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ReminderWorker.schedule(this)
        if (savedInstanceState == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            askForNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent {
            InfraScrollTheme {
                val state by viewModel.state.collectAsState()
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    PreviewScreen(
                        state = state,
                        onAnswer = viewModel::submitAnswer,
                        onRestart = viewModel::refreshFeed,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}
