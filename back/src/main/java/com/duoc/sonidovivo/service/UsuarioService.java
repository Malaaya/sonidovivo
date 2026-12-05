package com.duoc.sonidovivo.service;

import com.duoc.sonidovivo.dto.UsuarioResponse;
import com.duoc.sonidovivo.dto.UsuarioUpdateRequest;
import com.duoc.sonidovivo.exception.ApiException;
import com.duoc.sonidovivo.model.Usuario;
import com.duoc.sonidovivo.repository.BoletaRepository;
import com.duoc.sonidovivo.repository.UsuarioRepository;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final BoletaRepository boletaRepository;
    private final PasswordEncoder passwordEncoder;

    public List<UsuarioResponse> listar() {
        return usuarioRepository.findAll().stream().map(UsuarioResponse::desde).toList();
    }

    public UsuarioResponse obtener(Long id) {
        return UsuarioResponse.desde(buscar(id));
    }

    @Transactional
    public UsuarioResponse actualizar(Long id, UsuarioUpdateRequest request) {
        Usuario usuario = buscar(id);
        String run = request.run().trim().toUpperCase(Locale.ROOT);
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        if (usuarioRepository.existsByRunAndIdNot(run, id)) {
            throw new ApiException(HttpStatus.CONFLICT, "Ya existe una cuenta con ese RUN");
        }
        if (usuarioRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new ApiException(HttpStatus.CONFLICT, "Ya existe una cuenta con ese correo");
        }

        usuario.setRun(run);
        usuario.setNombre(request.nombre().trim());
        usuario.setEmail(email);
        usuario.setTelefono(request.telefono() == null || request.telefono().isBlank()
                ? null
                : request.telefono().trim());
        usuario.setRol(request.rol());
        if (request.password() != null && !request.password().isBlank()) {
            usuario.setPassword(passwordEncoder.encode(request.password()));
        }
        return UsuarioResponse.desde(usuario);
    }

    @Transactional
    public void eliminar(Long id) {
        Usuario usuario = buscar(id);
        if (boletaRepository.existsByUsuarioId(id)) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "No se puede eliminar el usuario porque tiene boletas asociadas");
        }
        usuarioRepository.delete(usuario);
    }

    private Usuario buscar(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,
                        "Usuario no encontrado con id " + id));
    }
}
