package com.tapup.user_bff.utils;

import com.tapup.user_bff.configuration.ApplicationException;
import jakarta.activation.DataHandler;
import jakarta.activation.DataSource;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import jakarta.mail.util.ByteArrayDataSource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.xhtmlrenderer.pdf.ITextRenderer;
import software.amazon.awssdk.services.ses.SesClient;
import software.amazon.awssdk.services.ses.model.*;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.Map;
import java.util.*;

@Service
@Slf4j
public class EmailService {

    @Autowired
    private SesClient sesClient;


    @Autowired
    private SpringTemplateEngine templateEngine;

    @Value("${aws.ses.from}")
    private String fromEmail;


//    public void sendHTMLEmail(String to, String subject, String htmlBody) {
//        try {
//            SendEmailRequest request = new SendEmailRequest()
//                    .withDestination(new Destination().withToAddresses(to))
//                    .withMessage(new Message()
//                            .withBody(new Body()
//                                    .withHtml(new Content().withCharset("UTF-8").withData(htmlBody)))
//                            .withSubject(new Content().withCharset("UTF-8").withData(subject)))
//                    .withSource(fromEmail);
//
//            SendEmailResult result = amazonSESClient.sendEmail(request);
//            log.info("HTML Email sent! Message ID: {}", result.getMessageId());
//
//        } catch (Exception e) {
//            log.error("Failed to send HTML email to {}", to, e);
//            throw new RuntimeException("Failed to send HTML email", e);
//        }
//    }

//    public void sendEmailWithAttachment(String to, String subject, String body, String attachmentName, byte[] attachmentData, String contentType) {
//        try {
//            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
//            MimeMessage message = createMimeMessage(to, subject, body, attachmentName, attachmentData, contentType);
//            message.writeTo(outputStream);
//
//            RawMessage rawMessage = new RawMessage(ByteBuffer.wrap(outputStream.toByteArray()));
//
//            SendRawEmailRequest rawEmailRequest = new SendRawEmailRequest(rawMessage)
//                    .withSource(fromEmail);
//
//            SendRawEmailResult result = amazonSESClient.sendRawEmail(rawEmailRequest);
//            log.info("Email with attachment sent! Message ID: {}", result.getMessageId());
//
//        } catch (Exception e) {
//            log.error("Failed to send email with attachment to {}", to, e);
//            throw new RuntimeException("Failed to send email with attachment", e);
//        }
//    }

    private MimeMessage createMimeMessage(String to, String subject, String body,
                                          String attachmentName, byte[] attachmentData,
                                          String contentType) throws MessagingException {
        return createMimeMessage(to, null, subject, body, attachmentName, attachmentData, contentType);
    }

    private MimeMessage createMimeMessage(String to, String cc, String subject, String body,
                                          String attachmentName, byte[] attachmentData,
                                          String contentType) throws MessagingException {
        Properties props = new Properties();
        Session session = Session.getDefaultInstance(props);
        MimeMessage message = new MimeMessage(session);

        message.setFrom(new InternetAddress(fromEmail));
        message.setRecipients(jakarta.mail.Message.RecipientType.TO, InternetAddress.parse(to));
        
        if (cc != null && !cc.trim().isEmpty()) {
            message.setRecipients(jakarta.mail.Message.RecipientType.CC, InternetAddress.parse(cc));
        }
        
        message.setSubject(subject, "UTF-8");

        // Create multipart/mixed
        MimeMultipart mixedMultipart = new MimeMultipart("mixed");

        // Create the message body part
        MimeBodyPart messageBodyPart = new MimeBodyPart();
        messageBodyPart.setContent(body, "text/plain; charset=UTF-8");
        mixedMultipart.addBodyPart(messageBodyPart);

        // Create the attachment body part
        MimeBodyPart attachmentPart = new MimeBodyPart();
        DataSource source = new ByteArrayDataSource(attachmentData, contentType);
        attachmentPart.setDataHandler(new DataHandler(source));
        attachmentPart.setFileName(attachmentName);
        mixedMultipart.addBodyPart(attachmentPart);

        message.setContent(mixedMultipart);
        return message;
    }

