package com.example.core

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

val LocalIsArabic = staticCompositionLocalOf { true }

@Composable
fun tr(ar: String, en: String): String = if (LocalIsArabic.current) ar else en

fun trSync(isArabic: Boolean, ar: String, en: String): String = if (isArabic) ar else en

@Immutable
enum class AppDestination(
    val route: String,
    val titleAr: String,
    val titleEn: String,
) {
    Home("home", "الرئيسية", "Home"),
    Chat("chat", "دردشة", "Chat"),
    Games("games", "ألعاب", "Games"),
    Stories("stories", "حكايات", "Stories"),
    CartoonStudio("cartoon_studio", "ستوديو الكرتون", "Cartoon Studio"),
    Radio("radio", "راديو مشمش", "Radio"),
    MyRoom("my_room", "أوضتي", "My Room"),
    Library("library", "المكتبة", "Library"),
    Settings("settings", "الإعدادات", "Settings"),
}
