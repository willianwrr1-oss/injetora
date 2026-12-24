package com.willian.injecao.engine

data class Defeito(val nome: String, val causas: String, val ajustes: List<String>)

/** Regras práticas de chão de fábrica. Ajuste um parâmetro por vez e registre o efeito. */
object Defeitos {
    val lista = listOf(
        Defeito("Peça incompleta (falta de preenchimento)", "Material não chega ao fim da cavidade.",
            listOf("Conferir dose e almofada", "Aumentar velocidade de injeção", "Aumentar limite de pressão", "Subir fundido ou molde", "Conferir saídas de gás")),
        Defeito("Rebarba", "Força de fechamento insuficiente, excesso de pressão ou molde desgastado.",
            listOf("Conferir comutação V/P", "Reduzir pressão de recalque", "Aumentar força de fechamento", "Reduzir temperatura do fundido", "Inspecionar a linha de fechamento")),
        Defeito("Rechupe e vazios", "Compensação da contração insuficiente.",
            listOf("Aumentar pressão de recalque", "Aumentar tempo de recalque até o peso estabilizar", "Garantir almofada", "Aumentar resfriamento", "Revisar espessuras e ponto de injeção")),
        Defeito("Empenamento", "Contração desigual.",
            listOf("Igualar temperaturas das duas metades do molde", "Aumentar resfriamento", "Ajustar recalque", "Revisar espessuras e posição do gate")),
        Defeito("Linha de solda fraca", "Frentes de fluxo se encontram frias.",
            listOf("Subir fundido e molde", "Aumentar velocidade", "Melhorar saída de gás no encontro", "Mudar a posição do gate")),
        Defeito("Manchas prateadas", "Umidade ou degradação.",
            listOf("Conferir secagem e umidade", "Reduzir temperatura e tempo de residência", "Reduzir contrapressão excessiva", "Reduzir descompressão")),
        Defeito("Queimado (efeito diesel)", "Ar preso e comprimido.",
            listOf("Reduzir velocidade no fim do enchimento", "Limpar ou ampliar saídas de gás", "Reduzir força de fechamento excessiva")),
        Defeito("Jateamento", "Jato livre na entrada da cavidade.",
            listOf("Reduzir velocidade no início", "Subir a temperatura do fundido", "Aumentar o gate ou direcioná-lo contra uma parede")),
        Defeito("Peça presa no molde", "Compactação excessiva ou resfriamento curto.",
            listOf("Reduzir recalque", "Aumentar resfriamento", "Conferir ângulos de saída e polimento"))
    )
}
