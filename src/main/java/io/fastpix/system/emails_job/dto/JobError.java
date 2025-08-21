package io.fastpix.system.emails_job.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public class JobError {

    public UUID JobStatusId;

    public Integer code;

    public String message;

    public LocalDateTime createdAt;

    public String severity;

    public JobError(Integer code, String message, String severity){
        this.code = code;
        this.message = message;
        this.severity = severity;
    }
}
