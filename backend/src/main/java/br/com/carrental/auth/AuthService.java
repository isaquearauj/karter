package br.com.carrental.auth;

import java.util.Optional;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.carrental.auth.dto.AlterarSenhaRequest;
import br.com.carrental.auth.dto.CadastroRequest;
import br.com.carrental.auth.dto.LoginRequest;
import br.com.carrental.auth.dto.UsuarioLogadoResponse;
import br.com.carrental.shared.exception.MuitasTentativasException;
import br.com.carrental.shared.exception.NaoAutenticadoException;
import br.com.carrental.shared.security.UsuarioAutenticado;
import br.com.carrental.usuario.Usuario;
import br.com.carrental.usuario.UsuarioService;

@Service
@Transactional(readOnly = true)
public class AuthService {

    private static final String MSG_CREDENCIAIS_INVALIDAS = "E-mail ou senha inválidos.";
    private static final String MSG_NAO_AUTENTICADO = "Faça login para continuar.";
    private static final String MSG_MUITAS_TENTATIVAS =
            "Muitas tentativas de login. Tente novamente em alguns minutos.";

    /**
     * Hash BCrypt fictício usado quando o e-mail não existe, garantindo que a verificação
     * execute o mesmo trabalho de hash e não revele se o e-mail está cadastrado por tempo de resposta.
     */
    private static final String HASH_FICTICIO =
            "{bcrypt}$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG";

    public record ResultadoAutenticacao(UsuarioAutenticado principal, UsuarioLogadoResponse usuario) {
    }

    private final UsuarioService usuarioService;
    private final PasswordEncoder passwordEncoder;
    private final ControleTentativasLogin controleTentativas;

    public AuthService(
            UsuarioService usuarioService,
            PasswordEncoder passwordEncoder,
            ControleTentativasLogin controleTentativas) {
        this.usuarioService = usuarioService;
        this.passwordEncoder = passwordEncoder;
        this.controleTentativas = controleTentativas;
    }

    public ResultadoAutenticacao autenticar(LoginRequest request) {
        String email = UsuarioService.normalizarEmail(request.email());
        if (controleTentativas.estaBloqueado(email)) {
            throw new MuitasTentativasException(MSG_MUITAS_TENTATIVAS);
        }

        Optional<Usuario> encontrado = usuarioService.buscarPorEmailNormalizado(email);
        String hash = encontrado.map(Usuario::getSenhaHash).orElse(HASH_FICTICIO);
        boolean senhaValida = passwordEncoder.matches(request.senha(), hash);

        if (encontrado.isEmpty() || !senhaValida || !encontrado.get().isAtivo()) {
            controleTentativas.registrarFalha(email);
            throw new NaoAutenticadoException(MSG_CREDENCIAIS_INVALIDAS);
        }

        controleTentativas.registrarSucesso(email);
        Usuario usuario = encontrado.get();
        return new ResultadoAutenticacao(paraPrincipal(usuario), UsuarioLogadoResponse.de(usuario));
    }

    @Transactional
    public ResultadoAutenticacao cadastrar(CadastroRequest request) {
        Usuario usuario = usuarioService.cadastrarFuncionario(request.nome(), request.email(), request.senha());
        return new ResultadoAutenticacao(paraPrincipal(usuario), UsuarioLogadoResponse.de(usuario));
    }

    public UsuarioLogadoResponse obterUsuarioLogado(Long usuarioId) {
        Usuario usuario = usuarioService.buscarOpcionalPorId(usuarioId)
                .filter(Usuario::isAtivo)
                .orElseThrow(() -> new NaoAutenticadoException(MSG_NAO_AUTENTICADO));
        return UsuarioLogadoResponse.de(usuario);
    }

    @Transactional
    public UsuarioAutenticado alterarPropriaSenha(Long usuarioId, AlterarSenhaRequest request) {
        Usuario atualizado = usuarioService.alterarPropriaSenha(
                usuarioId, request.senhaAtual(), request.novaSenha());
        return paraPrincipal(atualizado);
    }

    private static UsuarioAutenticado paraPrincipal(Usuario usuario) {
        return new UsuarioAutenticado(
                usuario.getId(),
                usuario.getEmail(),
                usuario.getPerfil().name(),
                usuario.getVersaoSessao());
    }
}
