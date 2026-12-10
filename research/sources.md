# Fontes

## Regra de uso

1. Preferir documento original a notícia sobre o documento.
2. Toda fonte precisa de URL e data.
3. Fonte que não abriu não é fonte: registrar "não verificado".
4. Nunca citar texto que não foi lido.
5. Nada de assinatura paga. Se o conteúdo exigir login, marcar e seguir.

## Estado das ferramentas de pesquisa (09/12/2026)

| Ferramenta | Estado | Consequência |
|---|---|---|
| `websearch` | HTTP 402 — pagamento exigido | **desligada**; não usar |
| `webfetch` | operante | método principal |
| Acesso a PDF | não nativo no modelo | extração local por `pypdf`/`pymupdf`/OCR |
| Lattes | não renderiza por requisição | usar o PDF do titular |

## Fontes primárias — mercado editorial

| Fonte | URL | O que fornece | Estado |
|---|---|---|---|
| PublishNews | https://www.publishnews.com.br/ | notícias diárias, vagas, lançamentos, mais vendidos | `OK`, lido em 09/12/2026 |
| PublishNews — Empregos | https://www.publishnews.com.br/empregos/ | vagas com data, local e modalidade | `OK`, lido em 09/12/2026 |
| PublishNews — Estágios | https://www.publishnews.com.br/empregos/?area=estagios | filtro de estágio | `OK` |
| SNEL | https://snel.org.br/ | pesquisas setoriais, dados de produção | `OK` |
| CBL | https://cbl.org.br/ | direitos autorais, cadeia do livro | `OK` |
| Revista ABRALIC | https://revistaabralic.com.br/ | artigos de comparada | `OK` |

## Fontes primárias — academia

| Fonte | URL | O que fornece | Estado |
|---|---|---|---|
| FFLCH-USP | https://fflch.usp.br/ | editais, eventos, estágios, disciplinas | `OK` |
| ABRALIC | https://abralic.org.br/ | congresso, anais, chamadas | `OK`, lido em 09/12/2026 |
| ABRALIN | https://abralin.org/ | linguística, eventos | `OK` |
| ANPOLL | https://anpoll.org.br/2022/ | GTs, pós-graduação | `OK` |
| ABRAPT | https://abrapt.org.br/ | tradução, congresso | `OK` |
| Biblioteca Nacional | https://bn.gov.br/ | acervo, prêmios, editais | `OK*` (403 a bot) |
| SciELO | https://www.scielo.br/ | artigos de acesso aberto | `OK` |
| FAPESP | https://fapesp.br/ | bolsas, auxílios | `OK` |
| CNPq | https://www.gov.br/cnpq/pt-br | IC, PIBIC | `OK` |

## Fontes primárias — instituições culturais

| Fonte | URL | O que fornece | Estado |
|---|---|---|---|
| IIC São Paulo | https://iicsanpaolo.esteri.it/pt/ | agenda, cursos de italiano, biblioteca, propostas de eventos | `OK`, lido em 09/12/2026 |
| Cervantes São Paulo | https://saopaulo.cervantes.es/br/default.shtm | cursos, biblioteca, cultura | `OK` (a rota `/pt/` retorna 404) |
| Instituto Camões | https://instituto-camoes.pt/ | língua portuguesa, leitorados | `OK` |
| Itaú Cultural | https://www.itaucultural.org.br/ | programação, editais | `OK` |
| Sesc SP | https://www.sescsp.org.br/ | programação, literatura, mediação | `OK` |
| Casa das Rosas | https://casadasrosas.org.br/ | poesia, oficinas | `OK` |
| Museu da Língua Portuguesa | https://www.museudalinguaportuguesa.org.br/ | língua, mediação | `OK` |
| IMS | https://ims.com.br/ | literatura, acervo, revista | `OK` |

## Fontes secundárias

| Fonte | Uso | Cuidado |
|---|---|---|
| LinkedIn (leitura manual) | identificar cargo e instituição | não raspar; não automatizar; conferir data |
| Lattes de terceiros | verificar formação e linha | consulta pública, mas frequentemente desatualizada |
| Enciclopédias e resenhas | contexto inicial | nunca citar como autoridade final |

## Fontes a evitar

- Agregadores de vaga que pedem assinatura.
- Sites que reproduzem notícia sem link para a original.
- "Rankings" de editoras sem metodologia.
- Perfis anônimos como fonte de fato sobre pessoa.

## Cadência de verificação

| Rotina | Frequência | Fontes |
|---|---|---|
| Notícias do setor | diária (relatório) | PublishNews |
| Vagas | 2× por semana | PublishNews Empregos, LinkedIn manual |
| Eventos acadêmicos | semanal | FFLCH, ABRALIC, ABRALIN, ABRAPT |
| Cultura em SP | quinzenal | IIC, Cervantes, Sesc, Casa das Rosas, Itaú Cultural |
| Domínios e links | mensal | todos os desta lista |
