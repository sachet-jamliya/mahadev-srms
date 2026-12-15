package com.mahadev.srms.customer.service;

import com.mahadev.srms.common.exception.ResourceNotFoundException;
import com.mahadev.srms.customer.dto.NoteRequest;
import com.mahadev.srms.customer.dto.NoteResponse;
import com.mahadev.srms.customer.entity.ActivityType;
import com.mahadev.srms.customer.entity.Customer;
import com.mahadev.srms.customer.entity.CustomerNote;
import com.mahadev.srms.customer.repository.CustomerNoteRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerNoteService {

    private final CustomerService customerService;
    private final CustomerNoteRepository noteRepository;
    private final CustomerActivityService activityService;

    @Transactional(readOnly = true)
    public List<NoteResponse> list(Long customerId) {
        log.debug("Listing notes of customer {}", customerId);
        customerService.getEntity(customerId);
        return noteRepository.findByCustomerIdOrderByCreatedAtDescIdDesc(customerId).stream()
                .map(CustomerMapper::toResponse).toList();
    }

    @Transactional
    public NoteResponse add(Long customerId, NoteRequest request) {
        Customer customer = customerService.getEntity(customerId);
        CustomerNote note = new CustomerNote();
        note.setCustomer(customer);
        note.setContent(request.content().trim());
        note.setCreatedBy(CustomerMapper.clean(request.createdBy()));
        note = noteRepository.save(note);
        activityService.record(customer, ActivityType.NOTE_ADDED, "Internal note added", "NOTE", note.getId());
        log.info("Note {} added to customer {} ({})", note.getId(), customerId, customer.getCustomerCode());
        return CustomerMapper.toResponse(note);
    }

    @Transactional
    public void delete(Long customerId, Long noteId) {
        CustomerNote note = noteRepository.findByIdAndCustomerId(noteId, customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Note", noteId));
        noteRepository.delete(note);
        log.info("Note {} of customer {} deleted", noteId, customerId);
    }
}
