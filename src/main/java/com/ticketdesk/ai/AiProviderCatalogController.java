package com.ticketdesk.ai;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ticketdesk.ai.AiProviderCatalog.Proveedor;
import com.ticketdesk.ai.dto.AiProviderCatalogResponse;

@RestController
@RequestMapping("/api/ai/providers")
public class AiProviderCatalogController {

    private final AiProviderCatalog catalogo;

    public AiProviderCatalogController(AiProviderCatalog catalogo) {
        this.catalogo = catalogo;
    }

    @GetMapping
    public AiProviderCatalogResponse listar() {
        List<AiProviderCatalogResponse.Proveedor> proveedores = catalogo.todos().stream()
                .map(this::respuesta)
                .toList();
        return new AiProviderCatalogResponse(proveedores);
    }

    private AiProviderCatalogResponse.Proveedor respuesta(Proveedor proveedor) {
        return new AiProviderCatalogResponse.Proveedor(
                proveedor.id(),
                proveedor.nombre(),
                proveedor.descripcion(),
                proveedor.requiereApiKey(),
                proveedor.modelos(),
                proveedor.modeloPorDefecto(),
                proveedor.prefijosKey());
    }
}
