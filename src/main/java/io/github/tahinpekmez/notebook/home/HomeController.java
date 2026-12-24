package io.github.tahinpekmez.notebook.home;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

import io.github.tahinpekmez.notebook.note.CreateNoteRequest;
import io.github.tahinpekmez.notebook.note.Note;
import io.github.tahinpekmez.notebook.note.NoteRepository;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class HomeController {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").withZone(ZoneId.of("Europe/Istanbul"));

    private final NoteRepository noteRepository;

    public HomeController(NoteRepository noteRepository) {
        this.noteRepository = noteRepository;
    }

    @GetMapping("/")
    public String show(@RequestParam(required = false) Long id, Model model) {
        if (id == null) {
            return render(model, noteRepository.findLatest(), false);
        }
        model.addAttribute("id", id);
        return render(model, noteRepository.findById(id).stream().toList(), false);
    }

    @PostMapping("/")
    public String create(@Valid CreateNoteRequest request, BindingResult result, Model model) {
        if (result.hasErrors()) {
            return render(model, noteRepository.findLatest(), true);
        }
        noteRepository.create(request.title(), request.content());
        return "redirect:/";
    }

    private String render(Model model, List<Note> notes, boolean invalid) {
        model.addAttribute("invalid", invalid);
        model.addAttribute("dateFormat", DATE_FORMAT);
        model.addAttribute("notes", notes);
        return "home";
    }
}
