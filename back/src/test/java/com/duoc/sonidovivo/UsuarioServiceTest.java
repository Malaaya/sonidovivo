package com.duoc.sonidovivo;

import static org.assertj.core.api.Assertions.assertThat;

import com.duoc.sonidovivo.dto.UsuarioUpdateRequest;
import com.duoc.sonidovivo.model.Rol;
import com.duoc.sonidovivo.model.Usuario;
import com.duoc.sonidovivo.repository.UsuarioRepository;
import com.duoc.sonidovivo.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class UsuarioServiceTest {

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void actualizarCuentaPermiteCambiarDatosYConservaLaContrasenaSiNoSeEnvía() {
        Usuario usuario = new Usuario();
        usuario.setRun("33333333-3");
        usuario.setNombre("Nombre anterior");
        usuario.setEmail("anterior@sonidovivo.cl");
        usuario.setPassword(passwordEncoder.encode("clave-anterior"));
        usuario.setRol(Rol.CLIENTE);
        usuario = usuarioRepository.save(usuario);

        var actualizado = usuarioService.actualizar(
                usuario.getId(),
                new UsuarioUpdateRequest(
                        "33333333-3",
                        "Nombre actualizado",
                        "actualizado@sonidovivo.cl",
                        "56912345678",
                        null,
                        Rol.VENDEDOR));

        Usuario guardado = usuarioRepository.findById(usuario.getId()).orElseThrow();
        assertThat(actualizado.nombre()).isEqualTo("Nombre actualizado");
        assertThat(actualizado.rol()).isEqualTo("VENDEDOR");
        assertThat(guardado.getEmail()).isEqualTo("actualizado@sonidovivo.cl");
        assertThat(passwordEncoder.matches("clave-anterior", guardado.getPassword())).isTrue();
    }
}
