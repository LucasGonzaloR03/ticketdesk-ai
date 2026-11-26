package com.ticketdesk.user;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ticketdesk.ai.AiProviderCatalog;
import com.ticketdesk.common.ApiException;
import com.ticketdesk.crypto.AesGcmCryptoService;
import com.ticketdesk.crypto.Ciphertext;
import com.ticketdesk.user.dto.AiSettingsRequest;
import com.ticketdesk.user.dto.AiSettingsResponse;

@ExtendWith(MockitoExtension.class)
class AiSettingsServiceTest {

    @Mock
    private UserAiSettingsRepository settings;
    @Mock
    private AesGcmCryptoService crypto;
    @Spy
    private AiProviderCatalog catalogo = new AiProviderCatalog();
    @InjectMocks
    private AiSettingsService service;

    private final User usuario = usuario();

    @Test
    void getSinConfiguracionDevuelveCamposVacios() {
        when(settings.findById(5L)).thenReturn(Optional.empty());

        AiSettingsResponse respuesta = service.get(usuario);

        assertNull(respuesta.provider());
        assertNull(respuesta.model());
        assertNull(respuesta.keyHint());
        assertNull(respuesta.updatedAt());
    }

    @Test
    void guardarCifraLaClaveYDevuelveSoloElHint() {
        when(settings.findById(5L)).thenReturn(Optional.empty());
        when(crypto.encrypt(eq("sk-prueba-1234"), any(byte[].class)))
                .thenReturn(new Ciphertext(new byte[] { 1, 2 }, new byte[12]));
        when(settings.save(any(UserAiSettings.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

        AiSettingsResponse respuesta = service.save(usuario,
                new AiSettingsRequest("OPENAI", "gpt-6-luna", "sk-prueba-1234"));

        ArgumentCaptor<UserAiSettings> captor = ArgumentCaptor.forClass(UserAiSettings.class);
        verify(settings).save(captor.capture());
        UserAiSettings guardado = captor.getValue();
        assertEquals("****1234", respuesta.keyHint());
        assertEquals("OPENAI", guardado.getProvider());
        assertEquals("gpt-6-luna", guardado.getModel());
        assertEquals(12, guardado.getIv().length);
        assertArrayEquals(new byte[] { 1, 2 }, guardado.getEncryptedKey());
    }

    @Test
    void guardarSobreConfiguracionExistenteLaActualiza() {
        UserAiSettings existente = new UserAiSettings();
        existente.setUserId(5L);
        existente.setProvider("ANTERIOR");
        when(settings.findById(5L)).thenReturn(Optional.of(existente));
        when(crypto.encrypt(anyString(), any(byte[].class)))
                .thenReturn(new Ciphertext(new byte[] { 9 }, new byte[12]));
        when(settings.save(existente)).thenReturn(existente);

        AiSettingsResponse respuesta = service.save(usuario,
                new AiSettingsRequest("GEMINI", null, "otra-clave-9876"));

        assertEquals("GEMINI", respuesta.provider());
        assertEquals("gemini-4-hydrogen", respuesta.model());
        assertEquals("****9876", respuesta.keyHint());
        verify(settings).save(existente);
    }

    @Test
    void guardarMockNoGuardaClave() {
        when(settings.findById(5L)).thenReturn(Optional.empty());
        when(settings.save(any(UserAiSettings.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

        AiSettingsResponse respuesta = service.save(usuario,
                new AiSettingsRequest("MOCK", null, null));

        ArgumentCaptor<UserAiSettings> captor = ArgumentCaptor.forClass(UserAiSettings.class);
        verify(settings).save(captor.capture());
        UserAiSettings guardado = captor.getValue();
        assertEquals("MOCK", respuesta.provider());
        assertNull(guardado.getModel());
        assertNull(guardado.getEncryptedKey());
        assertNull(guardado.getIv());
        assertNull(guardado.getKeyHint());
        verify(crypto, never()).encrypt(anyString(), any(byte[].class));
    }

    @Test
    void proveedorRealSinApiKeyDaError() {
        when(settings.findById(5L)).thenReturn(Optional.empty());

        ApiException error = assertThrows(ApiException.class, () -> service.save(usuario,
                new AiSettingsRequest("OPENAI", "gpt-6-luna", null)));

        assertEquals("La api key es obligatoria para OpenAI", error.getMessage());
        verify(settings, never()).save(any(UserAiSettings.class));
    }

    @Test
    void modeloFueraDelCatalogoDaError() {
        ApiException error = assertThrows(ApiException.class, () -> service.save(usuario,
                new AiSettingsRequest("OPENAI", "gpt-666", "sk-prueba-1234")));

        assertTrue(error.getMessage().contains("no está disponible"));
        verify(settings, never()).save(any(UserAiSettings.class));
    }

    @Test
    void borrarRestableceConfiguracionPorDefecto() {
        UserAiSettings existente = new UserAiSettings();
        existente.setUserId(5L);
        existente.setProvider("OPENAI");
        existente.setModel("gpt-6-luna");
        existente.setEncryptedKey(new byte[] { 7, 8 });
        existente.setIv(new byte[12]);
        existente.setKeyHint("****1234");
        when(settings.findById(5L)).thenReturn(Optional.of(existente));

        service.delete(usuario);

        assertNull(existente.getProvider());
        assertNull(existente.getModel());
        assertNull(existente.getEncryptedKey());
        assertNull(existente.getIv());
        assertNull(existente.getKeyHint());
    }

    @Test
    void apiKeyDescifraConElContextoDelUsuario() {
        UserAiSettings existente = new UserAiSettings();
        existente.setUserId(5L);
        existente.setEncryptedKey(new byte[] { 3, 4 });
        existente.setIv(new byte[12]);
        when(settings.findById(5L)).thenReturn(Optional.of(existente));
        when(crypto.decrypt(eq(new byte[] { 3, 4 }), eq(new byte[12]), any(byte[].class)))
                .thenReturn("sk-real-1234");

        assertEquals("sk-real-1234", service.apiKey(usuario));
    }

    @Test
    void apiKeySinClaveDaErrorConInstrucciones() {
        when(settings.findById(5L)).thenReturn(Optional.empty());

        ApiException error = assertThrows(ApiException.class, () -> service.apiKey(usuario));

        assertEquals("No hay API key configurada. Cargala con PUT /api/me/ai-settings", error.getMessage());
    }

    private User usuario() {
        User user = new User();
        user.setId(5L);
        user.setEmail("cliente@ticketdesk.dev");
        return user;
    }
}
