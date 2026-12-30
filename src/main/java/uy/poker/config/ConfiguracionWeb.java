package uy.poker.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import uy.poker.dominio.Administrador;
import uy.poker.dominio.Jugador;
import uy.poker.dominio.Usuario;
import uy.poker.servicios.Fachada;
import uy.poker.web.InterceptorSesion;

@Configuration
public class ConfiguracionWeb implements WebMvcConfigurer {

    private final Fachada fachada;

    public ConfiguracionWeb(Fachada fachada) {
        this.fachada = fachada;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registro) {
        registro.addInterceptor(new InterceptorSesion(fachada, Jugador.class)).addPathPatterns("/api/jugador/**");
        registro.addInterceptor(new InterceptorSesion(fachada, Administrador.class)).addPathPatterns("/api/admin/**");
        registro.addInterceptor(new InterceptorSesion(fachada, Usuario.class)).addPathPatterns("/api/sesion/**");
    }
}
