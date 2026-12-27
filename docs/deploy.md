# Deploy e publicação

Guia para subir o Karter em produção (via Docker Compose) ou publicar a demonstração gratuita na nuvem usando **Neon** (PostgreSQL), **Render** (API Docker) e **Vercel** (Frontend React).

---

## 1. Stack completo com Docker Compose

O arquivo `docker-compose.prod.yml` sobe os três serviços prontos para produção:

- **`postgres`** (`postgres:17-alpine`): banco interno sem porta exposta para fora da rede Docker, com volume persistente `postgres-prod-data`.
- **`api`** (`./backend/Dockerfile`): imagem multi-stage com JDK/JRE 21 rodando como usuário sem privilégios (`appuser`).
- **`web`** (`./frontend/Dockerfile`): build estático do React servido por `nginx:1.27-alpine`, com proxy reverso de `/api/` e `/actuator/health` para a API.

### Passo a passo

1. Crie o arquivo `.env.prod` a partir do modelo e defina credenciais reais (o arquivo `.env.prod` é ignorado pelo Git):

```bash
cp .env.prod.example .env.prod
```

Edite `.env.prod` ajustando pelo menos:
- `DB_USER` e `DB_PASSWORD`: usuário e senha fortes do PostgreSQL.
- `ADMIN_NOME`, `ADMIN_EMAIL` e `ADMIN_SENHA`: administrador inicial criado automaticamente se o banco ainda não tiver usuários.
- `COOKIE_SECURE`: defina `true` sempre que publicar atrás de HTTPS (proxy reverso com TLS, como Caddy, Nginx ou Cloudflare). Em testes locais por HTTP puro, mantenha `false`.
- `SPRING_PROFILES_ACTIVE`: use `prod` para ambiente real ou `prod,demo` para subir em modo demonstração (com dados fictícios e reset automático diário).
- `VITE_DEMO_MODE`: use `true` junto com `SPRING_PROFILES_ACTIVE=prod,demo` para exibir os atalhos de acesso demo na tela de login.

2. Suba o stack construindo as imagens:

```bash
docker compose -f docker-compose.prod.yml --env-file .env.prod up -d --build
```

3. Verifique se todos os containers estão saudáveis:

```bash
docker compose -f docker-compose.prod.yml ps
curl -fsS http://localhost:8081/actuator/health
```

A aplicação fica acessível em `http://localhost:8081` (ou na porta definida em `WEB_PORT`).

### Atualização e encerramento

```bash
# Parar containers mantendo os dados do PostgreSQL
docker compose -f docker-compose.prod.yml down

# Recriar imagens após atualização de código
docker compose -f docker-compose.prod.yml --env-file .env.prod up -d --build
```

> Atenção: `docker compose -f docker-compose.prod.yml down -v` apaga também o volume `postgres-prod-data` e remove todos os dados do banco.

---

## 2. Demo gratuita na nuvem (Neon + Render + Vercel)

Esta arquitetura permite manter uma demonstração pública sem custo fixo:

```
Navegador ──HTTPS──▶ Vercel (Frontend + proxy /api/*) ──HTTPS──▶ Render (API Docker) ──TLS──▶ Neon (PostgreSQL)
```

O proxy definido em `frontend/vercel.json` encaminha `/api/:path*` para a API no Render, fazendo o navegador enxergar frontend e backend sob a mesma origem. Assim, os cookies de sessão (`HttpOnly`, `SameSite=Lax`, `Secure`) e a proteção CSRF (`XSRF-TOKEN`) funcionam sem configuração de CORS nem relaxamento de segurança.

### Passo 1 — Banco PostgreSQL no Neon

