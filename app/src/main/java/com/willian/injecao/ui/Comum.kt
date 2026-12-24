package com.willian.injecao.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.willian.injecao.engine.Origem

@Composable
fun Tema(conteudo: @Composable () -> Unit) {
    val cores = if (isSystemInDarkTheme())
        darkColorScheme(primary = Color(0xFFEF9F27), onPrimary = Color(0xFF2C2C2C), secondaryContainer = Color(0xFF4A3A1C))
    else
        lightColorScheme(primary = Color(0xFF854F0B), onPrimary = Color.White, secondaryContainer = Color(0xFFFAEEDA))
    MaterialTheme(colorScheme = cores, content = conteudo)
}

fun corOrigem(origem: String): Color = when (origem) {
    Origem.BANCO.nome() -> Color(0xFF388E3C)
    Origem.CALCULADO.nome() -> Color(0xFF1E88E5)
    Origem.HEURISTICA.nome() -> Color(0xFFEF6C00)
    Origem.TIPICO.nome() -> Color(0xFF8E24AA)
    else -> Color(0xFFE53935)
}

@Composable
fun Pagina(titulo: String, conteudo: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(titulo, style = MaterialTheme.typography.headlineSmall)
        conteudo()
    }
}

@Composable
fun Cartao(titulo: String? = null, conteudo: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (titulo != null) Text(titulo, style = MaterialTheme.typography.titleMedium)
            conteudo()
        }
    }
}

@Composable
fun Campo(rotulo: String, valor: String, numerico: Boolean = true, aoMudar: (String) -> Unit) {
    OutlinedTextField(
        value = valor, onValueChange = aoMudar, label = { Text(rotulo) },
        keyboardOptions = KeyboardOptions(keyboardType = if (numerico) KeyboardType.Decimal else KeyboardType.Text),
        singleLine = true, modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun Nota(texto: String) = Text(texto, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
