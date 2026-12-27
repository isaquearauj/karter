# Padrões do frontend

Referência: `frontend/src/features/clientes`.

## Estrutura de uma feature

```
features/<modulo>/
├── api.ts          tipos da API, funções HTTP e hooks do TanStack Query
├── schema.ts       schema Zod do formulário e o tipo inferido
├── components/     componentes usados só neste módulo (formulário e modal)
└── pages/          a tela de listagem do módulo (<Modulo>Page.tsx)
```

Rotas ficam em `src/app/router.tsx`; o menu, em `src/app/layout/AppLayout.tsx`.
Cada módulo tem **uma rota**: cadastro, edição e exclusão acontecem em modal sobre a listagem.

> A aparência das telas é definida em [design-system.md](design-system.md). Leia-o antes de criar ou alterar qualquer tela.

## Regras

**TypeScript**
- Proibido `any`. Tipos de resposta da API ficam em `api.ts` e espelham o `Response` do backend.
- Imports com o alias `@/` (`@/lib/http`), não com caminhos relativos longos.

**Chamadas à API e autenticação**
- Sempre por `http()` de `@/lib/http`. Nunca use `fetch` ou `axios` direto em componente.
- O `http()` envia `credentials: 'same-origin'` em toda requisição e inclui o cabeçalho `X-XSRF-TOKEN` (lido do cookie `XSRF-TOKEN`) em `POST`, `PUT`, `PATCH` e `DELETE`. O cookie CSRF é renovado pelo backend em `GET /api/v1/auth/me` (inclusive quando responde `401`).
- Em qualquer rota protegida (fora de `/auth/me`, `/auth/login`, `/auth/cadastro` e `/auth/logout`), uma resposta `401` dispara o handler global registrado em `main.tsx`: limpa todo o cache do `QueryClient`, redireciona para `/login?voltar=<rota-atual>` e exibe o aviso `"Sua sessão expirou. Entre novamente."`.
- Sempre com TanStack Query: `useQuery` para ler, `useMutation` para gravar. Nunca `useEffect` + `useState` para buscar dados.
- Cada feature exporta hooks (`useClientes`, `useSalvarCliente`); componentes não conhecem URLs.
- A consulta inicial de cada página fica em uma função `consulta…` (`queryOptions`) no `api.ts`, usada pelo hook e por `src/app/preCarregamento.ts`, que busca os dados das outras páginas em segundo plano após o login. Página nova no menu: registre a consulta lá, com os mesmos filtros iniciais da página.
- Após gravar, invalide as consultas do módulo (`queryClient.invalidateQueries`).

**Sessão e proteção de rotas**
- Os hooks e utilitários compartilhados de sessão ficam em `@/lib/sessao` (`useSessao`, `useLogin`, `useCadastro`, `useLogout`, `useAlterarSenha`, `rotaInicialPorPerfil`, `sanitizarDestinoVoltar`), para que `app/` e outras features possam ler a sessão ou os tipos de perfil sem importar de outra feature.
- `useSessao()` consulta `GET /auth/me` e trata `401` como `null` ("sem sessão"), nunca como erro de tela. Cada tentativa espera até 90 s (`tempoLimiteMs` do `http()`) e, se o servidor ainda estiver iniciando (tempo esgotado, `502`, `503` ou `504`), repete sozinha até 2 vezes; depois disso, a tela mostra erro com "Tentar novamente". Nenhum dado de usuário ou token vai para `localStorage`/`sessionStorage`.
- `useLogout()` chama `POST /auth/logout` (tratando `401` como sessão já encerrada) e o chamador limpa todo o cache do `QueryClient` (`limparSessaoNoCache`) enquanto navega para `/login` limpo; o backend já rotaciona o cookie `XSRF-TOKEN` na própria resposta do logout.
- A guarda de rotas fica em `src/app/components/RotaProtegida.tsx`:
  - Enquanto `useSessao()` resolve, exibe `CarregandoTela` (evita piscar `/login`).
  - Sem sessão, redireciona para `/login?voltar=<rota>` (o destino de `voltar` é sempre validado por `sanitizarDestinoVoltar`, aceitando apenas caminhos internos que começam com `/` e nunca `//`).
  - Para proteger uma rota nova apenas para administradores, coloque-a dentro do grupo `<RotaProtegida perfisPermitidos={['ADMIN']} />` em `src/app/router.tsx` e marque o item correspondente com `somenteAdmin: true` em `MENU` (`src/app/layout/AppLayout.tsx`). A autorização final continua sempre no backend.

**Formulários**
- React Hook Form + Zod (`zodResolver`). As regras do schema repetem as do `Request` do backend, com as mesmas mensagens.
- Todo formulário abre em modal (`FormModal`), carregado sob demanda com `lazy()`. Não crie rota ou página para formulário.
- Erros da API voltam para o formulário: erros de campo (`erro.errosDeCampo`) com `setError` no campo; demais, em `root`. Veja `ClienteForm.tsx`.
- Máscaras e validações de documento ficam em `@/lib/formatters`. Para a API vai somente dígitos.

**Interface** (detalhes em [design-system.md](design-system.md))
- Monte a tela com os blocos de `src/components/` (`PageHeader`, `SearchInput`, `DataTable`, `Pagination`, `FormModal`, `ConfirmDialog`, `BotaoEditar`, `BotaoExcluir`). Não crie tabela, cabeçalho, modal ou botão de ação próprios.
- Componentes base vêm do shadcn/ui (`src/components/ui`). Para adicionar um: `pnpm dlx shadcn@latest add <componente>`.
- Estilo só com classes do Tailwind e com os tokens do tema (`bg-primary`, `text-muted-foreground`, `text-destructive`). Não use cor fixa (`#fff`, `bg-blue-500`) nem arquivo CSS por componente.
- Ícones: `lucide-react`.

**Estados de tela**: toda tela que busca dados trata carregando, erro (com opção de tentar de novo), vazio e com dados.
A `DataTable` já faz isso: passe `carregando`, `erro`, `aoTentarNovamente` e `vazio`.

**Retorno ao usuário**
- Sucesso de uma ação: `toast.success("…")`. Falha: mensagem no formulário ou `toast.error(mensagemDeErro(erro))`.
- Ação destrutiva (excluir) sempre pede confirmação com `ConfirmDialog`.

**Acessibilidade**
- Todo campo tem `label` ligado por `htmlFor`/`id`. Botão só com ícone tem `aria-label`.
- A tela precisa funcionar em largura de celular: a página nunca rola, nem na vertical nem na horizontal (a `DataTable` rola dentro da própria área).

**Texto**
- Tudo em português do Brasil. Botões dizem a ação ("Cadastrar cliente", "Salvar alterações"), não "OK"/"Enviar".

## Ambiente de desenvolvimento

O Vite repassa `/api` para o backend em `http://localhost:8080` (proxy em `vite.config.ts`), então não há CORS em desenvolvimento.
Ajustes locais vão em `frontend/.env.local` (não versionado); veja `frontend/.env.example`.
