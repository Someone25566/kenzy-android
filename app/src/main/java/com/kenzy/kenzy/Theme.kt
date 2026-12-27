package com.kenzy.kenzy

import android.content.Context
import android.content.res.Configuration
import android.content.SharedPreferences

/** Colours for light and dark, so his dark mode keeps working on the native screens. */
object Theme {
    data class Pal(
        val bg: Int, val card: Int, val text: Int, val text2: Int, val muted: Int,
        val border: Int, val primary: Int, val primaryLight: Int, val accent: Int,
        val danger: Int, val success: Int, val isDark: Boolean
    )

    fun pal(ctx: Context): Pal {
        val night = (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
        return if (night) Pal(
            bg = 0xFF0D0D1A.toInt(), card = 0xFF1A1A2E.toInt(), text = 0xFFE8EAF6.toInt(),
            text2 = 0xFFA0A0C0.toInt(), muted = 0xFF6B6B8F.toInt(), border = 0xFF252540.toInt(),
            primary = 0xFF6B86FF.toInt(), primaryLight = 0xFF1E2248.toInt(), accent = 0xFFB15CFF.toInt(),
            danger = 0xFFFF6B6B.toInt(), success = 0xFF3DD68C.toInt(), isDark = true
        ) else Pal(
            bg = 0xFFF4F6FB.toInt(), card = 0xFFFFFFFF.toInt(), text = 0xFF1A1A2E.toInt(),
            text2 = 0xFF4A4A6A.toInt(), muted = 0xFF6B7280.toInt(), border = 0xFFE5E7EB.toInt(),
            primary = 0xFF4361EE.toInt(), primaryLight = 0xFFE8EDFF.toInt(), accent = 0xFF7209B7.toInt(),
            danger = 0xFFE74C3C.toInt(), success = 0xFF2ECC71.toInt(), isDark = false
        )
    }
}

/** App language, shared by every screen. */
object Lang {
    const val AR = "ar"
    const val EN = "en"
    const val ES = "es"
    const val FR = "fr"
    val ALL = listOf(AR, EN, ES, FR)
    val native = mapOf(AR to "العربية", EN to "English", ES to "Español", FR to "Français")

    private fun prefs(ctx: Context): SharedPreferences =
        ctx.getSharedPreferences("kenzy", Context.MODE_PRIVATE)

    fun get(ctx: Context): String {
        val saved = prefs(ctx).getString("app_lang", null)
        if (saved != null && saved in ALL) return saved
        return AR
    }

    fun set(ctx: Context, code: String) {
        prefs(ctx).edit().putString("app_lang", code).apply()
    }

    fun rtl(code: String) = code == AR

    fun t(ctx: Context, key: String): String {
        val code = get(ctx)
        return S[code]?.get(key) ?: S[AR]?.get(key) ?: key
    }

    fun t(code: String, key: String): String =
        S[code]?.get(key) ?: S[AR]?.get(key) ?: key

