package com.infrascroll.app.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.infrascroll.app.model.CardType

val Background = Color(0xFF0B0D14)
val Surface = Color(0xFF161A26)
val SurfaceRaised = Color(0xFF222838)
val TextPrimary = Color(0xFFF2F4FA)
val TextSecondary = Color(0xFFB0B8CC)
val Brand = Color(0xFF9B8CFF)
val OnBrand = Color(0xFF14102E)
val Correct = Color(0xFF4ADE9A)
val Wrong = Color(0xFFFF7B86)

val CardType.accent: Color
    get() = when (this) {
        CardType.PRODUCTION_FIRE -> Color(0xFFFF7B6B)
        CardType.CONCEPT_PULSE -> Color(0xFF62B6FF)
        CardType.CODE_BUG_HUNT -> Color(0xFFFFC247)
        CardType.INTERVIEW_TRAP -> Color(0xFFC59BFF)
        CardType.QUICK_QUIZ -> Color(0xFF4FD8CB)
    }

val CodeBackground = Color(0xFF05070C)
val BrandBrush = Brush.linearGradient(listOf(Color(0xFF5B45D6), Color(0xFFA0368F)))
