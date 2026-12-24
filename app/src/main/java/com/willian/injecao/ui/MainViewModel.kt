package com.willian.injecao.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.willian.injecao.data.AppDatabase
import com.willian.injecao.data.Dados
import com.willian.injecao.data.LinhaFicha
import com.willian.injecao.data.MaquinaSalva
import com.willian.injecao.data.MaterialEntity
import com.willian.injecao.data.MaterialImporter
import com.willian.injecao.data.MoldeSalvo
import com.willian.injecao.data.Opcoes
import com.willian.injecao.data.Setup
import com.willian.injecao.data.Store
import com.willian.injecao.data.toEngine
import com.willian.injecao.engine.Calibracao
import com.willian.injecao.engine.Curva
import com.willian.injecao.engine.Estimativa
import com.willian.injecao.engine.Maquina
import com.willian.injecao.engine.Material
import com.willian.injecao.engine.Origem
import com.willian.injecao.engine.Peca
import com.willian.injecao.engine.ProcessEstimator
import com.willian.injecao.engine.Resultado
import com.willian.injecao.engine.Simulacao
import com.willian.injecao.update.Release
import com.willian.injecao.update.Updater
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class Tela { INICIO, MATERIAIS, CALCULAR, MAIS, SIMULACAO, SETUP, CADASTROS, NOVO_MATERIAL, DEFEITOS, CAVIDADE, OPCOES, UPDATE }

/** Aceita vírgula ou ponto como separador decimal. */
fun numero(texto: String?): Double? =
    texto?.trim()?.replace(',', '.')?.toDoubleOrNull()?.takeIf { !it.isNaN() && !it.isInfinite() }

fun Origem.nome() = when (this) {
    Origem.BANCO -> "BANCO"
    Origem.CALCULADO -> "CALCULADO"
    Origem.HEURISTICA -> "HEURÍSTICA"
    Origem.TIPICO -> "TÍPICO"
    Origem.FALTANTE -> "FALTANTE"
}

fun formatar(e: Estimativa): String = e.valor?.let { "%.1f %s".format(it, e.unidade).trim() } ?: "—"

data class Grupo(val nome: String, val linhas: List<Pair<String, Estimativa>>)

