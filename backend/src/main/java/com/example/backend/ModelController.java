package com.example.backend;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;

@RestController
@RequestMapping("/api/models")
public class ModelController {
    private final Path dir = Path.of("data");

    @PutMapping("/{id}")
    public void save(@PathVariable String id, @RequestBody JsonNode model) throws IOException {
        Files.createDirectories(dir);
        Files.writeString(file(id), model.toString());
    }

    @GetMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> load(@PathVariable String id) throws IOException {
        Path f = file(id);
        return Files.exists(f)
                ? ResponseEntity.ok(Files.readString(f))
                : ResponseEntity.notFound().build();
    }

    private Path file(String id) {
        if (!id.matches("[A-Za-z0-9_-]+")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        return dir.resolve(id + ".json");
    }
}