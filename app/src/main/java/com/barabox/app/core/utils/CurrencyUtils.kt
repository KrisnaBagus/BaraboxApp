package com.barabox.app.core.utils

import java.text.NumberFormat
import java.util.Locale

object CurrencyUtils {
    private val indonesiaLocale = Locale.forLanguageTag("id-ID")

    fun formatRupiah(amount: Long): String {
        val formatter = NumberFormat.getNumberInstance(indonesiaLocale)
        return "Rp${formatter.format(amount)}"
    }

    fun formatRupiah(amount: Int): String = formatRupiah(amount.toLong())
}
