package br.com.carrental.shared.security;

/**
 * Contrato usado pelo filtro de segurança para confirmar se o usuário da sessão continua ativo
 * e com a mesma versão de credenciais/perfil, sem acoplar {@code shared} ao módulo {@code usuario}.
 */
@FunctionalInterface
public interface VerificadorSessaoUsuario {

    boolean sessaoValida(Long usuarioId, long versaoSessao);
}