    public void sendEmailWithTemplate(String to, String subject, String templateName, Map<String, Object> templateModel, String cc, String[] bccEmails) throws ApplicationException {
        try {
            // Prepare the evaluation context
            Context context = new Context();
            context.setVariables(templateModel);

            // Process the template
            String htmlContent = templateEngine.process(templateName, context);

            String fromAddress = "\"CirclePay Support\" <no-reply@example.com>";  // ✅ Friendly Display Name

            // Build destination with CC and BCC if provided
            Destination.Builder destinationBuilder = Destination.builder().toAddresses(to);
            if (cc != null && !cc.trim().isEmpty()) {
                destinationBuilder.ccAddresses(cc);
            }

            // Add BCC addresses to destination
            if (bccEmails != null && bccEmails.length > 0) {
                destinationBuilder.bccAddresses(Arrays.asList(bccEmails));
            }

            SendEmailRequest request = SendEmailRequest.builder()
                    .source(fromAddress)
                    .destination(destinationBuilder.build())
                    .message(Message.builder()
                            .subject(Content.builder().data(subject).charset("UTF-8").build())
                            .body(Body.builder()
                                    .html(Content.builder()
                                            .data(htmlContent)
                                            .charset("UTF-8")
                                            .build())
                                    .build())
                            .build())
                    .build();
            SendEmailResponse response = sesClient.sendEmail(request);
            log.info("Email sent successfully! MessageId: {}", response.messageId());

        } catch (Exception e) {
            log.error("Failed to send email to {}", to, e);
            throw new ApplicationException("Failed to send email");
        }
    }

    // Method to read static HTML file
//    public void sendEmailWithStaticTemplate(String to, String subject, String htmlFilePath) {
//        try {
//            // Read HTML file from resources
//            Resource resource = new ClassPathResource(htmlFilePath);
//            String htmlContent = new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
//
//            SendEmailRequest request = new SendEmailRequest()
//                    .withDestination(new Destination().withToAddresses(to))
//                    .withMessage(new Message()
//                            .withBody(new Body()
//                                    .withHtml(new Content()
//                                            .withCharset("UTF-8")
//                                            .withData(htmlContent)))
//                            .withSubject(new Content()
//                                    .withCharset("UTF-8")
//                                    .withData(subject)))
//                    .withSource(fromEmail);
//
//            SendEmailResult result = amazonSESClient.sendEmail(request);
//            log.info("Email sent successfully! MessageId: {}", result.getMessageId());
//
//        } catch (Exception e) {
//            log.error("Failed to send email to {}", to, e);
//            throw new RuntimeException("Failed to send email", e);
//        }
//    }

    public void sendEmailWithTemplateAndAttachment(String to, String subject, String templateName, 
                                                 Map<String, Object> templateModel, 
                                                 String attachmentName, byte[] attachmentData, 
                                                 String contentType) throws ApplicationException {
        try {
            // Prepare the evaluation context
            Context context = new Context();
            context.setVariables(templateModel);

            // Process the template
            String htmlContent = templateEngine.process(templateName, context);

            // Create MIME message with attachment
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            MimeMessage message = createMimeMessageWithTemplate(to, subject, htmlContent, 
                                                              attachmentName, attachmentData, contentType);
            message.writeTo(outputStream);

            // Send via SES
            RawMessage rawMessage = RawMessage.builder()
                    .data(software.amazon.awssdk.core.SdkBytes.fromByteArray(outputStream.toByteArray()))
                    .build();

            SendRawEmailRequest rawEmailRequest = SendRawEmailRequest.builder()
                    .source(fromEmail)
                    .destinations(to)
                    .rawMessage(rawMessage)
                    .build();

            SendRawEmailResponse response = sesClient.sendRawEmail(rawEmailRequest);
            log.info("Email with attachment sent successfully! MessageId: {}", response.messageId());

        } catch (Exception e) {
            log.error("Failed to send email with attachment to {}", to, e);
            throw new ApplicationException("Failed to send email with attachment");
        }
    }

