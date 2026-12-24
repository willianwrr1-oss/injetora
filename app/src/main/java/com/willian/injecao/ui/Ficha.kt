package com.willian.injecao.ui

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.willian.injecao.data.Setup
import java.io.File

/** Gera a ficha de setup em PDF (A4) e abre o compartilhamento do Android. */
fun compartilharFicha(contexto: Context, s: Setup) {
    val doc = PdfDocument()
    val tinta = Paint(Paint.ANTI_ALIAS_FLAG)
    var numeroPagina = 1
    var pagina = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, numeroPagina).create())
    var y = 48f

    fun linha(texto: String, tamanho: Float = 10f, negrito: Boolean = false) {
        tinta.textSize = tamanho
        tinta.typeface = if (negrito) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        var resto = texto.replace('\n', ' ')
        do {
            if (y > 800f) {
                doc.finishPage(pagina)
                numeroPagina++
                pagina = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, numeroPagina).create())
                y = 48f
            }
            val cabe = tinta.breakText(resto, true, 515f, null).coerceAtLeast(1).coerceAtMost(resto.length)
            pagina.canvas.drawText(resto.substring(0, cabe), 40f, y, tinta)
            resto = resto.substring(cabe)
            y += tamanho + 6f
        } while (resto.isNotEmpty())
    }

    linha("Ficha de setup de injeção: ${s.nome}", 16f, true)
    linha("Material: ${s.material}")
    linha("Máquina: ${s.maquina.ifBlank { "-" }}   Molde: ${s.molde.ifBlank { "-" }}")
    linha("Data: ${dataHora(s.data)}   Situação: ${if (s.validado) "validado na máquina" else "em teste"}")
    var grupo = ""
    s.linhas.forEach { l ->
        if (l.grupo != grupo) {
            grupo = l.grupo
            y += 6f
            linha(grupo, 12f, true)
        }
        val ajuste = if (l.ajustado.isBlank()) "" else "   | usado na máquina: ${l.ajustado}"
        linha("${l.rotulo}: ${l.valor} (${l.origem})$ajuste")
    }
    if (s.observacoes.isNotBlank()) {
        y += 6f
        linha("Observações", 12f, true)
        linha(s.observacoes)
    }
    y += 12f
    linha("Valores de partida estimados por modelo simplificado. Validar na máquina.", 9f)
    doc.finishPage(pagina)

    val pasta = File(contexto.cacheDir, "fichas").apply { mkdirs() }
    pasta.listFiles()?.forEach { it.delete() }
    val arquivo = File(pasta, "ficha-setup-${s.id}.pdf")
    arquivo.outputStream().use { doc.writeTo(it) }
    doc.close()

    val uri = FileProvider.getUriForFile(contexto, "${contexto.packageName}.updates", arquivo)
    val envio = Intent(Intent.ACTION_SEND)
        .setType("application/pdf")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    contexto.startActivity(Intent.createChooser(envio, "Compartilhar ficha"))
}
