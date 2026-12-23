package br.com.carrental.usuario;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.carrental.shared.exception.CampoInvalidoException;
import br.com.carrental.shared.exception.ConflitoException;
import br.com.carrental.shared.exception.RecursoNaoEncontradoException;
import br.com.carrental.shared.security.VerificadorSessaoUsuario;
import br.com.carrental.usuario.dto.RedefinirSenhaRequest;
import br.com.carrental.usuario.dto.UsuarioAtualizacaoRequest;
import br.com.carrental.usuario.dto.UsuarioRequest;
import br.com.carrental.usuario.dto.UsuarioResponse;

@Service
@Transactional(readOnly = true)
public class UsuarioService implements VerificadorSessaoUsuario {

    private static final Set<String> CONTAS_DEMO_PADRAO = Set.of("admin@karter.dev", "funcionario@karter.dev");

    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final boolean protegerContasDemo;

    public UsuarioService(UsuarioRepository repository, PasswordEncoder passwordEncoder) {
        this(repository, passwordEncoder, false);
    }

    @Autowired
    public UsuarioService(
            UsuarioRepository repository,
            PasswordEncoder passwordEncoder,
            @Value("${app.demo.proteger-contas-padrao:false}") boolean protegerContasDemo) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.protegerContasDemo = protegerContasDemo;
    }

    @Transactional
    public UsuarioResponse criar(UsuarioRequest request) {
        String email = normalizarEmail(request.email());
        if (repository.existsByEmail(email)) {
            throw emailDuplicado();
        }

        Usuario usuario = new Usuario(
                request.nome().trim(),
                email,
                passwordEncoder.encode(request.senha()),
                request.perfil());
        return UsuarioResponse.de(repository.save(usuario));
    }

    @Transactional
    public Usuario cadastrarFuncionario(String nome, String email, String senha) {
        String emailNormalizado = normalizarEmail(email);
        if (repository.existsByEmail(emailNormalizado)) {
            throw emailDuplicado();
        }

        Usuario usuario = new Usuario(
                nome.trim(),
                emailNormalizado,
                passwordEncoder.encode(senha),
                PerfilUsuario.FUNCIONARIO);
        return repository.save(usuario);
    }

    public UsuarioResponse buscarPorId(Long id) {
        return UsuarioResponse.de(obter(id));
    }

    public Page<UsuarioResponse> listar(String busca, Pageable pageable) {
        String termo = busca == null ? "" : busca.trim();
        Page<Usuario> usuarios = termo.isEmpty()
                ? repository.findAll(pageable)
                : repository.findByNomeContainingIgnoreCaseOrEmailContainingIgnoreCase(termo, termo, pageable);
        return usuarios.map(UsuarioResponse::de);
    }

    @Transactional
    public UsuarioResponse atualizar(Long id, UsuarioAtualizacaoRequest request, Long usuarioAutenticadoId) {
        Usuario usuario = obter(id);
        garantirContaNaoProtegidaNaDemo(usuario);
        boolean novoAtivo = Boolean.TRUE.equals(request.ativo());

        if (Objects.equals(usuario.getId(), usuarioAutenticadoId)
                && (!novoAtivo || request.perfil() != PerfilUsuario.ADMIN)) {
            throw new ConflitoException("Você não pode desativar ou rebaixar o seu próprio usuário.");
        }

        boolean deixandoDeSerAdminAtivo = usuario.getPerfil() == PerfilUsuario.ADMIN
                && usuario.isAtivo()
                && (request.perfil() != PerfilUsuario.ADMIN || !novoAtivo);
        if (deixandoDeSerAdminAtivo && repository.countByPerfilAndAtivoTrue(PerfilUsuario.ADMIN) <= 1) {
            throw new ConflitoException("O sistema precisa de pelo menos um administrador ativo.");
        }

        String email = normalizarEmail(request.email());
        if (repository.existsByEmailAndIdNot(email, id)) {
            throw emailDuplicado();
        }

        usuario.atualizar(request.nome().trim(), email, request.perfil(), novoAtivo);
        return UsuarioResponse.de(repository.saveAndFlush(usuario));
    }

    @Transactional
    public void redefinirSenha(Long id, RedefinirSenhaRequest request) {
        Usuario usuario = obter(id);
        garantirContaNaoProtegidaNaDemo(usuario);
        usuario.alterarSenha(passwordEncoder.encode(request.novaSenha()));
        repository.saveAndFlush(usuario);
    }

    @Transactional
    public Usuario alterarPropriaSenha(Long id, String senhaAtual, String novaSenha) {
        Usuario usuario = obter(id);
        garantirContaNaoProtegidaNaDemo(usuario);
        if (!passwordEncoder.matches(senhaAtual, usuario.getSenhaHash())) {
            throw new CampoInvalidoException("senhaAtual", "Senha atual incorreta.");
        }
        usuario.alterarSenha(passwordEncoder.encode(novaSenha));
        return repository.saveAndFlush(usuario);
    }

    @Transactional
    public void criarAdminInicial(String nome, String email, String senha) {
        Usuario admin = new Usuario(
                nome.trim(),
                normalizarEmail(email),
                passwordEncoder.encode(senha),
                PerfilUsuario.ADMIN);
        repository.save(admin);
    }

    public boolean existeAlgumUsuario() {
        return repository.count() > 0;
    }

    public Usuario obter(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));
    }

    public Optional<Usuario> buscarPorEmailNormalizado(String email) {
        return repository.findByEmail(email);
    }

    public Optional<Usuario> buscarOpcionalPorId(Long id) {
        return repository.findById(id);
    }

    @Override
    public boolean sessaoValida(Long usuarioId, long versaoSessao) {
        return repository.findById(usuarioId)
                .filter(Usuario::isAtivo)
                .map(usuario -> usuario.getVersaoSessao() == versaoSessao)
                .orElse(false);
    }

    public static String normalizarEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private void garantirContaNaoProtegidaNaDemo(Usuario usuario) {
        if (protegerContasDemo && CONTAS_DEMO_PADRAO.contains(usuario.getEmail())) {
            throw new ConflitoException("As contas padrão do ambiente de demonstração não podem ser alteradas.");
        }
    }

    private static ConflitoException emailDuplicado() {
        return new ConflitoException("Já existe um usuário cadastrado com este e-mail.");
    }
}