    // Overloaded method with BCC support
    public void sendEmailWithTemplateAndAttachment(String to, String subject, String templateName, 
                                                 Map<String, Object> templateModel, 
                                                 String attachmentName, byte[] attachmentData, 
                                                 String contentType, String[] bccEmails) throws ApplicationException {
        try {
            // Prepare the evaluation context
            Context context = new Context();
            context.setVariables(templateModel);

            // Process the template
            String htmlContent = templateEngine.process(templateName, context);

            // Create MIME message with attachment and BCC
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            MimeMessage message = createMimeMessageWithTemplate(to, subject, htmlContent, 
                                                              attachmentName, attachmentData, contentType, bccEmails);
            message.writeTo(outputStream);

            // Send via SES
            RawMessage rawMessage = RawMessage.builder()
                    .data(software.amazon.awssdk.core.SdkBytes.fromByteArray(outputStream.toByteArray()))
                    .build();

            // Prepare all destinations (TO + BCC) for AWS SES
            List<String> allDestinations = new ArrayList<>();
            allDestinations.add(to);
            if (bccEmails != null && bccEmails.length > 0) {
                allDestinations.addAll(Arrays.asList(bccEmails));
            }

            SendRawEmailRequest rawEmailRequest = SendRawEmailRequest.builder()
                    .source(fromEmail)
                    .destinations(allDestinations)
                    .rawMessage(rawMessage)
                    .build();

            SendRawEmailResponse response = sesClient.sendRawEmail(rawEmailRequest);
            log.info("Email with attachment and BCC sent successfully! MessageId: {}", response.messageId());

        } catch (Exception e) {
            log.error("Failed to send email with attachment and BCC to {}", to, e);
            throw new ApplicationException("Failed to send email with attachment");
        }
    }

    private MimeMessage createMimeMessageWithTemplate(String to, String subject, String htmlContent,
                                                    String attachmentName, byte[] attachmentData,
                                                    String contentType) throws MessagingException {
        Properties props = new Properties();
        Session session = Session.getDefaultInstance(props);
        MimeMessage message = new MimeMessage(session);

        message.setFrom(new InternetAddress(fromEmail));
        message.setRecipients(jakarta.mail.Message.RecipientType.TO, InternetAddress.parse(to));
        message.setSubject(subject, "UTF-8");

        // Create multipart/mixed
        MimeMultipart mixedMultipart = new MimeMultipart("mixed");

        // Create the HTML message body part
        MimeBodyPart messageBodyPart = new MimeBodyPart();
        messageBodyPart.setContent(htmlContent, "text/html; charset=UTF-8");
        mixedMultipart.addBodyPart(messageBodyPart);

        // Create the attachment body part
        MimeBodyPart attachmentPart = new MimeBodyPart();
        DataSource source = new ByteArrayDataSource(attachmentData, contentType);
        attachmentPart.setDataHandler(new DataHandler(source));
        attachmentPart.setFileName(attachmentName);
        mixedMultipart.addBodyPart(attachmentPart);

        message.setContent(mixedMultipart);
        return message;
    }

    // Overloaded method with BCC support
    private MimeMessage createMimeMessageWithTemplate(String to, String subject, String htmlContent,
                                                    String attachmentName, byte[] attachmentData,
                                                    String contentType, String[] bccEmails) throws MessagingException {
        Properties props = new Properties();
        Session session = Session.getDefaultInstance(props);
        MimeMessage message = new MimeMessage(session);

        message.setFrom(new InternetAddress(fromEmail));
        message.setRecipients(jakarta.mail.Message.RecipientType.TO, InternetAddress.parse(to));
        
        // Add BCC recipients
        if (bccEmails != null && bccEmails.length > 0) {
            InternetAddress[] bccAddresses = new InternetAddress[bccEmails.length];
            for (int i = 0; i < bccEmails.length; i++) {
                bccAddresses[i] = new InternetAddress(bccEmails[i]);
            }
            message.setRecipients(jakarta.mail.Message.RecipientType.BCC, bccAddresses);
        }
        
        message.setSubject(subject, "UTF-8");

        // Create multipart/mixed
        MimeMultipart mixedMultipart = new MimeMultipart("mixed");

        // Create the HTML message body part
        MimeBodyPart messageBodyPart = new MimeBodyPart();
        messageBodyPart.setContent(htmlContent, "text/html; charset=UTF-8");
        mixedMultipart.addBodyPart(messageBodyPart);

        // Create the attachment body part
        MimeBodyPart attachmentPart = new MimeBodyPart();
        ByteArrayDataSource source = new ByteArrayDataSource(attachmentData, contentType);
        attachmentPart.setDataHandler(new DataHandler(source));
        attachmentPart.setFileName(attachmentName);
        mixedMultipart.addBodyPart(attachmentPart);

        message.setContent(mixedMultipart);
        return message;
    }

