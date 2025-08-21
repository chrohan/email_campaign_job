package io.fastpix.system.emails_job.services;

import io.fastpix.system.emails_job.connections.CockroachConnection;
import io.fastpix.system.emails_job.dto.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.apache.commons.configuration2.Configuration;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class CockroachService {
    static final Logger log = LoggerFactory.getLogger(CockroachService.class);

    //Fetching pending or failed emails
    public static List<EmailHistory> fetchPendingEmails(LocalDateTime todayDate, Configuration config) {
        List<EmailHistory> emails = new ArrayList<>();
        try (Connection connection = CockroachConnection.getUserDbConnection(config);
             PreparedStatement pst = connection.prepareStatement(
                     "SELECT id, user_id, email_template, subject, scheduled_time, status, created_at, updated_at " +
                             "FROM email_history WHERE status IN ('pending','failed') AND scheduled_time <= ?")) {
            pst.setObject(1, todayDate);
            ResultSet rs = pst.executeQuery();
            while (rs.next()) {
                EmailHistory email = new EmailHistory();
                email.id = UUID.fromString(rs.getString("id"));
                email.userId = UUID.fromString(rs.getString("user_id"));
                email.emailTemplate = rs.getString("email_template");
                email.subject = rs.getString("subject");
                email.scheduledTime = rs.getTimestamp("scheduled_time").toLocalDateTime();
                email.status = rs.getString("status");
                email.createdAt = rs.getTimestamp("created_at").toLocalDateTime();
                email.updatedAt = rs.getTimestamp("updated_at").toLocalDateTime();
                emails.add(email);
            }
        } catch (Exception e) {
            log.error("Error fetching pending emails: {}", e.getMessage());
        }
        log.info("Fetched {} pending/failed emails", emails.size());
        return emails;
    }

    //Updating email status
    public static void updateEmailStatus(UUID emailId, String status, Configuration config, List<JobError> errors) {
        try (Connection connection = CockroachConnection.getUserDbConnection(config);
             PreparedStatement pst = connection.prepareStatement(
                     "UPDATE email_history SET status = ?, updated_at = now() WHERE id = ?")) {

            pst.setObject(1, status);
            pst.setObject(2, emailId);
            pst.executeUpdate();
        } catch (Exception e) {
            log.error("Error updating email status: {}", e.getMessage());
            errors.add(new JobError(500, "Error updating email status: " + e.getMessage(), "Critical"));
        }
    }

    //Checking if job is running
    public static boolean isJobRunning(UUID jobId, Configuration config) {
        try (Connection connection = CockroachConnection.getBillingDbConnection(config);
             PreparedStatement pst = connection.prepareStatement(
                     "SELECT status FROM job_status WHERE id = ?")) {

            pst.setObject(1, jobId);
            ResultSet rs = pst.executeQuery();
            if (rs.next()) {
                String jobState = rs.getString("status");
                return "running".equalsIgnoreCase(jobState);
            }
        } catch (Exception e) {
            log.error("Error checking if job is running for jobId {}: {}", jobId, e.getMessage());
        }
        return false;
    }

    //Updating job status in job_status table
    public static void updateJob(UUID jobStatusId, String status, Configuration config) {
        try (Connection connection = CockroachConnection.getBillingDbConnection(config);
             PreparedStatement pst = connection.prepareStatement(
                     "UPDATE job_status SET status = ?, updated_at = now() WHERE id = ?")) {
            pst.setString(1, status);
            pst.setObject(2, jobStatusId);
            int updatedRows = pst.executeUpdate();
            if (updatedRows == 0) {
                log.warn("No job found with ID {} to update state to {}", jobStatusId, status);
            } else {
                log.info("Job state updated to '{}' for jobId {}", status, jobStatusId);
            }
        } catch (Exception e) {
            log.error("Error updating job state for jobId {}: {}", jobStatusId, e.getMessage());
        }
    }

    //Saving job status entry in job_status table
    public static UUID saveJobStatus(JobStatus status, Configuration config) {
        try (Connection connection = CockroachConnection.getBillingDbConnection(config);
             PreparedStatement pst = connection.prepareStatement(
                     "INSERT INTO job_status(job_id, status, additional_info, start_time) VALUES (?, ?, ?, ?) RETURNING id")) {
            pst.setObject(1, status.jobId);
            pst.setString(2, status.status);
            pst.setString(3, status.additionalInfo);
            pst.setObject(4, status.startTime);
            pst.execute();
            ResultSet rs = pst.getResultSet();
            if (rs.next()) {
                return UUID.fromString(rs.getString("id"));
            }
        } catch (Exception e) {
            log.error("Error saving job status: {}", e.getMessage());
        }
        return null;
    }

    //Saving job errors in job_errors table
    public static void saveJobErrors(List<JobError> errors, UUID jobStatusId, Configuration config) {
        if (errors == null || errors.isEmpty()) return;
        try (Connection connection = CockroachConnection.getBillingDbConnection(config);
             PreparedStatement pst = connection.prepareStatement(
                     "INSERT INTO job_errors(job_status_id, code, message, severity) VALUES (?, ?, ?, ?)")) {
            for (JobError error : errors) {
                pst.setObject(1, jobStatusId);
                pst.setInt(2, error.code);
                pst.setString(3, error.message);
                pst.setString(4, error.severity);
                pst.addBatch();
            }
            pst.executeBatch();
        } catch (Exception e) {
            log.error("Error saving job errors: {}", e.getMessage());
        }
    }

    //Updating job status when finished
    public static void updateEmailJobStatus(JobStatus emailJobStatus, Configuration config) {
        try (Connection connection = CockroachConnection.getBillingDbConnection(config);
             PreparedStatement pst = connection.prepareStatement(
                     "UPDATE job_status SET status = ?, additional_info = ?, end_time = ? WHERE id = ?")) {
            pst.setObject(1, emailJobStatus.status);
            pst.setObject(2, emailJobStatus.additionalInfo);
            pst.setObject(3, emailJobStatus.endTime);
            pst.setObject(4, emailJobStatus.id);
            pst.executeUpdate();
        } catch (Exception e) {
            log.error(" while updating job status: {}", e.getMessage());
        }
    }

    //Fetching recipient details
    public static void getRecipientDetails(EmailRecipient recipient, Configuration config) {
        try (Connection connection = CockroachConnection.getUserDbConnection(config);
             PreparedStatement pst = connection.prepareStatement(
                     "SELECT name, email, created_at FROM users WHERE id = ?")) {
            pst.setObject(1, recipient.userId);
            ResultSet rs = pst.executeQuery();
            while (rs.next()) {
                recipient.name = rs.getString("name");
                recipient.email = rs.getString("email");
                recipient.createdAt = rs.getTimestamp("created_at").toLocalDateTime();
            }
        } catch (Exception e) {
            log.error("Error fetching recipient details: {}", e.getMessage());
        }
        log.info("Fetched details of recipient with id: {}", recipient.email);
    }
}
