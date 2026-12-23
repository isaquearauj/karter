# Padrões de segurança

## Autenticação e controle de acesso

A API protege todas as rotas sob `/api/**` com Spring Security (sessão stateful) e controle de acesso baseado em perfil (`PerfilUsuario`):

- **Perfis:** `ADMIN` (`ROLE_ADMIN`) e `FUNCIONARIO` (`ROLE_FUNCIONARIO`).
- **Rotas públicas:** `POST /api/v1/auth/login`, `POST /api/v1/auth/cadastro` (auto-cadastro público; sempre cria perfil `FUNCIONARIO`, sem aceitar campo `perfil` no contrato), `GET /api/v1/auth/me`, Swagger (`/swagger-ui/**`, `/swagger-ui.html`, `/v3/api-docs/**`) e health check (`/actuator/health`, sem detalhes internos).
- **Exclusivas de `ADMIN`:** `/api/v1/usuarios/**`, `/api/v1/lancamentos/**` e `/api/v1/indicadores/**`.
- **Demais rotas autenticadas:** clientes, veículos, disponibilidade, locações, devoluções, logout e alteração da própria senha. Registrar uma devolução como `FUNCIONARIO` continua gerando a receita automática no financeiro internamente via service.
- **Invalidação imediata de sessão:** quando um usuário é desativado ou tem seu perfil ou senha alterados por um administrador, a versão da sessão é incrementada e o filtro `ValidacaoSessaoFilter` invalida a sessão na próxima requisição (`401`).

## Sessão, senhas, CSRF e força bruta

- **Sessão:** `HttpSession` com cookie `HttpOnly`, `SameSite=Lax`, `Path=/`, `Secure` configurável por `COOKIE_SECURE` (padrão `false` em desenvolvimento; use `true` sob HTTPS em produção) e timeout por inatividade via `SESSION_TIMEOUT` (padrão `8h`). No login, no auto-cadastro e na troca da própria senha, o ID da sessão é rotacionado contra *session fixation*.
- **Senhas:** armazenadas exclusivamente como hash BCrypt (`PasswordEncoderFactories.createDelegatingPasswordEncoder()`), nunca em texto puro e nunca retornadas em DTOs. Comprimento obrigatório: 8 a 72 caracteres (máximo 72 bytes UTF-8).
- **CSRF:** ativo para toda mutação (`POST`, `PUT`, `PATCH`, `DELETE`), inclusive `POST /api/v1/auth/login` e `POST /api/v1/auth/cadastro`. Usa cookie `XSRF-TOKEN` (`HttpOnly=false`, `Path=/`, `SameSite=Lax`) combinado com o cabeçalho `X-XSRF-TOKEN` (padrão SPA do Spring Security). `GET /api/v1/auth/me` garante o envio do cookie mesmo quando retorna `401`, e o token é rotacionado no login, no auto-cadastro, na troca de senha e no logout.
- **Proteção contra força bruta e enumeração:**
  - E-mail inexistente, senha incorreta e usuário inativo retornam a mesma resposta (`401 "E-mail ou senha inválidos."`) com verificação de hash em tempo constante.
  - Após 5 falhas consecutivas para o mesmo e-mail normalizado, novas tentativas retornam `429` por 15 minutos (mesmo com a senha correta). Um login bem-sucedido zera o contador.

## Usuários iniciais e variáveis de ambiente

- **Perfil `dev` (`DadosFicticios`):** quando a tabela `usuario` está vazia, cadastra `admin@karter.dev` (`ADMIN`, "Ana Admin") e `funcionario@karter.dev` (`FUNCIONARIO`, "Fábio Funcionário"), ambos com a senha de desenvolvimento `karter123`.
- **Demais ambientes (`InicializadorAdmin`):** quando não há usuários cadastrados, cria o administrador inicial se `ADMIN_EMAIL` e `ADMIN_SENHA` estiverem definidos (`ADMIN_NOME`, padrão `"Administrador"`). Se faltarem, registra apenas um aviso no log, sem dados pessoais.
- **Variáveis de segurança:** `ADMIN_EMAIL`, `ADMIN_SENHA`, `ADMIN_NOME`, `COOKIE_SECURE` (`false` em dev, `true` em prod) e `SESSION_TIMEOUT` (padrão `8h`).

## Segredos e configuração

- Nenhuma senha real, token ou chave no código ou no Git. Configuração sensível vem de variável de ambiente.
- Arquivos `.env` e `.env.local` nunca são versionados. Só o `.env.example`, sem valores reais.
- As credenciais `car_rental/car_rental` do `docker-compose.yml` e do `application.yaml` existem só para o banco local. Qualquer outro ambiente define `DB_URL`, `DB_USER` e `DB_PASSWORD`.

## Entrada de dados

- **Toda entrada é validada no backend**, com Bean Validation no `Request` (`@Valid` no controller). A validação do frontend é só conveniência e pode ser burlada.
- Limite de tamanho em todo campo de texto (`@Size`), igual ao tamanho da coluna.
- Listagens têm tamanho máximo de página (`Paginacao`). Não aceite nome de coluna para ordenação vindo do cliente.

## Banco de dados

- Consultas apenas por Spring Data (métodos derivados) ou `@Query` com parâmetros nomeados (`:nome`).
  **Nunca monte SQL ou JPQL concatenando texto** vindo do usuário: isso abre brecha para SQL injection.
- O banco de desenvolvimento escuta só em `127.0.0.1`.

## Respostas e erros

- A API devolve DTOs (`Response`), nunca a entidade: assim nenhum campo interno (como `senhaHash` ou `versaoSessao`) vaza por acidente.
- Mensagens de erro ao usuário não trazem stack trace, SQL, nome de tabela ou de classe. O detalhe técnico vai só para o log (`GlobalExceptionHandler` e `ProblemDetailsSecurityHandler`).

## Dados pessoais (LGPD)

CPF, e-mail e telefone são dados pessoais.

- Não escreva dados pessoais, senhas ou hashes em logs, mensagens de exceção ou commits.
- Peça e guarde apenas os dados que a funcionalidade precisa.
- Em testes e exemplos, use somente dados fictícios.

## Frontend

- Nunca use `dangerouslySetInnerHTML`. O React já escapa o texto exibido.
- Não guarde dados pessoais em `localStorage`/`sessionStorage`.
- Variáveis `VITE_*` vão para o navegador: nunca coloque segredo nelas.

## Dependências

- Não adicione dependência sem necessidade e sem combinar com o grupo. Prefira bibliotecas conhecidas e mantidas.
- Mantenha os arquivos de lock versionados (`pnpm-lock.yaml`) e use as versões gerenciadas pelo Spring Boot no `pom.xml`.
