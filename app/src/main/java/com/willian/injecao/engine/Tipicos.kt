package com.willian.injecao.engine

/**
 * Valores típicos por família, de ordem de grandeza (literatura geral de injeção).
 * Não são dados de nenhum fabricante: servem de ponto de partida quando o datasheet não traz o campo.
 */
data class Tipico(
    val n: Double,
    /** Viscosidade a 1000 1/s na temperatura de fundido típica, Pa.s (sem carga). */
    val viscosidade1000: Double,
    val energiaAtivacaoKJ: Double,
    val tFundidoC: Double,
    val tMoldeC: Double,
    val tExtracaoC: Double,
    val densidadeSolida: Double,
    val difusividade: Double,
    val contracaoPct: Double,
    val pressaoCavidadeBar: Double,
    val fluxoEspessuraMax: Double
)

object Tipicos {
    private val tabela = mapOf(
        "PP" to Tipico(0.35, 110.0, 40.0, 230.0, 40.0, 95.0, 0.91, 8.0e-8, 1.5, 250.0, 250.0),
        "PE" to Tipico(0.45, 180.0, 30.0, 220.0, 40.0, 85.0, 0.95, 1.0e-7, 2.0, 250.0, 220.0),
        "PA6" to Tipico(0.60, 130.0, 60.0, 250.0, 80.0, 150.0, 1.13, 8.0e-8, 1.2, 350.0, 200.0),
        "PA66" to Tipico(0.60, 120.0, 60.0, 285.0, 80.0, 180.0, 1.14, 8.0e-8, 1.5, 350.0, 200.0),
        "PA12" to Tipico(0.55, 180.0, 50.0, 230.0, 70.0, 130.0, 1.02, 8.0e-8, 1.0, 350.0, 180.0),
        "PA46" to Tipico(0.60, 130.0, 60.0, 310.0, 100.0, 220.0, 1.18, 8.0e-8, 1.6, 350.0, 200.0),
        "POM" to Tipico(0.50, 220.0, 35.0, 205.0, 90.0, 130.0, 1.41, 6.5e-8, 2.0, 400.0, 160.0),
        "PBT" to Tipico(0.60, 170.0, 55.0, 255.0, 70.0, 150.0, 1.31, 7.5e-8, 1.8, 350.0, 180.0),
        "PET" to Tipico(0.65, 150.0, 60.0, 285.0, 120.0, 170.0, 1.37, 7.0e-8, 1.5, 350.0, 180.0),
        "PBT+PET" to Tipico(0.62, 170.0, 58.0, 265.0, 80.0, 155.0, 1.33, 7.2e-8, 1.6, 350.0, 180.0),
        "PC" to Tipico(0.75, 350.0, 100.0, 300.0, 90.0, 120.0, 1.20, 9.0e-8, 0.6, 450.0, 100.0),
        "PC+ABS" to Tipico(0.45, 280.0, 90.0, 260.0, 75.0, 100.0, 1.14, 8.5e-8, 0.5, 400.0, 130.0),
        "ABS" to Tipico(0.30, 200.0, 80.0, 235.0, 60.0, 85.0, 1.05, 8.0e-8, 0.55, 300.0, 170.0),
        "ASA" to Tipico(0.30, 220.0, 80.0, 250.0, 60.0, 85.0, 1.07, 8.0e-8, 0.55, 300.0, 170.0),
        "SAN" to Tipico(0.35, 180.0, 85.0, 230.0, 60.0, 85.0, 1.08, 8.0e-8, 0.45, 300.0, 150.0),
        "PS" to Tipico(0.30, 150.0, 90.0, 220.0, 40.0, 75.0, 1.05, 8.0e-8, 0.5, 250.0, 200.0),
        "PMMA" to Tipico(0.35, 300.0, 130.0, 240.0, 65.0, 85.0, 1.19, 8.0e-8, 0.5, 400.0, 130.0),
        "PPE+PP" to Tipico(0.40, 250.0, 60.0, 270.0, 60.0, 100.0, 0.99, 8.0e-8, 1.1, 350.0, 150.0),
        "PPS" to Tipico(0.60, 180.0, 60.0, 320.0, 140.0, 200.0, 1.35, 8.0e-8, 1.2, 400.0, 150.0),
        "PEI" to Tipico(0.70, 450.0, 120.0, 370.0, 150.0, 180.0, 1.27, 9.0e-8, 0.7, 500.0, 90.0),
        "PEEK" to Tipico(0.65, 350.0, 70.0, 380.0, 180.0, 220.0, 1.30, 9.0e-8, 1.2, 500.0, 120.0),
        "LCP" to Tipico(0.45, 50.0, 50.0, 330.0, 90.0, 220.0, 1.40, 1.2e-7, 0.2, 300.0, 300.0),
        "TPU" to Tipico(0.45, 250.0, 70.0, 210.0, 35.0, 70.0, 1.20, 7.0e-8, 1.0, 250.0, 150.0)
    )

    val familias: List<String> get() = tabela.keys.sorted()

    fun de(familia: String): Tipico? = tabela[familia.trim().uppercase()]
}
