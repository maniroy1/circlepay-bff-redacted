package com.tapup.user_bff.service;

import com.tapup.user_bff.model.UserBillHash;
import com.tapup.user_bff.repository.UserBillHashRepository;
import com.theokanning.openai.service.OpenAiService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.ByteArrayInputStream;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Service
@Slf4j
public class BillParserService {

    private final OpenAiService openAiService;
    private final UserBillHashRepository billHashRepository;

    public BillParserService(
            @Value("${openai.api.key}") String apiKey,
            UserBillHashRepository billHashRepository) {
        this.openAiService = new OpenAiService(apiKey);
        this.billHashRepository = billHashRepository;
    }

    public Map<String, String> parseBill(String base64Content, Long userId) {
        try {
            // Decode base64 content
            byte[] pdfBytes = Base64.getDecoder().decode(base64Content);
            
            // Extract text from PDF
            String textContent = extractTextFromPdf(pdfBytes);
            
            // Use OpenAI to parse the bill
            String rawResponse = parseBillWithOpenAI(textContent);
            
            // Parse the JSON response into a Map
            Map<String, String> billInfo = parseJsonResponse(rawResponse);
            
            // Calculate content hash
            String contentHash = calculateHash(pdfBytes);
            
            // Find or create bill hash record
            Optional<UserBillHash> existingBill = billHashRepository.findByContentHash(contentHash);
            UserBillHash billHash;
            
            if (existingBill.isPresent()) {
                billHash = existingBill.get();
            } else {
                billHash = UserBillHash.builder()
                    .userId(userId)
                    .contentHash(contentHash)
                    .build();
            }
            
            // Update parsed data
            billHash.setParsedData(new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(billInfo));
            billHashRepository.save(billHash);
            
            return billInfo;
        } catch (Exception e) {
            log.error("Error parsing bill", e);
            throw new RuntimeException("Failed to parse bill", e);
        }
    }

    private String extractTextFromPdf(byte[] pdfBytes) throws Exception {
        try (PDDocument document = PDDocument.load(new ByteArrayInputStream(pdfBytes))) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        }
    }

    private String parseBillWithOpenAI(String textContent) {
        String prompt = """
            Extract the following information from this bill in JSON format:
            - bill_number
            - bill_date
            - due_date
            - total_amount
            - consumer_number
            - consumer_name
            - biller_name
            - billing_period
            - bill_type
            - landline_number
            - loan_account_number
            
            If any information is not found, use null. bill_type possible values can be broadband, electricity, water, postpaid_mobile,
            prepaid_mobile, dth, fasttag, metro, credit_card, prepaid_meter, others
            
            Bill content:
            """ + textContent;

        return openAiService.createCompletion(
            com.theokanning.openai.completion.CompletionRequest.builder()
                .model("gpt-3.5-turbo-instruct")
                .prompt(prompt)
                .maxTokens(500)
                .temperature(0.0)
                .build()
        ).getChoices().get(0).getText();
    }

    private Map<String, String> parseJsonResponse(String jsonResponse) {
        Map<String, String> result = new HashMap<>();
        try {
            // Simple JSON parsing (you might want to use a proper JSON parser)
            jsonResponse = jsonResponse.trim();
            if (jsonResponse.startsWith("{")) {
                jsonResponse = jsonResponse.substring(1);
            }
            if (jsonResponse.endsWith("}")) {
                jsonResponse = jsonResponse.substring(0, jsonResponse.length() - 1);
            }

            String[] pairs = jsonResponse.split(",");
            for (String pair : pairs) {
                String[] keyValue = pair.split(":");
                if (keyValue.length == 2) {
                    String key = keyValue[0].trim().replace("\"", "");
                    String value = keyValue[1].trim().replace("\"", "");
                    result.put(key, value.equals("null") ? null : value);
                }
            }
        } catch (Exception e) {
            log.error("Error parsing OpenAI response", e);
        }
        return result;
    }

    private String calculateHash(byte[] content) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(content);
            return java.util.Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            throw new RuntimeException("Error calculating hash", e);
        }
    }

    public String parseInvoiceWithOpenAI(String textContent) {
        log.info("Parsing invoice with OpenAI, text length: {}", textContent.length());
        
        try {
            String prompt = """
                    Extract the following information from this invoice in JSON format:
                    - customer_name
                    - customer_phone
                    - invoice_amount
                    - invoice_number  
                    - invoice_date
                    - due_date
                    - vendor_name
                    - vendor_address
                    - description
                    
                    If any information is not found, use null. invoice_amount should be a number without currency symbols.
                    
                    Invoice content:
                    """ + textContent;

            return openAiService.createCompletion(
                    com.theokanning.openai.completion.CompletionRequest.builder()
                            .model("gpt-3.5-turbo-instruct")
                            .prompt(prompt)
                            .maxTokens(500)
                            .temperature(0.0)
                            .build()
            ).getChoices().get(0).getText();
            
        } catch (Exception e) {
            log.error("Error parsing invoice with OpenAI", e);
            return "{}";
        }
    }
} 