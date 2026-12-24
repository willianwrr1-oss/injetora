package com.willian.injecao.engine

/** Ponto de uma curva simulada. */
data class Ponto(val x: Double, val y: Double)

data class Curva(val titulo: String, val eixoX: String, val eixoY: String, val pontos: List<Ponto>)

/** Varreduras de um parâmetro por vez, sobre o mesmo motor 1D. Mostram tendência, não preenchimento 3D. */
object Simulacao {

    private const val PASSOS = 24

    private fun varrer(de: Double, ate: Double, f: (Double) -> Double?): List<Ponto> =
        (0..PASSOS).mapNotNull { i ->
            val x = de + (ate - de) * i / PASSOS
            f(x)?.let { Ponto(x, it) }
        }

    fun curvas(m: Material, p: Peca, maq: Maquina, cal: Calibracao): List<Curva> {
        val base = ProcessEstimator.estimar(m, p, maq, cal)
        val lista = mutableListOf<Curva>()

        lista += Curva("Pressão x tempo de enchimento", "tempo (s)", "bar",
            varrer(0.5, 16.0) { fator ->
                val r = ProcessEstimator.estimar(m, p, maq, cal.copy(fatorTempoEnchimento = fator))
                r.pressaoEnchimentoBar.valor
            }.map { ponto -> Ponto(ponto.x * (base.tempoEnchimentoS.valor ?: 0.0) / cal.fatorTempoEnchimento, ponto.y) })

        base.temperaturaFundido.valor?.let { tf ->
            lista += Curva("Pressão x temperatura do fundido", "°C", "bar",
                varrer(tf - 20, tf + 20) { t ->
                    ProcessEstimator.estimar(
                        m.copy(tFundidoRecC = t), p, maq, cal
                    ).pressaoEnchimentoBar.valor
                })
        }

        val e = p.espessuraMm
        lista += Curva("Resfriamento x espessura", "mm", "s",
            varrer(e * 0.5, e * 2.0) { x ->
                ProcessEstimator.estimar(m, p.copy(espessuraMm = x), maq, cal).tempoResfriamentoS.valor
            })

        base.temperaturaMolde.valor?.let { tm ->
            lista += Curva("Ciclo x temperatura do molde", "°C", "s",
                varrer(tm - 20, tm + 20) { t ->
                    ProcessEstimator.estimar(m.copy(tMoldeRecC = t), p, maq, cal).tempoCicloS.valor
                })
        }
        return lista.filter { it.pontos.size > 1 }
    }

    /** Dimensão a usinar na cavidade para chegar à cota da peça. */
    fun dimensaoCavidade(cotaPecaMm: Double, contracaoPct: Double): Double =
        cotaPecaMm / (1.0 - contracaoPct / 100.0)
}
