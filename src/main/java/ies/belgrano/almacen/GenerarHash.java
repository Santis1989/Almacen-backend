
package ies.belgrano.almacen;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.io.Console;

public class GenerarHash {

    public static void main(String[] args) {

        Console consola = System.console();

        if (consola == null) {
            System.out.println(
                    "Ejecutá esta clase desde una terminal interactiva."
            );
            return;
        }

        char[] clave = consola.readPassword(
                "Ingresá la nueva contraseña del administrador: "
        );

        if (clave == null || clave.length < 12) {
            System.out.println(
                    "La contraseña debe tener al menos 12 caracteres."
            );
            return;
        }

        try {
            BCryptPasswordEncoder encoder =
                    new BCryptPasswordEncoder();

            String hash = encoder.encode(new String(clave));

            System.out.println("Hash BCrypt:");
            System.out.println(hash);

        } finally {
            java.util.Arrays.fill(clave, '\0');
        }
    }
}
