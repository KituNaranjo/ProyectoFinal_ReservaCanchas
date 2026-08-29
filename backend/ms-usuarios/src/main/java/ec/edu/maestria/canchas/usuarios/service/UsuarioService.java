package ec.edu.maestria.canchas.usuarios.service;

import ec.edu.maestria.canchas.usuarios.domain.Usuario;
import ec.edu.maestria.canchas.usuarios.dto.UsuarioResponse;
import ec.edu.maestria.canchas.usuarios.exception.RecursoNoEncontradoException;
import ec.edu.maestria.canchas.usuarios.exception.ReglaNegocioException;
import ec.edu.maestria.canchas.usuarios.repository.UsuarioRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Consulta y administracion del padron de usuarios (rol ADMINISTRADOR).
 */
@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;

    public UsuarioService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar() {
        return usuarioRepository.findAllByOrderByNombreAsc().stream()
                .map(UsuarioResponse::desde)
                .toList();
    }

    @Transactional(readOnly = true)
    public UsuarioResponse obtener(Long id) {
        return UsuarioResponse.desde(buscar(id));
    }

    @Transactional(readOnly = true)
    public UsuarioResponse obtenerPorEmail(String email) {
        return usuarioRepository.findByEmailIgnoreCase(email)
                .map(UsuarioResponse::desde)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el usuario " + email));
    }

    /**
     * Activa o inactiva un usuario. Un administrador no puede inactivarse a si
     * mismo, para evitar dejar el sistema sin ningun administrador operativo.
     */
    @Transactional
    public UsuarioResponse cambiarEstado(Long id, boolean activo, Long idSolicitante) {
        Usuario usuario = buscar(id);
        if (!activo && usuario.getId().equals(idSolicitante)) {
            throw new ReglaNegocioException("Un administrador no puede inactivar su propia cuenta");
        }
        usuario.setActivo(activo);
        return UsuarioResponse.desde(usuario);
    }

    private Usuario buscar(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el usuario con id " + id));
    }
}
