package com.danhkenyon.engine.core.logger

import java.time.LocalTime
import java.time.format.DateTimeFormatter

class Logger(private val minimumLevel: LogLevel = LogLevel.DEBUG) {
    private val formatter = DateTimeFormatter.ofPattern("HH:mm:ss.SSS")

    fun debug(message: String) = log(LogLevel.DEBUG, message)
    fun info(message: String) = log(LogLevel.INFO, message)
    fun warn(message: String) = log(LogLevel.WARN, message)
    fun error(message: String) = log(LogLevel.ERROR, message)
    fun error(message: String, throwable: Throwable) {
        log(LogLevel.ERROR, message)
        throwable.printStackTrace()
    }

    private fun log(level: LogLevel, message: String) {
        if (level.ordinal < minimumLevel.ordinal) return

        val timestamp = LocalTime.now().format(formatter)
        val output = "[$timestamp] [NEXUS] [$level] $message"

        if (level == LogLevel.ERROR) System.err.println(output)
        else println(output)
    }
}