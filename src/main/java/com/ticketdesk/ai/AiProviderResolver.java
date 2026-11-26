package com.ticketdesk.ai;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.ticketdesk.ai.AiProviderCatalog.Proveedor;
import com.ticketdesk.common.ApiException;
import com.ticketdesk.user.AiSettingsService;
import com.ticketdesk.user.User;
import com.ticketdesk.user.dto.AiSettingsResponse;

/**
 * Elige el proveedor configurado por el usuario. Si no hay configuración, usa
 * el MockProvider y no pide clave. Para cualquier proveedor real exige la API
 * key cifrada del usuario y la descifra sólo en memoria, justo antes de usarla.
 */
@Component
public class AiProviderResolver {

    /** Proveedor, modelo y clave que se pasan a cada llamada. */
    public record Seleccion(AiProvider provider, String modelo, String apiKey) {
    }

    private final Map<String, AiProvider> providers;
    private final AiSettingsService settings;
    private final AiProviderCatalog catalogo;

    public AiProviderResolver(List<AiProvider> proveedores, AiSettingsService settings,
            AiProviderCatalog catalogo) {
        this.providers = proveedores.stream()
                .collect(Collectors.toMap(p -> p.nombre().toUpperCase(Locale.ROOT),
                        Function.identity(), (primero, segundo) -> primero));
        this.settings = settings;
        this.catalogo = catalogo;
        if (!this.providers.containsKey(MockProvider.NOMBRE)) {
            throw new IllegalStateException("Debe existir un AiProvider con nombre MOCK");
        }
    }

    public Seleccion resolver(User actor) {
        AiSettingsResponse configuracion = settings.get(actor);
        String nombre = Optional.ofNullable(configuracion.provider())
                .map(String::trim)
                .filter(texto -> !texto.isEmpty())
                .orElse(MockProvider.NOMBRE);

        Proveedor proveedor = catalogo.buscar(nombre);
        AiProvider implementacion = providers.get(proveedor.id());
        if (!proveedor.requiereApiKey()) {
            return new Seleccion(implementacion, null, null);
        }

        String apiKey = settings.apiKey(actor);
        if (implementacion == null) {
            throw ApiException.badRequest("El proveedor '" + nombre
                    + "' todavía no está implementado. Elegí uno de la lista.");
        }
        String modelo = catalogo.modelo(proveedor.id(), configuracion.model());
        return new Seleccion(implementacion, modelo, apiKey);
    }
}
