import { describe, expect, it } from 'vitest'

import { rotaInicialPorPerfil, sanitizarDestinoVoltar } from './sessao'

describe('rotaInicialPorPerfil', () => {
  it('direciona ADMIN para /painel e FUNCIONARIO para /locacoes', () => {
    expect(rotaInicialPorPerfil('ADMIN')).toBe('/painel')
    expect(rotaInicialPorPerfil('FUNCIONARIO')).toBe('/locacoes')
  })
})

describe('sanitizarDestinoVoltar', () => {
  it('aceita caminhos internos válidos com query e hash', () => {
    expect(sanitizarDestinoVoltar('/clientes')).toBe('/clientes')
    expect(sanitizarDestinoVoltar('/financeiro?pagina=2#resumo')).toBe('/financeiro?pagina=2#resumo')
  })

  it.each([
    null,
    undefined,
    '',
    'clientes',
    'https://evil.example/clientes',
    'http://evil.example',
    '//evil.example/clientes',
    '/\\evil.example',
    'javascript:alert(1)',
    '/clientes\nSet-Cookie: a=1',
    '/login',
    '/login/',
    '/login/esqueci',
    '/login?voltar=/painel',
  ])('rejeita destino inseguro ou inválido (%s)', (destino) => {
    expect(sanitizarDestinoVoltar(destino)).toBeNull()
  })
})
