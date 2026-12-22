# Gamificação: XP, nível, sequência, recordes, desafios e conquistas

Tudo é calculado na API, ao concluir o treino. O app só mostra uma estimativa do XP das séries durante o treino; o valor que vale é o da API.

- [Quando um treino rende XP](#quando-um-treino-rende-xp)
- [XP das séries](#xp-das-séries)
- [Progresso e recorde](#progresso-e-recorde)
- [Nível e título](#nível-e-título)
- [Sequência e congelamentos](#sequência-e-congelamentos)
- [Desafios da semana](#desafios-da-semana)
- [Conquistas](#conquistas)
- [Apagar um treino](#apagar-um-treino)
- [Como fica gravado](#como-fica-gravado)

## Quando um treino rende XP

O **treino válido** é o primeiro treino do dia concluído com **3 séries ou mais**. Só ele rende XP de séries, progresso, recorde e sequência, e só ele conta como dia treinado.

- O dia é o da **conclusão**, no fuso da API (`TZ=America/Sao_Paulo` em produção). Um treino que começa às 23h30 e termina à 0h20 conta no dia seguinte.
- Um treino concluído com 1 ou 2 séries não ocupa a vaga: o próximo treino do dia ainda pode ser o válido.
- Treino abandonado nunca rende XP.
- Um treino não válido, mas concluído, continua valendo para o histórico, o mapa do corpo, as marcas de recorde e a carga alvo.

| Fonte | XP | Evento |
| --- | --- | --- |
| Série concluída | 6, 9 ou 12, pela dificuldade do exercício | `SERIES` |
| Drop concluído | +25% da base da série, por drop | `SERIES` |
| Série que supera o último treino | +50% da base | `PROGRESSO` |
| Recorde | +25 por exercício | `RECORDE` |
| Sequência | 5 × (dias − 1), até 50 | `STREAK` |
| Desafio da semana | +20, +35 ou +60 | `DESAFIO` |
| Conquista | +25 a +200, uma vez | `CONQUISTA` |

## XP das séries

A base depende só da dificuldade (*tier*) do exercício. Carga, repetições e duração não mudam o valor.

| Dificuldade | Base | Regra do catálogo |
| --- | --- | --- |
| ★ | 6 | Isolado de grupo pequeno |
| ★★ | 9 | Multiarticular de grupo pequeno, ou isolado de grupo grande |
| ★★★ | 12 | Multiarticular de grupo grande |

As exceções à regra ficam em `tools/catalogo/tiers.txt` (ver [catalogo.md](catalogo.md)). Exercício próprio vale ★★.

- **Drop-set:** é uma série só. Uma série ★★★ com 2 drops vale 12 × 1,5 = 18.
- **Teto:** as 6 primeiras séries de cada exercício e as 35 primeiras do treino valem inteiro; as demais, metade (inclusive o bônus de progresso). Evita ganhar XP só acumulando séries.
- **Arredondamento:** por série, para o inteiro mais próximo.
- Série sem pelo menos 1 repetição não conta.

**Exemplo.** Um exercício ★★★ com 4 séries concluídas, 2 delas acima do último treino: 4 × 12 = 48 de séries, mais 2 × 6 = 12 de progresso. Total: 60 XP.

## Progresso e recorde

São bônus diferentes e podem sair juntos.

**Progresso** compara cada série com a **mesma série** (1ª com 1ª, 2ª com 2ª) do último treino concluído do exercício, em qualquer plano:

- mais carga, com as mesmas repetições ou mais; ou
- a mesma carga, com mais repetições.

No peso corporal valem só as repetições. No drop-set, compara-se a 1ª etapa.

**Recorde** compara a **maior carga** do exercício no treino com a maior de todos os treinos concluídos anteriores. Precisa de pelo menos 1 repetição, e cada etapa do drop-set concorre. No peso corporal, o recorde é o maior número de repetições numa série. A primeira vez que o exercício aparece não é recorde, porque não há marca a bater. Cada exercício dá no máximo um recorde por treino.

## Nível e título

O XP total para chegar ao nível *n* é `100 × n^1,5`, arredondado para cima. Todos começam no nível 1.

| Nível | XP total | Título |
| --- | --- | --- |
| 1 | 0 | Iniciante |
| 2 | 283 | Iniciante |
| 3 | 520 | Iniciante |
| 5 | 1.119 | Dedicado |
| 10 | 3.163 | Atleta |
| 20 | 8.945 | Veterano |
| 30 | 16.432 | Elite |
| 50 | 35.356 | Lenda |

O título vale até o próximo da tabela. Não há nível máximo. O nível é sempre derivado do XP total, então ele cai se o XP cair ao apagar um treino.

## Sequência e congelamentos

A sequência (*streak*) conta **dias treinados**, não dias corridos: quem treina segunda, quarta e sexta tem 3 dias de sequência.

- **Folga:** até 2 dias seguidos sem treinar não quebram a sequência.
- **Congelamento:** protege a sequência quando ela ia quebrar. Cada um cobre mais 2 dias e é gasto sozinho.
- **Como ganhar:** o primeiro vem depois de 7 dias treinados; o segundo, depois de mais 14. O máximo é 2 guardados.
- **Depois de usar:** a contagem para o próximo recomeça. Com nenhum guardado são 7 dias treinados; com um, 14.
- **Se quebrar:** a sequência volta a zero, e os congelamentos e a contagem se perdem. A melhor sequência continua registrada.

O que acontece com quem treinou por último numa segunda-feira:

| Volta a treinar até | Dias parado | Congelamentos gastos |
| --- | --- | --- |
| Quinta | 2 | 0 |
| Sábado | 4 | 1 |
| Segunda seguinte | 6 | 2 |
| Terça seguinte | 7 | Quebra, mesmo com 2 |

**Bônus de XP:** a partir do 2º dia, cada treino válido credita `5 × (dias − 1)`: +5 no 2º dia, +10 no 3º, até o teto de +50 no 11º.

Sequência e congelamentos não são gravados: são recalculados a partir dos dias treinados a cada consulta.

## Desafios da semana

A semana vai de segunda a domingo. Cada pessoa recebe três desafios, um de cada dificuldade: ★ (+20 XP), ★★ (+35) e ★★★ (+60). Só treinos válidos contam, e o XP entra no treino que cumpre a meta, uma vez por semana.

| Tema | ★ | ★★ | ★★★ |
| --- | --- | --- | --- |
| Treinos na semana | 3 | 4 | 5 |
| Dias seguidos | 2 | – | 3 |
| Séries na semana | 30 | 60 | 80 |
| Séries num só treino | – | 25 | – |
| Grupos diferentes | 3 | 5 | 6 |
| Treinos superando o anterior | 1 | 2 | 3 |
| Carga levantada | 5 t | 10 t | 25 t |
| Treinos com pernas | 1 | 2 | 3 |
| Recordes | – | 1 | 3 |
| Tempo na semana | 3 h | 4 h | – |
| Tempo num só treino | – | – | 1 h |
| Treinos completos | 1 | 3 | 5 |
| Exercício nunca feito | 1 | – | – |
| Treinar sábado ou domingo | – | sim | – |

- **Grupos** são seis: peito, costas, ombros, braços (bíceps e tríceps), pernas (quadríceps, posteriores e glúteos) e abdômen. Vale só o grupo principal do exercício.
- **Treino completo:** todos os exercícios com pelo menos as séries da meta.
- **Superar o anterior:** o treino teve pelo menos uma série com bônus de progresso.
- **Carga** é quilos × repetições, sem peso corporal.

**Sorteio.** É determinístico por usuário e semana, sem gravar nada: cada dificuldade tira de uma lista embaralhada, que só recomeça depois de todos saírem. Não repete o desafio da semana anterior nem junta dois do mesmo tema na semana (tempo na semana e num só treino são o mesmo tema; séries, também).

Mudar a lista `Desafios.TODOS` ou a ordem dela pode mudar o sorteio da semana em curso. Os códigos ficam gravados em `EVENTO_XP`: não renomear.

## Conquistas

São 48 faixas em 21 famílias. Cada faixa credita XP uma vez, ao concluir o treino que a desbloqueia: 25, 50, 100, 150 e 200 da 1ª à 5ª faixa. Família de uma faixa só vale 50.

| Família | Metas |
| --- | --- |
| Constância | 1, 10, 50, 100 e 250 dias treinados |
| Sequência | 7, 30, 60 e 100 dias (vale a melhor) |
| Semanas firmes | 4, 12 e 26 semanas seguidas com 3 treinos ou mais |
| Recordes | 1, 10, 25 e 50 recordes |
| Recordes variados | recordes em 5, 10 e 25 exercícios diferentes |
| Nível | 5, 10, 20 e 30 |
| Volume total | 10, 100 e 1.000 toneladas |
| Variedade | 20, 50 e 100 exercícios diferentes |
| Drop-set | 1, 25 e 100 drop-sets |
| Reps de peso corporal | 500, 2.000 e 10.000 |
| Série longa | 20, 35 e 50 reps numa série de peso corporal |
| De volta | voltar depois de 14 dias ou mais parado |
| Dia inspirado | 3 recordes no mesmo treino |
| Treino pesado | 10 t num treino |
| Corpo completo | os seis grupos dos desafios na mesma semana |
| Rotação completa | todos os dias de um plano (2 ou mais) em sequência, na ordem |
| Clube dos 100 kg | uma série com 100 kg ou mais em exercício de barra |
| Mais forte que eu | uma série em exercício de barra com carga igual ou maior que o peso corporal |

**Mais forte que eu** usa a última pesagem até o dia do treino; sem pesagem, não desbloqueia (ver [historico-corpo-e-peso.md](historico-corpo-e-peso.md#peso-corporal)).

**Secretas.** Três famílias só aparecem no app depois de conquistadas: Madrugador (terminar antes das 6h), Coruja (terminar depois das 22h) e Ano novo (treinar em 1º de janeiro). Elas aceitam qualquer treino concluído, mesmo sem ser válido.

O nível e as conquistas se alimentam: o XP de uma conquista pode subir o nível e liberar outra no mesmo treino.

## Apagar um treino

- O XP de séries, progresso, recordes e sequência daquele treino é estornado.
- O XP de **desafios e conquistas fica**, e a conquista continua desbloqueada.
- Se havia outro treino concluído no mesmo dia com 3 séries ou mais, ele passa a ser o válido e recebe o XP.
- Se não havia, o dia deixa de contar, e a sequência pode diminuir ou quebrar.
- Os outros treinos não são recalculados.

## Como fica gravado

`EVENTO_XP` é um registro que só cresce: estorno é um evento negativo, nunca uma exclusão (a exceção é excluir a conta). O XP total é a soma dos pontos.

- `DIA_UNICO`, único por usuário, garante um só treino com XP por dia, mesmo com dois envios ao mesmo tempo.
- `CODIGO`, único por usuário, garante que cada conquista e cada desafio da semana (`SERIES_30:2026-W52`) credite uma vez.
- Mudar uma regra vale dali em diante: eventos antigos não são recalculados.

| O quê | Onde |
| --- | --- |
| Valores, nível, títulos e sequência | `domain/RegrasGamificacao` |
| XP das séries e tetos | `domain/Blocos` |
| Desafios | `domain/Desafios` |
| Conquistas | `domain/Conquistas` e `domain/HistoricoTreinos` |
| Crédito, estorno e resumo | `service/GamificacaoService` |
| Consulta | `GET /api/gamificacao` |
| Estimativa durante o treino, no app | `src/app/treino/xp-ao-vivo.ts` (trainingapp-web) |

Mudou o valor das séries, os tetos, o progresso ou a curva de nível na API? Mude também o `xp-ao-vivo.ts`.
