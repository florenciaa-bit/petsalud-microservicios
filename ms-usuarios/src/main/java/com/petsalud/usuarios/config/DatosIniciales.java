package com.petsalud.usuarios.config;

import com.petsalud.usuarios.entity.Rol;
import com.petsalud.usuarios.entity.Usuario;
import com.petsalud.usuarios.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Crea el gerente y el empleado iniciales, porque el registro publico solo crea clientes. */
@Component
public class DatosIniciales implements CommandLineRunner {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final String gerenteEmail;
    private final String gerentePassword;
    private final String empleadoEmail;
    private final String empleadoPassword;

    public DatosIniciales(UsuarioRepository usuarios, PasswordEncoder encoder,
                          @Value("${app.seed.gerente.email:}") String gerenteEmail,
                          @Value("${app.seed.gerente.password:}") String gerentePassword,
                          @Value("${app.seed.empleado.email:}") String empleadoEmail,
                          @Value("${app.seed.empleado.password:}") String empleadoPassword) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.gerenteEmail = gerenteEmail;
        this.gerentePassword = gerentePassword;
        this.empleadoEmail = empleadoEmail;
        this.empleadoPassword = empleadoPassword;
    }

    @Override
    public void run(String... args) {
        crear(gerenteEmail, gerentePassword, "Gerente", Rol.GERENTE);
        crear(empleadoEmail, empleadoPassword, "Veterinario", Rol.EMPLEADO);
    }

    private void crear(String email, String password, String nombre, Rol rol) {
        if (email.isBlank() || password.isBlank() || usuarios.findByEmail(email).isPresent()) {
            return;
        }
        usuarios.save(Usuario.builder()
                .email(email)
                .password(encoder.encode(password))
                .nombre(nombre)
                .apellido("PetSalud")
                .rol(rol)
                .build());
    }
}
