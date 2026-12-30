package uy.poker.servicios;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import uy.poker.dominio.PokerException;
import uy.poker.dominio.Usuario;

@Service
class ServicioUsuarios {

    private final PasswordEncoder encoder;
    private final Map<String, Usuario> usuarios = new ConcurrentHashMap<>();
    private final Map<String, Sesion> sesiones = new ConcurrentHashMap<>();

    ServicioUsuarios(PasswordEncoder encoder) {
        this.encoder = encoder;
    }

    void agregar(Usuario usuario) {
        usuarios.put(usuario.getCedula(), usuario);
    }

    /** Una sesión sin ninguna pantalla abierta (por ejemplo, porque se cerró la pestaña) se reemplaza. */
    synchronized Sesion ingresar(String cedula, String password, Class<? extends Usuario> rol) throws PokerException {
        Usuario usuario = cedula == null ? null : usuarios.get(cedula.trim());
        if (!rol.isInstance(usuario) || password == null || !encoder.matches(password, usuario.getHashPassword())) {
            throw new PokerException("Credenciales incorrectas");
        }
        for (Sesion abierta : sesiones.values()) {
            if (abierta.getUsuario() == usuario) {
                if (abierta.estaConectada()) {
                    throw new PokerException("Acceso denegado. El usuario ya está logueado");
                }
                sesiones.remove(abierta.getToken());
            }
        }
        Sesion sesion = new Sesion(usuario);
        sesiones.put(sesion.getToken(), sesion);
        return sesion;
    }

    void salir(Sesion sesion) {
        sesiones.remove(sesion.getToken());
    }

    /** @return null si el token no corresponde a una sesión abierta */
    Sesion buscarSesion(String token) {
        return token == null ? null : sesiones.get(token);
    }
}
