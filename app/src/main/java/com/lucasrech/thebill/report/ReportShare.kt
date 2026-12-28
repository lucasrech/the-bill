package com.lucasrech.thebill.report

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

/** Entrega o PDF ao menu de compartilhar do Android. */
object ReportShare {
    fun file(context: Context, name: String): File {
        val folder = File(context.cacheDir, "reports").apply { mkdirs() }
        return File(folder, name)
    }

    /** Retorna false se não houver app para receber o arquivo. */
    fun send(context: Context, file: File, subject: String): Boolean {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.reports", file)
        val message = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri(file.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return try {
            context.startActivity(Intent.createChooser(message, "Enviar relatório"))
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}
