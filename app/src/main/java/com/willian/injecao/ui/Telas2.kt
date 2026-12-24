package com.willian.injecao.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.willian.injecao.data.MaterialEntity
import com.willian.injecao.engine.Curva
import com.willian.injecao.engine.Defeitos
import com.willian.injecao.engine.Simulacao
import com.willian.injecao.engine.Tipicos
import com.willian.injecao.update.Historico
import com.willian.injecao.update.Updater

@Composable
private fun Grafico(c: Curva) {
    val linha = MaterialTheme.colorScheme.primary
    val grade = MaterialTheme.colorScheme.outlineVariant
    val x0 = c.pontos.minOf { it.x }
    val x1 = c.pontos.maxOf { it.x }
    val y1 = (c.pontos.maxOf { it.y } * 1.1).coerceAtLeast(1e-9)
    Cartao(c.titulo) {
        Nota("Máximo do eixo: %.1f %s".format(y1, c.eixoY))
        Canvas(Modifier.fillMaxWidth().height(160.dp)) {
            for (i in 0..4) {
                val y = size.height * i / 4f
                drawLine(grade, Offset(0f, y), Offset(size.width, y), 1f)
            }
            val caminho = Path()
            c.pontos.forEachIndexed { i, p ->
                val x = if (x1 > x0) ((p.x - x0) / (x1 - x0)).toFloat() * size.width else 0f
                val y = size.height - (p.y / y1).toFloat() * size.height
                if (i == 0) caminho.moveTo(x, y) else caminho.lineTo(x, y)
            }
            drawPath(caminho, linha, style = Stroke(width = 3.dp.toPx()))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Nota("%.2f".format(x0))
            Nota(c.eixoX)
            Nota("%.2f".format(x1))
        }
        Nota("Início: %.1f %s · fim: %.1f %s".format(c.pontos.first().y, c.eixoY, c.pontos.last().y, c.eixoY))
    }
}

@Composable
fun TelaSimulacao(vm: MainViewModel) {
    Pagina("Simulação") {
        Nota("Tendências de um modelo 1D: um parâmetro muda, o resto fica fixo. Não mostra o preenchimento 3D.")
        if (vm.curvas.isEmpty()) Nota("Sem curvas: faltam dados para este material.")
        vm.curvas.forEach { Grafico(it) }
        Button(onClick = { vm.tela = Tela.CALCULAR }) { Text("Voltar ao cálculo") }
    }
}

@Composable
fun TelaSetup(vm: MainViewModel) {
    val setup = vm.dados.setups.firstOrNull { it.id == vm.setupAberto }
    val contexto = LocalContext.current
    if (setup == null) {
        Pagina("Ficha") { Nota("Ficha não encontrada.") }
        return
    }
    var observacoes by remember(setup.id) { mutableStateOf(setup.observacoes) }
    val ajustes = remember(setup.id) {
        mutableStateMapOf<Int, String>().apply { setup.linhas.forEachIndexed { i, l -> put(i, l.ajustado) } }
    }
    var confirmar by remember(setup.id) { mutableStateOf(false) }
    var falha by remember(setup.id) { mutableStateOf<String?>(null) }
    fun atual() = setup.copy(
        observacoes = observacoes,
        linhas = setup.linhas.mapIndexed { i, l -> l.copy(ajustado = ajustes[i].orEmpty()) }
    )
    Pagina(setup.nome) {
        Nota("${setup.material} · ${dataHora(setup.data)}")
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Switch(checked = setup.validado, onCheckedChange = { vm.atualizarSetup(atual().copy(validado = it)) })
            Text(if (setup.validado) "Validado na máquina" else "Em teste")
        }
        Nota("Anote em cada linha o valor que funcionou na máquina e toque em Guardar.")
        setup.linhas.forEachIndexed { i, l ->
            Campo("${l.grupo} · ${l.rotulo}: ${l.valor}", ajustes[i].orEmpty(), numerico = false) { ajustes[i] = it }
        }
        Campo("Observações", observacoes, numerico = false) { observacoes = it }
        Button(onClick = { vm.atualizarSetup(atual()) }, modifier = Modifier.fillMaxWidth()) { Text("Guardar") }
        OutlinedButton(onClick = {
            vm.atualizarSetup(atual())
            falha = try {
                compartilharFicha(contexto, atual()); null
            } catch (e: Exception) {
                "Não foi possível gerar o PDF: ${e.message}"
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("Gerar PDF e compartilhar") }
        falha?.let { Text(it, color = Color(0xFFE53935)) }
        TextButton(onClick = { if (confirmar) vm.excluirSetup(setup.id) else confirmar = true }) {
            Text(if (confirmar) "Toque de novo para excluir" else "Excluir ficha")
        }
    }
}

@Composable
private fun Item(titulo: String, detalhe: String, selo: Boolean = false, abrir: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = abrir)) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(titulo, style = MaterialTheme.typography.titleMedium)
                Nota(detalhe)
            }
            if (selo) Selo()
        }
    }
}

