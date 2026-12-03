package com.example.fitnest.utils

import java.util.Locale

data class EmailValidationResult(
    val isValid: Boolean,
    val errorMessage: String? = null,
    val suggestedEmail: String? = null
)

object EmailValidator {

    private val strictEmailRegex = Regex(
        "^[A-Za-z0-9](?:[A-Za-z0-9._%+-]{0,62}[A-Za-z0-9])?@" +
            "(?:[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?\\.)+" +
            "[A-Za-z]{2,15}$"
    )

    private val commonDomainTypos = mapOf(
        "gamil.com" to "gmail.com",
        "gmial.com" to "gmail.com",
        "gmal.com" to "gmail.com",
        "gnail.com" to "gmail.com",
        "gmai.com" to "gmail.com",
        "gmaill.com" to "gmail.com",
        "gmail.co" to "gmail.com",
        "gmail.cm" to "gmail.com",
        "gmail.con" to "gmail.com",
        "gmail.om" to "gmail.com",
        "gmail.cpm" to "gmail.com",
        "gmail.xom" to "gmail.com",
        "yaho.com" to "yahoo.com",
        "yahooo.com" to "yahoo.com",
        "yhoo.com" to "yahoo.com",
        "yahoo.co" to "yahoo.com",
        "yahoo.cm" to "yahoo.com",
        "yahoo.con" to "yahoo.com",
        "outlok.com" to "outlook.com",
        "outloo.com" to "outlook.com",
        "outllok.com" to "outlook.com",
        "outlook.co" to "outlook.com",
        "outlook.con" to "outlook.com",
        "hotmal.com" to "hotmail.com",
        "hotmai.com" to "hotmail.com",
        "hotmial.com" to "hotmail.com",
        "hotmail.co" to "hotmail.com",
        "hotmail.con" to "hotmail.com",
        "icloud.co" to "icloud.com",
        "icloud.con" to "icloud.com",
        "iclod.com" to "icloud.com",
        "protonmail.con" to "protonmail.com",
        "proton.con" to "proton.me",
        "rediffmail.con" to "rediffmail.com"
    )

    private val invalidTldTypos = setOf("con", "cmo", "cpm", "xom", "vom", "comm", "om")

    fun validate(rawEmail: String): EmailValidationResult {
        val email = rawEmail.trim()
        if (email.isEmpty()) {
            return EmailValidationResult(false, "Email address is required")
        }
        if (email.length > 254) {
            return EmailValidationResult(false, "Email address is too long")
        }
        if (email.any { it.isWhitespace() }) {
            return EmailValidationResult(false, "Email address cannot contain spaces")
        }
        if (email.contains("..")) {
            return EmailValidationResult(false, "Email address cannot contain consecutive dots")
        }
        if (email.count { it == '@' } != 1) {
            return EmailValidationResult(false, "Enter a valid email address (e.g. name@gmail.com)")
        }

        val localPart = email.substringBefore("@")
        val domain = email.substringAfter("@").lowercase(Locale.US)

        if (localPart.length > 64) {
            return EmailValidationResult(false, "Email username part is too long")
        }
        if (domain.contains("--")) {
            return EmailValidationResult(false, "Email domain cannot contain consecutive hyphens")
        }
        if (!strictEmailRegex.matches(email)) {
            return EmailValidationResult(false, "Enter a valid email address (e.g. name@gmail.com)")
        }

        val suggestedDomain = commonDomainTypos[domain]
        if (suggestedDomain != null) {
            val suggested = "$localPart@$suggestedDomain"
            return EmailValidationResult(
                isValid = false,
                errorMessage = "Did you mean $suggested?",
                suggestedEmail = suggested
            )
        }

        val tld = domain.substringAfterLast(".")
        if (tld.length < 2 || tld.any { !it.isLetter() } || tld in invalidTldTypos) {
            return EmailValidationResult(false, "Email domain extension '.$tld' looks invalid")
        }

        return EmailValidationResult(true)
    }
}
