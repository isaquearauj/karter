# Fluxo de Git

## Branches

- `main` é a branch estável: o que está nela precisa rodar e passar nos testes.
- O caminho recomendado é uma branch por funcionalidade, criada a partir da `main` atualizada, e pull request para revisão. Commit direto na `main` só quando combinado, desde que as validações do `AGENTS.md` tenham passado.
- Nome das branches:

```
feat/autenticacao
fix/cpf-duplicado-na-edicao
chore/atualizar-dependencias
docs/padroes-de-teste
```

> Histórico: durante a disciplina, o backlog ficou no Jira e branches e commits levavam a chave `SCRUM-<n>`. O projeto não usa mais o Jira; as chaves antigas continuam no histórico, mas trabalho novo não leva chave.

## Commits

Mensagens em **português**, no padrão Conventional Commits, dizendo o propósito da mudança:

```
<tipo>(<escopo>): <descrição no infinitivo>
```

| Tipo | Uso |
| --- | --- |
| `feat` | funcionalidade nova |
| `fix` | correção de bug |
| `test` | apenas testes |
| `docs` | apenas documentação |
| `refactor` | mudança interna sem alterar comportamento |
| `chore` | configuração, dependências, build |

Exemplos:

```
feat(clientes): bloquear cadastro com CPF duplicado
test(clientes): cobrir regras do ClienteService
chore(backend): configurar conexão com PostgreSQL
```

- Commits pequenos, cada um com um propósito claro.
- Evite mensagens vagas: "ajustes", "update", "correções".
- Nunca versione `.env`, senhas, `node_modules`, `target` ou arquivos da IDE.

## Pull request

1. Atualize a branch com a `main` e resolva conflitos (atenção ao número das migrations — veja [banco-de-dados.md](banco-de-dados.md)).
2. Rode as validações da seção "Antes de concluir" do `AGENTS.md`. Todas precisam passar.
3. Abra o PR para a `main` com: o que foi feito, por quê e como testar.
4. Revise o diff antes do merge.

## Proibido sem combinar

- `git push --force` em branch compartilhada e qualquer reescrita de histórico da `main`.
- Merge com teste falhando.
