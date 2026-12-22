# TrainingApp API — back-end do app de treino
[🇺🇸 Read in English](#trainingapp-api--workout-app-back-end)

API do **TrainingApp**, um app Android para montar planos de treino, registrar séries, repetições e cargas e acompanhar a evolução, com XP, níveis, sequência, conquistas e desafios semanais. O app fica em [trainingapp-web](https://github.com/samuelmsilva2v/trainingapp-web).

| Hoje | Editor do plano | Treino em andamento |
| :---: | :---: | :---: |
| <img src="docs/prints/02-hoje.png" width="220" alt="Tela Hoje com o próximo treino da rotação"> | <img src="docs/prints/04-editor.png" width="220" alt="Editor do plano"> | <img src="docs/prints/06-treino.png" width="220" alt="Execução do treino com descanso"> |

## Stack

Java 21, Spring Boot 4.1 (MVC, Data JPA, Validation, Security, Mail), PostgreSQL com Flyway, H2 nos testes, Maven, Docker e GitHub Actions.

## Rodando localmente

Precisa de JDK 21 e Docker. Crie `dev.local.properties` na raiz do projeto (fora do git) com quem pode entrar; sem ele ninguém consegue se cadastrar:

```properties
trainingapp.auth.emails-permitidos=voce@gmail.com
# opcional: login com Google
trainingapp.auth.google-client-id=1234-abc.apps.googleusercontent.com
```

```bash
./mvnw spring-boot:run
```

O PostgreSQL e o Mailpit sobem junto pelo `compose.yaml`. Os e-mails de dev caem em http://localhost:8025 e a documentação das rotas fica em http://localhost:8080/swagger-ui.html.

## API

Fora de `/api/auth/**`, toda rota exige `Authorization: Bearer <token>`.

| Rota | O que faz |
| --- | --- |
| `/api/auth` | Cadastro, login (senha ou Google), renovação da sessão, senha e exclusão da conta |
| `/api/perfil`, `/api/peso` | Nome, foto, tema e registro de peso corporal |
| `/api/exercicios` | Busca no catálogo e exercícios próprios |
| `/api/planos`, `/api/compartilhados` | Planos com rotação de dias (A/B/C) e compartilhamento por link |
| `/api/hoje`, `/api/sessoes` | Próximo treino, treino em andamento e histórico |
| `/api/gamificacao`, `/api/maestria` | XP, nível, sequência, conquistas, desafios e volume por grupo muscular |
| `/api/feedback` | Relatos de bug e sugestões |

## Como funciona

- **Treino:** o app gera os ids e reenvia o treino inteiro (`PUT` idempotente), o que permite treinar sem internet. O treino guarda uma cópia das metas, então editar o plano não muda o histórico.
- **XP:** calculado só no servidor. Cada série vale 6, 9 ou 12 pela dificuldade do exercício, com bônus por progresso, recorde e sequência de dias. As regras ficam no pacote `domain`.
- **Catálogo:** 876 exercícios do [free-exercise-db](https://github.com/yuhonas/free-exercise-db) traduzidos, dos quais 259 aparecem na busca, que entende apelidos ("voador") e grupo muscular ("bíceps").

## Testes

```bash
./mvnw clean verify
```

Rodam no H2, sem Docker. O build falha com cobertura abaixo de 95% das instruções ou 85% dos branches.

## Deploy

Cada push na `master` testa, publica a imagem no GHCR e atualiza a VM, que roda Caddy, API e PostgreSQL com Docker Compose.

## Mais detalhes

- [Planos e treino: rotação, drop-set, carga alvo e sincronização](docs/treino.md)
- [Gamificação: XP, nível, sequência, desafios e conquistas](docs/gamificacao.md)
- [Histórico, corpo e peso](docs/historico-corpo-e-peso.md)
- [Deploy, variáveis de ambiente, rollback e backup](docs/deploy.md)
- [Login, sessão, limites e client id do Google](docs/login.md)
- [Catálogo: traduções, repetidos, ocultos e dificuldade](docs/catalogo.md)

## Licença

[MIT](LICENSE)

---

# TrainingApp API — workout app back-end
[🇧🇷 Leia em Português](#trainingapp-api--back-end-do-app-de-treino)

API for **TrainingApp**, an Android app to build workout plans, log sets, reps and weights, and track progress, with XP, levels, streaks, achievements and weekly challenges. The app lives in [trainingapp-web](https://github.com/samuelmsilva2v/trainingapp-web). Its interface is in Brazilian Portuguese only.

| Today | Plan editor | Workout in progress |
| :---: | :---: | :---: |
| <img src="docs/prints/02-hoje.png" width="220" alt="Today screen with the next workout in the rotation"> | <img src="docs/prints/04-editor.png" width="220" alt="Plan editor"> | <img src="docs/prints/06-treino.png" width="220" alt="Workout in progress with rest timer"> |

## Stack

Java 21, Spring Boot 4.1 (MVC, Data JPA, Validation, Security, Mail), PostgreSQL with Flyway, H2 for tests, Maven, Docker and GitHub Actions.

## Running locally

You need JDK 21 and Docker. Create `dev.local.properties` in the project root (git-ignored) listing who can sign in; without it nobody can register:

```properties
trainingapp.auth.emails-permitidos=you@gmail.com
# optional: Google sign-in
trainingapp.auth.google-client-id=1234-abc.apps.googleusercontent.com
```

```bash
./mvnw spring-boot:run
```

PostgreSQL and Mailpit start along with it from `compose.yaml`. Dev emails land in http://localhost:8025 and the route documentation is at http://localhost:8080/swagger-ui.html.

## API

Every route outside `/api/auth/**` requires `Authorization: Bearer <token>`.

| Route | What it does |
| --- | --- |
| `/api/auth` | Sign-up, login (password or Google), session refresh, password and account deletion |
| `/api/perfil`, `/api/peso` | Name, photo, theme and body weight log |
| `/api/exercicios` | Catalog search and custom exercises |
| `/api/planos`, `/api/compartilhados` | Plans with rotating days (A/B/C) and sharing by link |
| `/api/hoje`, `/api/sessoes` | Next workout, workout in progress and history |
| `/api/gamificacao`, `/api/maestria` | XP, level, streak, achievements, challenges and volume per muscle group |
| `/api/feedback` | Bug reports and suggestions |

## How it works

- **Workouts:** the app generates the ids and resends the whole workout (idempotent `PUT`), which makes offline training possible. A workout keeps a copy of its targets, so editing the plan never changes history.
- **XP:** computed on the server only. Each set is worth 6, 9 or 12 depending on the exercise difficulty, plus bonuses for progress, records and streaks. The rules live in the `domain` package.
- **Catalog:** 876 exercises from [free-exercise-db](https://github.com/yuhonas/free-exercise-db) translated to Portuguese, 259 of them searchable. Search understands gym nicknames and muscle groups.

## Tests

```bash
./mvnw clean verify
```

They run on H2, no Docker needed. The build fails below 95% instruction or 85% branch coverage.

## Deploy

Each push to `master` runs the tests, publishes the image to GHCR and updates the VM, which runs Caddy, the API and PostgreSQL with Docker Compose.

## More details (in Portuguese)

- [Plans and workouts: rotation, drop sets, target load and sync](docs/treino.md)
- [Gamification: XP, level, streak, challenges and achievements](docs/gamificacao.md)
- [History, body and weight](docs/historico-corpo-e-peso.md)
- [Deploy, environment variables, rollback and backup](docs/deploy.md)
- [Login, session, limits and Google client id](docs/login.md)
- [Catalog: translations, duplicates, hidden exercises and difficulty](docs/catalogo.md)

## License

[MIT](LICENSE)
