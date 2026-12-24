package com.willian.injecao.update

data class Versao(val numero: String, val novidades: List<String>)

/**
 * Única fonte do número da versão: o PRIMEIRO item desta lista.
 * O workflow do GitHub lê este arquivo para nomear a Release. Versão nova entra no topo.
 */
object Historico {
    val versoes = listOf(
        Versao("2.0", listOf(
            "Novo nome: Plastic Process Simulator",
            "Novo layout e novo ícone",
            "Tela de simulação com curvas",
            "Cadastro de máquinas, moldes e materiais",
            "Ficha de setup em PDF",
            "Guia de defeitos e cálculo de cavidade",
            "Atualização pelo próprio app"
        )),
        Versao("0.1", listOf("Primeira versão"))
    )
}
