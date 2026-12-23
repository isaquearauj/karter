# Convenções da API REST

Documentação interativa com a API no ar: `http://localhost:8080/swagger-ui.html`.

## Rotas

- Prefixo fixo: `/api/v1`.
- Recurso no **plural, em português, minúsculas, com hífen**: `/api/v1/clientes`, `/api/v1/movimentacoes-financeiras`.
- Use os verbos HTTP, não verbos na URL:

| Operação | Método e rota | Sucesso |
| --- | --- | --- |
| Listar | `GET /clientes` | 200 + página |
| Consultar | `GET /clientes/{id}` | 200 |
| Cadastrar | `POST /clientes` | 201 + cabeçalho `Location` + recurso criado |
| Atualizar | `PUT /clientes/{id}` | 200 + recurso atualizado |
| Excluir | `DELETE /clientes/{id}` | 204 sem corpo |

- Ações de negócio que não são CRUD viram sub-recurso com `POST` ou `PATCH`: `PATCH /locacoes/{id}/devolucao`.

## JSON

- Campos em `camelCase` e em português: `criadoEm`, `valorDiaria`.
- Datas em ISO-8601: `2026-11-11` (data) e `2026-11-11T15:30:00Z` (instante, sempre UTC).
- Documentos e telefones trafegam **somente com dígitos**. A máscara é do frontend. A API aceita entrada com máscara e normaliza.
- Enums em maiúsculas: `DISPONIVEL`, `ALUGADO`, `EM_MANUTENCAO`.

## Listagens

Toda listagem é paginada. Parâmetros: `pagina` (começa em 0) e `tamanho` (padrão 20, máximo 100).
Filtros são parâmetros de consulta (`?busca=maria`, `?situacao=DISPONIVEL`).

```json
{
  "itens": [],
  "pagina": 0,
  "tamanho": 20,
  "totalItens": 0,
  "totalPaginas": 0
}
```

No código: `Paginacao.de(pagina, tamanho, Sort.by(...))` no controller e `PaginaResponse.de(page)` na resposta.
A ordenação é definida pelo backend; não aceite nome de coluna vindo do cliente.

## Erros

Todos os erros seguem o formato Problem Details (RFC 9457), gerado pelo `GlobalExceptionHandler`:

```json
{
  "status": 409,
  "title": "Conflict",
  "detail": "Já existe um cliente cadastrado com este CPF."
}
```

Erro de validação (400) traz também a lista de campos:

```json
{
  "status": 400,
  "detail": "Um ou mais campos são inválidos.",
  "erros": [{ "campo": "cpf", "mensagem": "CPF inválido." }]
}
```

| Status | Quando |
| --- | --- |
| 400 | Dados inválidos (Bean Validation, JSON malformado, parâmetro de filtro com valor inexistente) |
| 401 | Sem sessão válida em rota protegida ou credenciais de login inválidas |
| 403 | Perfil sem permissão para o recurso ou token CSRF ausente/inválido |
| 404 | Recurso não existe |
| 409 | Duplicidade ou estado que impede a operação |
| 429 | Limite de tentativas de login excedido (bloqueio temporário por força bruta) |
| 500 | Erro inesperado (mensagem genérica; detalhes só no log) |

## Autenticação, sessão e CSRF

A API usa autenticação stateful por sessão (`HttpSession`) com cookie `HttpOnly` (`SameSite=Lax`).

- **Rotas públicas:** `POST /api/v1/auth/login`, `POST /api/v1/auth/cadastro` (auto-cadastro público; cria sempre perfil `FUNCIONARIO` e inicia a sessão), `GET /api/v1/auth/me`, `/swagger-ui/**`, `/swagger-ui.html`, `/v3/api-docs/**` e `/actuator/health`.
- **Somente `ADMIN`:** `/api/v1/usuarios/**`, `/api/v1/lancamentos/**` e `/api/v1/indicadores/**`.
- **Qualquer usuário autenticado (`ADMIN` ou `FUNCIONARIO`):** demais rotas de `/api/**` (clientes, veículos, locações, devoluções, logout e troca da própria senha).

Toda requisição que altera estado (`POST`, `PUT`, `PATCH`, `DELETE`), inclusive `POST /api/v1/auth/login` e `POST /api/v1/auth/cadastro`, exige proteção CSRF:

1. Chame `GET /api/v1/auth/me` (mesmo quando retorna `401`, a resposta entrega o cookie `XSRF-TOKEN` com `Path=/`).
2. Envie o valor desse cookie no cabeçalho `X-XSRF-TOKEN` nas requisições que alteram estado.
3. No **Swagger UI** (`http://localhost:8080/swagger-ui.html`), o envio do `X-XSRF-TOKEN` já está habilitado (`springdoc.swagger-ui.csrf.enabled: true`): execute `GET /api/v1/auth/me` para receber o cookie `XSRF-TOKEN`, depois `POST /api/v1/auth/login` com `admin@karter.dev` / `karter123` (perfil `dev`) e os demais endpoints passarão a usar a sessão automaticamente.

Erros de segurança seguem o mesmo formato Problem Details:
- `401` sem sessão: `"Faça login para continuar."`
- `401` login inválido/inativo: `"E-mail ou senha inválidos."`
- `403` sem permissão: `"Você não tem permissão para acessar este recurso."`
- `403` CSRF ausente/inválido: `"Sessão de segurança expirada. Recarregue a página."`
- `429` força bruta: `"Muitas tentativas de login. Tente novamente em alguns minutos."`

## Documentação dos endpoints

- Anote o controller com `@Tag(name = "…")` e cada método com `@Operation(summary = "…")`.
- Coloque `@Schema(example = "…")` nos campos do `Request`, para o Swagger já vir preenchido com um exemplo válido.
