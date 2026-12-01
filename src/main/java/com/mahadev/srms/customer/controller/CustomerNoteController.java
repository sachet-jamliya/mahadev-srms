package com.mahadev.srms.customer.controller;

import com.mahadev.srms.customer.dto.NoteRequest;
import com.mahadev.srms.customer.dto.NoteResponse;
import com.mahadev.srms.customer.service.CustomerNoteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/customers/{customerId}/notes")
@RequiredArgsConstructor
public class CustomerNoteController {

    private final CustomerNoteService noteService;

    @GetMapping
    public List<NoteResponse> list(@PathVariable Long customerId) {
        return noteService.list(customerId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NoteResponse add(@PathVariable Long customerId, @Valid @RequestBody NoteRequest request) {
        return noteService.add(customerId, request);
    }

    @DeleteMapping("/{noteId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long customerId, @PathVariable Long noteId) {
        noteService.delete(customerId, noteId);
    }
}
