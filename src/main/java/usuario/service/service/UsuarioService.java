package usuario.service.service;

import java.nio.charset.StandardCharsets;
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

    public record Datos(@NotBlank @Size(max=100) String nombre,
                        @NotBlank @Email @Size(max=254) String correo,
                        @NotBlank @Size(min=8, max=72) String clave) {}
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

    public Perfil actualizar(Long id, Datos datos, Authentication auth) {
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

    private void aplicar(Usuario usuario, Datos datos) {
        usuario.setNombre(datos.nombre().trim());
        usuario.setCorreo(datos.correo().trim().toLowerCase(Locale.ROOT));
        usuario.setClave(claveCodificada(datos.clave()));
    }

    private String claveCodificada(String clave) {
        if (clave.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La clave supera 72 bytes");
        }
        return encoder.encode(clave);
    }
}