    public void sendEmailWithAttachment(String to, String subject, String body, 
                                      ByteArrayInputStream attachmentStream, String attachmentName, 
                                      String contentType) throws ApplicationException {
        sendEmailWithAttachment(to, null, subject, body, attachmentStream, attachmentName, contentType);
    }

    public void sendEmailWithAttachment(String to, String cc, String subject, String body,
                                      ByteArrayInputStream attachmentStream, String attachmentName,
                                      String contentType) throws ApplicationException {
        try {
            // Convert ByteArrayInputStream to byte array
            byte[] attachmentData = attachmentStream.readAllBytes();

            // Create MIME message with attachment and CC
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            MimeMessage message = createMimeMessage(to, cc, subject, body, attachmentName, attachmentData, contentType);
            message.writeTo(outputStream);

            // Prepare all destinations (TO + CC) for AWS SES
            List<String> allDestinations = new ArrayList<>();
            allDestinations.add(to);
            if (cc != null && !cc.trim().isEmpty()) {
                allDestinations.add(cc);
            }

            // Send via SES
            RawMessage rawMessage = RawMessage.builder()
                    .data(software.amazon.awssdk.core.SdkBytes.fromByteArray(outputStream.toByteArray()))
                    .build();

            SendRawEmailRequest rawEmailRequest = SendRawEmailRequest.builder()
                    .source(fromEmail)
                    .destinations(allDestinations)
                    .rawMessage(rawMessage)
                    .build();

            SendRawEmailResponse response = sesClient.sendRawEmail(rawEmailRequest);
            log.info("Email with attachment sent successfully to {} with CC: {}! MessageId: {}", to, cc, response.messageId());

        } catch (Exception e) {
            log.error("Failed to send email with attachment to {} with CC: {}", to, cc, e);
            throw new ApplicationException("Failed to send email with attachment");
        }
    }

