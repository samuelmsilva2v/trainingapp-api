# Catálogo de exercícios

O catálogo (876 exercícios) vem do [free-exercise-db](https://github.com/yuhonas/free-exercise-db) (Unlicense), com nomes traduzidos para português. O arquivo `src/main/resources/catalogo/exercicios.json` é gerado e importado na inicialização de forma idempotente, usando o `slug` (id do free-exercise-db) como chave.

Para regenerar (requer Node 20+), depois de editar as traduções em `tools/catalogo/traducoes-*.txt` (`Nome em inglês | Nome em português`):

```bash
node tools/catalogo/gerar-catalogo.mjs
```

O script falha, sem gravar nada, se faltar tradução, sobrar tradução, houver nome repetido ou um músculo/equipamento sem mapeamento.

**Repetidos:** `tools/catalogo/repetidos.txt` lista os exercícios do dataset que repetem outro (mesmo movimento com outro nome, outra pegada ou base, versão sentada, ou com correntes/elásticos/blocos), no formato `slug oculto | slug que fica`. O gerador grava `repetidoDe` e o importador os deixa fora da busca; quem já os tem num plano ou no histórico continua usando normalmente. Para trazer um de volta, apague a linha e regenere.

**Ocultos:** `tools/catalogo/ocultos.txt` lista, um slug por linha, os que saem da busca sem repetir outro: pouco conhecidos, técnicos demais, de equipamento raro ou contraindicados (atrás da nuca, supino no pescoço). O efeito é o mesmo dos repetidos. Com as duas listas e as categorias ocultas, a busca tem 259 exercícios.

**Busca:** `GET /api/exercicios?busca=` aceita as palavras em qualquer ordem, no singular ou plural, o grupo muscular ("bíceps") e apelidos de academia ("voador", "avanço"), e põe primeiro os nomes que começam pela busca. Apelido novo entra em `APELIDOS`, em `domain/BuscaExercicio`.

**Tiers:** cada exercício tem um tier de 1 a 3 estrelas (demanda física), que define o XP base da série (6, 9 ou 12). O gerador aplica uma regra pelo `mechanic` do dataset e pelo grupo (multiarticular de grupo grande = 3; multiarticular de grupo pequeno ou isolado de grupo grande = 2; isolado de grupo pequeno = 1) e `tools/catalogo/tiers.txt` lista só as exceções, no formato `slug | tier`. O gerador recusa exceção igual à regra; a de exercício fora da busca vale, porque quem já o usa continua ganhando XP. Para mudar o tier de um exercício, edite o arquivo e regenere; o importador atualiza pelo `slug` na próxima subida.

**Grupos secundários:** além do grupo principal (o alvo, que vale 1 série na maestria), cada exercício tem até 2 secundários, os sinergistas, com peso 0,5 (ajudam muito e crescem de forma documentada, como o ombro no supino) ou 0,25 (ajudam pouco, como o antebraço na rosca). Estabilizadores, que só seguram a posição, não contam (os posteriores no agachamento). O gerador aplica uma regra por grupo principal e `mechanic` (`secundariosPelaRegra` em `gerar-catalogo.mjs`; isoladores ficam só com o alvo, salvo as roscas), e `tools/catalogo/grupos.txt` lista as exceções no formato `slug | PRINCIPAL, GRUPO:0.5, GRUPO:0.25`, que substituem a regra inteira e podem trocar o principal (o terra passou de Lombar para Glúteos). O critério se apoia em ExRx, Kubo 2019, Plotkin 2023 e Pelland 2024. O importador grava os secundários em `GRUPO_SECUNDARIO` pelo `slug` e só reescreve a lista quando ela mudou.

**Fotos:** o free-exercise-db tem 2 fotos por exercício (posição inicial e final), em `<slug>/0.jpg` e `<slug>/1.jpg`. Não há coluna no banco: as URLs são montadas a partir do `slug` e de `trainingapp.catalogo.imagens-url` (jsDelivr fixado num commit do dataset) e vêm na lista `imagens` dos exercícios, dos itens do plano e da sessão. Exercício próprio devolve `imagens: []`, e 3 exercícios do dataset não têm foto (a URL dá 404 e o front esconde a imagem). Para hospedar as fotos por conta própria, troque só essa URL base.
