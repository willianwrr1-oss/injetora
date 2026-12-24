package com.willian.injecao.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.willian.injecao.data.MaterialEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun dataHora(ms: Long): String = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("pt", "BR")).format(Date(ms))

@Composable
fun TelaInicio(vm: MainViewModel) {
    Pagina("Plastic Process Simulator") {
        Nota("Simulador de processos plásticos")
        Button(onClick = { vm.tela = if (vm.selecionado == null) Tela.MATERIAIS else Tela.CALCULAR }, modifier = Modifier.fillMaxWidth()) {
            Text("Novo cálculo")
        }
        Text("Fichas de setup", style = MaterialTheme.typography.titleMedium)
        if (vm.dados.setups.isEmpty()) Nota("Nenhuma ficha salva. Faça um cálculo e toque em Salvar ficha.")
        vm.dados.setups.forEach { s ->
            Card(Modifier.fillMaxWidth().clickable { vm.abrirSetup(s.id) }) {
                Column(Modifier.padding(12.dp)) {
                    Text(s.nome, style = MaterialTheme.typography.titleMedium)
                    Text(listOf(s.material, s.maquina, s.molde).filter { it.isNotBlank() }.joinToString(" · "), fontSize = 13.sp)
                    Nota("${dataHora(s.data)} · ${if (s.validado) "validado" else "em teste"}")
                }
            }
        }
    }
}

@Composable
fun TelaMateriais(vm: MainViewModel) {
    val todos by vm.materiais.collectAsState()
    val q = vm.busca.trim()
    val lista = if (q.isBlank()) todos else todos.filter { m ->
        listOf(m.familia, m.fabricante, m.grade, m.carga ?: "").any { it.contains(q, ignoreCase = true) }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Campo("Buscar (família, fabricante, grade, carga)", vm.busca, numerico = false) { vm.busca = it }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Nota("${lista.size} materiais")
            TextButton(onClick = { vm.tela = Tela.NOVO_MATERIAL }) { Text("Novo material") }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(lista, key = { it.id }) { m -> CartaoMaterial(m) { vm.selecionar(m) } }
        }
    }
}

@Composable
private fun CartaoMaterial(m: MaterialEntity, usar: () -> Unit) {
    var aberto by remember(m.id) { mutableStateOf(false) }
    Cartao {
        Text("${m.grade}${m.carga?.let { " ($it)" } ?: ""}", style = MaterialTheme.typography.titleMedium)
        Text("${m.familia} · ${m.fabricante}${if (m.personalizado) " · cadastrado por você" else ""}", fontSize = 13.sp)
        if (m.tFundidoRecC == null && m.tFundidoMinC == null && m.tFundidoMaxC == null)
            Text("Datasheet sem temperatura de fundido", color = Color(0xFFE53935), fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = usar) { Text("Usar") }
            OutlinedButton(onClick = { aberto = !aberto }) { Text(if (aberto) "Ocultar fonte" else "Ver fonte") }
        }
        if (aberto) {
            Nota("Fonte: ${m.fonteTipo ?: "-"}")
            Nota(m.fonteUrl ?: "")
            Nota("Consulta: ${m.dataConsulta ?: "-"}")
            Nota(m.observacoes ?: "")
            Nota("Faltantes: ${m.camposFaltantes ?: "-"}")
        }
    }
}

@Composable
private fun Escolha(rotulo: String, atual: String, nomes: List<String>, escolher: (String) -> Unit) {
    var aberto by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { aberto = true }, modifier = Modifier.fillMaxWidth()) {
            Text("$rotulo: ${atual.ifBlank { if (nomes.isEmpty()) "nenhum cadastro" else "escolher" }}")
        }
        DropdownMenu(expanded = aberto, onDismissRequest = { aberto = false }) {
            nomes.forEach { nome ->
                DropdownMenuItem(text = { Text(nome) }, onClick = { escolher(nome); aberto = false })
            }
        }
    }
}

@Composable
private fun CampoForm(vm: MainViewModel, chave: String, rotulo: String) =
    Campo(rotulo, vm.form[chave].orEmpty()) { vm.campo(chave, it) }

