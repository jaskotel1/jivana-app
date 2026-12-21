package com.uniccomj.jivana.presentation.message

import android.content.Context
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

fun JiveMessageSelection.text(context: Context): String {
    val date = date ?: return context.getString(resourceId)
    val locale = context.resources.configuration.locales[0]
    val label = date.format(
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    )
    return context.getString(resourceId, label)
}
