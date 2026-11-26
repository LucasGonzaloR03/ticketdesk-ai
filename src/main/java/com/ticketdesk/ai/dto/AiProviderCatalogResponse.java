package com.ticketdesk.ai.dto;

import java.util.List;

public record AiProviderCatalogResponse(List<Proveedor> providers) {

    public record Proveedor(
            String id,
            String nombre,
            String descripcion,
            boolean requiereApiKey,
            List<String> modelos,
            String modeloPorDefecto,
            List<String> prefijosKey) {
    }
}
