package com.mahadev.srms.customer.controller;

import com.mahadev.srms.customer.dto.NoteRequest;
import com.mahadev.srms.customer.dto.NoteResponse;
import com.mahadev.srms.customer.service.CustomerNoteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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

@Slf4j
@RestController
@RequestMapping("/api/customers/{customerId}/notes")
@RequiredArgsConstructor
public class CustomerNoteController {

    private final CustomerNoteService noteService;

    @GetMapping
    public List<NoteResponse> list(@PathVariable Long customerId) {
        log.debug("GET notes of customer {}", customerId);
        return noteService.list(customerId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NoteResponse add(@PathVariable Long customerId, @Valid @RequestBody NoteRequest request) {
        log.debug("POST note for customer {}", customerId);
        return noteService.add(customerId, request);
    }

    @DeleteMapping("/{noteId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long customerId, @PathVariable Long noteId) {
        log.debug("DELETE note {} of customer {}", noteId, customerId);
        noteService.delete(customerId, noteId);
    }
}
