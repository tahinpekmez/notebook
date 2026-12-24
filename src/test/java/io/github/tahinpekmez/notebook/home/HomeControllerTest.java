package io.github.tahinpekmez.notebook.home;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import io.github.tahinpekmez.notebook.note.Note;
import io.github.tahinpekmez.notebook.note.NoteRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(HomeController.class)
class HomeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private NoteRepository noteRepository;

    @Test
    void showsNotes() throws Exception {
        given(noteRepository.findLatest()).willReturn(List.of(
                new Note(7, "Shopping <b>", "Milk", Instant.parse("2026-12-22T10:00:00Z"))));

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Shopping &lt;b&gt;")))
                .andExpect(content().string(containsString("22.12.2026 13:00")))
                .andExpect(content().string(not(containsString("Henüz not yok."))));
    }

    @Test
    void showsSingleNote() throws Exception {
        given(noteRepository.findById(7)).willReturn(Optional.of(
                new Note(7, "Shopping", "Milk", Instant.parse("2026-12-22T10:00:00Z"))));

        mockMvc.perform(get("/").param("id", "7"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("7. Shopping")));

        then(noteRepository).should(never()).findLatest();
    }

    @Test
    void showsMessageForUnknownNote() throws Exception {
        given(noteRepository.findById(99)).willReturn(Optional.empty());

        mockMvc.perform(get("/").param("id", "99"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Bu numarada not yok.")));
    }

    @Test
    void savesNoteAndReturnsToPage() throws Exception {
        mockMvc.perform(post("/").param("title", "Shopping").param("content", ""))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));

        then(noteRepository).should().create("Shopping", "");
    }

    @Test
    void showsErrorForBlankTitle() throws Exception {
        mockMvc.perform(post("/").param("title", " ").param("content", "Milk"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Başlık boş olamaz")));

        then(noteRepository).should(never()).create(any(), any());
    }
}
