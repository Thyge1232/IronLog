package com.example.mymenuapp.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.example.mymenuapp.ui.theme.DataFontFamily

private val NumberRun = Regex("[0-9][0-9.,]*")

/** DataFontFamily kun på taltegn; ord forbliver i UI-fonten (SL-03b). */
internal fun monoDigits(text: String): AnnotatedString = buildAnnotatedString {
    var last = 0
    for (m in NumberRun.findAll(text)) {
        append(text.substring(last, m.range.first))
        withStyle(SpanStyle(fontFamily = DataFontFamily, fontFeatureSettings = "tnum")) { append(m.value) }
        last = m.range.last + 1
    }
    append(text.substring(last))
}
