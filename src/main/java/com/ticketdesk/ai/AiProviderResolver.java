package com.ticketdesk.ai;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.ticketdesk.common.ApiException;
import com.ticketdesk.user.AiSettingsService;
import com.ticketdesk.user.User;

/**
 * Elige el proveedor configurado por el usuario. Si no hay configuración, usa
 * el MockProvider y no pide clave. Para cualquier proveedor real exige la API
 * key cifrada del usuario y la descifra sólo en memoria, justo antes de usarla.
 */
@Component
public class AiProviderResolver {

    /** Proveedor y clave que se pasan a cada llamada. La clave es null para el mock. */
    public record Seleccion(AiProvider provider, String apiKey) {
    }

    private final Map<String, AiProvider> providers;
    private final AiSettingsService settings;

    public AiProviderResolver(List<AiProvider> proveedores, AiSettingsService settings) {
        this.providers = proveedores.stream()
                .collect(Collectors.toMap(p -> p.nombre().toUpperCase(Locale.ROOT),
                        Function.identity(), (primero, segundo) -> primero));
        this.settings = settings;
        if (!this.providers.containsKey(MockProvider.NOMBRE)) {
            throw new IllegalStateException("Debe existir un AiProvider con nombre MOCK");
        }
    }

    public Seleccion resolver(User actor) {
        String nombre = Optional.ofNullable(settings.get(actor).provider())
                .map(String::trim)
                .filter(texto -> !texto.isEmpty())
                .orElse(MockProvider.NOMBRE);

        if (nombre.equalsIgnoreCase(MockProvider.NOMBRE)) {
            return new Seleccion(providers.get(MockProvider.NOMBRE), null);
        }

        String apiKey = settings.apiKey(actor);
        AiProvider provider = providers.get(nombre.toUpperCase(Locale.ROOT));
        if (provider == null) {
            throw ApiException.badRequest("El proveedor '" + nombre
                    + "' todavía no está implementado. Configurá MOCK o un proveedor disponible.");
        }
        return new Seleccion(provider, apiKey);
    }
}