fun agrupar(r: Resultado) = listOf(
    Grupo("Temperaturas", listOf("Fundido" to r.temperaturaFundido, "Molde" to r.temperaturaMolde,
        "Zona traseira" to r.zonaTraseira, "Zona média" to r.zonaMedia, "Zona frontal" to r.zonaFrontal, "Bico" to r.bico)),
    Grupo("Injeção e recalque", listOf("Tempo de enchimento" to r.tempoEnchimentoS, "Velocidade de injeção" to r.velocidadeInjecaoMmS,
        "Pressão de enchimento" to r.pressaoEnchimentoBar, "Comutação V/P" to r.posicaoComutacaoMm,
        "Pressão de recalque" to r.pressaoRecalqueBar, "Tempo de recalque" to r.tempoRecalqueS, "Força de fechamento" to r.forcaFechamentoKn)),
    Grupo("Dosagem", listOf("Volume da dose" to r.volumeDoseCm3, "Massa da dose" to r.massaDoseG, "Posição de dosagem" to r.cursoDoseMm,
        "Rotação da rosca" to r.rotacaoRoscaRpm, "Contrapressão" to r.contrapressaoBar, "Tempo de plastificação" to r.tempoPlastificacaoS,
        "Uso da capacidade" to r.ocupacaoCilindroPct, "Tempo de residência" to r.tempoResidenciaMin)),
    Grupo("Secagem", listOf("Temperatura" to r.secagemTemperatura, "Tempo" to r.secagemTempo, "Umidade máxima" to r.umidadeMaxima)),
    Grupo("Ciclo e produção", listOf("Resfriamento" to r.tempoResfriamentoS, "Ciclo total" to r.tempoCicloS,
        "Peças por hora" to r.pecasPorHora, "Consumo de material" to r.materialKgPorHora)),
    Grupo("Peça", listOf("Contração" to r.contracaoPct, "Fluxo / espessura" to r.relacaoFluxoEspessura))
)

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val dao = AppDatabase.obter(app).materialDao()
    private val store = Store(app)

    var dados by mutableStateOf(store.ler())
        private set
    var tela by mutableStateOf(Tela.INICIO)

    val materiais: StateFlow<List<MaterialEntity>> =
        dao.observarTodos().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    var busca by mutableStateOf("")

    var selecionado by mutableStateOf<MaterialEntity?>(null)
        private set

    /** Campos da calculadora. Ficam aqui para não se perderem ao trocar de tela. */
    val form = mutableStateMapOf(
        "volume" to "10", "area" to "20", "espessura" to "2", "fluxo" to "100", "cavidades" to "1", "canais" to "0", "gate" to "",
        "rosca" to "30", "pmax" to "1500", "forca" to "500", "velMax" to "", "capacidade" to "", "plastificacao" to "",
        "maquina" to "", "molde" to ""
    )

    var resultado by mutableStateOf<Resultado?>(null)
        private set
    var curvas by mutableStateOf<List<Curva>>(emptyList())
        private set
    var erro by mutableStateOf<String?>(null)
        private set
    var setupAberto by mutableStateOf<Long?>(null)
        private set

    // ---------- atualização ----------
    var release by mutableStateOf<Release?>(null)
        private set
    var mensagemUpdate by mutableStateOf<String?>(null)
        private set
    var falhaDownload by mutableStateOf(false)
        private set
    var verificando by mutableStateOf(false)
        private set
    var baixando by mutableStateOf(false)
        private set
    var progresso by mutableFloatStateOf(0f)
        private set

    private val instalado = Updater.codigoInstalado(app)

    val novaVersao: Release? get() = release?.takeIf { it.codigo > instalado }
    val mostrarSelo: Boolean get() = novaVersao?.let { it.codigo != dados.opcoes.versaoIgnorada } == true

    init {
        form.putAll(dados.formulario)
        Updater.limpar(app)
        viewModelScope.launch { MaterialImporter(app, dao).importarSeNecessario() }
    }

    private fun salvar(novo: Dados) {
        dados = novo
        store.gravar(novo)
    }

    fun opcoes(o: Opcoes) {
        salvar(dados.copy(opcoes = o))
        resultado = null
    }

    fun campo(chave: String, valor: String) {
        form[chave] = valor
        resultado = null
        erro = null
    }

    fun selecionar(m: MaterialEntity) {
        selecionado = m
        resultado = null
        erro = null
        tela = Tela.CALCULAR
    }

    private fun chaveCalibracao() = "${selecionado?.id}|${form["maquina"]}|${form["molde"]}"

    val fatorAtual: Double get() = dados.calibracoes[chaveCalibracao()] ?: 1.0

    private fun calibracao() = Calibracao(fatorPressao = fatorAtual, usarTipicos = dados.opcoes.usarTipicos)

    private fun material(): Material? = selecionado?.let { it.toEngine().copy(carregado = !it.carga.isNullOrBlank()) }

    private class Entrada(val peca: Peca, val maquina: Maquina)

    private fun entrada(): Entrada? {
        fun obrigatorio(chave: String, nome: String): Double {
            val v = numero(form[chave])
            require(v != null && v >= 0) { "Preencha o campo: $nome" }
            return v
        }
        fun opcional(chave: String) = numero(form[chave])?.takeIf { it > 0 }
        return try {
            val peca = Peca(
                volumeCm3 = obrigatorio("volume", "volume da peça"),
                areaProjetadaCm2 = obrigatorio("area", "área projetada"),
                espessuraMm = obrigatorio("espessura", "espessura"),
                comprimentoFluxoMm = obrigatorio("fluxo", "comprimento de fluxo"),
                cavidades = obrigatorio("cavidades", "cavidades").toInt(),
                volumeCanaisCm3 = obrigatorio("canais", "volume dos canais"),
                espessuraGateMm = opcional("gate")
            )
            val maquina = Maquina(
                diametroRoscaMm = obrigatorio("rosca", "diâmetro da rosca"),
                pressaoMaxPlasticaBar = obrigatorio("pmax", "pressão máxima"),
                forcaFechamentoKn = obrigatorio("forca", "força de fechamento"),
                velocidadeMaxInjecaoMmS = opcional("velMax"),
                capacidadeDoseCm3 = opcional("capacidade"),
                plastificacaoGs = opcional("plastificacao")
            )
            Entrada(peca, maquina)
        } catch (e: IllegalArgumentException) {
            erro = e.message
            null
        }
    }

    fun calcular(): Boolean {
        val m = material() ?: run { erro = "Escolha um material na aba Materiais."; return false }
        erro = null
        val en = entrada() ?: return false
        return try {
            resultado = ProcessEstimator.estimar(m, en.peca, en.maquina, calibracao())
            salvar(dados.copy(formulario = form.toMap()))
            true
        } catch (e: IllegalArgumentException) {
            erro = e.message
            false
        }
    }

    fun simular() {
        if (!calcular()) return
        val m = material() ?: return
        val en = entrada() ?: return
        curvas = Simulacao.curvas(m, en.peca, en.maquina, calibracao())
        tela = Tela.SIMULACAO
    }

    fun calibrar(medida: String) {
        val m = material() ?: return
        val en = entrada() ?: return
        val valor = numero(medida)
        if (valor == null || valor <= 0) {
            erro = "Informe a pressão medida."
            return
        }
        val fator = ProcessEstimator.fatorPressaoPorMedicao(m, en.peca, en.maquina, calibracao(), valor)
        if (fator == null) {
            erro = "Este material não tem dados para estimar a pressão."
            return
        }
        salvar(dados.copy(calibracoes = dados.calibracoes + (chaveCalibracao() to fator)))
        calcular()
    }

    fun limparCalibracao() {
        salvar(dados.copy(calibracoes = dados.calibracoes - chaveCalibracao()))
        calcular()
    }

    // ---------- cadastros ----------
    fun salvarMaquina(nome: String) {
        if (nome.isBlank()) return
        val f = { k: String -> form[k].orEmpty() }
        val nova = MaquinaSalva(nome.trim(), f("rosca"), f("pmax"), f("forca"), f("velMax"), f("capacidade"), f("plastificacao"))
        salvar(dados.copy(maquinas = dados.maquinas.filter { it.nome != nova.nome } + nova))
        form["maquina"] = nova.nome
    }

    fun usarMaquina(m: MaquinaSalva) {
        form.putAll(mapOf("maquina" to m.nome, "rosca" to m.rosca, "pmax" to m.pmax, "forca" to m.forca,
            "velMax" to m.velMax, "capacidade" to m.capacidade, "plastificacao" to m.plastificacao))
        resultado = null
    }

    fun salvarMolde(nome: String) {
        if (nome.isBlank()) return
        val f = { k: String -> form[k].orEmpty() }
        val novo = MoldeSalvo(nome.trim(), f("volume"), f("area"), f("espessura"), f("fluxo"), f("cavidades"), f("canais"), f("gate"))
        salvar(dados.copy(moldes = dados.moldes.filter { it.nome != novo.nome } + novo))
        form["molde"] = novo.nome
    }

    fun usarMolde(m: MoldeSalvo) {
        form.putAll(mapOf("molde" to m.nome, "volume" to m.volume, "area" to m.area, "espessura" to m.espessura,
            "fluxo" to m.fluxo, "cavidades" to m.cavidades, "canais" to m.canais, "gate" to m.gate))
        resultado = null
    }

    fun excluirMaquina(nome: String) = salvar(dados.copy(maquinas = dados.maquinas.filter { it.nome != nome }))
    fun excluirMolde(nome: String) = salvar(dados.copy(moldes = dados.moldes.filter { it.nome != nome }))

    fun salvarMaterial(m: MaterialEntity) {
        viewModelScope.launch {
            dao.inserirUm(m)
            tela = Tela.MATERIAIS
        }
    }

    fun definirExpoente(texto: String) {
        val m = selecionado ?: return
        val n = numero(texto)?.takeIf { it > 0.05 && it <= 1.0 }
        if (texto.isNotBlank() && n == null) {
            erro = "O expoente n deve ficar entre 0,05 e 1."
            return
        }
        viewModelScope.launch {
            dao.ajustarExpoente(m.id, n)
            selecionado = dao.buscar(m.id)
            calcular()
        }
    }

    // ---------- fichas ----------
    fun salvarSetup(nome: String) {
        val r = resultado ?: return
        val m = selecionado ?: return
        val agora = System.currentTimeMillis()
        val linhas = agrupar(r).flatMap { g ->
            g.linhas.map { (rotulo, e) -> LinhaFicha(g.nome, rotulo, formatar(e), e.origem.nome()) }
        }
        val s = Setup(agora, nome.trim().ifBlank { m.grade }, agora, "${m.grade} (${m.familia}, ${m.fabricante})",
            form["maquina"].orEmpty(), form["molde"].orEmpty(), linhas = linhas)
        salvar(dados.copy(setups = listOf(s) + dados.setups))
        abrirSetup(s.id)
    }

    fun abrirSetup(id: Long) {
        setupAberto = id
        tela = Tela.SETUP
    }

    fun atualizarSetup(s: Setup) = salvar(dados.copy(setups = dados.setups.map { if (it.id == s.id) s else it }))

    fun excluirSetup(id: Long) {
        salvar(dados.copy(setups = dados.setups.filter { it.id != id }))
        tela = Tela.INICIO
    }

    // ---------- atualização ----------
    fun aoVoltarAoApp() {
        val o = dados.opcoes
        if (Updater.vencida(o.frequencia, o.hora, o.ultimaVerificacao)) verificar()
    }

    fun verificar() {
        if (verificando || baixando) return
        verificando = true
        mensagemUpdate = null
        falhaDownload = false
        viewModelScope.launch {
            try {
                val r = Updater.consultar()
                release = r
                salvar(dados.copy(opcoes = dados.opcoes.copy(ultimaVerificacao = System.currentTimeMillis())))
                if (r.codigo <= instalado) mensagemUpdate = "Você já está na versão mais recente."
            } catch (e: Exception) {
                mensagemUpdate = "Não foi possível verificar: ${e.message ?: "sem conexão"}"
            }
            verificando = false
        }
    }

    fun ignorar(codigo: Long) = salvar(dados.copy(opcoes = dados.opcoes.copy(versaoIgnorada = codigo)))

    fun atualizarAgora() {
        val r = novaVersao ?: return
        if (baixando) return
        val app = getApplication<Application>()
        falhaDownload = false
        if (!Updater.podeInstalar(app)) {
            mensagemUpdate = "Ative a permissão de instalar apps, volte e toque em Atualizar agora de novo."
            Updater.abrirPermissao(app)
            return
        }
        baixando = true
        progresso = 0f
        mensagemUpdate = null
        viewModelScope.launch {
            try {
                Updater.baixarEInstalar(app, r) { progresso = it }
            } catch (e: Exception) {
                mensagemUpdate = "Falha ao atualizar: ${e.message ?: e.javaClass.simpleName}"
                falhaDownload = true
            }
            baixando = false
        }
    }
}
