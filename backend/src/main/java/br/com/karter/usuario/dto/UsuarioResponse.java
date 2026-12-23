package br.com.karter.usuario.dto;

import java.time.Instant;

import br.com.karter.usuario.PerfilUsuario;
import br.com.karter.usuario.Usuario;

/** Representação pública de um usuário. Nunca inclui a senha nem o hash. */
public record UsuarioResponse(
        Long id,
        String nome,
        String email,
        PerfilUsuario perfil,
        boolean ativo,
        Instant criadoEm,
        Instant atualizadoEm) {

    public static UsuarioResponse de(Usuario usuario) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getPerfil(),
                usuario.isAtivo(),
                usuario.getCriadoEm(),
                usuario.getAtualizadoEm());
    }
}