    /**
     * Send email with HTML template for body and PDF attachment generated from another template
     * @param to recipient email address
     * @param subject email subject
     * @param emailBodyTemplateName template name for email body (HTML)
     * @param pdfAttachmentTemplateName template name for PDF attachment
     * @param emailBodyTemplateModel template model for email body
     * @param pdfAttachmentTemplateModel template model for PDF attachment
     * @param attachmentFileName name of the PDF attachment file
     * @param bccEmails optional BCC email addresses
     * @throws ApplicationException if email sending fails
     */
    public void sendEmailWithTemplateAndPdfAttachment(String to, String subject,
                                                     String emailBodyTemplateName,
                                                     String pdfAttachmentTemplateName,
                                                     Map<String, Object> emailBodyTemplateModel,
                                                     Map<String, Object> pdfAttachmentTemplateModel,
                                                     String attachmentFileName,
                                                     String[] bccEmails) throws ApplicationException {
        try {
            // Process email body template
            Context emailContext = new Context();
            emailContext.setVariables(emailBodyTemplateModel);
            String emailHtmlContent = templateEngine.process(emailBodyTemplateName, emailContext);

            // Process PDF attachment template
            Context pdfContext = new Context();
            pdfContext.setVariables(pdfAttachmentTemplateModel);
            String pdfHtmlContent = templateEngine.process(pdfAttachmentTemplateName, pdfContext);

            // Generate PDF from HTML using Flying Saucer
            ByteArrayOutputStream pdfOutputStream = new ByteArrayOutputStream();
            ITextRenderer renderer = new ITextRenderer();
            renderer.setDocumentFromString(pdfHtmlContent);
            renderer.layout();
            renderer.createPDF(pdfOutputStream);
            byte[] pdfData = pdfOutputStream.toByteArray();

            // Create MIME message with attachment and BCC
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            MimeMessage message = createMimeMessageWithTemplate(to, subject, emailHtmlContent,
                    attachmentFileName, pdfData, "application/pdf", bccEmails);
            message.writeTo(outputStream);

            // Prepare all destinations (TO + BCC) for AWS SES
            List<String> allDestinations = new ArrayList<>();
            allDestinations.add(to);
            if (bccEmails != null && bccEmails.length > 0) {
                allDestinations.addAll(Arrays.asList(bccEmails));
            }

            // Send via SES
            RawMessage rawMessage = RawMessage.builder()
                    .data(software.amazon.awssdk.core.SdkBytes.fromByteArray(outputStream.toByteArray()))
                    .build();

            SendRawEmailRequest rawEmailRequest = SendRawEmailRequest.builder()
                    .source(fromEmail)
                    .destinations(allDestinations)
                    .rawMessage(rawMessage)
                    .build();

            SendRawEmailResponse response = sesClient.sendRawEmail(rawEmailRequest);
            log.info("Email with PDF attachment sent successfully! MessageId: {}", response.messageId());

        } catch (Exception e) {
            log.error("Failed to send email with PDF attachment to {}", to, e);
            throw new ApplicationException("Failed to send email with PDF attachment: " + e.getMessage());
        }
    }

    /**
     * Send error notification email with exception details
     * @param to recipient email address
     * @param operationName the operation that failed
     * @param exception the exception that was thrown
     * @param serverName optional server name (can be null)
     * @param environment optional environment name (can be null)
     * @param fileName optional file name (can be null)
     * @throws ApplicationException if email sending fails
     */
    public void sendErrorNotification(String to, String operationName, Exception exception,
                                     String serverName, String environment, String fileName) {
        try {
            // Extract exception details
            String errorName = exception.getClass().getSimpleName();
            String errorMessage = exception.getMessage() != null ? exception.getMessage() : "No error message available";

            // Use provided fileName or extract from stack trace
            if (fileName == null || fileName.trim().isEmpty()) {
                fileName = "Unknown";
                // Extract file name from stack trace
                if (exception.getStackTrace() != null && exception.getStackTrace().length > 0) {
                    StackTraceElement firstElement = exception.getStackTrace()[0];
                    fileName = firstElement.getFileName();
                }
            }

            // Build stack trace string
            StringBuilder stackTraceBuilder = new StringBuilder();
            stackTraceBuilder.append(errorName).append(": ").append(errorMessage).append("\n");
            for (StackTraceElement element : exception.getStackTrace()) {
                stackTraceBuilder.append("\tat ").append(element.toString()).append("\n");
            }

            // Prepare template model
            Map<String, Object> templateModel = new HashMap<>();
            templateModel.put("operationName", operationName);
            templateModel.put("errorName", errorName);
            templateModel.put("fileName", fileName);
            templateModel.put("errorMessage", errorMessage);
            templateModel.put("stackTrace", stackTraceBuilder.toString());
            templateModel.put("serverName", serverName != null ? serverName : "Unknown Server");
            templateModel.put("environment", environment != null ? environment : "Unknown");
            templateModel.put("errorTime", java.time.LocalDateTime.now().toString());

            // Send email using error-notification template
            String subject = "⚠️ System Error Notification - " + errorName;
            sendEmailWithTemplate(to, subject, "error-notification", templateModel, null, null);

            log.info("Error notification email sent successfully for operation: {}", operationName);

        }  catch (Exception e) {
            log.error("Unexpected error while sending error notification email", e);
        }
    }
}