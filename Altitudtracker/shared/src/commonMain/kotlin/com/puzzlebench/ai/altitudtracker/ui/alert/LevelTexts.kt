package com.puzzlebench.ai.altitudtracker.ui.alert

import altitudtracker.shared.generated.resources.*
import androidx.compose.runtime.Composable
import com.puzzlebench.ai.altitudtracker.data.AlertLevel
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

class LevelTexts(
    val icon: DrawableResource,
    val name: StringResource,
    val headline: StringResource,
    val message: StringResource,
)

fun levelTexts(level: AlertLevel?): LevelTexts = when (level) {
    AlertLevel.OK ->
        LevelTexts(
            Res.drawable.ic_check_circle,
            Res.string.level_1_title,
            Res.string.level_1_headline,
            Res.string.level_1_message,
        )

    AlertLevel.INFO ->
        LevelTexts(
            Res.drawable.ic_info,
            Res.string.level_2_title,
            Res.string.level_2_headline,
            Res.string.level_2_message,
        )

    AlertLevel.CAUTION ->
        LevelTexts(
            Res.drawable.ic_warning,
            Res.string.level_3_title,
            Res.string.level_3_headline,
            Res.string.level_3_message,
        )

    AlertLevel.HIGH_RISK ->
        LevelTexts(
            Res.drawable.ic_error,
            Res.string.level_4_title,
            Res.string.level_4_headline,
            Res.string.level_4_message,
        )

    AlertLevel.CRITICAL ->
        LevelTexts(
            Res.drawable.ic_report,
            Res.string.level_5_title,
            Res.string.level_5_headline,
            Res.string.level_5_message,
        )

    null -> LevelTexts(
        Res.drawable.ic_help,
        Res.string.level_unknown_title,
        Res.string.level_unknown_headline,
        Res.string.level_unknown_message,
    )
}

@Composable
fun levelLabel(level: AlertLevel?): String {
    val name = stringResource(levelTexts(level).name)
    return if (level == null) name else stringResource(Res.string.level_label, level.code, name)
}
