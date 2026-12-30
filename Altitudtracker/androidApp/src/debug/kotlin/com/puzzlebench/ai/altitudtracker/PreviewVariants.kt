package com.puzzlebench.ai.altitudtracker

import android.content.res.Configuration.UI_MODE_NIGHT_NO
import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.ui.tooling.preview.Preview

private const val PHONE = "spec:width=411dp,height=891dp,dpi=420"
private const val LONG_PHONE = "spec:width=411dp,height=1500dp,dpi=420"
private const val SMALL_PHONE = "spec:width=320dp,height=568dp,dpi=240"
private const val DENSE_PHONE = "spec:width=360dp,height=800dp,dpi=640"
private const val LANDSCAPE = "spec:width=891dp,height=411dp,dpi=420"
private const val TABLET = "spec:width=800dp,height=1280dp,dpi=320"

/** The same screen in both themes, on a common phone. */
@Preview(name = "Light", group = "Theme", locale = "es", device = PHONE, uiMode = UI_MODE_NIGHT_NO)
@Preview(name = "Dark", group = "Theme", device = PHONE, uiMode = UI_MODE_NIGHT_YES)
annotation class ThemePreviews

/** Both themes, high enough to show the whole content without scrolling. */
@Preview(name = "Light, whole", group = "Theme", locale = "es", device = LONG_PHONE, uiMode = UI_MODE_NIGHT_NO)
@Preview(name = "Dark, whole", group = "Theme", device = LONG_PHONE, uiMode = UI_MODE_NIGHT_YES)
annotation class WholeContentPreviews

/** Both themes, and the sizes, densities and text sizes where a layout usually breaks. */
@ThemePreviews
@Preview(name = "Small, low density", group = "Size", locale = "es", device = SMALL_PHONE)
@Preview(name = "Narrow, high density", group = "Size", locale = "es", device = DENSE_PHONE, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Landscape", group = "Size", locale = "es", device = LANDSCAPE)
@Preview(name = "Tablet", group = "Size", locale = "es", device = TABLET, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Largest text", group = "Text", locale = "es", device = PHONE, fontScale = 2f)
@Preview(name = "Small with largest text", group = "Text", locale = "es", device = SMALL_PHONE, fontScale = 2f)
annotation class ScreenPreviews
