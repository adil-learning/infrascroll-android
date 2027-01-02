package com.infrascroll.app.ui.theme

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.infrascroll.app.R

/** The colours and icon of one topic. The dark pair is readable behind white text. */
data class TopicStyle(
    val start: Color,
    val end: Color,
    /** A lighter colour for text and lines on the dark background. */
    val accent: Color,
    @param:DrawableRes val icon: Int
) {
    val brush: Brush get() = Brush.linearGradient(listOf(start, end))
}

private val defaultStyle =
    TopicStyle(Color(0xFF5B45D6), Color(0xFF8A3FC4), Color(0xFFB5A8FF), R.drawable.ic_learn)

private val styles = mapOf(
    "azure" to TopicStyle(Color(0xFF0B5CC2), Color(0xFF0A7E9C), Color(0xFF6CBCFF), R.drawable.ic_topic_azure),
    "azuredevops" to TopicStyle(Color(0xFF1560BD), Color(0xFF4B3FC9), Color(0xFF86B8FF), R.drawable.ic_topic_azuredevops),
    "terraform" to TopicStyle(Color(0xFF5A3FD0), Color(0xFF8E3DB8), Color(0xFFBBA4FF), R.drawable.ic_topic_terraform),
    "docker" to TopicStyle(Color(0xFF1463B8), Color(0xFF3A48B8), Color(0xFF7FC4FF), R.drawable.ic_topic_docker),
    "kubernetes" to TopicStyle(Color(0xFF2F4FD0), Color(0xFF6B3CC8), Color(0xFF9DB2FF), R.drawable.ic_topic_kubernetes),
    "git" to TopicStyle(Color(0xFFC23A22), Color(0xFFB0305E), Color(0xFFFF9C85), R.drawable.ic_topic_git),
    "jenkins" to TopicStyle(Color(0xFFA83246), Color(0xFF6C3A9C), Color(0xFFFF9DB0), R.drawable.ic_topic_jenkins),
    "linux" to TopicStyle(Color(0xFF8A5A00), Color(0xFFA8431C), Color(0xFFFFC863), R.drawable.ic_topic_linux),
    "networking" to TopicStyle(Color(0xFF00737A), Color(0xFF1B5FA8), Color(0xFF5FE0DC), R.drawable.ic_topic_networking),
    "bash" to TopicStyle(Color(0xFF1C7A3E), Color(0xFF0F6F75), Color(0xFF7BE59A), R.drawable.ic_topic_bash),
    "observability" to TopicStyle(Color(0xFFA8481A), Color(0xFF9A2F6A), Color(0xFFFFB08A), R.drawable.ic_topic_observability),
    "sdlc" to TopicStyle(Color(0xFFA02C86), Color(0xFF5440C4), Color(0xFFFF9CE0), R.drawable.ic_topic_sdlc),
    "python" to TopicStyle(Color(0xFF2B5F9E), Color(0xFF6E6A00), Color(0xFFFFDE6B), R.drawable.ic_topic_python),
    "ansible" to TopicStyle(Color(0xFF9C2743), Color(0xFF3E3E8F), Color(0xFFFFA3B5), R.drawable.ic_topic_ansible),
    "aws" to TopicStyle(Color(0xFF9A5200), Color(0xFF374A6B), Color(0xFFFFBE6B), R.drawable.ic_topic_aws),
    "githubactions" to TopicStyle(Color(0xFF3B3F8F), Color(0xFF1C6B8A), Color(0xFFA9B8FF), R.drawable.ic_topic_githubactions),
    "devsecops" to TopicStyle(Color(0xFF0F6B52), Color(0xFF23528F), Color(0xFF6BE8BC), R.drawable.ic_topic_devsecops),
    "career" to TopicStyle(Color(0xFF7A2FA8), Color(0xFFB03058), Color(0xFFE7A6FF), R.drawable.ic_topic_career)
)

fun topicStyle(topicId: String): TopicStyle = styles[topicId] ?: defaultStyle
