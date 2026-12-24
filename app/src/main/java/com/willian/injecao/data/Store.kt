package com.willian.injecao.data

import android.content.Context
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class MaquinaSalva(
    val nome: String, val rosca: String, val pmax: String, val forca: String,
    val velMax: String = "", val capacidade: String = "", val plastificacao: String = ""
)

@Serializable
data class MoldeSalvo(
    val nome: String, val volume: String, val area: String, val espessura: String,
    val fluxo: String, val cavidades: String, val canais: String, val gate: String = ""
)

@Serializable
data class LinhaFicha(val grupo: String, val rotulo: String, val valor: String, val origem: String, val ajustado: String = "")

@Serializable
data class Setup(
    val id: Long, val nome: String, val data: Long, val material: String, val maquina: String, val molde: String,
    val validado: Boolean = false, val observacoes: String = "", val linhas: List<LinhaFicha> = emptyList()
)

@Serializable
data class Opcoes(
    val usarTipicos: Boolean = true,
    /** 0 só quando eu pedir, 1 ao abrir, 2 diária, 3 semanal. */
    val frequencia: Int = 0,
    val hora: Int = 8,
    val ultimaVerificacao: Long = 0L,
    val versaoIgnorada: Long = 0L
)

@Serializable
data class Dados(
    val maquinas: List<MaquinaSalva> = emptyList(),
    val moldes: List<MoldeSalvo> = emptyList(),
    val setups: List<Setup> = emptyList(),
    /** Fator de pressão por "material|máquina|molde". */
    val calibracoes: Map<String, Double> = emptyMap(),
    val formulario: Map<String, String> = emptyMap(),
    val opcoes: Opcoes = Opcoes()
)

/** Cadastros do usuário num único arquivo JSON. Sobrevive a atualizações do app. */
class Store(context: Context) {
    private val arquivo = File(context.filesDir, "dados_usuario.json")
    private val json = Json { ignoreUnknownKeys = true }

    fun ler(): Dados {
        if (!arquivo.exists()) return Dados()
        return try {
            json.decodeFromString<Dados>(arquivo.readText())
        } catch (e: Exception) {
            // guarda o arquivo ilegível em vez de sobrescrever
            arquivo.copyTo(File(arquivo.path + ".corrompido"), overwrite = true)
            Dados()
        }
    }

    fun gravar(d: Dados) {
        val tmp = File(arquivo.path + ".tmp")
        tmp.writeText(json.encodeToString(d))
        if (!tmp.renameTo(arquivo)) {
            arquivo.writeText(tmp.readText())
            tmp.delete()
        }
    }
}
