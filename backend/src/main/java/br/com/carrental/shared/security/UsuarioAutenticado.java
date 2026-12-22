package br.com.carrental.shared.security;

import java.io.Serializable;
import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

/**
 * Identidade do usuário armazenada na sessão HTTP. Contém apenas o necessário para
 * autorização e verificação de validade da sessão, nunca o hash da senha.
 */
public record UsuarioAutenticado(
        Long id,
        String email,
        String perfil,
        long versaoSessao) implements Serializable {

    public Collection<GrantedAuthority> authorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + perfil));
    }
}
