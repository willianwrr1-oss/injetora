package com.willian.injecao.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar

data class Release(
    val versao: String, val codigo: Long, val data: String, val notas: String,
    val url: String, val tamanho: Long
)

object Updater {
    private const val API = "https://api.github.com/repos/willianwrr1-oss/injetora/releases/latest"
    const val PAGINA = "https://github.com/willianwrr1-oss/injetora/releases/latest"
    private const val NOME_APK = "PlasticProcessSimulator.apk"

    @Volatile var baixando = false
        private set

    fun codigoInstalado(c: Context): Long {
        val info = c.packageManager.getPackageInfo(c.packageName, 0)
        return if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else @Suppress("DEPRECATION") info.versionCode.toLong()
    }

    fun versaoInstalada(c: Context): String = c.packageManager.getPackageInfo(c.packageName, 0).versionName ?: "?"

    /** Tag no formato v<versionName>-<versionCode>. */
    fun codigoDaTag(tag: String): Long? = tag.substringAfterLast('-', "").toLongOrNull()

    private fun abrir(endereco: String): HttpURLConnection {
        var url = URL(endereco)
        repeat(6) {
            if (url.protocol != "https") throw IOException("endereço sem https")
            val con = url.openConnection() as HttpURLConnection
            con.instanceFollowRedirects = false
            con.connectTimeout = 15000
            con.readTimeout = 30000
            con.setRequestProperty("User-Agent", "PlasticProcessSimulator")
            val codigo = con.responseCode
            if (codigo in 300..399) {
                val destino = con.getHeaderField("Location") ?: throw IOException("redirecionamento sem destino")
                con.disconnect()
                url = URL(url, destino)
            } else if (codigo == 200) {
                return con
            } else {
                con.disconnect()
                throw IOException(
                    when (codigo) {
                        404 -> "nenhuma Release publicada (404)"
                        403, 429 -> "o GitHub limitou as consultas ($codigo). Tente mais tarde"
                        else -> "o servidor respondeu $codigo"
                    }
                )
            }
        }
        throw IOException("redirecionamentos demais")
    }

    suspend fun consultar(): Release = withContext(Dispatchers.IO) {
        val con = abrir(API)
        val j = try {
            JSONObject(con.inputStream.bufferedReader().use { it.readText() })
        } finally {
            con.disconnect()
        }
        val tag = j.getString("tag_name")
        val codigo = codigoDaTag(tag) ?: throw IOException("tag inesperada: $tag")
        val assets = j.getJSONArray("assets")
        for (i in 0 until assets.length()) {
            val a = assets.getJSONObject(i)
            if (a.getString("name").endsWith(".apk")) {
                return@withContext Release(
                    versao = tag.removePrefix("v").substringBeforeLast('-'),
                    codigo = codigo,
                    data = j.optString("published_at").take(10),
                    notas = j.optString("body"),
                    url = a.getString("browser_download_url"),
                    tamanho = a.getLong("size")
                )
            }
        }
        throw IOException("a Release não tem APK anexado")
    }

    /** Diz se a busca automática está vencida. */
    fun vencida(frequencia: Int, hora: Int, ultima: Long, agora: Long = System.currentTimeMillis()): Boolean {
        if (frequencia == 1) return true
        if (frequencia != 2 && frequencia != 3) return false
        val marco = Calendar.getInstance().apply {
            timeInMillis = agora
            set(Calendar.HOUR_OF_DAY, hora); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            if (timeInMillis > agora) add(Calendar.DAY_OF_MONTH, -1)
        }
        if (frequencia == 3) marco.add(Calendar.DAY_OF_MONTH, -6)
        return ultima < marco.timeInMillis
    }

    private fun pasta(c: Context) = File(c.cacheDir, "update")

    fun limpar(c: Context) {
        if (!baixando) pasta(c).listFiles()?.forEach { it.delete() }
    }

    fun podeInstalar(c: Context) = c.packageManager.canRequestPackageInstalls()

    fun abrirPermissao(c: Context) {
        c.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${c.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    suspend fun baixarEInstalar(c: Context, r: Release, progresso: (Float) -> Unit) {
        if (baixando) return
        limpar(c)
        baixando = true
        try {
            val arquivo = withContext(Dispatchers.IO) {
                pasta(c).mkdirs()
                val destino = File(pasta(c), NOME_APK)
                val con = abrir(r.url)
                try {
                    con.inputStream.use { entrada ->
                        destino.outputStream().use { saida ->
                            val buffer = ByteArray(64 * 1024)
                            var total = 0L
                            while (true) {
                                val lido = entrada.read(buffer)
                                if (lido < 0) break
                                saida.write(buffer, 0, lido)
                                total += lido
                                if (r.tamanho > 0) progresso((total.toFloat() / r.tamanho).coerceIn(0f, 1f))
                            }
                        }
                    }
                } finally {
                    con.disconnect()
                }
                if (destino.length() < 500_000 || (r.tamanho > 0 && destino.length() != r.tamanho))
                    throw IOException("download incompleto (${destino.length()} bytes)")
                val pacote = c.packageManager.getPackageArchiveInfo(destino.path, 0)?.packageName
                if (pacote != c.packageName) throw IOException("o arquivo baixado não é deste app")
                destino
            }
            val uri = FileProvider.getUriForFile(c, "${c.packageName}.updates", arquivo)
            c.startActivity(
                Intent(Intent.ACTION_VIEW)
                    .setDataAndType(uri, "application/vnd.android.package-archive")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } finally {
            baixando = false
        }
    }
}
