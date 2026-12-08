package usuario.service.service;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.List;
import java.util.Locale;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import usuario.service.model.Usuario;
import usuario.service.model.Usuario.Rol;
import usuario.service.repository.UsuarioRepository;

@Service
@Transactional
public class UsuarioService {
    private final UsuarioRepository repository;
    private final PasswordEncoder encoder;

    public UsuarioService(UsuarioRepository repository, PasswordEncoder encoder) {
        this.repository = repository;
        this.encoder = encoder;
    }

    // 10 a 64 caracteres, minuscula, mayuscula, numero, simbolo y sin espacios.
    private static final String CLAVE_SEGURA = "^(?=.{10,64}$)(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9\\s])\\S+$";

    public record Datos(@NotBlank @Size(max=100) String nombre,
                        @NotBlank @Email @Size(max=254) String correo,
                        @NotBlank @Pattern(regexp=CLAVE_SEGURA) String clave) {}
    // clave null = conservar la actual
    public record Cambios(@NotBlank @Size(max=100) String nombre,
                          @NotBlank @Email @Size(max=254) String correo,
                          @Pattern(regexp=CLAVE_SEGURA) String clave) {}
    public record Nombre(Long id, String nombre) {}
    public record Solicitud(@NotBlank @Email String correo) {}
    public record Restablecer(@NotBlank @Email String correo, @NotBlank String codigo,
                              @NotBlank @Pattern(regexp=CLAVE_SEGURA) String clave) {}
    public record Codigo(String codigo) {}
    private record Pendiente(String codigo, Instant expira, int intentos) {}

    // shortcut: codigos en memoria y devueltos en la respuesta porque no hay servidor de correo;
    // en produccion se envian por correo, si no cualquiera que sepa un correo puede cambiar su clave.
    private final Map<String, Pendiente> pendientes = new ConcurrentHashMap<>();
    private final SecureRandom azar = new SecureRandom();
    public record Perfil(Long id, String nombre, String correo, Rol rol) {}
    public record CambioRol(@NotNull Rol rol) {}

    public static Perfil perfil(Usuario u) {
        return new Perfil(u.getId(), u.getNombre(), u.getCorreo(), u.getRol());
    }

    @Transactional(readOnly=true)
    public List<Perfil> listar() {
        return repository.findAll().stream().map(UsuarioService::perfil).toList();
    }

    @Transactional(readOnly=true)
    public Perfil actual(Authentication auth) {
        return perfil(repository.findByCorreo(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED)));
    }

    public Perfil crear(Datos datos) {
        var usuario = Usuario.builder()
                .nombre(datos.nombre().trim())
                .correo(datos.correo().trim().toLowerCase(Locale.ROOT))
                .clave(claveCodificada(datos.clave()))
                .build();
        return perfil(repository.saveAndFlush(usuario));
    }

    @Transactional(readOnly=true)
    public Perfil obtener(Long id, Authentication auth) {
        var usuario = buscar(id);
        verificar(usuario, auth);
        return perfil(usuario);
    }

    public Perfil actualizar(Long id, Cambios datos, Authentication auth) {
        var usuario = buscar(id);
        verificar(usuario, auth);
        aplicar(usuario, datos);
        return perfil(repository.saveAndFlush(usuario));
    }

    public void eliminar(Long id, Authentication auth) {
        var usuario = buscar(id);
        verificar(usuario, auth);
        repository.delete(usuario);
    }

    public Perfil cambiarRol(Long id, CambioRol datos) {
        var usuario = buscar(id);
        usuario.setRol(datos.rol());
        return perfil(repository.saveAndFlush(usuario));
    }

    @Transactional(readOnly=true)
    public List<Nombre> nombres() {
        return repository.findAll().stream().map(u -> new Nombre(u.getId(), u.getNombre())).toList();
    }

    public Codigo solicitarRecuperacion(Solicitud datos) {
        var usuario = porCorreo(datos.correo());
        var codigo = String.valueOf(100000 + azar.nextInt(900000));
        pendientes.put(usuario.getCorreo(), new Pendiente(codigo, Instant.now().plusSeconds(600), 0));
        return new Codigo(codigo);
    }

    public void restablecer(Restablecer datos) {
        var correo = datos.correo().trim().toLowerCase(Locale.ROOT);
        var p = pendientes.get(correo);
        if (p == null || Instant.now().isAfter(p.expira()) || !p.codigo().equals(datos.codigo().trim())) {
            // Cinco intentos fallidos invalidan el codigo.
            pendientes.computeIfPresent(correo, (k, v) -> v.intentos() >= 4 ? null
                    : new Pendiente(v.codigo(), v.expira(), v.intentos() + 1));
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El codigo no es valido o ya vencio");
        }
        porCorreo(correo).setClave(claveCodificada(datos.clave()));
        pendientes.remove(correo);
    }

    private Usuario porCorreo(String correo) {
        return repository.findByCorreo(correo.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No existe una cuenta con ese correo"));
    }

    private Usuario buscar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
    }

    private void verificar(Usuario usuario, Authentication auth) {
        boolean admin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (!admin && !usuario.getCorreo().equals(auth.getName())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo puede gestionar su propio usuario");
        }
    }

    private void aplicar(Usuario usuario, Cambios datos) {
        usuario.setNombre(datos.nombre().trim());
        usuario.setCorreo(datos.correo().trim().toLowerCase(Locale.ROOT));
        if (datos.clave() != null) usuario.setClave(claveCodificada(datos.clave()));
    }

    private String claveCodificada(String clave) {
        if (clave.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La clave supera 72 bytes");
        }
        return encoder.encode(clave);
    }
}
