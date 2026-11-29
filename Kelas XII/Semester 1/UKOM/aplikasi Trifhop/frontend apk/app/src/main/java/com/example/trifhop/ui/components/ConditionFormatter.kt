package com.example.trifhop.ui.components

/** Label kondisi produk yang konsisten di seluruh layar. */
fun formatCondition(condition: String?): String {
    val raw = condition?.trim().orEmpty()
    if (raw.isBlank()) return "-"
    return when (raw.lowercase().replace('-', '_').replace(' ', '_')) {
        "new", "baru" -> "Baru"
        "like_new", "like_new_condition", "seperti_baru" -> "Seperti Baru"
        "good", "good_condition", "bekas_baik" -> "Bekas Baik"
        "very_good" -> "Sangat Baik"
        "fair", "bekas" -> "Bekas"
        else -> raw.replace('_', ' ').replace('-', ' ')
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    }
}
