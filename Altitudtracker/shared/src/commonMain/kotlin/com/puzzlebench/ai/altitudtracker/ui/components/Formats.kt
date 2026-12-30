package com.puzzlebench.ai.altitudtracker.ui.components

import altitudtracker.shared.generated.resources.*
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.roundToInt

internal fun Float.oneDecimal(): String {
    val tenths = (this * 10).roundToInt()
    return (if (tenths < 0) "-" else "") + "${abs(tenths) / 10}.${abs(tenths) % 10}"
}

@Composable
fun signedMetres(value: Int): String = (if (value > 0) "+" else "") + stringResource(Res.string.value_metres, value)
