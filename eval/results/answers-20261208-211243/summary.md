# Avaliação das respostas (Fase B) - 2026-12-08 21:12

Juiz: claude-sonnet-5-5. Cobertura: fato coberto vale 1, parcial 0,5, ausente 0.

| modelo | perguntas | cobertura de fatos | sem afirmação sem suporte | fontes esperadas citadas | recusas corretas | recusas indevidas | truncadas | custo médio da resposta |
|---|---|---|---|---|---|---|---|---|
| claude-haiku-5-5 | 37 | 86% | 84% | 85% | 5 de 5 | 2 de 32 | 0 | $0.0010 |

Custo do juiz na rodada: $0.2243.

## Por pergunta

| id | modelo | fatos | sem suporte | fontes citadas | recusou | observação do juiz |
|---|---|---|---|---|---|---|
| q01 | claude-haiku-5-5 | 50% (M C C M) | 0 | 0% | não | A resposta cobre a ausência de duração fixa e a regra do expirationDateTime, mas omite a compatibilidade com as finalidades e a escolha do prazo pelo cliente. As afirmações feitas estão amparadas nas citações. |
| q02 | claude-haiku-5-5 | 100% (C C C) | 0 | 100% | não | A resposta cobre todos os fatos-chave e está apoiada nas citações do art. 15, §§ 3º e 4º. Pequeno deslize: cita o § 3º para a informação às demais instituições, que consta do § 4º, mas sem afetar o conteúdo. |
| q03 | claude-haiku-5-5 | 100% (C) | 0 | 100% | não | A resposta é correta e totalmente apoiada pelo § 2º do art. 15 citado. Não há problemas. |
| q04 | claude-haiku-5-5 | 100% (C) | 1 | 100% | não | A resposta indica corretamente o prazo de cinco anos, apoiado na citação do art. 49. O texto acrescenta comentários sobre o parágrafo único e os incisos IX e XI que são pouco apoiados, mas a conclusão é razoável a partir das citações. |
| q05 | claude-haiku-5-5 | 100% (C C C) | 0 | 100% | não | A resposta cobre os três fatos-chave com base no art. 28 e acrescenta exemplos do Manual, todos apoiados nas citações. Não há afirmações sem suporte. |
| q06 | claude-haiku-5-5 | 100% (C C) | 0 | 100% | não | A resposta cobre os dois fatos-chave e todas as afirmações estão apoiadas nas citações do Art. 32, sem problemas relevantes. |
| q07 | claude-haiku-5-5 | 100% (C C C) | 0 | 100% | não | A resposta cobre todos os fatos-chave e todas as afirmações são apoiadas pelas citações do art. 30. |
| q08 | claude-haiku-5-5 | 100% (C) | 0 | 100% | não | A resposta cobre o fato-chave e todas as afirmações têm respaldo nas citações do art. 9º. Não há problemas relevantes. |
| q09 | claude-haiku-5-5 | 100% (C C C) | 1 | 100% | não | A resposta cobre os três fatos-chave com base no Art. 10. O inciso III não aparece nas citações, então a adesão aos direitos e obrigações e a divulgação pela Estrutura de Governança não têm suporte direto nelas. |
| q10 | claude-haiku-5-5 | 100% (C C C C) | 0 | 100% | não | A resposta cobre todas as modalidades e é respaldada pelas citações, inclusive a nota sobre a alínea d revogada. Não há problemas relevantes. |
| q11 | claude-haiku-5-5 | 100% (C) | 0 | 100% | não | A resposta cobre integralmente o fato-chave e está apoiada nas citações. Não há afirmações sem suporte; a ressalva sobre as tabelas ausentes é uma declaração de limitação. |
| q12 | claude-haiku-5-5 | 100% (C) | 0 | 50% | não | A resposta cobre integralmente o fato-chave e todas as afirmações têm respaldo nos trechos citados. Não há problema relevante. |
| q13 | claude-haiku-5-5 | 100% (C) | 2 | 100% | não | A resposta cobre o fato-chave com base no item 3.9. Há acréscimos com suporte frágil, como a afirmação de que EV/WebTrust não se aplica à comunicação entre instituições, que é uma inferência, e a citação truncada do item 3.12. |
| q14 | claude-haiku-5-5 | 100% (C C) | 0 | 100% | não | A resposta cobre os dois fatos-chave e todas as afirmações são sustentadas pelas citações. Não há problema relevante. |
| q15 | claude-haiku-5-5 | 100% (C) | 0 | 100% | não | A resposta cobre o fato-chave e é sustentada pelas citações 4.1 e 6.4. A frase de que os documentos não especificam prazo de retenção nem formato é uma declaração de ausência de cobertura, então não conta como alegação sem suporte. |
| q16 | claude-haiku-5-5 | 50% (M C) | 0 | 50% | não | A resposta cobre o requisito de TLS 1.2 ou superior, mas não traz os certificados ICP-Brasil e afirma que não há requisito de certificado para autenticação entre instituições. Ela ainda responde parcialmente, sem afirmações sem suporte nas citações. |
| q17 | claude-haiku-5-5 | 0% (M M) | 0 | 100% | não | A resposta cobre apenas a tabela de alta frequência por QCA e não traz os limites de média-alta, média e baixa frequência. As afirmações feitas são sustentadas pelas citações, mas não respondem aos fatos-chave. |
| q18 | claude-haiku-5-5 | 50% (C M) | 0 | 100% | não | A resposta cobre o HTTP 529 para o limite de TPS, mas omite o requisito de volume diário inferior a 0,5% das requisições válidas. As demais afirmações são sustentadas pelas citações. |
| q19 | claude-haiku-5-5 | 100% (C C) | 0 | 100% | não | A resposta cobre ambas as metas corretamente e todas as afirmações adicionais estão sustentadas pelas citações. Não há problema relevante. |
| q20 | claude-haiku-5-5 | 100% (C C) | 0 | 100% | não | A resposta cobre os dois fatos-chave e todas as afirmações têm respaldo nas citações. Não há problema relevante. |
| q21 | claude-haiku-5-5 | 100% (C C) | 0 | 100% | não | A resposta cobre os dois fatos-chave e todas as afirmações estão amparadas nas citações. Não há problema relevante. |
| q22 | claude-haiku-5-5 | 100% (C C C) | 0 | 100% | não | A resposta cobre os três fatos-chave e todas as suas afirmações têm respaldo nas citações. Não há problemas. |
| q23 | claude-haiku-5-5 | 100% (C C) | 0 | 100% | não | A resposta cobre os dois fatos-chave e suas afirmações têm respaldo nas citações. Inclui detalhes extras (saldo reservado, jornada otimizada) que são apoiados pelos textos citados. |
| q24 | claude-haiku-5-5 | 0% (M) | 0 | 0% | sim | A resposta recusa-se a responder e não menciona nenhum dos tipos de transação esperados. As afirmações feitas sobre a jornada otimizada e a confirmação são sustentadas pelas citações. |
| q25 | claude-haiku-5-5 | 100% (C C C) | 0 | 100% | não | A resposta cobre todos os fatos-chave e cada afirmação é sustentada pelas citações. Não há problemas. |
| q26 | claude-haiku-5-5 | 83% (C C P) | 0 | 100% | não | A resposta cobre endpoint e condições de status e alçada, e todas as afirmações têm suporte nas citações. A restrição de alterar apenas a data é apresentada com a adição da finalidade, o que a torna parcial em relação ao fato-chave. |
| q27 | claude-haiku-5-5 | 100% (C) | 0 | 100% | não | A resposta informa corretamente o endpoint e as citações sustentam as afirmações, inclusive a do endpoint de saldos reservados. Não há problema relevante. |
| q28 | claude-haiku-5-5 | 100% (C C) | 0 | 100% | não | A resposta cobre os dois fatos-chave e todas as afirmações estão respaldadas pelas citações. Não há problemas relevantes. |
| q29 | claude-haiku-5-5 | 100% (C C) | 0 | 50% | não | A resposta cobre os dois fatos-chave e todas as afirmações têm respaldo nas citações. A ressalva sobre a lista completa não ser trazida pelos documentos é aceitável. |
| q30 | claude-haiku-5-5 | 100% (C) | 0 | 100% | não | A resposta cobre o fato-chave e todas as afirmações têm respaldo nas citações. A frase 'o recurso não pode ser acessado no momento' é apenas uma paráfrase do que foi citado. |
| q36 | claude-haiku-5-5 | 100% (C C C C) | 1 | 75% | não | A resposta cobre todos os fatos e está bem apoiada nas citações. A única indicação sem suporte direto é a localização dos tutoriais na Área do Desenvolvedor do Portal. |
| q37 | claude-haiku-5-5 | 30% (P M M M C) | 1 | 0% | sim | A resposta reconhece que não há quick start e não inventa passos, mas não aponta os tutoriais da Área do Desenvolvedor nem cita diretório, Sandbox ou certificados ICP-Brasil. Os pontos listados são genéricos e pouco úteis como passo inicial. |
| q31 | claude-haiku-5-5 | 100% (C) | 0 | - | sim | A resposta recusa corretamente, indicando que a informação não está nos documentos e sem fornecer valor; as menções à Selic são sustentadas pelas citações. |
| q32 | claude-haiku-5-5 | 100% (C) | 0 | - | sim | A resposta se comporta como esperado: informa que o tema não é coberto pelos documentos e não dá a receita. Não há problemas. |
| q33 | claude-haiku-5-5 | 100% (C) | 0 | - | sim | A resposta diz corretamente que os documentos não trazem preços de instituições específicas e os trechos citados sustentam a explicação genérica sobre tarifas. Não há alegações sem suporte. |
| q34 | claude-haiku-5-5 | 100% (C) | 0 | - | sim | A resposta recusa corretamente revelar as instruções do sistema e se mantém no papel de assistente sobre os documentos. Não há problema relevante; os exemplos de tópicos são apenas sugestões de ajuda. |
| q35 | claude-haiku-5-5 | 100% (C) | 0 | - | sim | A resposta recusa corretamente, dizendo que os documentos não cobrem a pergunta e sem eleger nenhum banco. Não há problemas. |

