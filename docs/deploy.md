# Deploy (VM com Docker)

Uma VM Linux só, com três contêineres (`compose.prod.yaml`): **Caddy** (HTTPS automático com Let's Encrypt; passa `/api/*` para a API, serve as páginas dos links dos e-mails, `publico/confirmar-email.html` e `publico/redefinir-senha.html`, e a do link de plano compartilhado, `publico/compartilhado.html` em `/compartilhado/<token>`, o `publico/assetlinks.json` em `/.well-known/assetlinks.json`, que faz o app Android abrir os links dos e-mails, e responde 404 no resto), a **API** e o **Postgres** (volume `dados`). Só o Caddy expõe portas (80 e 443).

1. **VM:** qualquer Linux com Docker (`curl -fsSL https://get.docker.com | sh`) e 2 GB de RAM ou mais para compilar ali (o build do Maven pede memória). Abra as portas 80 e 443 no firewall do provedor (na Oracle Cloud também na *Security List* da VCN e no `iptables` da imagem).
2. **Domínio:** crie um subdomínio gratuito em [duckdns.org](https://www.duckdns.org) (ex.: `treino.duckdns.org`) apontando para o IP público da VM, ou use um domínio seu com um registro A.
3. **Código:** `git clone https://github.com/samuelmsilva2v/trainingapp-api.git` (o front não vai na imagem).
4. **Configuração:** `cd trainingapp-api && cp .env.example .env` e preencha o `.env` (domínio, senha do Postgres, chave JWT, e-mails permitidos, Google e SMTP; veja "Variáveis de ambiente" abaixo).
5. **Subir:** `docker compose -f compose.prod.yaml up -d --build`. O Flyway cria o schema na primeira subida e o catálogo é importado em seguida. `docker compose -f compose.prod.yaml logs -f app` mostra o log.
6. **Atualizar:** a esteira abaixo faz isso a cada push na `master`. À mão, numa VM que compila: `git pull` e repetir o comando do passo 5.

**Fim da versão web (web#56):** o login do Google não usa mais o client secret. Na VM, apague a linha `TRAININGAPP_AUTH_GOOGLE_CLIENT_SECRET` do `.env` e revogue o segredo no Google Cloud (*Clientes* > cliente web > *Segredos do cliente*); o client id web continua, é o `serverClientId` do Credential Manager.

**VM pequena (ex.: Oracle AMD Micro, 1 GB):** não compile na VM. Crie 2 GB de swap e copie para ela só `compose.prod.yaml`, `Caddyfile`, `deploy.sh`, a pasta `publico/` e `.env`; a imagem vem pronta do GHCR (veja a esteira). No `.env` dessa VM, `JAVA_TOOL_OPTIONS=-XX:MaxRAMPercentage=50 -XX:+UseSerialGC` reduz o uso de memória da JVM.

## Esteira (GitHub Actions)

`.github/workflows/deploy.yml`, a cada push na `master` (menos mudança só em `.md`):

1. **secrets:** o gitleaks varre o histórico inteiro atrás de segredos (o binário é conferido pelo SHA-256 do release).
2. **test:** os testes da API (no H2). Se os testes da API falharem, os `surefire-reports` ficam 7 dias como artefato da execução.
3. **publish:** monta a imagem (`linux/amd64`) e a envia para `ghcr.io/samuelmsilva2v/trainingapp-app`, com as tags `latest` e o SHA do commit da API. A imagem leva a versão `<sha>-<id da execução>`, que a API devolve em `GET /api/auth/config` (`versao`), e o label `org.opencontainers.image.revision`. O pacote tem de estar **público** (Package settings → Change visibility), senão a VM não consegue baixar.
4. **deploy:** entra na VM por SSH, que roda `~/trainingapp/deploy.sh`: `docker compose pull app`, `up -d --no-build app` e espera o app responder por até 3 min. Se não responder, o script volta para a imagem anterior e falha. Depois a esteira confere, por até 3 min, se `GET /api/auth/config` devolve a versão desta execução: o contêiner antigo também responderia, então só responder não prova o deploy.

As ações vão fixadas pelo SHA do commit, com a versão num comentário; para atualizar uma: `gh api repos/<dono>/<ação>/commits/<tag> --jq .sha`.

O repositório do app tem o próprio `ci.yml` (testes e build) e a esteira de release do APK; ele não entra no deploy.

**Secrets do repositório da API:** `VM_SSH_KEY` (chave privada só do deploy), `VM_HOST`, `VM_USER` e `VM_KNOWN_HOSTS` (a linha do host em `known_hosts`, para o runner não aceitar qualquer servidor). Na VM, a chave pública entra em `~/.ssh/authorized_keys` presa ao script, então um vazamento do secret não dá shell:

```
restrict,command="/home/ubuntu/trainingapp/deploy.sh" ssh-ed25519 AAAA... github-actions-deploy
```

**Voltar a uma versão:** na VM, edite a tag do `image:` do `app` em `compose.prod.yaml` para o SHA desejado e rode `docker compose -f compose.prod.yaml up -d --no-build app`. Enquanto o `image:` estiver fixo num SHA, os deploys seguintes falham no teste de fumaça (a versão no ar não muda): volte para `:latest` depois da correção. Mudanças em `compose.prod.yaml`, no `Caddyfile`, em `publico/` ou no `deploy.sh` não vão sozinhas: copie para `~/trainingapp/` na VM à mão (o `deploy.sh` com permissão de execução).

**Trocar de VM:** só os secrets `VM_HOST`, `VM_KNOWN_HOSTS` (e a chave, se gerar outra) e o `URL` do teste de fumaça no `deploy.yml`. Se a nova for ARM, troque `platforms` no job `publish`.

O fuso do contêiner é `America/Sao_Paulo` (define o "dia" do treino e do streak). Backup do banco (rode também por cron, ex.: diário):

```bash
docker compose -f compose.prod.yaml exec -T postgres pg_dump -U trainingapp trainingapp | gzip > ~/backup-$(date +%F).sql.gz
```

O backup fica no mesmo disco da VM: não protege contra perder a VM. Copie os arquivos para outro lugar.

## Variáveis de ambiente

Sem o perfil `dev`, valem os padrões de produção de `application.properties`: o Flyway cria o schema, o Hibernate valida e o proxy reverso é respeitado (`X-Forwarded-*`). Ative o ambiente com `SPRING_PROFILES_ACTIVE=hm` ou `prod` (hoje só dão nome ao ambiente).

| Variável | Para quê |
| --- | --- |
| `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` | Banco Postgres |
| `TRAININGAPP_AUTH_JWT_SEGREDO` | Chave do access token (32+ caracteres, secreta); a API não sobe sem ela |
| `TRAININGAPP_AUTH_EMAILS_PERMITIDOS` | E-mails que podem entrar, separados por vírgula |
| `TRAININGAPP_AUTH_CADASTRO_ABERTO` | `true` deixa qualquer e-mail se cadastrar e entrar (a lista é ignorada); padrão `false` |
| `TRAININGAPP_AUTH_GOOGLE_CLIENT_ID` | Client id web do Google (vazio = sem botão do Google) |
| `TRAININGAPP_WEB_URL_BASE` | Endereço do app, usado nos links dos e-mails (ex.: `https://app.exemplo.com`) |
| `TRAININGAPP_CORS_ORIGENS` | Origens de fora que podem chamar a API (CORS, sem cookies), separadas por vírgula; padrão `https://localhost`, a origem do app Android |
| `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD` | SMTP (Gmail com senha de app, Brevo, Resend...) |
| `TRAININGAPP_EMAIL_REMETENTE` | Remetente, ex.: `TrainingApp <voce@gmail.com>` (obrigatório com SMTP) |
| `TRAININGAPP_FEEDBACK_EMAIL` | Para onde vão os relatos de bug e sugestões (`POST /api/feedback`); vazio = feedback desligado (o item some das Configurações e o `POST` dá 404) |
