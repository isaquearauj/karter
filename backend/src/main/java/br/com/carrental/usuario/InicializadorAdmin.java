package br.com.carrental.usuario;

import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Cria o primeiro administrador a partir das variáveis {@code ADMIN_EMAIL}, {@code ADMIN_SENHA}
 * e {@code ADMIN_NOME} quando a tabela de usuários está vazia.
 */
@Component
@Order(10)
public class InicializadorAdmin implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(InicializadorAdmin.class);
    private static final Pattern EMAIL_BASICO = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final UsuarioService usuarioService;
    private final String nome;
    private final String email;
    private final String senha;

    public InicializadorAdmin(
            UsuarioService usuarioService,
            @Value("${app.admin-inicial.nome:Administrador}") String nome,
            @Value("${app.admin-inicial.email:}") String email,
            @Value("${app.admin-inicial.senha:}") String senha) {
        this.usuarioService = usuarioService;
        this.nome = nome;
        this.email = email;
        this.senha = senha;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (usuarioService.existeAlgumUsuario()) {
            return;
        }
        if (email == null || email.isBlank() || senha == null || senha.isBlank()) {
            log.warn("Nenhum usuário cadastrado. Defina ADMIN_EMAIL e ADMIN_SENHA para criar o administrador inicial.");
            return;
        }
        String emailLimpo = email.trim();
        if (emailLimpo.length() > 160 || !EMAIL_BASICO.matcher(emailLimpo).matches()) {
            log.warn("ADMIN_EMAIL inválido ou acima de 160 caracteres. Administrador inicial não foi criado.");
            return;
        }
        if (senha.length() < 8 || senha.length() > 72 || senha.getBytes(StandardCharsets.UTF_8).length > 72) {
            log.warn("ADMIN_SENHA deve ter entre 8 e 72 caracteres (máximo 72 bytes UTF-8). Administrador inicial não foi criado.");
            return;
        }
        String nomeEfetivo = (nome == null || nome.isBlank()) ? "Administrador" : nome.trim();
        if (nomeEfetivo.length() > 120) {
            log.warn("ADMIN_NOME deve ter no máximo 120 caracteres. Administrador inicial não foi criado.");
            return;
        }
        usuarioService.criarAdminInicial(nomeEfetivo, emailLimpo, senha);
        log.info("Administrador inicial cadastrado a partir das variáveis de ambiente.");
    }
}