1. Crie uma conta e um novo projeto em [neon.tech](https://neon.tech) (plano gratuito).
2. No painel do projeto, abra **Connection Details**, **desmarque "Connection pooling"** (use o endpoint **Direct**, sem `-pooler`, para que o Flyway e o Hibernate funcionem sem conflito de advisory locks/prepared statements) e anote o host, o nome do banco, o usuário e a senha.
3. Monte as três variáveis que a API espera:
   - `DB_URL`: converta a string do Neon para o formato **JDBC**, sem usuário e senha na URL:
     ```text
     jdbc:postgresql://<host-do-neon>/<nome-do-banco>?sslmode=require
     ```
   - `DB_USER`: usuário informado pelo Neon.
   - `DB_PASSWORD`: senha informada pelo Neon.

> Dica: não cole `postgresql://user:pass@host/db` diretamente em `DB_URL`. O driver JDBC do PostgreSQL exige o prefixo `jdbc:postgresql://` e credenciais separadas em `DB_USER` e `DB_PASSWORD`.

### Passo 2 — API Docker no Render

O repositório já traz o Blueprint `render.yaml` na raiz, pré-configurado com:
- serviço `karter-api` (`runtime: docker`, `plan: free`, `healthCheckPath: /actuator/health`);
- `SPRING_PROFILES_ACTIVE=prod,demo`, `COOKIE_SECURE=true`, `SWAGGER_ENABLED=true` e `SESSION_TIMEOUT=8h`;
- `DB_URL`, `DB_USER` e `DB_PASSWORD` marcados com `sync: false` para preenchimento seguro no painel.

1. Acesse [dashboard.render.com](https://dashboard.render.com) → **New** → **Blueprint**.
2. Conecte o repositório do GitHub e selecione a branch desejada.
3. Quando o Render pedir as variáveis com `sync: false`, preencha `DB_URL`, `DB_USER` e `DB_PASSWORD` com os valores do Neon.
4. Aguarde o build da imagem Docker e o primeiro boot (as migrations do Flyway e os dados fictícios da demo rodam automaticamente).
5. Confirme que o serviço está no ar acessando `https://<seu-servico>.onrender.com/actuator/health` (deve retornar `{"status":"UP"}`).

### Passo 3 — Frontend React na Vercel

1. Acesse [vercel.com](https://vercel.com) → **Add New…** → **Project** e importe o mesmo repositório.
2. Em **Root Directory**, selecione `frontend`.
3. Em **Environment Variables**, adicione:
   - `VITE_DEMO_MODE` = `true`
4. Verifique o arquivo `frontend/vercel.json`:
   - Ele aponta `/api/:path*` para `https://karter-api.onrender.com/api/:path*`.
   - **Se o seu serviço no Render recebeu outro nome/URL**, atualize o campo `destination` em `frontend/vercel.json` para a URL real do seu serviço antes de concluir o deploy.
5. Clique em **Deploy** e teste o login acessando a URL gerada pela Vercel.

### Passo 4 — Reduzir o cold start da demo (keepalive no GitHub Actions)

O workflow `.github/workflows/demo-keepalive.yml` já vem ativo no repositório:
- De segunda a sábado, das 08h às 20h (BRT), faz `GET /actuator/health/liveness` a cada 10 minutos para manter o container do **Render** acordado sem consultar o PostgreSQL (preservando a cota gratuita de compute do **Neon**).
- A cada 3 dias (ou ao rodar manualmente), valida também `GET /actuator/health` completo.

Ele usa `https://karter-api.onrender.com` por padrão. Se a sua API tem outra URL, crie a variável `DEMO_API_URL` em **Settings → Secrets and variables → Actions → Variables**.

**Não conte só com ele:** o GitHub atrasa e pula agendamentos (em dezembro de 2026 rodou cerca de 4 vezes por dia, em vez de a cada 10 minutos) e os desativa após 60 dias sem atividade em repositório público. Para manter a demo realmente acordada, use um serviço gratuito de monitoramento, como o UptimeRobot, chamando `/actuator/health/liveness` a cada 5 minutos (rota que não consulta o banco).

---

## Notas sobre o ambiente de demonstração

- **Cold start do Render (plano gratuito):** após cerca de 15 minutos sem requisições, a instância da API hiberna. A primeira requisição depois disso espera o container acordar; em dezembro de 2026, antes do cache de classes, isso levava **mais de 3 minutos**, porque o plano tem só 0,1 CPU e o início da API consome muita CPU. O `backend/Dockerfile` gera um cache de classes (AppCDS) no build e limita a JVM ao compilador rápido (C1) para reduzir esse tempo (de 312 s para 90 s em teste local com 0,1 CPU). A tela de espera mostra os segundos decorridos, tenta de novo sozinha até 2 vezes (cada tentativa espera até 90 s) e só então exibe um erro com **Tentar novamente**.
- **Reset automático diário:** quando a API roda com o perfil `demo`, os dados do banco são restaurados para o estado inicial fictício todos os dias às **03:00 (horário de Brasília / BRT)**.
- **Credenciais da demonstração:** `admin@karter.dev` (administrador) e `funcionario@karter.dev` (funcionário), ambos com senha `karter123`. Com `VITE_DEMO_MODE=true`, a tela de login exibe botões para testar esses perfis diretamente. No perfil `demo`, essas duas contas padrão ficam protegidas contra alteração de senha, edição ou desativação (`409 Conflict`), enquanto novos usuários cadastrados durante os testes podem ser editados e alterar a própria senha normalmente.
