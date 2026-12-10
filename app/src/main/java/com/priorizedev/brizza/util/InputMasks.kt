package com.priorizedev.brizza.util

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

fun formatCnpjString(raw: String): String {
    val clean = raw.filter { it.isDigit() }.take(14)
    val sb = StringBuilder()
    for (i in clean.indices) {
        sb.append(clean[i])
        if ((i == 1 || i == 4) && i < clean.lastIndex) {
            sb.append(".")
        } else if (i == 7 && i < clean.lastIndex) {
            sb.append("/")
        } else if (i == 11 && i < clean.lastIndex) {
            sb.append("-")
        }
    }
    return sb.toString()
}

fun formatPhoneString(raw: String): String {
    val clean = raw.filter { it.isDigit() }.take(11)
    if (clean.isEmpty()) return ""
    val sb = StringBuilder()
    sb.append("(")
    for (i in clean.indices) {
        if (i == 2) {
            sb.append(") ")
        } else if (i == 7 && clean.length > 10) {
            sb.append("-")
        } else if (i == 6 && clean.length <= 10) {
            sb.append("-")
        }
        sb.append(clean[i])
    }
    return sb.toString()
}

class CnpjVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val trimmed = text.text.filter { it.isDigit() }.take(14)
        val out = formatCnpjString(trimmed)

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val safe = offset.coerceIn(0, trimmed.length)
                val mapped = when {
                    safe <= 2 -> safe
                    safe <= 5 -> safe + 1
                    safe <= 8 -> safe + 2
                    safe <= 12 -> safe + 3
                    else -> safe + 4
                }
                return mapped.coerceIn(0, out.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                val safe = offset.coerceIn(0, out.length)
                val mapped = when {
                    safe <= 2 -> safe
                    safe <= 6 -> safe - 1
                    safe <= 10 -> safe - 2
                    safe <= 15 -> safe - 3
                    else -> safe - 4
                }
                return mapped.coerceIn(0, trimmed.length)
            }
        }
        return TransformedText(AnnotatedString(out), offsetMapping)
    }
}

class PhoneVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val trimmed = text.text.filter { it.isDigit() }.take(11)
        val out = formatPhoneString(trimmed)
        val dashOriginalIndex = if (trimmed.length > 10) 7 else 6
        val dashTransformedIndex = dashOriginalIndex + 3

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                if (trimmed.isEmpty()) return 0
                val safe = offset.coerceIn(0, trimmed.length)
                val mapped = when {
                    safe <= 0 -> 0
                    safe <= 2 -> safe + 1
                    safe <= dashOriginalIndex -> safe + 3
                    else -> safe + 4
                }
                return mapped.coerceIn(0, out.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                if (trimmed.isEmpty()) return 0
                val safe = offset.coerceIn(0, out.length)
                val mapped = when {
                    safe <= 1 -> 0
                    safe <= 3 -> safe - 1
                    safe <= 5 -> 2
                    safe <= dashTransformedIndex -> safe - 3
                    else -> safe - 4
                }
                return mapped.coerceIn(0, trimmed.length)
            }
        }
        return TransformedText(AnnotatedString(out), offsetMapping)
    }
}
