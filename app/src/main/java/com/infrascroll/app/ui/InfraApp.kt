package com.infrascroll.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.infrascroll.app.R
import com.infrascroll.app.ui.feed.FeedScreen
import com.infrascroll.app.ui.interview.InterviewScreen
import com.infrascroll.app.ui.progress.ProgressScreen

private enum class Tab(val label: String, @param:DrawableRes val icon: Int) {
    FEED("Feed", R.drawable.ic_feed),
    PROGRESS("Progress", R.drawable.ic_progress),
    INTERVIEW("Interview", R.drawable.ic_interview)
}

@Composable
fun InfraApp(viewModel: InfraViewModel) {
    val state by viewModel.state.collectAsState()
    var tab by rememberSaveable { mutableStateOf(Tab.FEED) }
    // Remembers each tab's scroll position while another tab is open.
    val tabStates = rememberSaveableStateHolder()

    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { item ->
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = { tab = item },
                        icon = { Icon(painterResource(item.icon), contentDescription = null) },
                        label = { Text(item.label) }
                    )
                }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (state.storageFailed) {
                Text(
                    "Your progress could not be saved or loaded.",
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.fillMaxWidth().padding(16.dp)
                )
            }
            if (state.isLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                return@Column
            }
            tabStates.SaveableStateProvider(tab) {
                when (tab) {
                    Tab.FEED -> FeedScreen(
                        state = state,
                        onSelectFilter = viewModel::selectFilter,
                        onAnswer = viewModel::submitAnswer,
                        onToggleBookmark = viewModel::toggleBookmark,
                        onRefresh = viewModel::refreshFeed
                    )
                    Tab.PROGRESS -> ProgressScreen(state)
                    Tab.INTERVIEW -> InterviewScreen(state.cards)
                }
            }
        }
    }
}