    private val S: Map<String, Map<String, String>> = mapOf(
        AR to mapOf(
            "offline" to "بدون إنترنت", "online" to "متصل", "try_again" to "حاول تاني",
            "agpeya" to "الأجبية", "bible" to "الكتاب المقدس", "site" to "الموقع",
            "ot" to "العهد القديم", "nt" to "العهد الجديد", "search" to "ابحث عن سفر…",
            "prev" to "السابق", "next" to "التالي", "choose_chapter" to "اختر الإصحاح",
            "no_net_title" to "مفيش إنترنت",
            "no_net_msg" to "الموقع محتاج نت. بس الأجبية والكتاب المقدس شغالين من غير نت.",
            "continue_offline" to "كمّل أوفلاين", "language" to "اللغة",
            "offline_hub_note" to "انت أوفلاين دلوقتي. الأجبية والكتاب المقدس محفوظين جوه التطبيق.",
            "chapters" to "إصحاح", "sections" to "قسم", "section" to "القسم",
            "of" to "من", "done" to "خلاص", "choose_book" to "اختر السفر",
            "site_needs_net" to "الموقع الكامل محتاج إنترنت",
            "not_bundled" to "الترجمة دي مش متضمنة في النسخة دي.",
            "highlight" to "تحديد الآية", "remove_highlight" to "شيل التحديد",
            "cancel" to "إلغاء", "verse" to "آية",
            "available_offline" to "متاح من غير نت", "hours" to "ساعة",
            "builtin" to "محفوظ جوه التطبيق",
            "agpeya_sub" to "نص كامل · من غير نت", "bible_sub" to "66 سفر · 4 لغات",
            "offline_hub_title" to "انت أوفلاين دلوقتي",
            "highlight_hint" to "اضغط مطوّل على آية عشان تحدّدها بلون"
        ),
        EN to mapOf(
            "offline" to "Offline", "online" to "Online", "try_again" to "Try again",
            "agpeya" to "Agpeya", "bible" to "Bible", "site" to "Site",
            "ot" to "Old Testament", "nt" to "New Testament", "search" to "Search a book…",
            "prev" to "Previous", "next" to "Next", "choose_chapter" to "Choose a chapter",
            "no_net_title" to "No internet",
            "no_net_msg" to "The site needs a connection. The Agpeya and the Bible work offline.",
            "continue_offline" to "Continue offline", "language" to "Language",
            "offline_hub_note" to "You are offline. The Agpeya and the Bible are built into the app.",
            "chapters" to "chapters", "sections" to "sections", "section" to "Section",
            "of" to "of", "done" to "Done", "choose_book" to "Choose a book",
            "site_needs_net" to "The full site needs a connection",
            "not_bundled" to "This translation is not bundled in this build.",
            "highlight" to "Highlight verse", "remove_highlight" to "Remove highlight",
            "cancel" to "Cancel", "verse" to "Verse",
            "available_offline" to "Available offline", "hours" to "hours",
            "builtin" to "Built into the app",
            "agpeya_sub" to "Full text · works offline", "bible_sub" to "66 books · 4 languages",
            "offline_hub_title" to "You are offline",
            "highlight_hint" to "Long-press a verse to highlight it"
        ),
        ES to mapOf(
            "offline" to "Sin conexión", "online" to "En línea", "try_again" to "Reintentar",
            "agpeya" to "Agpeya", "bible" to "Biblia", "site" to "Sitio",
            "ot" to "Antiguo Testamento", "nt" to "Nuevo Testamento", "search" to "Buscar un libro…",
            "prev" to "Anterior", "next" to "Siguiente", "choose_chapter" to "Elige un capítulo",
            "no_net_title" to "Sin internet",
            "no_net_msg" to "El sitio necesita conexión. La Agpeya y la Biblia funcionan sin conexión.",
            "continue_offline" to "Continuar sin conexión", "language" to "Idioma",
            "offline_hub_note" to "Estás sin conexión. La Agpeya y la Biblia están dentro de la app.",
            "chapters" to "capítulos", "sections" to "secciones", "section" to "Sección",
            "of" to "de", "done" to "Listo", "choose_book" to "Elige un libro",
            "site_needs_net" to "El sitio completo necesita conexión",
            "not_bundled" to "Esta traducción no está incluida en esta versión.",
            "highlight" to "Marcar versículo", "remove_highlight" to "Quitar marca",
            "cancel" to "Cancelar", "verse" to "Versículo",
            "available_offline" to "Disponible sin conexión", "hours" to "horas",
            "builtin" to "Dentro de la app",
            "agpeya_sub" to "Texto completo · sin conexión", "bible_sub" to "66 libros · 4 idiomas",
            "offline_hub_title" to "Estás sin conexión",
            "highlight_hint" to "Mantén pulsado un versículo para marcarlo"
        ),
        FR to mapOf(
            "offline" to "Hors ligne", "online" to "En ligne", "try_again" to "Réessayer",
            "agpeya" to "Agpeya", "bible" to "Bible", "site" to "Site",
            "ot" to "Ancien Testament", "nt" to "Nouveau Testament", "search" to "Rechercher un livre…",
            "prev" to "Précédent", "next" to "Suivant", "choose_chapter" to "Choisir un chapitre",
            "no_net_title" to "Pas d'internet",
            "no_net_msg" to "Le site a besoin d'une connexion. L'Agpeya et la Bible marchent hors ligne.",
            "continue_offline" to "Continuer hors ligne", "language" to "Langue",
            "offline_hub_note" to "Vous êtes hors ligne. L'Agpeya et la Bible sont dans l'application.",
            "chapters" to "chapitres", "sections" to "sections", "section" to "Section",
            "of" to "sur", "done" to "Terminé", "choose_book" to "Choisir un livre",
            "site_needs_net" to "Le site complet a besoin d'une connexion",
            "not_bundled" to "Cette traduction n'est pas incluse dans cette version.",
            "highlight" to "Surligner le verset", "remove_highlight" to "Retirer le surlignage",
            "cancel" to "Annuler", "verse" to "Verset",
            "available_offline" to "Disponible hors ligne", "hours" to "heures",
            "builtin" to "Intégré à l'app",
            "agpeya_sub" to "Texte complet · hors ligne", "bible_sub" to "66 livres · 4 langues",
            "offline_hub_title" to "Vous êtes hors ligne",
            "highlight_hint" to "Appuyez longuement sur un verset pour le surligner"
        )
    )
}
