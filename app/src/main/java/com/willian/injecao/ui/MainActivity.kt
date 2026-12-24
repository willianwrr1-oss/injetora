package com.willian.injecao.ui

import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.willian.injecao.R

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { Tema { Raiz(vm) } }
    }

    override fun onResume() {
        super.onResume()
        vm.aoVoltarAoApp()
    }
}

@Composable
fun Raiz(vm: MainViewModel) {
    val abas = listOf(
        Triple(Tela.INICIO, "Início", R.drawable.ic_inicio),
        Triple(Tela.MATERIAIS, "Materiais", R.drawable.ic_material),
        Triple(Tela.CALCULAR, "Calcular", R.drawable.ic_calc),
        Triple(Tela.MAIS, "Mais", R.drawable.ic_mais)
    )
    val abaAtual = when (vm.tela) {
        Tela.INICIO, Tela.SETUP -> Tela.INICIO
        Tela.MATERIAIS, Tela.NOVO_MATERIAL -> Tela.MATERIAIS
        Tela.CALCULAR, Tela.SIMULACAO -> Tela.CALCULAR
        else -> Tela.MAIS
    }
    BackHandler(enabled = vm.tela != Tela.INICIO) {
        vm.tela = if (vm.tela != abaAtual) abaAtual else Tela.INICIO
    }
    Scaffold(
        bottomBar = {
            NavigationBar {
                abas.forEach { (tela, nome, icone) ->
                    NavigationBarItem(
                        selected = abaAtual == tela,
                        onClick = { vm.tela = tela },
                        icon = {
                            Box {
                                Icon(painterResource(icone), contentDescription = null)
                                if (tela == Tela.MAIS && vm.mostrarSelo) Selo(Modifier.align(Alignment.TopEnd).offset(8.dp, (-6).dp))
                            }
                        },
                        label = { Text(nome) }
                    )
                }
            }
        }
    ) { pad ->
        Box(Modifier.padding(pad).imePadding()) {
            when (vm.tela) {
                Tela.INICIO -> TelaInicio(vm)
                Tela.MATERIAIS -> TelaMateriais(vm)
                Tela.CALCULAR -> TelaCalcular(vm)
                Tela.SIMULACAO -> TelaSimulacao(vm)
                Tela.SETUP -> TelaSetup(vm)
                Tela.MAIS -> TelaMais(vm)
                Tela.CADASTROS -> TelaCadastros(vm)
                Tela.NOVO_MATERIAL -> TelaNovoMaterial(vm)
                Tela.DEFEITOS -> TelaDefeitos()
                Tela.CAVIDADE -> TelaCavidade()
                Tela.OPCOES -> TelaOpcoes(vm)
                Tela.UPDATE -> TelaUpdate(vm)
            }
        }
    }
}

/** Círculo verde com "!" e halo pulsante; fica parado se as animações estiverem desligadas. */
@Composable
fun Selo(modifier: Modifier = Modifier) {
    val contexto = LocalContext.current
    val animar = remember {
        Settings.Global.getFloat(contexto.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }
    Box(modifier.size(16.dp), contentAlignment = Alignment.Center) {
        if (animar) {
            val t = rememberInfiniteTransition(label = "halo")
            val v by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1400), RepeatMode.Restart), label = "pulso")
            Box(Modifier.size(14.dp).graphicsLayer {
                scaleX = 1f + v; scaleY = 1f + v; alpha = 0.6f * (1f - v)
            }.background(Color(0xFF1D9E75), CircleShape))
        }
        Box(Modifier.size(14.dp).background(Color(0xFF1D9E75), CircleShape), contentAlignment = Alignment.Center) {
            Text("!", color = Color(0xFFFAC775), fontSize = 10.sp, fontWeight = FontWeight.Bold, lineHeight = 10.sp)
        }
    }
}
