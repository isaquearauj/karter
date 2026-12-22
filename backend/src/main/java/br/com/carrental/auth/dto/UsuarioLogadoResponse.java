package br.com.carrental.auth.dto;

import br.com.carrental.usuario.PerfilUsuario;
import br.com.carrental.usuario.Usuario;

/** Dados do usuário autenticado na sessão atual. */
public record UsuarioLogadoResponse(
        Long id,
        String nome,
        String email,
        PerfilUsuario perfil) {

    public static UsuarioLogadoResponse de(Usuario usuario) {
        return new UsuarioLogadoResponse(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getPerfil());
    }
}
