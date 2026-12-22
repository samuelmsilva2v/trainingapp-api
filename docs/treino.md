# Planos e treino: como a lógica funciona

Do plano ao treino concluído: rotação, valores sugeridos, drop-set, aumento da carga alvo e sincronização. O XP está em [gamificacao.md](gamificacao.md); o que se vê depois do treino, em [historico-corpo-e-peso.md](historico-corpo-e-peso.md).

- [Plano e rotação](#plano-e-rotação)
- [Carga](#carga)
- [Início do treino](#início-do-treino)
- [Durante o treino](#durante-o-treino)
- [Drop-set](#drop-set)
- [Carga alvo automática](#carga-alvo-automática)
- [Concluir ou abandonar](#concluir-ou-abandonar)
- [Mudanças no plano](#mudanças-no-plano)
- [Sincronização e treino sem internet](#sincronização-e-treino-sem-internet)
- [Plano compartilhado](#plano-compartilhado)
- [Limites](#limites)

## Plano e rotação

Um plano é uma lista ordenada de dias (A, B, C...), **sem dia da semana**. Cada dia tem exercícios em ordem, com séries, repetições mínimas e máximas, carga alvo e descanso (os dois últimos opcionais).

- Só um plano fica ativo por vez, e é dele que sai o treino da tela Hoje. O primeiro plano criado nasce ativo.
- Excluir o plano ativo ativa o mais recente entre os que sobram. O histórico não muda.
- Concluir o treino de um dia faz do **dia seguinte a ele** o próximo, e o último volta ao primeiro. Abandonar não avança.
- "Escolher outro dia" muda o próximo dia, e a rotação segue a partir dele. Não é possível com um treino em andamento.

## Carga

A carga é em quilos, com até 2 casas, e representa a **soma das anilhas, sem a barra**: 20 kg de cada lado são 40 kg.

O botão +/− anda no passo escolhido nas configurações (1, 2,5 ou 5 kg; o padrão é 2,5) e encaixa nos múltiplos dele: com passo de 2,5, de 23 vai a 25 ou a 22,5.

Exercício de **peso corporal** tem só repetições: sem carga, sem carga alvo e sem drop-set.

## Início do treino

O treino guarda uma **cópia** dos nomes e metas do dia. Editar ou excluir o plano depois não altera o histórico.

Cada série já vem preenchida, na primeira opção que existir:

1. Se o último treino **fez a carga alvo subir**: a carga nova com as repetições mínimas.
2. As repetições e a carga da **mesma série** no último treino concluído do exercício, de preferência no mesmo plano, senão em qualquer outro. Se agora há mais séries, as que sobram repetem a última.
3. Sem histórico: as repetições mínimas e a carga alvo do plano.

## Durante o treino

- **Editar uma série** repassa o valor novo às séries seguintes ainda não concluídas.
- **Concluir uma série** exige pelo menos 1 repetição e inicia o descanso, se o exercício tiver um.
- **Trocar** e **remover** um exercício só são possíveis antes da primeira série concluída dele.
- **Trocar** mantém as séries e o descanso, tira a carga alvo e usa as cargas do último treino do exercício novo.
- **Adicionar** põe o exercício depois do atual, com 3 séries de 8 a 12 e 90 s de descanso.
- Concluir a última série que faltava abre o resumo do treino.

Tudo isso vale só para o treino em andamento. Levar para o plano é uma decisão do fim (ver [Mudanças no plano](#mudanças-no-plano)).

## Drop-set

É uma série com etapas seguidas, com menos carga e sem descanso entre elas. Tem de 2 a 4 etapas, contando a primeira; no banco são a série normal mais 1 a 3 linhas `DROP`.

- **Repetições sugeridas:** 2 a mais por etapa (6, 8, 10).
- **Carga sugerida:** 80% da etapa anterior, no múltiplo de 5 mais próximo e sempre abaixo dela (100, 80, 65, 50).
- O drop-set inteiro tem **um check** e conta como **uma série** em todo o app.
- O volume soma todas as etapas, e qualquer etapa pode bater recorde.
- Drop sem repetição não conta.

## Carga alvo automática

Ao concluir o treino, a API pode subir a carga alvo no plano, sempre para um múltiplo de 5 kg. É a dupla progressão: primeiro sobem as repetições, depois a carga.

Todas as séries da meta precisam estar concluídas, e uma destas regras tem de valer para **todas** as séries concluídas:

| Situação | Novo alvo | Exemplo (meta de 8 a 12) |
| --- | --- | --- |
| No **máximo** da faixa, com o alvo ou mais | Próximo múltiplo de 5 acima da menor carga | Alvo 20, fez 12 × 20: vai a 25 |
| **Acima** do alvo, com o mínimo da faixa ou mais | A menor carga, arredondada para cima ao múltiplo de 5 | Alvo 20, fez 8 × 22,5: vai a 25 |

- O alvo nunca desce sozinho.
- Ficam de fora: exercício sem carga alvo, peso corporal e as etapas de drop (só a 1ª conta).
- Exercício trocado, ou com o alvo editado no plano durante o treino, não muda.
- O treino concluído guarda o alvo antigo.

No app, o alvo fica verde quando a regra fecha, e o resultado lista "Novos alvos no plano".

## Concluir ou abandonar

| | Concluir | Abandonar |
| --- | --- | --- |
| Aparece no histórico | Sim | Sim, se teve série feita |
| Avança a rotação | Sim | Não |
| Rende XP | Se for o [treino válido](gamificacao.md#quando-um-treino-rende-xp) do dia | Não |
| Sobe a carga alvo | Sim | Não |
| Vira o "último treino" dos exercícios | Sim | Não |
| Conta no mapa do corpo | Sim | Não |

O app exige pelo menos 1 série para concluir. Um treino abandonado sem nenhuma série é apagado.

Depois de encerrado, o treino não muda mais; só pode ser apagado. Não há registro retroativo: a API recusa um treino iniciado há mais de 24 horas.

## Mudanças no plano

Se a estrutura do treino mudou, o resultado oferece levar as mudanças para o dia do plano: trocas, número de séries, drop-set, exercícios adicionados ou removidos e a ordem. Com "Salvar mudanças do treino no plano" ligado, isso é feito sem perguntar.

- Repetições, carga alvo e descanso continuam os do plano. O exercício trocado perde a carga alvo.
- Exercício adicionado só vai para o plano se teve série concluída.
- Se o dia foi editado no plano durante o treino, o app pode não oferecer as mudanças.

## Sincronização e treino sem internet

O app gera os ids e envia o **treino inteiro** a cada mudança (`PUT /api/sessoes/{id}`). Reenviar o mesmo treino não duplica nada.

- Cada mudança fica também no aparelho. Sem rede, o treino continua e é enviado quando a conexão volta ou o app abre.
- **Iniciar** um treino precisa de internet; continuar e concluir, não.
- Vale a última escrita (`atualizadoEm`). Uma escrita mais antiga, ou a edição de um treino já encerrado, recebe `409` com a versão da API, que o app adota.
- Há no máximo um treino em andamento por usuário, garantido por restrição no banco.
- Se a API recusar um treino feito sem internet (por exemplo, enviado mais de 24 h depois do início), o app avisa que ele não foi salvo.
- Sair da conta apaga o treino guardado no aparelho; o app pede confirmação se ele ainda não foi enviado.

## Plano compartilhado

Compartilhar grava uma **cópia** do plano, sem as cargas alvo, e gera um link. Cada toque cria um link novo, que não acompanha edições futuras, não vence e não pode ser revogado (excluir a conta apaga os links).

Quem abre precisa estar logado, vê a prévia com o primeiro nome do autor e pode salvar o plano como seu. Exercício próprio do autor vira exercício próprio de quem salva, ou reaproveita um de mesmo nome.

## Limites

| O quê | Limite |
| --- | --- |
| Planos por usuário | 50 |
| Exercícios próprios por usuário | 200 |
| Dias por plano | 14 |
| Exercícios por dia ou treino | 30 |
| Séries por exercício | 20 |
| Repetições da meta | 1 a 100 |
| Carga | 1.000 kg |
| Descanso | 30 min |
| Drops por série | 3 |

## Onde fica no código

| O quê | API | App (trainingapp-web, `src/app`) |
| --- | --- | --- |
| Planos | `service/PlanoService` | `planos/` |
| Treino, rotação e validações | `service/SessaoService` | `treino/`, `core/dominio/treino-store.ts` |
| Drop-set e edição de séries | `domain/Blocos` | `core/dominio/series.ts` |
| Carga alvo | `domain/Alvos` | `novoAlvo` em `core/dominio/series.ts` |
| Troca e adição de exercício | – | `treino/troca.ts` |
| Mudanças no plano | – | `core/dominio/plano-sessao.ts` |
| Compartilhamento | `service/CompartilhamentoService` | `planos/compartilhado/` |

A regra da carga alvo existe nos dois lados: mudou na API, mude no app.
