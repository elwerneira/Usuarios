package usuario.service.web;

import java.net.URI;
import java.util.List;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import usuario.service.service.UsuarioService;
import usuario.service.service.UsuarioService.*;

@RestController
public class UsuarioController {
    private final UsuarioService service;
    public UsuarioController(UsuarioService service) { this.service = service; }

    @PostMapping("/auth/login")
    public Perfil login(Authentication auth) { return service.actual(auth); }

    @PostMapping("/auth/recuperar")
    public Codigo recuperar(@Valid @RequestBody Solicitud datos) { return service.solicitarRecuperacion(datos); }

    @PostMapping("/auth/recuperar/confirmar")
    public ResponseEntity<Void> restablecer(@Valid @RequestBody Restablecer datos) {
        service.restablecer(datos);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/usuarios/nombres")
    public List<Nombre> nombres() { return service.nombres(); }

    @PostMapping("/usuarios")
    public ResponseEntity<Perfil> crear(@Valid @RequestBody Datos datos) {
        var creado = service.crear(datos);
        return ResponseEntity.created(URI.create("/usuarios/" + creado.id())).body(creado);
    }

    @GetMapping("/usuarios")
    public List<Perfil> listar() { return service.listar(); }

    @GetMapping("/usuarios/{id}")
    public Perfil obtener(@PathVariable Long id, Authentication auth) { return service.obtener(id, auth); }

    @PutMapping("/usuarios/{id}")
    public Perfil actualizar(@PathVariable Long id, @Valid @RequestBody Cambios datos, Authentication auth) {
        return service.actualizar(id, datos, auth);
    }

    @PutMapping("/usuarios/{id}/rol")
    public Perfil cambiarRol(@PathVariable Long id, @Valid @RequestBody CambioRol datos) {
        return service.cambiarRol(id, datos);
    }

    @DeleteMapping("/usuarios/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id, Authentication auth) {
        service.eliminar(id, auth);
        return ResponseEntity.noContent().build();
    }
}
