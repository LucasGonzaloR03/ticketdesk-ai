package com.ticketdesk.ai;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class AiProviderCatalogControllerTest {

    private final MockMvc mockMvc = MockMvcBuilders
            .standaloneSetup(new AiProviderCatalogController(new AiProviderCatalog()))
            .build();

    @Test
    void listaProveedoresModelosYPrefijosParaLaUI() throws Exception {
        mockMvc.perform(get("/api/ai/providers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.providers[0].id").value("MOCK"))
                .andExpect(jsonPath("$.providers[0].requiereApiKey").value(false))
                .andExpect(jsonPath("$.providers[1].id").value("OPENAI"))
                .andExpect(jsonPath("$.providers[1].modeloPorDefecto").value("gpt-6-luna"))
                .andExpect(jsonPath("$.providers[1].prefijosKey[0]").value("sk-proj-"));
    }
}
