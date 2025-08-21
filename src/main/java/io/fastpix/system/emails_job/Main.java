package io.fastpix.system.emails_job;

import io.fastpix.system.emails_job.connections.PropertiesLoader;
import io.fastpix.system.emails_job.dto.*;
import io.fastpix.system.emails_job.services.CockroachService;
import io.fastpix.system.emails_job.services.ZeptoMailService;
import org.apache.commons.configuration2.Configuration;
import org.slf4j.LoggerFactory;

import org.slf4j.Logger;

import java.sql.Connection;
import java.sql.Timestamp;
import java.time.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

public class Main {
    static final Logger log = LoggerFactory.getLogger((Main.class));


    public static void main(String[] args) {
        log.info("Daily Email Campaign started");

        Configuration config = PropertiesLoader.loadConfig();

        // Get today's date in UTC timezone
        LocalDateTime todayDate = LocalDate.now(ZoneOffset.UTC).atStartOfDay();
        log.info("Today's date: {}", todayDate);


        UUID jobId = UUID.fromString(config.getString("EMAIL_JOB_ID"));


        JobStatus emailJobStatus = new JobStatus();
        emailJobStatus.jobId = jobId;
        emailJobStatus.status = "running";
        emailJobStatus.additionalInfo = "Daily email campaign started";
        emailJobStatus.startTime = LocalDateTime.now(ZoneOffset.UTC);

        emailJobStatus.errors = new ArrayList<>();


        //check if job is already running
        if (CockroachService.isJobRunning(emailJobStatus.id, config)) {
            log.info("Email job is already running, skipping");
            return;
        }

        //marking job as running
        CockroachService.updateJob(emailJobStatus.id, "running", config);

        emailJobStatus.id = CockroachService.saveJobStatus(emailJobStatus, config);


        //Fetching pending or failed emails
        List<EmailHistory> pendingEmails = CockroachService.fetchPendingEmails(todayDate,config);

        int sentCount = 0;
        int failedCount = 0;

        //Sending emails
        for (EmailHistory email : pendingEmails) {
            UUID recipientId = email.userId;
            EmailRecipient recipient = new EmailRecipient();
            recipient.userId = recipientId;
            CockroachService.getRecipientDetails(recipient,config);
            if (recipient == null) {
                log.error("Recipient details not found for emailHistory ID {}", email.id);
                failedCount++;
                CockroachService.updateEmailStatus(email.id, "failed", config, emailJobStatus.errors);
                continue;
            }

            ZeptoMailResponse response = ZeptoMailService.sendEmail(email, recipient, config);
            if (response.success()) {
                CockroachService.updateEmailStatus(email.id, "sent", config, emailJobStatus.errors);
                sentCount++;
            } else {
                CockroachService.updateEmailStatus(email.id, "failed", config, emailJobStatus.errors);
                failedCount++;
            }
        }


        emailJobStatus.endTime = LocalDateTime.ofInstant(Instant.now(), ZoneOffset.UTC);
        emailJobStatus.additionalInfo = "Email job completed";
        CockroachService.updateJob(jobId, "completed", config);
        CockroachService.updateEmailJobStatus(emailJobStatus, config);
        CockroachService.saveJobErrors(emailJobStatus.errors, emailJobStatus.id, config);


        log.info("Daily Email Campaign ended. Sent: {}, Failed: {}", sentCount, failedCount);
    }

}