package com.lucasrech.thebill.report

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/** Abre o app de e-mail com o PDF anexado. O envio é confirmado pelo usuário. */
object ReportEmail {
    fun file(context: Context, name: String): File {
        val folder = File(context.cacheDir, "reports").apply { mkdirs() }
        return File(folder, name)
    }

    /** Retorna false se não houver app para receber o arquivo. */
    fun send(context: Context, file: File, to: String, subject: String, body: String): Boolean {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.reports", file)
        val message = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_EMAIL, arrayOf(to))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri("", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        // O seletor restringe a apps de e-mail.
        val emailOnly = Intent(message).apply {
            selector = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
        }
        return try {
            context.startActivity(emailOnly)
            true
        } catch (_: ActivityNotFoundException) {
            try {
                context.startActivity(Intent.createChooser(message, "Enviar relatório"))
                true
            } catch (_: ActivityNotFoundException) {
                false
            }
        }
    }
}
