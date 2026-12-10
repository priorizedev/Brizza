package com.priorizedev.brizza.util

import java.text.Normalizer
import java.util.Locale

object BrandMenuResolver {
    val DEFAULT_MARCAS: List<String> = listOf(
        "Agratto", "Carrier", "Comfee", "Consul", "Daikin",
        "Elgin", "Electrolux", "Fujitsu", "Gree", "Hisense",
        "Hitachi", "Komeco", "Midea", "Philco",
        "Samsung", "Springer", "TCL", "York"
    )

    fun buildMarcasList(databaseMarcas: List<String>): List<String> {
        return (DEFAULT_MARCAS + databaseMarcas.map { it.trim() })
            .filter { it.isNotBlank() }
            .distinctBy { normalizeKey(it) }
            .sortedWith(String.CASE_INSENSITIVE_ORDER)
    }

    /**
     * Resolves an extracted brand name against the available brand menu items.
     * Returns the exact menu string preserving its original casing (e.g. "Midea"),
     * or "" if the brand is not present in the menu.
     */
    fun resolveFromMenu(extractedBrand: String?, availableBrands: List<String>): String {
        val candidate = extractedBrand?.trim().orEmpty()
        if (candidate.isBlank() || candidate.equals("Não identificada", ignoreCase = true)) {
            return ""
        }
        val candidateKey = normalizeKey(candidate)
        if (candidateKey.isBlank()) return ""

        return availableBrands.firstOrNull { normalizeKey(it) == candidateKey } ?: ""
    }

    private fun normalizeKey(value: String): String {
        val decomposed = Normalizer.normalize(value.trim(), Normalizer.Form.NFD)
        val withoutAccents = decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        return withoutAccents
            .replace(Regex("\\s+"), " ")
            .lowercase(Locale.ROOT)
    }
}