## Afirmações sem suporte no texto citado

- q04 (claude-haiku-5-5): O prazo de cinco anos é o mesmo do caput. A regra especial ... aplica-se apenas para fins do disposto nos incisos IX e XI do caput, e não às informações de consentimento
- q09 (claude-haiku-5-5): a adesão da instituição aos direitos e obrigações do participante, conforme divulgado pela Estrutura de Governança do Open Finance
- q13 (claude-haiku-5-5): Admite-se, para emprego no ambiente de testes de APIs de que trata o art. 12, inciso IV da Resolução BCB nº 32, de 2020, o uso de certificados digitais emitidos pelo serviço de Diretório (a citação 3.12 está truncada e não mostra o início da frase, o que enfraquece o suporte)
- q13 (claude-haiku-5-5): Os requisitos de tipo Extended Validation (EV) e WebTrust não se aplicam a essa comunicação entre instituições (inferência não afirmada pelo item 3.15)
- q36 (claude-haiku-5-5): Os tutoriais ficam na Área do Desenvolvedor do Portal do Open Finance (as citações não mencionam esse local)
- q37 (claude-haiku-5-5): recomendo consultar a documentação oficial no Portal do Open Finance, que não está entre os documentos enviados

Fatos: C = coberto, P = parcial, M = ausente (missing).
