package uy.poker.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.HandlerInterceptor;
import uy.poker.dominio.Usuario;
import uy.poker.servicios.Fachada;
import uy.poker.servicios.Sesion;

/** Exige una sesión del rol indicado y la deja disponible para los controladores. */
public class InterceptorSesion implements HandlerInterceptor {

    static final String SESION = "sesion";
    static final String USUARIO = "usuario";
    private static final String PREFIJO = "Bearer ";

    private final Fachada fachada;
    private final Class<? extends Usuario> rol;

    public InterceptorSesion(Fachada fachada, Class<? extends Usuario> rol) {
        this.fachada = fachada;
        this.rol = rol;
    }

    @Override
    public boolean preHandle(HttpServletRequest pedido, HttpServletResponse respuesta, Object handler) {
        String cabecera = pedido.getHeader("Authorization");
        Sesion sesion = cabecera == null || !cabecera.startsWith(PREFIJO)
                ? null : fachada.buscarSesion(cabecera.substring(PREFIJO.length()));
        if (sesion == null || !rol.isInstance(sesion.getUsuario())) {
            throw new SesionInvalidaException();
        }
        pedido.setAttribute(SESION, sesion);
        pedido.setAttribute(USUARIO, sesion.getUsuario());
        return true;
    }
}
