package com.jiating.caidan.domain

private val leadingNumber = Regex("""^\d+\s*[.、．]\s*""")

fun stepLines(steps: String): List<String> =
    steps.lines()
        .map { it.trim().replace(leadingNumber, "") }
        .filter { it.isNotEmpty() }
