# Karter

**Sistema web completo para gestão de locadoras de veículos** — controle operacional de clientes, frota, disponibilidade, locações, devoluções, financeiro e indicadores gerenciais, com autenticação por sessão, controle de acesso por perfil e arquitetura pronta para produção.

**Português** | [English](README.en.md)

[![Demo Online](https://img.shields.io/badge/Demo-Online-16A34A?logo=vercel&logoColor=white)](https://karter-tau.vercel.app)
[![CI](https://github.com/isaquearauj/karter/actions/workflows/ci.yml/badge.svg)](https://github.com/isaquearauj/karter/actions/workflows/ci.yml)
![Java 21](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot 4](https://img.shields.io/badge/Spring_Boot-4.1-6DB33F?logo=springboot&logoColor=white)
![React 19](https://img.shields.io/badge/React-19-61DAFB?logo=react&logoColor=111827)
![TypeScript](https://img.shields.io/badge/TypeScript-Strict-3178C6?logo=typescript&logoColor=white)
![PostgreSQL 17](https://img.shields.io/badge/PostgreSQL-17-4169E1?logo=postgresql&logoColor=white)
[![License: MIT](https://img.shields.io/badge/License-MIT-2563EB.svg)](LICENSE)

---

## Visão geral

O **Karter** centraliza a rotina administrativa e operacional de uma locadora de veículos em uma única aplicação web: do cadastro de clientes e veículos à checagem rápida da frota livre, abertura de contratos, cálculo automatizado de devoluções (no prazo, antecipadas ou em atraso), conciliação financeira com receita automática e leitura executiva por indicadores.

O projeto nasceu como trabalho em equipe na disciplina de **Processos e Desenvolvimento de Software**, conduzido com **Scrum**, backlog de histórias e revisão de código por pull requests. Após a conclusão do backlog acadêmico, foi evoluído para um padrão pronto para produção com autenticação por sessão `HttpOnly` + proteção CSRF para SPA, autorização baseada em perfis (`ADMIN` e `FUNCIONARIO`), gestão de usuários, containerização Docker multi-stage, modo demonstração e pipeline de CI no GitHub Actions.

![Painel de indicadores do Karter — taxa de ocupação da frota, locações ativas e em atraso, resultado financeiro e gráfico de 6 meses](docs/screenshots/painel.png)
*Painel gerencial com taxa de ocupação da frota, locações ativas/atrasadas, saldo do período e evolução financeira dos últimos 6 meses.*

---

## Demonstração e acesso

**Acesse a demonstração online:** [https://karter-tau.vercel.app](https://karter-tau.vercel.app) *(hospedada em **Vercel** + **Render** + **Neon**; documentação da API em [Swagger UI](https://karter-api.onrender.com/swagger-ui.html))*

O Karter roda em modo demonstração (`SPRING_PROFILES_ACTIVE=prod,demo` + `VITE_DEMO_MODE=true`), com acesso em 1 clique na tela de login, cadastro público de novas contas (`FUNCIONARIO`) e reset diário automático. O passo a passo completo de publicação está em [docs/deploy.md](docs/deploy.md).

### Contas de demonstração e desenvolvimento

| Perfil | E-mail | Senha | Acesso liberado |
| --- | --- | --- | --- |
| **Administrador (`ADMIN`)** | `admin@karter.dev` | `karter123` | Todos os módulos, incluindo Painel de indicadores, Financeiro e Gestão de usuários |
| **Funcionário (`FUNCIONARIO`)** | `funcionario@karter.dev` | `karter123` | Operação diária: Clientes, Veículos, Disponibilidade da frota, Locações e Devoluções |

> **Notas do ambiente de demonstração (`demo`):**
> - Os dados fictícios são restaurados automaticamente todos os dias às **03:00 (horário de Brasília / BRT)** para manter o ambiente limpo.
> - Na publicação gratuita no **Render**, a API hiberna após ~15 minutos sem uso; a primeira requisição após esse período leva cerca de **50 segundos** (*cold start*) até o container acordar.

---

## Capturas de tela

| Tela de login (com acesso rápido demo) | Locações e devoluções |
| :---: | :---: |
| ![Tela de login com acesso rápido demo](docs/screenshots/login.png) | ![Gestão de locações e devoluções](docs/screenshots/locacoes.png) |
| **Controle financeiro (receitas, despesas e saldo)** | **Gestão de usuários e perfis de acesso** |
| ![Controle financeiro — receitas, despesas e saldo](docs/screenshots/financeiro.png) | ![Gestão de usuários e controle de acesso por perfil](docs/screenshots/usuarios.png) |

---

## Funcionalidades

- **Painel de indicadores (`ADMIN`):** taxa de ocupação da frota, distribuição dos veículos por situação, locações ativas e em atraso, receitas, despesas, resultado líquido no período filtrado e comparativo mensal de 6 meses.
- **Clientes:** cadastro, edição, exclusão e listagem paginada com busca e validação de unicidade para CPF e e-mail (no service e no banco).
- **Veículos:** gestão completa da frota com filtros por categoria (`Econômico`, `Hatch`, `Sedan`, `SUV`, `Utilitário`) e situação (`Disponível`, `Alugado`, `Em manutenção`), com validação de placa única.
- **Disponibilidade da frota:** visão dedicada para consulta rápida de veículos prontos para locação, com filtro por categoria e busca por modelo ou placa.
- **Locações e devoluções:** abertura de locações com *snapshot* do valor da diária, sinalização de atrasos, histórico filtrado e registro de devolução com cálculo automático do valor final (no prazo, antecipada ou com diárias extras/multa por atraso), liberando automaticamente o veículo para `Disponível`.
- **Financeiro (`ADMIN`):** lançamentos manuais de receitas e despesas por categoria, resumo de entradas, saídas e saldo do período, e criação transacional de receita automática ao concluir uma devolução (protegida contra exclusão manual).
- **Autenticação, perfis e gestão de usuários (`ADMIN` / `FUNCIONARIO`):** login por sessão, troca da própria senha, controle de acesso por perfil em rotas de API e interface, e painel administrativo para criar, editar, ativar/desativar usuários e redefinir senhas.

---

## Arquitetura e decisões técnicas

```mermaid
flowchart LR
    BROWSER["Navegador\n(SPA React 19)"]
    PROXY["Proxy mesma origem\nVercel / Nginx / Vite\n(/api/*)"]
    API["Spring Boot 4 (Java 21)\nSecurity + Módulos de Domínio\n+ Actuator"]
    DB[("PostgreSQL 17\n+ Flyway")]

    BROWSER -- "HTTPS + Cookie HttpOnly\n+ X-XSRF-TOKEN" --> PROXY
    PROXY -- "REST / JSON" --> API
    API -- "Spring Data JPA / JDBC" --> DB
```

Os diagramas UML completos de **classes**, **componentes** e **implantação** estão em [docs/diagramas/README.md](docs/diagramas/README.md).

### Decisões de engenharia

- **Sessão `HttpOnly` + CSRF SPA em vez de JWT em `localStorage`:** frontend e backend operam sob a mesma origem via proxy reverso (Vite em dev, Nginx no Docker Compose, Vercel na nuvem). O identificador de sessão fica em cookie `HttpOnly` + `SameSite=Lax` (e `Secure` em HTTPS), eliminando roubo de credencial via XSS, permitindo revogação efetiva no servidor e rotacionando o ID da sessão e o token CSRF (`XSRF-TOKEN` / `X-XSRF-TOKEN`) no login, logout e troca de senha.
- **Revogação imediata sem estado compartilhado em memória:** a tabela `usuario` mantém a coluna `versao_sessao`, incrementada sempre que um administrador desativa a conta, altera o perfil ou redefine a senha. O filtro `ValidacaoSessaoFilter` valida essa versão a cada requisição autenticada e derruba imediatamente sessões antigas com `401`.
- **Defesa em profundidade na autenticação:** senhas armazenadas exclusivamente em hash BCrypt com verificação em tempo constante (evitando enumeração de contas por resposta ou tempo), validação explícita do teto de 72 bytes UTF-8 do BCrypt, proteção contra força bruta com cache LRU `O(1)` de capacidade fixa contra esgotamento de memória (OOM) — retornando `429` após 5 falhas consecutivas por 15 minutos — e respostas de erro padronizadas em **Problem Details (RFC 9457)** em toda a API.
- **Integridade de domínio e financeiro:** cada locação registra um *snapshot* do `valorDiaria` na retirada para preservar o histórico contratual mesmo após reajustes na frota. A devolução calcula automaticamente o valor final (no prazo, antecipada ou atrasada), libera o veículo e gera, na mesma transação, um lançamento financeiro automático vinculado à locação e bloqueado para exclusão manual.
- **Arquitetura vertical modular e Design System restrito:** o código é organizado por módulo de negócio e espelhado entre `backend/src/main/java/br/com/karter/<modulo>` e `frontend/src/features/<modulo>`, com separação rígida `Controller → Service → Repository` e exposição exclusiva via DTOs (`record`). No frontend, toda tela é composta por blocos reutilizáveis (`PageHeader`, `DataTable`, `FormModal`, `ConfirmDialog`) e tokens CSS sem cores fixas.
- **Testes reais com PostgreSQL em CI:** **269 testes automatizados** executados a cada pull request no GitHub Actions — **147 no backend** (JUnit 5, Mockito e testes de integração com **Testcontainers PostgreSQL 17** validando migrations Flyway, constraints, segurança e regras de negócio) e **122 no frontend** (Vitest e Testing Library), acompanhados de verificação estrita de tipos (`tsc`) e lint (`oxlint`).

---

## Stack tecnológica

| Camada | Tecnologias |
| --- | --- |
| **Backend** | Java 21, Spring Boot 4.1 (Web MVC, Security, Data JPA, Validation, Actuator), Flyway, springdoc OpenAPI (Swagger UI) |
| **Banco de Dados** | PostgreSQL 17, migrations versionadas com Flyway (`ddl-auto: validate`) |
| **Frontend** | React 19, TypeScript, Vite 8, Tailwind CSS v4, shadcn/ui (Radix UI), React Router, TanStack Query, React Hook Form, Zod |
| **Infraestrutura / DevOps** | Docker (builds multi-stage não-root), Docker Compose, Nginx 1.27, GitHub Actions CI, Render Blueprint (`render.yaml`), Vercel (`frontend/vercel.json`) |
| **Qualidade e Testes** | JUnit 5, Mockito, Testcontainers PostgreSQL, Vitest, Testing Library, `oxlint`, TypeScript `tsc -b` |

---

## Como rodar

### Opção A — Stack completo com Docker (produção / demonstração)

Requisitos: Docker com Compose v2.

```bash
# 1. Crie o arquivo de ambiente a partir do modelo e ajuste as credenciais
cp .env.prod.example .env.prod

# 2. Suba PostgreSQL, API e Nginx (frontend + proxy /api)
docker compose -f docker-compose.prod.yml --env-file .env.prod up -d --build

# 3. Verifique a saúde da API
curl -fsS http://localhost:8081/actuator/health
```

A aplicação ficará disponível em `http://localhost:8081` (ou na porta configurada em `WEB_PORT`). Veja opções de HTTPS, `COOKIE_SECURE` e deploy em nuvem em [docs/deploy.md](docs/deploy.md).

### Opção B — Desenvolvimento local

Requisitos: JDK 21+, Node 24 (`.nvmrc`), pnpm (`corepack enable`) e Docker. Não é necessário criar `.env`.

```bash
# 1. Suba o PostgreSQL local (127.0.0.1:5432)
docker compose up -d

# 2. Inicie a API em http://localhost:8080 (Swagger em /swagger-ui.html)
cd backend
./mvnw spring-boot:run

# 3. Em outro terminal, inicie o frontend em http://localhost:5173
cd frontend
pnpm install
pnpm dev
```

> No Windows, use `.\mvnw.cmd` no lugar de `./mvnw`. A API sobe no perfil `dev`, populando dados fictícios e as contas `admin@karter.dev` e `funcionario@karter.dev` (senha `karter123`) automaticamente quando as tabelas estão vazias. Para solução de problemas e configurações opcionais, consulte [docs/configuracao.md](docs/configuracao.md).

### Testes e validação

```bash
# Backend (unitários + integração com Testcontainers PostgreSQL — exige Docker)
cd backend && ./mvnw test

# Frontend (tipagem, lint e testes de componentes/hooks)
cd frontend && pnpm typecheck && pnpm lint && pnpm test
```

---

## Documentação técnica

- [Índice geral da documentação](docs/README.md) — convenções de arquitetura, banco de dados, backend, frontend e testes
- [Diagramas UML](docs/diagramas/README.md) — diagramas de classes, componentes e implantação em Mermaid
- [Padrões de segurança](docs/seguranca.md) — autenticação por sessão, CSRF SPA, RBAC, força bruta e LGPD
- [Contrato da API REST](docs/api.md) — convenções de endpoints, paginação, DTOs e Problem Details (RFC 9457)
- [Design System](docs/design-system.md) — tokens de cor/tipografia e blocos de interface
- [Guia de configuração local](docs/configuracao.md) — pré-requisitos, execução passo a passo e troubleshooting
- [Guia de deploy e publicação](docs/deploy.md) — Docker Compose de produção e demo gratuita (Neon + Render + Vercel)

---

## Equipe e histórico do projeto

O núcleo funcional do Karter foi construído em equipe durante a disciplina de **Processos e Desenvolvimento de Software**, seguindo práticas de **Scrum**, divisão de histórias e revisão via pull requests:

- **Isaque Araújo Gonçalves** — [@isaquearauj](https://github.com/isaquearauj)
- **Vitor Dias Oliveira** — [@vitor-oliveira474](https://github.com/vitor-oliveira474)
- **Adriano Ferro** — [@Adriano-Ferro](https://github.com/Adriano-Ferro)

### Entregas do backlog e evolução

| Fase | Entregas principais | Situação |
| --- | --- | --- |
| **Backlog Scrum (equipe)** | Cadastro e consulta de clientes (`SCRUM-11`) e veículos (`SCRUM-12`), disponibilidade da frota (`SCRUM-13`), abertura de locações (`SCRUM-37–SCRUM-44`), devolução com cálculo de valor final (`SCRUM-15`), histórico e controle de atrasos (`SCRUM-18`), financeiro com receita automática (`SCRUM-16`) e painel de indicadores (`SCRUM-17`) | Concluído |
| **Evolução para produção e portfólio** | Autenticação por sessão `HttpOnly` + CSRF SPA, RBAC (`ADMIN` / `FUNCIONARIO`), revogação imediata por `versao_sessao`, proteção contra força bruta, gestão de usuários, Dockerfiles multi-stage + `docker-compose.prod.yml`, perfil `demo` com reset diário automático, Blueprint Render/Vercel e pipeline de CI | Concluído |

---

## Licença

Este projeto está licenciado sob a **Licença MIT** — consulte o arquivo [LICENSE](LICENSE) para detalhes.
