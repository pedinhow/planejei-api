package br.edu.ufersa.planejei.usuario.repository;

import br.edu.ufersa.planejei.usuario.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

/**
 * Acesso aos usuários.
 *
 * <p>As buscas por e-mail ignoram maiúsculas/minúsculas. O PostgreSQL trata
 * texto de forma case-sensitive na constraint unique; a normalização no
 * repositório evita que o serviço precise repetir essa regra em todo lugar.</p>
 */
public interface UsuarioRepository extends JpaRepository<Usuario, UUID> {

	Optional<Usuario> findByEmailIgnoreCase(String email);

	boolean existsByEmailIgnoreCase(String email);

}
