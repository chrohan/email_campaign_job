package io.fastpix.system.emails_job.dto;

public record ZeptoMailResponse(

        boolean success,

        String messageId,

        String errorMessage
) {}
