import { describe, expect, it } from 'vitest'

import { deveTentarSessaoDeNovo, isContaDemoProtegida, rotaInicialPorPerfil, sanitizarDestinoVoltar } from './sessao'
import { ApiError, TempoEsgotadoError } from './http'

describe('rotaInicialPorPerfil', () => {
  it('direciona ADMIN para /painel e FUNCIONARIO para /locacoes', () => {
    expect(rotaInicialPorPerfil('ADMIN')).toBe('/painel')
    expect(rotaInicialPorPerfil('FUNCIONARIO')).toBe('/locacoes')
  })
})

describe('isContaDemoProtegida', () => {
  it('protege apenas as contas padrão quando o modo demo está ativo', () => {
    expect(isContaDemoProtegida('admin@karter.dev', true)).toBe(true)
    expect(isContaDemoProtegida('  FUNCIONARIO@KARTER.DEV ', true)).toBe(true)
    expect(isContaDemoProtegida('outro@karter.dev', true)).toBe(false)
    expect(isContaDemoProtegida('admin@karter.dev', false)).toBe(false)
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
    '/cadastro',
    '/cadastro/',
    '/cadastro/novo',
    '/cadastro?voltar=/painel',
  ])('rejeita destino inseguro ou inválido (%s)', (destino) => {
    expect(sanitizarDestinoVoltar(destino)).toBeNull()
  })
})

describe('deveTentarSessaoDeNovo', () => {
  it('insiste enquanto o servidor está iniciando, até o limite de tentativas', () => {
    expect(deveTentarSessaoDeNovo(0, new TempoEsgotadoError())).toBe(true)
    expect(deveTentarSessaoDeNovo(1, new ApiError(502, 'Bad gateway'))).toBe(true)
    expect(deveTentarSessaoDeNovo(2, new TempoEsgotadoError())).toBe(false)
  })

  it('não insiste em outros erros', () => {
    expect(deveTentarSessaoDeNovo(0, new ApiError(0, 'Sem conexão'))).toBe(false)
    expect(deveTentarSessaoDeNovo(0, new ApiError(500, 'Erro interno'))).toBe(false)
  })
})