@Composable
fun TelaMais(vm: MainViewModel) {
    Pagina("Mais") {
        Item("Opções", "Valores típicos") { vm.tela = Tela.OPCOES }
        Item("Update", "Versão e atualização", vm.mostrarSelo) { vm.tela = Tela.UPDATE }
        Item("Cadastros", "Máquinas e moldes") { vm.tela = Tela.CADASTROS }
        Item("Guia de defeitos", "O que ajustar primeiro") { vm.tela = Tela.DEFEITOS }
        Item("Cavidade", "Cota do molde pela contração") { vm.tela = Tela.CAVIDADE }
    }
}

@Composable
fun TelaCadastros(vm: MainViewModel) {
    Pagina("Cadastros") {
        Nota("Para criar ou alterar, preencha os campos na aba Calcular e salve com o mesmo nome.")
        Text("Máquinas", style = MaterialTheme.typography.titleMedium)
        vm.dados.maquinas.forEach { m ->
            Cartao(m.nome) {
                Nota("Rosca ${m.rosca} mm · ${m.pmax} bar · ${m.forca} kN")
                TextButton(onClick = { vm.excluirMaquina(m.nome) }) { Text("Excluir") }
            }
        }
        Text("Moldes", style = MaterialTheme.typography.titleMedium)
        vm.dados.moldes.forEach { m ->
            Cartao(m.nome) {
                Nota("${m.cavidades} cav. · ${m.volume} cm³ · parede ${m.espessura} mm")
                TextButton(onClick = { vm.excluirMolde(m.nome) }) { Text("Excluir") }
            }
        }
    }
}

