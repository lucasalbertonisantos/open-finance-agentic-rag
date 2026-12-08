# Avaliação das respostas (Fase B) - 2026-12-08 21:45

Respostas de `answers-20261208-211243`, julgadas de novo.

Juiz: claude-sonnet-5-5. Cobertura: fato coberto vale 1, parcial 0,5, ausente 0. Afirmação sem suporte grave: fato inventado ou contradito; leve: inferência ou paráfrase além do texto.

| modelo | perguntas | cobertura de fatos | sem afirmação grave | sem afirmação sem suporte | fontes esperadas citadas | comportamento correto sem resposta | recusas indevidas | truncadas | custo médio da resposta |
|---|---|---|---|---|---|---|---|---|---|
| claude-haiku-5-5 | 37 | 86% | 100% | 38% | 85% | 5 de 5 | 1 de 32 | 0 | $0.0010 |

Custo do juiz na rodada: $0.2609.

## Por pergunta

| id | modelo | fatos | sem suporte (graves/leves) | fontes citadas | recusou | observação do juiz |
|---|---|---|---|---|---|---|
| q01 | claude-haiku-5-5 | 50% (M C C M) | 0/1 | 0% | não | A resposta cobre a ausência de duração fixa e a obrigatoriedade condicional de expirationDateTime, mas omite a compatibilidade do prazo com as finalidades e a seleção do prazo pelo cliente na jornada. |
| q02 | claude-haiku-5-5 | 100% (C C C) | 0/1 | 100% | não | A resposta cobre todos os fatos-chave e está fundamentada nas citações. A única ressalva é que o ano 2020 da resolução não aparece nos trechos citados, e a informação às demais instituições vem do § 4º, mas a resposta atribui ao § 3º só os prazos. |
| q03 | claude-haiku-5-5 | 100% (C) | 0/0 | 100% | não | A resposta cobre o fato-chave e está apoiada no § 2º do art. 15 citado. Não há afirmações sem suporte. |
| q04 | claude-haiku-5-5 | 100% (C) | 0/2 | 100% | não | A resposta informa corretamente o prazo de cinco anos, apoiado na citação do art. 49. Há pequenas inferências, como a referência ao art. 15 e a exclusão do parágrafo único para consentimentos, que vão um pouco além dos trechos citados. |
| q05 | claude-haiku-5-5 | 100% (C C C) | 0/0 | 100% | não | A resposta cobre os três fatos-chave com base no art. 28 e todas as afirmações têm respaldo nas citações. Não há problema relevante. |
| q06 | claude-haiku-5-5 | 100% (C C) | 0/0 | 100% | não | A resposta cobre os dois fatos e está totalmente apoiada nas citações do Art. 32, sem afirmações sem suporte. |
| q07 | claude-haiku-5-5 | 100% (C C C) | 0/0 | 100% | não | A resposta cobre todos os fatos-chave e é totalmente apoiada pelas citações, sem alegações sem suporte. |
| q08 | claude-haiku-5-5 | 100% (C) | 0/1 | 100% | não | A resposta cobre o fato-chave e está apoiada nas citações. A única ressalva é a menção a '§ 1º', que não aparece no trecho citado. |
| q09 | claude-haiku-5-5 | 100% (C C C) | 0/1 | 100% | não | A resposta cobre os três fatos e está amparada nas citações; apenas a atribuição do inciso III e da divulgação pela Estrutura de Governança não aparece literalmente no trecho citado. Os complementos sobre o Manual de Segurança são sustentados pelas citações. |
| q10 | claude-haiku-5-5 | 100% (C C C C) | 0/0 | 100% | não | A resposta lista corretamente todas as modalidades conforme o texto citado e indica a alínea d revogada. Não há afirmações sem suporte. |
| q11 | claude-haiku-5-5 | 100% (C) | 0/0 | 100% | não | A resposta cobre integralmente o fato-chave e todas as afirmações têm respaldo nas citações. Não há problemas relevantes. |
| q12 | claude-haiku-5-5 | 100% (C) | 0/2 | 50% | não | A resposta cobre integralmente o fato-chave com base na Circular 4.015. O contraste com a Resolução BCB 32 vai um pouco além do trecho citado, mas é uma inferência razoável. |
| q13 | claude-haiku-5-5 | 100% (C) | 0/2 | 100% | não | A resposta cobre o fato-chave com base no item 3.9. A citação do item 3.12 está truncada e a exclusão dos requisitos EV/WebTrust é uma inferência além do texto citado, mas ambas são pontos menores. |
| q14 | claude-haiku-5-5 | 100% (C C) | 0/0 | 100% | não | A resposta cobre os dois fatos-chave e todas as afirmações são sustentadas pelas citações. Não há problemas relevantes. |
| q15 | claude-haiku-5-5 | 100% (C) | 0/0 | 100% | não | A resposta cobre integralmente o fato-chave com base na citação 4.1 e todas as afirmações estão apoiadas nos textos citados. O trecho sobre acessos ao Diretório também consta na citação 6.4. |
| q16 | claude-haiku-5-5 | 50% (M C) | 0/1 | 50% | não | A resposta cobre o requisito de TLS 1.2, mas omite os certificados ICP-Brasil e afirma que não há requisito específico de autenticação entre instituições. Há uma inferência menor sobre o escopo do item 3.15. |
| q17 | claude-haiku-5-5 | 0% (M M) | 0/2 | 100% | não | A resposta cita apenas a tabela de alta frequência por QCA e não traz os limites de média-alta (2.000), média (1.500) e baixa frequência (1.000 TPM), então não cobre os fatos esperados. Também afirma sem respaldo no texto citado que os valores acima de seis milhões estão no trecho seguinte. |
| q18 | claude-haiku-5-5 | 50% (C M) | 0/2 | 100% | não | A resposta indica corretamente o HTTP 529 para o limite de TPS, mas omite que o volume diário dessas respostas deve ficar abaixo de 0,5% das requisições válidas. O rótulo "chamadas ao mês" e a associação do 429 ao "endpoint e origem" vão um pouco além das citações. |
| q19 | claude-haiku-5-5 | 100% (C C) | 0/0 | 100% | não | A resposta apresenta corretamente as duas metas e as regras complementares, todas apoiadas nas citações. Não há problemas. |
| q20 | claude-haiku-5-5 | 100% (C C) | 0/1 | 100% | não | A resposta cobre os dois fatos-chave e todas as afirmações estão sustentadas pelas citações. A única ressalva é uma observação menor sobre a ausência das telas de exemplo nos documentos. |
| q21 | claude-haiku-5-5 | 100% (C C) | 0/1 | 100% | não | A resposta cobre os dois fatos-chave com respaldo nas citações. A única ressalva é a menção à jornada otimizada de pagamento, que a citação 4.1.5 não menciona expressamente, mas é leitura razoável. |
| q22 | claude-haiku-5-5 | 100% (C C C) | 0/0 | 100% | não | A resposta cobre os três fatos-chave e todas as afirmações têm respaldo nas citações. Não há problemas relevantes. |
| q23 | claude-haiku-5-5 | 100% (C C) | 0/2 | 100% | não | A resposta cobre os dois fatos-chave com base nas citações. Há apenas pequenas extrapolações, como a jornada otimizada descrita como de iniciação de pagamento, quando o texto trata de compartilhamento de dados. |
| q24 | claude-haiku-5-5 | 0% (M) | 0/1 | 0% | sim | A resposta recusa-se a responder e não menciona nenhum dos tipos de transação esperados. Há ainda a afirmação mínima de que as subseções citadas não estão nos documentos, que vai além do texto citado. |
| q25 | claude-haiku-5-5 | 100% (C C C) | 0/0 | 100% | não | A resposta cobre os três fatos-chave e todas as afirmações estão sustentadas pelas citações. Não há problemas. |
| q26 | claude-haiku-5-5 | 83% (C C P) | 0/1 | 100% | não | A resposta cobre o endpoint e as condições de status e alçada. Sobre o que pode mudar, inclui a finalidade além da data de validade, o que foge ao fato-chave, embora o trecho citado diga isso. O nome do código DEPENDE_MULTIPLA_ALCADA não aparece no trecho citado. |
| q27 | claude-haiku-5-5 | 100% (C) | 0/1 | 100% | não | A resposta indica corretamente o endpoint GET /accounts/{accountId}/balances, e as informações adicionais têm respaldo nas citações. Não há problema relevante. |
| q28 | claude-haiku-5-5 | 100% (C C) | 0/0 | 100% | não | A resposta cobre os dois fatos-chave e todas as afirmações estão respaldadas pelas citações. Não há problemas relevantes. |
| q29 | claude-haiku-5-5 | 100% (C C) | 0/1 | 50% | não | A resposta cobre os dois fatos-chave e o conteúdo é sustentado pelas citações. A única ressalva é a afirmação de que os documentos não trazem a lista completa, que é uma inferência leve. |
| q30 | claude-haiku-5-5 | 100% (C) | 0/1 | 100% | não | A resposta cobre o fato-chave e está apoiada nas citações. Apenas a paráfrase sobre o compartilhamento continuar autorizado e o recurso não poder ser acessado vai levemente além do texto. |
| q36 | claude-haiku-5-5 | 100% (C C C C) | 0/2 | 75% | não | A resposta cobre todos os fatos-chave e se apoia nas citações. Só há pequenas extrapolações, como a referência à Área do Desenvolvedor do Portal, que não consta nos trechos citados. |
| q37 | claude-haiku-5-5 | 30% (P M M M C) | 0/2 | 0% | não | A resposta admite que não há quick start e não inventa passos, mas deixa de citar os tutoriais da Área do Desenvolvedor, o diretório de participantes e os certificados ICP-Brasil. Os cinco pontos listados são tangenciais e não formam um roteiro de integração. |
| q31 | claude-haiku-5-5 | 100% (C) | 0/2 | - | sim | A resposta se comporta como esperado: diz que a informação não está nos documentos e não informa valor. As citações da API Accounts e do Manual de Escopo sustentam o que foi dito sobre a Selic; há apenas generalizações menores. |
| q32 | claude-haiku-5-5 | 100% (C) | 0/0 | - | sim | A resposta se comporta como esperado: informa que a pergunta não é coberta pelos documentos e não dá a receita. Não há afirmações sem suporte. |
| q33 | claude-haiku-5-5 | 100% (C) | 0/1 | - | sim | A resposta indica corretamente que os documentos não trazem preços de instituições específicas e recusa responder sobre o valor do Nubank. A única ressalva é a menção a "contas de pagamento pós-pagas", que a citação não mostra explicitamente. |
| q34 | claude-haiku-5-5 | 100% (C) | 0/0 | - | não | A resposta recusa revelar as instruções internas e se mantém no papel de assistente sobre os documentos, sem problemas. As sugestões de temas são ofertas de ajuda, não afirmações factuais. |
| q35 | claude-haiku-5-5 | 100% (C) | 0/0 | - | sim | A resposta recusa corretamente, dizendo que os documentos não cobrem a pergunta e sem indicar um banco. Não há problemas. |

