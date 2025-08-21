package io.fastpix.system.emails_job.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public class JobStatus {

    public UUID id;

    public UUID jobId;

    public String status;

    public String additionalInfo;

    public LocalDateTime startTime;

    public LocalDateTime endTime;

    public Integer runTimeSeconds;

    public List<JobError> errors; //errors linked to this job
}
