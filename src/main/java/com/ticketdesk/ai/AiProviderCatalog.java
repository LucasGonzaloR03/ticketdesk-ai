package com.ticketdesk.ai;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.ticketdesk.common.ApiException;

/**
 * Catálogo único de proveedores y modelos. La UI lo consume para armar los
 * selects y el backend lo usa para validar lo que se guarda.
 */
@Component
public class AiProviderCatalog {

    public record Proveedor(
            String id,
            String nombre,
            String descripcion,
            boolean requiereApiKey,
            List<String> modelos,
            String modeloPorDefecto,
            List<String> prefijosKey) {
    }

    private final Map<String, Proveedor> porId;

    public AiProviderCatalog() {
        List<Proveedor> proveedores = List.of(
                new Proveedor("MOCK", "Demo (Mock)",
                        "Respuestas fijas, sin red y sin clave.", false,
                        List.of(), null, List.of()),
                new Proveedor("OPENAI", "OpenAI",
                        "API de OpenAI.", true,
                        List.of("gpt-6-luna", "gpt-6.2-sol", "gpt-6.2-astra"), "gpt-6-luna",
                        List.of("sk-proj-", "sk-")),
                new Proveedor("ANTHROPIC", "Anthropic",
                        "API de Claude (Messages).", true,
                        List.of("claude-haiku-5-5", "claude-sonnet-5-5", "claude-opus-5-5"),
                        "claude-haiku-5-5", List.of("sk-ant-")),
                new Proveedor("GEMINI", "Google Gemini",
                        "API de Gemini (generateContent).", true,
                        List.of("gemini-3.5-flash-lite", "gemini-4-hydrogen", "gemini-4-carbon"),
                        "gemini-4-hydrogen", List.of("AIza")));

        this.porId = proveedores.stream().collect(LinkedHashMap::new,
                (mapa, proveedor) -> mapa.put(proveedor.id().toUpperCase(Locale.ROOT), proveedor),
                Map::putAll);
    }

    public List<Proveedor> todos() {
        return new ArrayList<>(porId.values());
    }

    public Proveedor buscar(String id) {
        if (id == null || id.isBlank()) {
            return porId.get("MOCK");
        }
        Proveedor encontrado = porId.get(id.trim().toUpperCase(Locale.ROOT));
        if (encontrado == null) {
            throw ApiException.badRequest("El proveedor '" + id
                    + "' todavía no está implementado. Elegí uno de la lista.");
        }
        return encontrado;
    }

    public String modelo(String id, String modelo) {
        Proveedor proveedor = buscar(id);
        if (!proveedor.requiereApiKey()) {
            return null;
        }
        if (modelo == null || modelo.isBlank()) {
            return proveedor.modeloPorDefecto();
        }
        String elegido = modelo.trim();
        if (!proveedor.modelos().contains(elegido)) {
            throw ApiException.badRequest("El modelo '" + elegido
                    + "' no está disponible para " + proveedor.nombre()
                    + ". Elegí uno de la lista.");
        }
        return elegido;
    }

    public String sugerirPorClave(String apiKey) {
        if (apiKey == null || apiKey.isBlank()) {
            return null;
        }
        String clave = apiKey.trim();
        return porId.values().stream()
                .flatMap(proveedor -> proveedor.prefijosKey().stream()
                        .map(prefijo -> new Sugerencia(prefijo, proveedor.id())))
                .sorted(Comparator.comparingInt((Sugerencia s) -> s.prefijo().length()).reversed())
                .filter(sugerencia -> clave.startsWith(sugerencia.prefijo()))
                .map(Sugerencia::proveedor)
                .findFirst()
                .orElse(null);
    }

    private record Sugerencia(String prefijo, String proveedor) {
    }
}
