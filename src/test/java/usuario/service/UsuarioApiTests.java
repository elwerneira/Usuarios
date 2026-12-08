package usuario.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import usuario.service.model.Usuario;
import usuario.service.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("test")
class UsuarioApiTests {
    @Autowired MockMvc mvc;
    @Autowired UsuarioRepository repository;
    @Autowired PasswordEncoder encoder;
    private static final String DATOS = """
            {"nombre":"Ana","correo":"ana@foro.cl","clave":"AnaDemo2026!"}
            """;

    @BeforeEach void preparar() {
        repository.deleteAll();
        var admin = new Usuario();
        admin.setNombre("Administrador");
        admin.setCorreo("admin@foro.cl");
        admin.setClave(encoder.encode("AdminDemo2026!"));
        admin.setRol(Usuario.Rol.ADMIN);
        repository.save(admin);
    }

    @Test void registroLoginYActualizacionSinExponerClave() throws Exception {
        String location = mvc.perform(post("/usuarios").contentType("application/json").content(DATOS))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.rol").value("USUARIO"))
                .andExpect(jsonPath("$.clave").doesNotExist()).andReturn().getResponse().getHeader("Location");
        var guardado = repository.findByCorreo("ana@foro.cl").orElseThrow();
        assertThat(guardado.getClave()).isNotEqualTo("AnaDemo2026!");
        assertThat(encoder.matches("AnaDemo2026!", guardado.getClave())).isTrue();
        mvc.perform(post("/auth/login").with(httpBasic("ana@foro.cl","AnaDemo2026!")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(guardado.getId()));
        mvc.perform(put(location).with(httpBasic("ana@foro.cl","AnaDemo2026!"))
                        .contentType("application/json").content(DATOS.replace("Ana\"", "Ana Maria\"")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.nombre").value("Ana Maria"));
        mvc.perform(get(location).with(httpBasic("ana@foro.cl","AnaDemo2026!")))
                .andExpect(status().isOk());
        mvc.perform(delete(location).with(httpBasic("ana@foro.cl","AnaDemo2026!")))
                .andExpect(status().isNoContent());
        mvc.perform(get(location).with(httpBasic("admin@foro.cl","AdminDemo2026!")))
                .andExpect(status().isNotFound());
    }

    @Test void permisosYRoles() throws Exception {
        mvc.perform(post("/usuarios").contentType("application/json").content(DATOS))
                .andExpect(status().isCreated());
        var ana = repository.findByCorreo("ana@foro.cl").orElseThrow();
        var admin = repository.findByCorreo("admin@foro.cl").orElseThrow();
        mvc.perform(get("/usuarios")).andExpect(status().isUnauthorized());
        mvc.perform(get("/usuarios").with(httpBasic("ana@foro.cl","AnaDemo2026!")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/usuarios/" + admin.getId()).with(httpBasic("ana@foro.cl","AnaDemo2026!")))
                .andExpect(status().isForbidden());
        mvc.perform(put("/usuarios/" + ana.getId() + "/rol").with(httpBasic("ana@foro.cl","AnaDemo2026!"))
                        .contentType("application/json").content("{\"rol\":\"ADMIN\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(put("/usuarios/" + ana.getId() + "/rol").with(httpBasic("admin@foro.cl","AdminDemo2026!"))
                        .contentType("application/json").content("{\"rol\":\"ADMIN\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.rol").value("ADMIN"));
        mvc.perform(get("/usuarios").with(httpBasic("admin@foro.cl","AdminDemo2026!")))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].clave").doesNotExist());
    }

    @Test void credencialesDatosYDuplicados() throws Exception {
        mvc.perform(post("/auth/login").with(httpBasic("admin@foro.cl","incorrecta")))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/usuarios").contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/usuarios").contentType("application/json").content(DATOS))
                .andExpect(status().isCreated());
        mvc.perform(post("/usuarios").contentType("application/json").content(DATOS))
                .andExpect(status().isConflict());
        mvc.perform(post("/usuarios").contentType("application/json")
                        .content(DATOS.replace("ana@foro.cl", "sin-correo")))
                .andExpect(status().isBadRequest());
    }

    @Test void recuperarClaveYNombresPublicos() throws Exception {
        mvc.perform(post("/usuarios").contentType("application/json").content(DATOS.replace("AnaDemo2026!", "sinreglas")))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/usuarios").contentType("application/json").content(DATOS)).andExpect(status().isCreated());
        mvc.perform(get("/usuarios/nombres")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").exists()).andExpect(jsonPath("$[0].correo").doesNotExist());
        String cuerpo = mvc.perform(post("/auth/recuperar").contentType("application/json")
                        .content("{\"correo\":\"ana@foro.cl\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String codigo = cuerpo.replaceAll("\\D", "");
        String nueva = "{\"correo\":\"ana@foro.cl\",\"codigo\":\"%s\",\"clave\":\"NuevaDemo2026!\"}";
        mvc.perform(post("/auth/recuperar/confirmar").contentType("application/json").content(nueva.formatted("000000")))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/auth/recuperar/confirmar").contentType("application/json").content(nueva.formatted(codigo)))
                .andExpect(status().isNoContent());
        mvc.perform(post("/auth/recuperar/confirmar").contentType("application/json").content(nueva.formatted(codigo)))
                .andExpect(status().isBadRequest());
        var ana = repository.findByCorreo("ana@foro.cl").orElseThrow();
        // Actualizar sin clave conserva la actual.
        mvc.perform(put("/usuarios/" + ana.getId()).with(httpBasic("ana@foro.cl","NuevaDemo2026!"))
                .contentType("application/json").content("{\"nombre\":\"Anita\",\"correo\":\"ana@foro.cl\"}"))
                .andExpect(status().isOk());
        mvc.perform(post("/auth/login").with(httpBasic("ana@foro.cl","NuevaDemo2026!"))).andExpect(status().isOk());
    }

    @Test void registroNoSobrescribeUnUsuarioNiPermiteElegirRol() throws Exception {
        var admin = repository.findByCorreo("admin@foro.cl").orElseThrow();
        String datos = DATOS.replace("{", "{\"id\":" + admin.getId() + ",\"rol\":\"ADMIN\",");
        mvc.perform(post("/usuarios").contentType("application/json").content(datos))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.rol").value("USUARIO"));
        var ana = repository.findByCorreo("ana@foro.cl").orElseThrow();
        assertThat(ana.getId()).isNotEqualTo(admin.getId());
        assertThat(repository.findById(admin.getId()).orElseThrow().getCorreo()).isEqualTo("admin@foro.cl");
    }
}