@Composable
fun TelaNovoMaterial(vm: MainViewModel) {
    val c = remember { mutableStateMapOf<String, String>() }
    var familia by remember { mutableStateOf("PP") }
    var erro by remember { mutableStateOf<String?>(null) }
    @Composable fun campo(chave: String, rotulo: String, numerico: Boolean = true) =
        Campo(rotulo, c[chave].orEmpty(), numerico) { c[chave] = it }
    Pagina("Novo material") {
        Nota("Preencha o que o datasheet trouxer. Só o nome é obrigatório.")
        Campo("Família (${Tipicos.familias.joinToString(", ")})", familia, numerico = false) { familia = it }
        campo("grade", "Nome do grade", false)
        campo("fabricante", "Fabricante", false)
        campo("carga", "Carga ou reforço (ex.: GF30)", false)
        campo("densidade", "Densidade (g/cm³)")
        campo("mvr", "MVR (cm³/10 min)")
        campo("tensaio", "Temperatura do ensaio MVR (°C)")
        campo("cargaEnsaio", "Carga do ensaio MVR (kg)")
        campo("fmin", "Fundido mínimo (°C)")
        campo("fmax", "Fundido máximo (°C)")
        campo("mmin", "Molde mínimo (°C)")
        campo("mmax", "Molde máximo (°C)")
        campo("secT", "Secagem: temperatura (°C)")
        campo("secH", "Secagem: tempo (h)")
        campo("contracao", "Contração (%)")
        erro?.let { Text(it, color = Color(0xFFE53935)) }
        Button(onClick = {
            val nome = c["grade"].orEmpty().trim()
            if (nome.isEmpty()) {
                erro = "Informe o nome do grade."
            } else {
                fun n(k: String) = numero(c[k])
                val t = n("tensaio")
                val kg = n("cargaEnsaio")
                vm.salvarMaterial(
                    MaterialEntity(
                        id = "USUARIO-${System.currentTimeMillis()}",
                        familia = familia.trim().uppercase(),
                        fabricante = c["fabricante"].orEmpty().ifBlank { "não informado" },
                        grade = nome,
                        carga = c["carga"]?.ifBlank { null },
                        densidadeGCm3 = n("densidade"),
                        mvrCm3_10min = n("mvr"),
                        mvrCondicao = if (t != null && kg != null) "$t°C/$kg kg" else null,
                        tFundidoMinC = n("fmin"), tFundidoMaxC = n("fmax"),
                        tMoldeMinC = n("mmin"), tMoldeMaxC = n("mmax"),
                        secagemTempMinC = n("secT"), secagemTempMaxC = n("secT"),
                        secagemTempoMinH = n("secH"), secagemTempoMaxH = n("secH"),
                        contracaoParalelaPct = n("contracao"),
                        fonteTipo = "Cadastrado pelo usuário",
                        personalizado = true
                    )
                )
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("Salvar material") }
    }
}

@Composable
fun TelaDefeitos() {
    Pagina("Guia de defeitos") {
        Nota("Regras práticas. Mude um parâmetro por vez e registre o efeito.")
        Defeitos.lista.forEach { d ->
            Cartao(d.nome) {
                Nota(d.causas)
                d.ajustes.forEachIndexed { i, a -> Text("${i + 1}. $a") }
            }
        }
    }
}

@Composable
fun TelaCavidade() {
    var cota by remember { mutableStateOf("") }
    var contracao by remember { mutableStateOf("") }
    Pagina("Cavidade") {
        Nota("Cota do molde = cota da peça / (1 - contração). Use a contração do datasheet na direção certa.")
        Campo("Cota desejada na peça (mm)", cota) { cota = it }
        Campo("Contração (%)", contracao) { contracao = it }
        val a = numero(cota)
        val b = numero(contracao)
        if (a != null && b != null && b >= 0 && b < 20)
            Text("Cota na cavidade: %.3f mm".format(Simulacao.dimensaoCavidade(a, b)), style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
fun TelaOpcoes(vm: MainViewModel) {
    val o = vm.dados.opcoes
    Pagina("Opções") {
        Cartao("Valores típicos") {
            Switch(checked = o.usarTipicos, onCheckedChange = { vm.opcoes(o.copy(usarTipicos = it)) })
            Nota("Quando o datasheet não traz um dado, usar a média da família, marcada como TÍPICO. Desligado, o campo fica FALTANTE.")
        }
    }
}

@Composable
fun TelaUpdate(vm: MainViewModel) {
    val o = vm.dados.opcoes
    val contexto = LocalContext.current
    Pagina("Update") {
        Cartao {
            Text("Versão instalada: ${Updater.versaoInstalada(contexto)} (${Updater.codigoInstalado(contexto)})")
            Nota("Última verificação: ${if (o.ultimaVerificacao == 0L) "nunca" else dataHora(o.ultimaVerificacao)}")
            Button(onClick = { vm.verificar() }) { Text(if (vm.verificando) "Verificando..." else "Verificar agora") }
        }
        vm.novaVersao?.let { r ->
            Cartao("Nova versão ${r.versao}") {
                Nota("${r.data} · %.1f MB".format(r.tamanho / 1_048_576.0))
                Text(r.notas)
                if (vm.baixando) {
                    LinearProgressIndicator(progress = { vm.progresso }, modifier = Modifier.fillMaxWidth())
                    Nota("%.0f%%".format(vm.progresso * 100))
                } else {
                    Button(onClick = { vm.atualizarAgora() }, modifier = Modifier.fillMaxWidth()) { Text("Atualizar agora") }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { vm.tela = Tela.INICIO }) { Text("Agora não") }
                        if (o.versaoIgnorada == r.codigo) TextButton(onClick = { vm.ignorar(0L) }) { Text("Voltar a avisar") }
                        else TextButton(onClick = { vm.ignorar(r.codigo) }) { Text("Ignorar esta versão") }
                    }
                }
            }
        }
        vm.mensagemUpdate?.let { Text(it) }
        if (vm.falhaDownload) OutlinedButton(onClick = {
            contexto.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Updater.PAGINA)))
        }) { Text("Baixar pelo navegador") }
        Cartao("Busca automática") {
            listOf("Só quando eu pedir", "Sempre que abrir o app", "Uma vez por dia", "Uma vez por semana").forEachIndexed { i, nome ->
                FilterChip(selected = o.frequencia == i, onClick = { vm.opcoes(o.copy(frequencia = i)) }, label = { Text(nome) })
            }
            if (o.frequencia >= 2) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { vm.opcoes(o.copy(hora = (o.hora + 23) % 24)) }) { Text("−") }
                    Text("A partir das %02d:00".format(o.hora))
                    TextButton(onClick = { vm.opcoes(o.copy(hora = (o.hora + 1) % 24)) }) { Text("+") }
                }
                Nota("A busca roda com o app aberto ou quando ele volta à tela.")
            }
        }
        Cartao("Histórico") {
            Historico.versoes.forEach { v ->
                Text("Versão ${v.numero}", style = MaterialTheme.typography.titleSmall)
                v.novidades.forEach { Nota("• $it") }
            }
        }
        Nota("A confirmação final de instalação é do Android.")
    }
}
