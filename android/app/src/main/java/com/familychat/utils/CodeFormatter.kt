package com.familychat.utils

object CodeFormatter {
    fun digitsOnly(input: String): String = input.filter { it.isDigit() }.take(6)

    fun formatDisplay(digits: String): String {
        val d = digits.padEnd(6, '0').take(6)
        return "${d.take(2)}-${d.drop(2).take(2)}-${d.takeLast(2)}"
    }

    fun deepLink(code: String): String = "familychat://call/${digitsOnly(code)}"
}
