package com.dynamicisland.app.core

import androidx.compose.runtime.Composable
import java.util.Locale

/** The app is English only. These helpers stay so call sites keep working. */
object Lang {
    val code = "en"
    val locale: Locale = Locale.ENGLISH
}

fun tr(english: String): String = english

/** Fills {0}, {1}… placeholders. */
fun trf(en: String, vararg args: Any?): String =
    args.foldIndexed(en) { i, s, a -> s.replace("{$i}", a.toString()) }

@Composable
fun LangScope(content: @Composable () -> Unit) = content()
