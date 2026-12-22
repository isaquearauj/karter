import { act, render, screen } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { CarregandoTela } from './CarregandoTela'

const AVISO_COLD_START = 'Iniciando o servidor… no primeiro acesso isso pode levar até 50 segundos.'

describe('CarregandoTela', () => {
  afterEach(() => {
    vi.useRealTimers()
  })

  it('exibe o aviso de servidor iniciando somente após 3 segundos de espera', () => {
    vi.useFakeTimers()
    render(<CarregandoTela />)

    expect(screen.getByText('Verificando sessão…')).toBeInTheDocument()
    expect(screen.queryByText(AVISO_COLD_START)).not.toBeInTheDocument()

    act(() => {
      vi.advanceTimersByTime(2_999)
    })
    expect(screen.queryByText(AVISO_COLD_START)).not.toBeInTheDocument()

    act(() => {
      vi.advanceTimersByTime(1)
    })
    expect(screen.getByText(AVISO_COLD_START)).toBeInTheDocument()
  })

  it('não exibe o aviso de servidor iniciando quando há erro', () => {
    vi.useFakeTimers()
    render(<CarregandoTela erro={new Error('Falha de rede')} />)

    act(() => {
      vi.advanceTimersByTime(5_000)
    })
    expect(screen.queryByText(AVISO_COLD_START)).not.toBeInTheDocument()
  })
})
