# Histórico, corpo e peso

O que o app mostra depois do treino e como cada número é calculado. XP e sequência estão em [gamificacao.md](gamificacao.md).

- [Histórico de sessões](#histórico-de-sessões)
- [Corpo](#corpo)
- [Peso corporal](#peso-corporal)
- [Onde fica no código](#onde-fica-no-código)

## Histórico de sessões

Lista os treinos concluídos e abandonados, do mais recente ao mais antigo, agrupados por mês.

**Resumo.** Soma treinos, tempo, séries e XP da semana (segunda a domingo) ou do mês atual. Só treinos concluídos entram, pela data de **início** no fuso do aparelho. O XP inclui bônus, desafios e conquistas.

**Cada treino** mostra:

| Dado | Cálculo |
| --- | --- |
| Duração | Do início ao fim, incluindo pausas |
| Séries | Concluídas; o drop-set conta uma |
| Carga (kg) | Soma de quilos × repetições das séries concluídas, com os drops |
| Reps | Só dos exercícios de peso corporal, que ficam fora da carga |
| XP | Séries, progresso e recordes; sequência, desafios e conquistas aparecem em selos separados |

**Apagar** é definitivo e estorna o XP do treino, menos o de desafios e conquistas (ver [Apagar um treino](gamificacao.md#apagar-um-treino)). A carga alvo que ele subiu e a rotação do plano não voltam.

## Corpo

Mostra quais grupos musculares foram treinados. Conta **todo treino concluído**, inclusive o que não rendeu XP.

### Como as séries são contadas

| Papel do músculo no exercício | A série conta | Exemplo |
| --- | --- | --- |
| Alvo | 1 | Peito no supino |
| Auxiliar que ajuda muito | 0,5 | Ombros e tríceps no supino |
| Auxiliar que ajuda pouco | 0,25 | Antebraço na rosca |
| Estabilizador | 0 | Posteriores no agachamento |

Três séries de supino valem 3 para peito, 1,5 para ombros e 1,5 para tríceps. Cada exercício tem um alvo e até 2 auxiliares; num exercício próprio, cada auxiliar vale 0,5. A classificação do catálogo está em [catalogo.md](catalogo.md).

### Frequência

Pinta cada grupo pelos dias desde o último treino. Um auxiliar de 0,5 conta como treinado; o de 0,25, não.

| Cor | Dias sem treinar |
| --- | --- |
| Em dia | até 4 |
| No mínimo | 5 a 7 |
| Parado | 8 ou mais |
| Nunca treinado | – |

A cor usa sempre o histórico inteiro. O período escolhido muda só as séries e as cargas mostradas.

### Volume

Pinta pela média de **séries por semana** no período: total do grupo, com os pesos acima, ÷ (dias do período ÷ 7).

| Faixa | Séries por semana |
| --- | --- |
| Pouco | menos de 5 |
| Moderado | 5 a menos de 10 |
| Na faixa | 10 a 20 |
| Alto | mais de 20 |

Volume precisa de um período com começo, por isso não tem "Tudo": ao entrar nele, o app escolhe 7 dias. Num período mais longo que o seu histórico, a média sai menor do que a real.

### Folha do grupo

Ao tocar num músculo: séries como alvo no período (sem os auxiliares), último treino e os exercícios, separados em alvo e auxiliar, com a maior carga e a mais recente.

- Treinado hoje ou ontem: avisa que o grupo ainda está em recuperação (48 h).
- 28 dias ou mais parado: avisa que a força começa a cair.

### Card da tela Hoje

Mostra o grupo parado há mais tempo entre os treinados nos **últimos 90 dias**, para não cobrar para sempre um grupo abandonado. Até 4 dias diz "Tudo em dia"; de 5 a 7, sugere treinar na semana; a partir de 8, chama de mais esquecido.

As faixas são referências gerais para treino de força (as fontes estão no app, em "Como os grupos são contados"), não uma prescrição.

## Peso corporal

- Uma pesagem por dia, de 20 a 400 kg, com até 2 casas. Registrar de novo no mesmo dia substitui.
- Dá para registrar uma data passada, nunca futura.
- **Variação:** diferença entre as duas últimas pesagens.
- **Gráfico:** 30 dias, 90 dias ou tudo.

### Tendência

O peso oscila de um dia para o outro com água e comida. A tendência é uma média móvel exponencial que suaviza isso: a cada dia, aproxima-se 10% do peso medido.

Com intervalo de *n* dias entre pesagens, o peso novo entra com `1 − 0,9^n`:

| Dias desde a última pesagem | Peso da pesagem nova |
| --- | --- |
| 1 | 10% |
| 7 | 52% |
| 15 | 79% |
| 30 | 96% |

**Exemplo.** Tendência em 80,0 kg e pesagem de 79,0 kg uma semana depois: 80,0 − 0,52 × 1,0 ≈ 79,5 kg.

Aparece a partir de 5 pesagens e usa sempre o histórico inteiro, mesmo com o gráfico em 30 dias.

### Lembrete de pesagem

Desligado por padrão; pode ser a cada 7, 15 ou 30 dias. É um **card na tela Hoje**, não uma notificação do Android: aparece quando não há pesagem ou a última tem esses dias ou mais. "Agora não" o esconde até o dia seguinte, só naquele aparelho.

### Uso no resto do app

O peso só entra na conquista "Mais forte que eu". Não muda XP, volume nem a carga dos exercícios de peso corporal.

## Onde fica no código

| O quê | API | App (trainingapp-web, `src/app`) |
| --- | --- | --- |
| Sessões | `GET /api/sessoes`, `service/SessaoService` | `historico/historico-tela.ts`, `historico/resumo.ts` |
| Corpo | `GET /api/maestria`, `domain/Maestria` | `historico/corpo/`, `core/dominio/maestria.ts` |
| Peso | `/api/peso`, `controller/PesoController` | `perfil/peso/`, `core/dominio/peso.ts` |

A API devolve as séries por exercício e os dias sem treino. O volume por semana, as faixas de cor e a tendência do peso são calculados no app. "Maestria" é o nome antigo da visão Corpo e continua na rota e no código.
