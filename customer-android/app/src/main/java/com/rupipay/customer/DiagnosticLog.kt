package com.rupipay.customer

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DiagnosticLog {
    @Volatile private var appContext: Context? = null

    fun init(context: Context) { appContext = context.applicationContext }

    @Synchronized fun record(message: String, error: Throwable? = null) {
        try {
            val ctx = appContext ?: return
            val file = File(ctx.filesDir, "rupi-diagnostics.txt")
            val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            val safe = message.replace(Regex("(access|refresh|token|password|message_body|message)=\\S+", RegexOption.IGNORE_CASE), "$1=[redacted]")
            val trace = error?.let { "\\n" + it.javaClass.simpleName + ": " + (it.message ?: "no message") } ?: ""
            file.appendText("[$stamp] $safe$trace\\n")
            if (file.length() > 48_000) {
                val tail = file.readText().takeLast(24_000)
                file.writeText(tail)
            }
        } catch (_: Exception) { }
    }

    fun read(context: Context): String {
        return try {
            val file = File(context.filesDir, "rupi-diagnostics.txt")
            if (file.exists()) file.readText().takeLast(16_000) else "No diagnostic events recorded yet."
        } catch (_: Exception) { "Could not read diagnostic log." }
    }
}