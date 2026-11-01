package usuario.service.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import usuario.service.model.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByCorreo(String correo);
}
