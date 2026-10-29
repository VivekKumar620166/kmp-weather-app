package com.vivek.kmpweather

actual fun currentEpochMillis(): Long = System.currentTimeMillis()

actual fun logDiagnostic(tag: String, message: String) {
    println("[$tag] $message")
}
