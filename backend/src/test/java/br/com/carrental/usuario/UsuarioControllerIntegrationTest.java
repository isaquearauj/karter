package br.com.carrental.usuario;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import br.com.carrental.TestcontainersConfiguration;
import br.com.carrental.auth.ControleTentativasLogin;
import jakarta.servlet.http.Cookie;

/** Teste de integração do módulo de usuários em PostgreSQL real (Testcontainers). */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class UsuarioControllerIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UsuarioRepository repository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ControleTentativasLogin controleTentativas;

    private Usuario admin;
    private MockHttpSession sessaoAdmin;
    private Cookie xsrfAdmin;

    @BeforeEach
    void prepararBanco() throws Exception {
        limparBanco();
        admin = repository.save(new Usuario(
                "Ana Admin", "admin@karter.dev", passwordEncoder.encode("karter123"), PerfilUsuario.ADMIN));

        MvcResult me = mvc.perform(get("/api/v1/auth/me")).andReturn();
        Cookie xsrfInicial = me.getResponse().getCookie("XSRF-TOKEN");
        MvcResult login = mvc.perform(post("/api/v1/auth/login")
                        .cookie(xsrfInicial)
                        .header("X-XSRF-TOKEN", xsrfInicial.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "admin@karter.dev", "senha": "karter123"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        sessaoAdmin = (MockHttpSession) login.getRequest().getSession(false);
        Cookie xsrfNovo = login.getResponse().getCookie("XSRF-TOKEN");
        xsrfAdmin = xsrfNovo != null ? xsrfNovo : xsrfInicial;
    }

    @AfterEach
    void limparBanco() {
        controleTentativas.limpar();
        repository.deleteAll();
    }

    @Test
    void cadastraConsultaEListaUsuariosSemExporSenhaHash() throws Exception {
        mvc.perform(post("/api/v1/usuarios")
                        .session(sessaoAdmin)
                        .cookie(xsrfAdmin)
                        .header("X-XSRF-TOKEN", xsrfAdmin.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Carlos Souza",
                                  "email": " Carlos@Karter.Dev ",
                                  "perfil": "FUNCIONARIO",
                                  "senha": "senhaSegura123"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nome").value("Carlos Souza"))
                .andExpect(jsonPath("$.email").value("carlos@karter.dev"))
                .andExpect(jsonPath("$.perfil").value("FUNCIONARIO"))
                .andExpect(jsonPath("$.ativo").value(true))
                .andExpect(jsonPath("$.senha").doesNotExist())
                .andExpect(jsonPath("$.senhaHash").doesNotExist())
                .andExpect(jsonPath("$.versaoSessao").doesNotExist());

        Long idCarlos = repository.findByEmail("carlos@karter.dev").orElseThrow().getId();
        mvc.perform(get("/api/v1/usuarios/{id}", idCarlos).session(sessaoAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Carlos Souza"))
                .andExpect(jsonPath("$.senhaHash").doesNotExist());

        // Listagem ordenada por nome
        mvc.perform(get("/api/v1/usuarios").session(sessaoAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItens").value(2))
                .andExpect(jsonPath("$.itens[0].nome").value("Ana Admin"))
                .andExpect(jsonPath("$.itens[1].nome").value("Carlos Souza"));

        // Busca por nome e por e-mail
        mvc.perform(get("/api/v1/usuarios").session(sessaoAdmin).param("busca", "carlos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itens", hasSize(1)))
                .andExpect(jsonPath("$.itens[0].email").value("carlos@karter.dev"));

        mvc.perform(get("/api/v1/usuarios").session(sessaoAdmin).param("busca", "admin@"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itens", hasSize(1)))
                .andExpect(jsonPath("$.itens[0].nome").value("Ana Admin"));
    }

    @Test
    void bloqueiaEmailDuplicadoECamposInvalidos() throws Exception {
        mvc.perform(post("/api/v1/usuarios")
                        .session(sessaoAdmin)
                        .cookie(xsrfAdmin)
                        .header("X-XSRF-TOKEN", xsrfAdmin.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Duplicado",
                                  "email": "ADMIN@karter.dev",
                                  "perfil": "FUNCIONARIO",
                                  "senha": "senhaSegura123"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Já existe um usuário cadastrado com este e-mail."));

        mvc.perform(post("/api/v1/usuarios")
                        .session(sessaoAdmin)
                        .cookie(xsrfAdmin)
                        .header("X-XSRF-TOKEN", xsrfAdmin.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "", "email": "invalido", "perfil": null, "senha": "123"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros", hasSize(4)));
    }

    @Test
    void bloqueiaAutoDesativacaoAutoRebaixamentoEUltimoAdminAtivo() throws Exception {
        // Auto-desativação
        mvc.perform(put("/api/v1/usuarios/{id}", admin.getId())
                        .session(sessaoAdmin)
                        .cookie(xsrfAdmin)
                        .header("X-XSRF-TOKEN", xsrfAdmin.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Ana Admin", "email": "admin@karter.dev", "perfil": "ADMIN", "ativo": false}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail")
                        .value("Você não pode desativar ou rebaixar o seu próprio usuário."));

        // Auto-rebaixamento
        mvc.perform(put("/api/v1/usuarios/{id}", admin.getId())
                        .session(sessaoAdmin)
                        .cookie(xsrfAdmin)
                        .header("X-XSRF-TOKEN", xsrfAdmin.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Ana Admin", "email": "admin@karter.dev", "perfil": "FUNCIONARIO", "ativo": true}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail")
                        .value("Você não pode desativar ou rebaixar o seu próprio usuário."));

        // Segundo admin pode ser desativado, mantendo o primeiro ativo
        Usuario outroAdmin = repository.save(new Usuario(
                "Bruno Admin", "bruno@karter.dev", passwordEncoder.encode("karter123"), PerfilUsuario.ADMIN));
        mvc.perform(put("/api/v1/usuarios/{id}", outroAdmin.getId())
                        .session(sessaoAdmin)
                        .cookie(xsrfAdmin)
                        .header("X-XSRF-TOKEN", xsrfAdmin.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Bruno Admin", "email": "bruno@karter.dev", "perfil": "ADMIN", "ativo": false}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(false));
    }

    @Test
    void atualizaUsuarioRedefineSenhaENaoPermiteDelete() throws Exception {
        Usuario funcionario = repository.save(new Usuario(
                "Fábio", "fabio@karter.dev", passwordEncoder.encode("karter123"), PerfilUsuario.FUNCIONARIO));

        mvc.perform(put("/api/v1/usuarios/{id}", funcionario.getId())
                        .session(sessaoAdmin)
                        .cookie(xsrfAdmin)
                        .header("X-XSRF-TOKEN", xsrfAdmin.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Fábio Silva", "email": "fabio.silva@karter.dev", "perfil": "FUNCIONARIO", "ativo": true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Fábio Silva"))
                .andExpect(jsonPath("$.email").value("fabio.silva@karter.dev"));

        mvc.perform(patch("/api/v1/usuarios/{id}/senha", funcionario.getId())
                        .session(sessaoAdmin)
                        .cookie(xsrfAdmin)
                        .header("X-XSRF-TOKEN", xsrfAdmin.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"novaSenha": "novaSenhaSegura1"}
                                """))
                .andExpect(status().isNoContent());

        mvc.perform(delete("/api/v1/usuarios/{id}", funcionario.getId())
                        .session(sessaoAdmin)
                        .cookie(xsrfAdmin)
                        .header("X-XSRF-TOKEN", xsrfAdmin.getValue()))
                .andExpect(status().isMethodNotAllowed());
    }
}
