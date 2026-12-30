package com.puzzlebench.ai.altitudtracker.ui.alert

import altitudtracker.shared.generated.resources.*
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.puzzlebench.ai.altitudtracker.data.SeaLevelAdvice
import com.puzzlebench.ai.altitudtracker.ui.components.BodyText
import com.puzzlebench.ai.altitudtracker.ui.components.SectionCard
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Only for a trip from sea level: the ESP32 decides when it applies. */
@Composable
fun TripAdvice(advice: SeaLevelAdvice) {
    val high = advice == SeaLevelAdvice.MODERATE_HIGH
    SectionCard(stringResource(Res.string.advice_expect_title)) {
        BodyText(stringResource(if (high) Res.string.advice_expect_high else Res.string.advice_expect_moderate))
    }
    SectionCard(stringResource(Res.string.advice_title)) {
        Tip(
            Res.string.advice_stages_title,
            if (high) Res.string.advice_stages_high else Res.string.advice_stages_moderate,
        )
        Tip(Res.string.advice_first_title, Res.string.advice_first)
        Tip(Res.string.advice_food_title, Res.string.advice_food)
        Tip(Res.string.advice_clothes_title, Res.string.advice_clothes)
        Tip(Res.string.advice_doctor_title, Res.string.advice_doctor)
    }
}

@Composable
private fun Tip(title: StringResource, text: StringResource) {
    Column {
        Text(stringResource(title), style = MaterialTheme.typography.labelLarge)
        BodyText(stringResource(text))
    }
}
