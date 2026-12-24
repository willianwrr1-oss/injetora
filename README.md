# Plastic Process Simulator: simulador de processos plásticos

App Android que estima a configuração inicial de uma injetora, simula tendências do processo (modelo 1D) e
guarda fichas de setup. Não substitui Moldflow/Moldex3D nem a validação na máquina.

## Assinatura (nunca trocar a chave)

A chave está em `assinatura/assinatura.jks`, com alias e senhas em `assinatura/assinatura.properties`.
Como o repositório é público, qualquer pessoa consegue lê-las: instale somente APKs baixados das Releases
deste repositório. Se os Secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` e `KEY_PASSWORD`
existirem, eles têm prioridade. Se a chave mudar, o app precisa ser desinstalado, e os cadastros e fichas são apagados.

## Versões e Releases

- `versionName`: primeiro item de `app/src/main/java/com/willian/injecao/update/Historico.kt`.
- `versionCode`: minutos desde 1970, calculado no workflow (sempre cresce).
- Cada envio para `main` publica a Release `v<versionName>-<versionCode>` com o `PlasticProcessSimulator.apk`.
- O app lê a última Release em Mais > Update. O repositório precisa ser público.
- O SHA-256 da assinatura aparece no resumo de cada execução do Actions.

## Motor

- Dado do datasheet tem prioridade; lacunas usam valores típicos por família (`Tipicos.kt`), marcados como TÍPICO.
  Esses valores são de ordem de grandeza e não vêm de fabricante.
- Viscosidade: lei de potência corrigida pela temperatura (Arrhenius), com camada congelada no enchimento.
- Força de fechamento: considera um mínimo de pressão na cavidade por família.
- Curvas: pressão x tempo de enchimento, pressão x temperatura, resfriamento x espessura, ciclo x molde.

## Acrescentar ou corrigir um material

1. Abra `dados/montar_banco.py`, copie um bloco `add(...)` e preencha com os valores do datasheet
   (id único, fabricante, grade, temperaturas, fonte_url, fonte_tipo e observações). Campo que o datasheet não traz fica de fora:
   o app mostra como **FALTANTE** em vez de usar valor genérico.
2. Faça commit e push. O GitHub regenera os arquivos, valida e gera um novo APK. Como o conteúdo do banco muda, o
   app reimporta sozinho na próxima abertura, preservando o expoente n que você calibrou.

Para rodar localmente (Python 3): `python dados/montar_banco.py && python dados/validar_dados.py && python dados/gerar_entidade.py`.

## Estrutura

- `dados/montar_banco.py` — fonte dos 50 materiais; gera `materiais.json` (app) e `materiais.csv` (conferência).
- `dados/validar_dados.py` — checa IDs, faixas, valores fisicamente plausíveis, fonte e data de cada registro.
- `dados/gerar_entidade.py` — gera `MaterialEntity.kt` do esquema do JSON.
- `app/src/main/java/.../engine` — motor de cálculo em Kotlin puro. `data/` (Room) e `ui/` (Compose) completam o app.
- `app/src/test` — 14 testes JUnit do motor.
- `tools/` — verificador que roda o motor nos 50 materiais.

## Como o motor estima (resumo)

- Viscosidade: lei de potência com K estimado do MVR/MFR do datasheet e n assumido (0,4). É ordem de grandeza, não Cross-WLF.
- Pressão: queda de pressão em canal retangular fino (Rabinowitsch), com fator 1,3 para bico, canais e ponto de injeção.
- Resfriamento: condução em placa plana até a temperatura de extração (ou HDT 1,8 MPa como substituta, com aviso).
- Força de fechamento: área projetada x pressão média na cavidade x 1,1.
- Cada valor mostra a origem: `BANCO`, `CALCULADO`, `HEURISTICA` ou `FALTANTE`.

## Limitações

1. A pressão depende do n assumido. Em materiais quase newtonianos medidos com carga baixa o erro é grande
   (o PC Makrolon 2407 sai com ~63 bar numa placa de 2 x 100 mm, bem abaixo do esperado). **Calibre com a pressão medida
   na máquina** (tela Calculadora, bloco Calibração).
2. Só 25 dos 50 materiais permitem estimar a pressão e só 16 o resfriamento (faltam MVR com carga ou temperatura de extração).
3. Sem Cross-WLF nem PVT: contração, compactação e empenamento não são previstos, só informados do datasheet.
4. Recalque a 60% do enchimento, taxa de cisalhamento de 1000 1/s, velocidade periférica de 0,2 m/s e 6 s de tempo auxiliar
   são regras práticas ajustáveis em `Calibracao`.
5. Alguns valores vêm de cópias de datasheets hospedadas por terceiros ou de revisões antigas (indicado nas observações de
   cada registro). Valide no datasheet vigente antes de usar em produção ou auditoria.

## O que foi e o que não foi testado

O motor compila e passa em 19 testes (Kotlin 2.0.21, com um substituto do JUnit). As telas, o Update, o PDF,
o build Gradle e o workflow novo **não foram compilados nem executados**.
