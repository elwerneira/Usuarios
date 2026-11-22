package ${package}.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import ${package}.model.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByCorreo(String correo);
}
