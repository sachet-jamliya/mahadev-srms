package com.mahadev.srms.mail.repository;

import com.mahadev.srms.mail.entity.MailLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MailLogRepository extends JpaRepository<MailLog, Long> {

    List<MailLog> findByInvoiceIdOrderByIdDesc(Long invoiceId);
}