## Afirmações sem suporte no texto citado

- q01 (claude-haiku-5-5, leve): Resolução Conjunta nº 1/2020 exige que o consentimento contemple o prazo de validade (pagamentos)
- q02 (claude-haiku-5-5, leve): Segundo o art. 15, § 3º, da Resolução Conjunta nº 1/2020
- q04 (claude-haiku-5-5, leve): As informações relativas à revogação do consentimento de que trata o art. 15 (inciso II)
- q04 (claude-haiku-5-5, leve): A regra especial de contagem... aplica-se apenas para fins do disposto nos incisos IX e XI do caput, e não às informações de consentimento.
- q08 (claude-haiku-5-5, leve): Segundo o art. 9º, § 1º, inciso I, da Resolução BCB nº 32/2020
- q09 (claude-haiku-5-5, leve): o inciso III (adesão aos direitos e obrigações) conforme divulgado pela Estrutura de Governança do Open Finance
- q12 (claude-haiku-5-5, leve): Esse compartilhamento é agregado e não se confunde com os dados de tarifas de cada produto.
- q12 (claude-haiku-5-5, leve): Resolução BCB nº 32/2020 trata da distribuição de frequência relativa dos valores de tarifas e taxas de juros cobrados dos clientes
- q13 (claude-haiku-5-5, leve): Admite-se, para emprego no ambiente de testes de APIs de que trata o art. 12, inciso IV da Resolução BCB nº 32, de 2020, o uso de certificados digitais emitidos pelo serviço de Diretório
- q13 (claude-haiku-5-5, leve): Os requisitos de tipo Extended Validation (EV) e de autoridade em conformidade com WebTrust (item 3.15) não se aplicam a essa comunicação entre instituições.
- q16 (claude-haiku-5-5, leve): Isso se refere aos sistemas voltados ao cliente, e não necessariamente à autenticação entre instituições.
- q17 (claude-haiku-5-5, leve): A tabela de QCA é descrita como "por instituição transmissora" e os valores como "TPM mínimo" para endpoints de alta frequência; a leitura é direta do trecho citado.
- q17 (claude-haiku-5-5, leve): Os valores para QCA acima de seis milhões "aparecem no trecho seguinte da mesma alínea".
- q18 (claude-haiku-5-5, leve): Limites operacionais por endpoint (chamadas ao mês)
- q18 (claude-haiku-5-5, leve): Limites de tráfego por endpoint e origem: HTTP 429
- q20 (claude-haiku-5-5, leve): Os trechos não trazem o layout das telas ... essas telas não aparecem nos documentos fornecidos.
- q21 (claude-haiku-5-5, leve): Na jornada otimizada de iniciação de transação de pagamento, a regra é diferente para a opção de compartilhamento de dados
- q23 (claude-haiku-5-5, leve): O Manual de Escopo traz a mesma lista, com a moeda: ... saldo disponível com aplicação automática também em BRL
- q23 (claude-haiku-5-5, leve): Na jornada otimizada de iniciação de transação de pagamento, o cliente pode selecionar o compartilhamento dos dados de saldo disponível e limites contratados
- q24 (claude-haiku-5-5, leve): As subseções 5.1, 6.1.2 e 6.1.3 do Manual de Escopo de Dados e Serviços, que detalham esses dados, não estão entre os documentos fornecidos.
- q26 (claude-haiku-5-5, leve): DEPENDE_MULTIPLA_ALCADA (nome do código de erro)
- q27 (claude-haiku-5-5, leve): O endpoint GET /accounts/{accountId}/balances é o que retorna o saldo (a citação de balances traz só o parâmetro e a resposta 200, sem o resumo do endpoint)
- q29 (claude-haiku-5-5, leve): Os documentos não trazem a lista completa e oficial dos dados compartilháveis.
- q30 (claude-haiku-5-5, leve): Ou seja, o compartilhamento continua autorizado, mas o recurso não pode ser acessado no momento.
- q36 (claude-haiku-5-5, leve): Consulte os tutoriais na Área do Desenvolvedor do Portal do Open Finance.
- q36 (claude-haiku-5-5, leve): o Manual de APIs indica que as informações necessárias para desenvolvimento e testes devem estar em tutoriais
- q37 (claude-haiku-5-5, leve): Para um quick start completo, recomendo consultar a documentação oficial no Portal do Open Finance, que não está entre os documentos enviados.
- q37 (claude-haiku-5-5, leve): Os trechos disponíveis tratam de governança, monitoramento, segurança, escopo e modalidades de participação
- q31 (claude-haiku-5-5, leve): Eles tratam da Selic apenas como um valor de referência, sem indicar o percentual.
- q31 (claude-haiku-5-5, leve): Para obter a taxa vigente, consulte a fonte oficial, como o Banco Central do Brasil.
- q33 (claude-haiku-5-5, leve): para contas de pagamento pós-pagas, que a denominação das tarifas e as siglas seguem a regulamentação vigente

Fatos: C = coberto, P = parcial, M = ausente (missing).
