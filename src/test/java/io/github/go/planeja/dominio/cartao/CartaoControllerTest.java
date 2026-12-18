package io.github.go.planeja.dominio.cartao;

import io.github.go.planeja.dominio.cartao.dto.CartaoDetalhes;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CartaoController.class)
class CartaoControllerTest {

    private static final String FRONT = "http://localhost:4200";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CartaoService service;

    @Test
    @DisplayName("Cria cartão com nome de 30 caracteres")
    void criaComNomeNoLimite() throws Exception {
        String nome = "a".repeat(30);
        when(service.criar(any()))
                .thenReturn(new CartaoDetalhes(UUID.randomUUID().toString(), nome, "VISA", LocalDateTime.now()));

        mockMvc.perform(post("/cartoes").contentType(MediaType.APPLICATION_JSON).content(corpo(nome)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value(nome));
    }

    @Test
    @DisplayName("Recusa criar cartão com nome de 31 caracteres")
    void recusaCriarComNomeAcimaDoLimite() throws Exception {
        mockMvc.perform(post("/cartoes").contentType(MediaType.APPLICATION_JSON).content(corpo("a".repeat(31))))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.camposInvalidos.length()").value(1))
                .andExpect(jsonPath("$.camposInvalidos[0].campo").value("nome"))
                .andExpect(jsonPath("$.camposInvalidos[0].mensagem")
                        .value("O nome deve ter no máximo 30 caracteres"));

        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("Recusa atualizar cartão com nome de 31 caracteres")
    void recusaAtualizarComNomeAcimaDoLimite() throws Exception {
        mockMvc.perform(put("/cartoes/{id}", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON).content(corpo("a".repeat(31))))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.camposInvalidos[0].campo").value("nome"));

        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("Libera CORS para o front-end local")
    void liberaCorsParaOFront() throws Exception {
        mockMvc.perform(get("/cartoes").header(HttpHeaders.ORIGIN, FRONT))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, FRONT));
    }

    @Test
    @DisplayName("Libera a verificação prévia (preflight) do PUT para o front-end local")
    void liberaPreflightDoPut() throws Exception {
        mockMvc.perform(options("/cartoes/{id}", UUID.randomUUID())
                        .header(HttpHeaders.ORIGIN, FRONT)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "PUT")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, FRONT));
    }

    @Test
    @DisplayName("Bloqueia CORS para outros endereços")
    void bloqueiaCorsParaOutrosEnderecos() throws Exception {
        mockMvc.perform(get("/cartoes").header(HttpHeaders.ORIGIN, "https://exemplo.com"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));

        verifyNoInteractions(service);
    }

    private static String corpo(String nome) {
        return """
                { "nome": "%s", "bandeira": "VISA" }
                """.formatted(nome);
    }
}
