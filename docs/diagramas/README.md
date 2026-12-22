# Diagramas UML — Karter

Diagramas de análise e projeto do sistema **Karter** (gestão de locadoras de veículos), extraídos diretamente do código-fonte atual.

Os arquivos `.mmd` nesta pasta podem ser abertos no [Mermaid Live Editor](https://mermaid.live/) para exportar em PNG ou SVG em alta resolução, ou visualizados diretamente no GitHub.

---

## 1. Diagrama de Classes (Modelo de Domínio)

Arquivo fonte: [classes.mmd](classes.mmd)

```mermaid
classDiagram
    direction LR

    class Usuario {
        -Long id
        -String nome
        -String email
        -String senhaHash
        -PerfilUsuario perfil
        -boolean ativo
        -long versaoSessao
        -Instant criadoEm
        -Instant atualizadoEm
        +atualizar(nome, email, perfil, ativo) void
        +alterarSenha(novaSenhaHash) void
    }

    class Cliente {
        -Long id
        -String nome
        -String cpf
        -String email
        -String telefone
        -Instant criadoEm
        -Instant atualizadoEm
        +atualizar(nome, cpf, email, telefone) void
    }

    class Veiculo {
        -Long id
        -String placa
        -String modelo
        -CategoriaVeiculo categoria
        -BigDecimal valorDiaria
        -SituacaoVeiculo situacao
        -Instant criadoEm
        -Instant atualizadoEm
        +atualizar(placa, modelo, categoria, valorDiaria, situacao) void
        +alterarSituacao(novaSituacao) void
    }

    class Locacao {
        -Long id
        -LocalDate dataRetirada
        -LocalDate dataPrevistaDevolucao
        -LocalDate dataDevolucao
        -BigDecimal valorDiaria
        -BigDecimal valorPrevisto
        -BigDecimal valorFinal
        -StatusLocacao status
        -Instant criadoEm
        -Instant atualizadoEm
        +estaAtrasada(referencia) boolean
        +devolver(dataDevolucao, valorFinal) void
    }

    class Lancamento {
        -Long id
        -TipoLancamento tipo
        -CategoriaLancamento categoria
        -String descricao
        -BigDecimal valor
        -LocalDate data
        -Instant criadoEm
        -Instant atualizadoEm
        +isAutomatico() boolean
    }

    class PerfilUsuario {
        <<enumeration>>
        ADMIN
        FUNCIONARIO
    }

    class CategoriaVeiculo {
        <<enumeration>>
        ECONOMICO
        HATCH
        SEDAN
        SUV
        UTILITARIO
    }

    class SituacaoVeiculo {
        <<enumeration>>
        DISPONIVEL
        ALUGADO
        EM_MANUTENCAO
    }

    class StatusLocacao {
        <<enumeration>>
        ABERTA
        FINALIZADA
        CANCELADA
    }

    class TipoLancamento {
        <<enumeration>>
        RECEITA
        DESPESA
    }

    class CategoriaLancamento {
        <<enumeration>>
        LOCACAO
        MULTA
        OUTRAS_RECEITAS
        MANUTENCAO
        SEGURO
        COMBUSTIVEL
        LIMPEZA
        IMPOSTO
        OUTRAS_DESPESAS
        +pertenceAoTipo(tipo) boolean
    }

    Cliente "1" --> "0..*" Locacao : realiza
    Veiculo "1" --> "0..*" Locacao : alugado em
    Locacao "0..1" <-- "0..1" Lancamento : gera receita automatica

    Usuario --> PerfilUsuario
    Veiculo --> CategoriaVeiculo
    Veiculo --> SituacaoVeiculo
    Locacao --> StatusLocacao
    Lancamento --> TipoLancamento
    Lancamento --> CategoriaLancamento
    CategoriaLancamento --> TipoLancamento
```

**Destaques do domínio:**
- `Usuario` controla o acesso ao sistema com `PerfilUsuario` (`ADMIN`, `FUNCIONARIO`), senha armazenada exclusivamente em hash BCrypt (`senhaHash`) e `versaoSessao`, incrementada automaticamente em `atualizar` (quando há troca de perfil ou desativação) e em `alterarSenha` para invalidar sessões ativas imediatamente.
- `Cliente`, `Veiculo` e `Usuario` possuem restrições de unicidade no banco e no service (`cpf`, `email` e `placa`).
- `Locacao` guarda um *snapshot* de `valorDiaria` no momento da retirada para preservar o histórico caso o preço do veículo mude depois.
- Ao concluir uma devolução (`devolver`), o sistema atualiza o veículo para `DISPONIVEL` e gera automaticamente um `Lancamento` de receita vinculado à `Locacao` (`isAutomatico() == true`), protegido contra exclusão manual.

---

## 2. Diagrama de Componentes

Arquivo fonte: [componentes.mmd](componentes.mmd)

```mermaid
flowchart TB
    subgraph FE["Frontend — React 19 + TypeScript + Vite"]
        direction TB
        LAYOUT["AppLayout & Router"]
        GUARD["RotaProtegida\n(Sessão + Perfil)"]
        F_AUTH["features/auth\n(Login + Alterar Senha)"]
        F_USR["features/usuarios\n(Gestão de Usuários — ADMIN)"]
        F_CLI["features/clientes"]
        F_VEI["features/veiculos\n(Cadastro + Disponibilidade)"]
        F_LOC["features/locacoes\n(Locações + Devolução)"]
        F_FIN["features/financeiro\n(ADMIN)"]
        F_IND["features/indicadores\n(Painel — ADMIN)"]
        SESSAO["lib/sessao\n(Estado da Sessão)"]
        HTTP["lib/http + TanStack Query\n(Cookie HttpOnly + X-XSRF-TOKEN)"]

        LAYOUT --> F_AUTH & GUARD
        GUARD --> F_USR & F_CLI & F_VEI & F_LOC & F_FIN & F_IND
        GUARD -.-> SESSAO
        F_AUTH & F_USR & F_CLI & F_VEI & F_LOC & F_FIN & F_IND --> HTTP
        F_AUTH & SESSAO --> HTTP
    end

    subgraph BE["Backend — Spring Boot 4 (br.com.carrental)"]
        direction TB
        M_SEC["shared/security\n(Sessão HttpOnly, CSRF SPA,\nRBAC por Perfil, ValidacaoSessaoFilter)"]
        M_AUTH["auth\n/api/v1/auth"]
        M_USR["usuario\n/api/v1/usuarios"]
        M_CLI["cliente\n/api/v1/clientes"]
        M_VEI["veiculo\n/api/v1/veiculos"]
        M_LOC["locacao\n/api/v1/locacoes"]
        M_FIN["financeiro\n/api/v1/lancamentos"]
        M_IND["indicador\n/api/v1/indicadores"]
        M_SHA["shared\n(RFC 9457, paginação, validações)"]

        M_SEC --> M_AUTH & M_USR & M_CLI & M_VEI & M_LOC & M_FIN & M_IND
        M_AUTH --> M_USR
        M_LOC --> M_CLI
        M_LOC --> M_VEI
        M_LOC --> M_FIN
        M_IND --> M_VEI
        M_IND --> M_LOC
        M_IND --> M_FIN

        M_AUTH & M_USR & M_CLI & M_VEI & M_LOC & M_FIN & M_IND -.-> M_SHA
    end

    subgraph DB["Persistência"]
        PG[("PostgreSQL 17\n+ Flyway Migrations")]
    end

    HTTP -- "REST / JSON\n(Proxy /api)" --> M_SEC
    M_USR & M_CLI & M_VEI & M_LOC & M_FIN & M_IND -- "Spring Data JPA / JDBC" --> PG
```

**Destaques arquiteturais:**
- Organização **modular por área de negócio** espelhada no backend (`br.com.carrental.<modulo>`) e no frontend (`src/features/<modulo>`).
- No frontend, `RotaProtegida` e `lib/sessao` coordenam o carregamento da sessão e a visibilidade por perfil, enquanto `lib/http` gerencia cookies de sessão e o envio automático de `X-XSRF-TOKEN`.
- No backend, `shared/security` concentra autenticação por sessão `HttpOnly`, proteção CSRF SPA, controle de acesso por perfil (`ADMIN` / `FUNCIONARIO`) e o `ValidacaoSessaoFilter`.
- Cada módulo segue camadas rígidas `Controller → Service → Repository`, expondo apenas DTOs (`Request`/`Response`); `auth` autentica sobre `usuario`, `locacao` orquestra `cliente`, `veiculo` e `financeiro`, e `indicador` agrega dados de `veiculo`, `locacao` e `financeiro`.

---

## 3. Diagrama de Implantação

Arquivo fonte: [implantacao.mmd](implantacao.mmd)

```mermaid
flowchart TB
    subgraph PROD["Produção / Demonstração (Nuvem ou Docker Compose)"]
        direction LR
        BROWSER_P["Navegador Web\n(SPA Karter)"]
        EDGE["Vercel ou Nginx (nginx:1.27-alpine)\nBuild estático React + Proxy /api/*"]
        API_P["Container API (JRE 21 — Render ou Docker)\nSpring Boot 4 + Spring Security\n+ Actuator (/actuator/health) + Swagger UI"]
        DB_P[("PostgreSQL 17\nNeon (nuvem) ou Container postgres:17-alpine\n+ Flyway Migrations")]

        BROWSER_P -- "HTTPS / HTTP\n(Mesma origem)" --> EDGE
        EDGE -- "Proxy /api/*\ne /actuator/health" --> API_P
        API_P -- "JDBC / TLS\n(Hibernate + Flyway)" --> DB_P
    end

    subgraph DEV["Desenvolvimento Local"]
        direction LR
        BROWSER_D["Navegador Web"]
        VITE["Node.js 24 — :5173\nVite Dev Server + Proxy /api"]
        API_D["JDK 21+ — :8080\nSpring Boot 4 (perfil dev)\n+ Swagger UI"]
        DB_D[("Docker — 127.0.0.1:5432\nPostgreSQL 17 Alpine\n+ Volume postgres-data")]

        BROWSER_D -- "HTTP :5173" --> VITE
        VITE -- "HTTP /api/*" --> API_D
        API_D -- "JDBC / TCP 5432" --> DB_D
    end
```

**Destaques de implantação:**
- **Mesma origem em todos os ambientes:** em produção/demonstração (`Vercel` via `frontend/vercel.json` ou `Nginx` via `docker-compose.prod.yml`) e em desenvolvimento (`Vite`), o navegador conversa com uma única origem que faz proxy de `/api/*` para a API, permitindo cookies `HttpOnly` + `SameSite=Lax` + CSRF SPA sem precisar abrir CORS.
- **Produção em nuvem ou Docker Compose:** a API roda em imagem multi-stage com JRE 21 (usuário não-root) expondo `/actuator/health` para health checks, conectada a PostgreSQL 17 no Neon (via TLS) ou em container isolado sem porta pública (`postgres-prod-data`).
- **Desenvolvimento local:** o banco sobe em `127.0.0.1:5432` com volume persistente e o perfil `dev` popula dados fictícios automaticamente quando as tabelas estão vazias.
