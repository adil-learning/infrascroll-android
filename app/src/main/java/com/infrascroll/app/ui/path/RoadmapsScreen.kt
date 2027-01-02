package com.infrascroll.app.ui.path

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.infrascroll.app.algorithm.LearningRules
import com.infrascroll.app.model.LearningPath
import com.infrascroll.app.ui.InfraUiState
import com.infrascroll.app.ui.common.GradientBar
import com.infrascroll.app.ui.common.Pill
import com.infrascroll.app.ui.learn.PageBar
import com.infrascroll.app.ui.theme.topicStyle

/** All roadmaps. A tap makes one of them the plan on the home screen. */
@Composable
fun RoadmapsScreen(state: InfraUiState, onBack: () -> Unit, onChoose: (pathId: String) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        PageBar("Choose your roadmap", onBack)
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                "You can change it at any time. A lesson that you finished counts in every roadmap.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            state.paths.forEach { path ->
                RoadmapCard(
                    path = path,
                    completion = LearningRules.completion(path, state.completed),
                    chosen = path.id == state.path.id,
                    onClick = { onChoose(path.id) }
                )
            }
        }
    }
}

@Composable
private fun RoadmapCard(path: LearningPath, completion: Float, chosen: Boolean, onClick: () -> Unit) {
    val style = topicStyle(path.styleTopic)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(style.brush)
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.28f))))
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Icon(
            painterResource(style.icon),
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.14f),
            modifier = Modifier.size(150.dp).align(Alignment.TopEnd).offset(x = 34.dp, y = (-16).dp)
        )
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (chosen) Pill("YOUR ROADMAP", Color.White)
            Text(
                path.title,
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold
            )
            Text(path.duration, color = Color.White, style = MaterialTheme.typography.labelLarge)
            Text(path.audience, color = Color.White)
            Text(
                "${path.phases.size} phases  ·  ${path.weeks.size} steps  ·  " +
                    "${path.weeks.count { it.project != null }} projects",
                color = Color.White,
                style = MaterialTheme.typography.labelMedium
            )
            GradientBar(
                completion,
                SolidColor(Color.White),
                thickness = 5.dp,
                track = Color.White.copy(alpha = 0.25f)
            )
        }
    }
}