@Composable
fun TelaCalcular(vm: MainViewModel) {
    val material = vm.selecionado
    var nomeMaquina by remember { mutableStateOf("") }
    var nomeMolde by remember { mutableStateOf("") }
    var nomeFicha by remember { mutableStateOf("") }
    var medida by remember { mutableStateOf("") }
    var expoente by remember(material?.id) { mutableStateOf(material?.expoentePotencia?.toString() ?: "") }

    Pagina("Calcular") {
        if (material == null) {
            Nota("Escolha um material para começar.")
            Button(onClick = { vm.tela = Tela.MATERIAIS }) { Text("Escolher material") }
            return@Pagina
        }
        Cartao("${material.grade}${material.carga?.let { " ($it)" } ?: ""}") {
            Nota("${material.familia} · ${material.fabricante}")
        }
        Cartao("Molde e peça") {
            Escolha("Molde", vm.form["molde"].orEmpty(), vm.dados.moldes.map { it.nome }) { n ->
                vm.dados.moldes.firstOrNull { it.nome == n }?.let { vm.usarMolde(it) }
            }
            CampoForm(vm, "volume", "Volume da peça (cm³)")
            CampoForm(vm, "area", "Área projetada de uma peça (cm²)")
            CampoForm(vm, "espessura", "Espessura de parede (mm)")
            CampoForm(vm, "fluxo", "Comprimento de fluxo (mm)")
            CampoForm(vm, "cavidades", "Cavidades")
            CampoForm(vm, "canais", "Canais frios (cm³, 0 se câmara quente)")
            CampoForm(vm, "gate", "Espessura do ponto de injeção (mm, opcional)")
            Campo("Nome para salvar este molde", nomeMolde, numerico = false) { nomeMolde = it }
            TextButton(onClick = { vm.salvarMolde(nomeMolde); nomeMolde = "" }) { Text("Salvar molde") }
        }
        Cartao("Máquina") {
            Escolha("Máquina", vm.form["maquina"].orEmpty(), vm.dados.maquinas.map { it.nome }) { n ->
                vm.dados.maquinas.firstOrNull { it.nome == n }?.let { vm.usarMaquina(it) }
            }
            CampoForm(vm, "rosca", "Diâmetro da rosca (mm)")
            CampoForm(vm, "pmax", "Pressão máx. no plástico (bar)")
            CampoForm(vm, "forca", "Força de fechamento (kN)")
            CampoForm(vm, "velMax", "Velocidade máx. de injeção (mm/s, opcional)")
            CampoForm(vm, "capacidade", "Capacidade de dosagem (cm³, opcional)")
            CampoForm(vm, "plastificacao", "Plastificação (g/s, opcional)")
            Campo("Nome para salvar esta máquina", nomeMaquina, numerico = false) { nomeMaquina = it }
            TextButton(onClick = { vm.salvarMaquina(nomeMaquina); nomeMaquina = "" }) { Text("Salvar máquina") }
        }

        Button(onClick = { vm.calcular() }, modifier = Modifier.fillMaxWidth()) { Text("Calcular") }
        OutlinedButton(onClick = { vm.simular() }, modifier = Modifier.fillMaxWidth()) { Text("Simular curvas") }
        vm.erro?.let { Text(it, color = Color(0xFFE53935)) }

        val r = vm.resultado ?: return@Pagina
        if (r.avisos.isNotEmpty()) Cartao("Avisos (${r.avisos.size})") {
            r.avisos.forEach { Text("• $it", fontSize = 13.sp) }
        }
        Nota("BANCO: datasheet. CALCULADO: fórmula. HEURÍSTICA: regra prática. TÍPICO: média da família. Confirme na máquina.")
        agrupar(r).forEach { g ->
            Cartao(g.nome) {
                g.linhas.forEach { (rotulo, e) ->
                    Column(Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(rotulo)
                            Text(formatar(e))
                        }
                        Text("${e.origem.nome()} · ${e.nota}", color = corOrigem(e.origem.nome()), fontSize = 11.sp)
                    }
                }
            }
        }
        Cartao("Calibração com a máquina") {
            Nota("Fator de pressão: %.2f (vale para este material, máquina e molde)".format(vm.fatorAtual))
            Campo("Pico de pressão medido (bar)", medida) { medida = it }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { vm.calibrar(medida) }) { Text("Calibrar") }
                TextButton(onClick = { vm.limparCalibracao() }) { Text("Voltar ao fator 1") }
            }
            Campo("Expoente n do material (vazio = automático)", expoente) { expoente = it }
            TextButton(onClick = { vm.definirExpoente(expoente) }) { Text("Aplicar expoente") }
        }
        Cartao("Ficha de setup") {
            Campo("Nome da ficha (peça, ordem...)", nomeFicha, numerico = false) { nomeFicha = it }
            Button(onClick = { vm.salvarSetup(nomeFicha) }, modifier = Modifier.fillMaxWidth()) { Text("Salvar ficha") }
        }
    }
}
