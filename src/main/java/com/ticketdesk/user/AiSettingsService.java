package com.ticketdesk.user;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ticketdesk.ai.AiProviderCatalog;
import com.ticketdesk.ai.AiProviderCatalog.Proveedor;
import com.ticketdesk.common.ApiException;
import com.ticketdesk.crypto.AesGcmCryptoService;
import com.ticketdesk.crypto.Ciphertext;
import com.ticketdesk.user.dto.AiSettingsRequest;
import com.ticketdesk.user.dto.AiSettingsResponse;

@Service
@Transactional
public class AiSettingsService {

    private final UserAiSettingsRepository settings;
    private final AesGcmCryptoService crypto;
    private final AiProviderCatalog catalogo;

    public AiSettingsService(UserAiSettingsRepository settings, AesGcmCryptoService crypto,
            AiProviderCatalog catalogo) {
        this.settings = settings;
        this.crypto = crypto;
        this.catalogo = catalogo;
    }

    public AiSettingsResponse get(User user) {
        return settings.findById(user.getId())
                .map(AiSettingsService::respuesta)
                .orElseGet(() -> new AiSettingsResponse(null, null, null, null));
    }

    public AiSettingsResponse save(User user, AiSettingsRequest request) {
        Proveedor proveedor = catalogo.buscar(request.provider());
        String modelo = catalogo.modelo(proveedor.id(), request.model());

        UserAiSettings config = settings.findById(user.getId()).orElseGet(() -> {
            UserAiSettings nueva = new UserAiSettings();
            nueva.setUserId(user.getId());
            return nueva;
        });

        config.setProvider(proveedor.id());
        config.setModel(modelo);
        if (proveedor.requiereApiKey()) {
            String apiKey = request.apiKey();
            if (apiKey == null || apiKey.isBlank()) {
                throw ApiException.badRequest(
                        "La api key es obligatoria para " + proveedor.nombre());
            }
            Ciphertext cifrado = crypto.encrypt(apiKey, aad(user));
            config.setEncryptedKey(cifrado.encrypted());
            config.setIv(cifrado.iv());
            config.setKeyHint(mascar(apiKey));
        } else {
            config.setEncryptedKey(null);
            config.setIv(null);
            config.setKeyHint(null);
        }
        config.setUpdatedAt(Instant.now());
        return respuesta(settings.save(config));
    }

    public void delete(User user) {
        settings.findById(user.getId()).ifPresent(config -> {
            config.setProvider(null);
            config.setModel(null);
            config.setEncryptedKey(null);
            config.setIv(null);
            config.setKeyHint(null);
            config.setUpdatedAt(Instant.now());
        });
    }

    /**
     * La etapa 5 usa este método justo antes de llamar al proveedor: el texto
     * plano vive en memoria durante esa llamada y nunca se persiste ni se loguea.
     */
    public String apiKey(User user) {
        UserAiSettings config = settings.findById(user.getId()).orElseThrow(() -> sinClave());
        if (config.getEncryptedKey() == null || config.getIv() == null) {
            throw sinClave();
        }
        return crypto.decrypt(config.getEncryptedKey(), config.getIv(), aad(user));
    }

    private static ApiException sinClave() {
        return ApiException.badRequest("No hay API key configurada. Cargala con PUT /api/me/ai-settings");
    }

    private static AiSettingsResponse respuesta(UserAiSettings config) {
        return new AiSettingsResponse(config.getProvider(), config.getModel(),
                config.getKeyHint(), config.getUpdatedAt());
    }

    private static String mascar(String apiKey) {
        String limpia = apiKey.trim();
        String cola = limpia.length() > 4 ? limpia.substring(limpia.length() - 4) : limpia;
        return "****" + cola;
    }

    private static byte[] aad(User user) {
        return Long.toString(user.getId()).getBytes(UTF_8);
    }
}
