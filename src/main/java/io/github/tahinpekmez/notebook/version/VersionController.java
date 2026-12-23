package io.github.tahinpekmez.notebook.version;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class VersionController {

    private final String version;

    public VersionController(@Value("${notebook.version}") String version) {
        this.version = version;
    }

    @GetMapping("/version")
    public VersionResponse version() {
        return new VersionResponse(version);
    }

    public record VersionResponse(String version) {
    }
}
