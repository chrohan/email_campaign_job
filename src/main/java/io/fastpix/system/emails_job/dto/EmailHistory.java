package io.fastpix.system.emails_job.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public class EmailHistory {

    public UUID id;

    public UUID userId;

    public String emailTemplate;

    public String subject;

    public LocalDateTime scheduledTime;

    public String status; // pending, sent, failed

    public LocalDateTime createdAt;

    public LocalDateTime updatedAt;
}
