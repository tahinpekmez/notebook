package io.github.tahinpekmez.notebook.note;

import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(NoteController.class)
class NoteControllerTest {

    private static final Note NOTE = new Note(7, "Shopping", "Milk", Instant.parse("2026-12-22T10:00:00Z"));

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private NoteRepository noteRepository;

    @Test
    void createsNote() throws Exception {
        given(noteRepository.create("Shopping", "Milk")).willReturn(NOTE);

        mockMvc.perform(post("/notes").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Shopping", "content": "Milk"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/notes/7"))
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.createdAt").value("2026-12-22T10:00:00Z"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"title\": \" \", \"content\": \"Milk\"}",
            "{\"content\": \"Milk\"}",
            "{\"title\": \"Shopping\"}",
            "not json"
    })
    void rejectsInvalidNote(String body) throws Exception {
        mockMvc.perform(post("/notes").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());

        then(noteRepository).shouldHaveNoInteractions();
    }

    @Test
    void listsNotes() throws Exception {
        given(noteRepository.findLatest()).willReturn(List.of(NOTE));

        mockMvc.perform(get("/notes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Shopping"));
    }

    @Test
    void returnsNoteById() throws Exception {
        given(noteRepository.findById(7)).willReturn(Optional.of(NOTE));

        mockMvc.perform(get("/notes/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("Milk"));
    }

    @Test
    void returnsNotFoundForUnknownNote() throws Exception {
        given(noteRepository.findById(99)).willReturn(Optional.empty());

        mockMvc.perform(get("/notes/99")).andExpect(status().isNotFound());
    }
}
