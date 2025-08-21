package io.fastpix.system.emails_job.services;

import io.fastpix.system.emails_job.dto.EmailHistory;
import io.fastpix.system.emails_job.dto.EmailRecipient;
import io.fastpix.system.emails_job.dto.ZeptoMailResponse;
import org.apache.commons.configuration2.Configuration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class ZeptoMailService {
    static final Logger log = LoggerFactory.getLogger(ZeptoMailService.class);

    public static ZeptoMailResponse sendEmail(EmailHistory email, EmailRecipient recipient, Configuration config) {
        try {
            String apiUrl = config.getString("EMAIL_CLIENT_URL");
            String apiKey = config.getString("EMAIL_API_KEY");
            String fromAddress = config.getString("SENDER_ADDRESS");

            //loading the HTML template
            String htmlBody = loadTemplate(email.emailTemplate);
            if (htmlBody == null) {
                log.error("Template not found: {}", email.emailTemplate);
                return new ZeptoMailResponse(false, null, "Template not found: " + email.emailTemplate);
            }

            htmlBody = htmlBody.replace("\"", "\\\"").replace("\n", "").replace("\r", "");

            // Use subject from EmailHistory or fallback
            String subject = email.subject;

            String jsonPayload = """
                    {
                      "from": { "address": "%s" },
                      "to": [{ "email_address": { "address": "%s", "name": "%s" } }],
                      "subject": "%s",
                      "htmlbody": "%s"
                    }
                    """.formatted(fromAddress, recipient.email, recipient.name,
                    subject.replace("\"", "\\\""), htmlBody);

            log.info("Sending email to {} using template {}. Payload size: {} bytes", recipient.email, email.emailTemplate, jsonPayload.length());

            //POST request
            URL url = new URL(apiUrl);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Authorization", "Zoho-enczapikey " + apiKey);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setDoOutput(true);

            try (OutputStream os = conn.getOutputStream()) {
                byte[] input = jsonPayload.getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }

            int responseCode = conn.getResponseCode();

            //reading response body
            StringBuilder response = new StringBuilder();
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(
                            responseCode >= 200 && responseCode < 300 ? conn.getInputStream() : conn.getErrorStream(),
                            StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    response.append(line.trim());
                }
            }

            log.info("ZeptoMail Response Code: {}", responseCode);
            log.info("ZeptoMail Response Body: {}", response);

            if (responseCode >= 200 && responseCode < 300) {
                return new ZeptoMailResponse(true, "message-id-placeholder", null);
            } else {
                return new ZeptoMailResponse(false, null, "HTTP error: " + responseCode + " Body: " + response);
            }
        } catch (Exception e) {
            log.error("Error sending email to {}: {}", recipient.email, e.getMessage());
            return new ZeptoMailResponse(false, null, e.getMessage());
        }
    }

    //method to load HTML template
    private static String loadTemplate(String templateName) {
        String templatePath = "templates/" + templateName + ".html";
        try (InputStream is = ZeptoMailService.class.getClassLoader().getResourceAsStream(templatePath)) {
            if (is == null) return null;
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.error("Error loading template {}: {}", templateName, e.getMessage());
            return null;
        }
    }
}
