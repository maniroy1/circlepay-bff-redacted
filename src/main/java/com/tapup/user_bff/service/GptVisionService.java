package com.tapup.user_bff.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Map;

@Service
@Slf4j
public class GptVisionService {

    @Value("${openai.api.key}")
    private String apiKey;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public Map<String, String> extractInvoiceDataFromImage(String imageUrl) {
        try {

            String prompt = """
    Extract the following information from this invoice image in JSON format with confidence scores:
    - customer_name (look for names in formats like "NAME : <customer_name>," or "Name:", extract only the actual name part before any comma, e.g., from "Mr. Manish,Gurgaon" extract only "Mr. Manish")
    - customer_phone (look for phone numbers near top right, typically in formats like "Mob:", "Mob.", "Mobile:", "Contact:", "Ph:", followed by digits; return only the 10-digit number without spaces or labels)
    - invoice_amount (look for amounts below "Invoice Value" text, usually at the bottom of the invoice)
    - invoice_number (look for numbers in formats like "Bill No. : G11895", "Invoice No:", "Bill Number:", extract only the actual number part)
    - invoice_date (look for dates in formats like "Date : 25-08-2025", "Invoice Date:", usually at the top of the invoice, extract only the date part)
    
    For each field, provide both the value and a confidence percentage (0-100) indicating how certain you are about the extracted information.
    
    Format the response as JSON with this structure:
    {
      "customer_name": { "value": "extracted_name", "confidence": 95 },
      "customer_phone": { "value": "1234567890", "confidence": 90 },
      "invoice_amount": { "value": "26.88", "confidence": 98 },
      "invoice_number": { "value": "G11835", "confidence": 85 },
      "invoice_date": { "value": "25-08-2025", "confidence": 92 }
    }
    
    If any information is not found, use null for the value and 0 for confidence. invoice_amount should be a number without currency symbols.
    Return only valid JSON format without any additional text or explanations.
    """;


            Map<String, Object> requestBody = createVisionRequest(prompt, imageUrl);
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(apiKey);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            ResponseEntity<String> response = restTemplate.postForEntity(
                    "https://api.openai.com/v1/chat/completions", 
                    entity, 
                    String.class
            );

            if (response.getStatusCode() == HttpStatus.OK) {
                return parseGptVisionResponse(response.getBody());
            } else {
                log.error("GPT Vision API error: {}", response.getBody());
                throw new RuntimeException("GPT Vision API call failed");
            }

        } catch (Exception e) {
            log.error("Error processing image with GPT Vision", e);
            throw new RuntimeException("Failed to process image with GPT Vision", e);
        }
    }

    private Map<String, Object> createVisionRequest(String prompt, String imageUrl) {
        Map<String, Object> message = new HashMap<>();
        message.put("role", "user");

        Map<String, Object> textContent = new HashMap<>();
        textContent.put("type", "text");
        textContent.put("text", prompt);

        Map<String, Object> imageContent = new HashMap<>();
        imageContent.put("type", "image_url");
        
        Map<String, Object> imageUrlMap = new HashMap<>();
        imageUrlMap.put("url", imageUrl);
        imageUrlMap.put("detail", "high"); // Use "low" to reduce token usage
        imageContent.put("image_url", imageUrlMap);

        message.put("content", new Object[]{textContent, imageContent});

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", "gpt-4o-mini"); // More accurate GPT-4 Vision model
        requestBody.put("messages", new Object[]{message});
        requestBody.put("max_tokens", 500);
        requestBody.put("temperature", 0.0);

        return requestBody;
    }

    private Map<String, String> parseGptVisionResponse(String responseBody) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);

            log.info("-------------------");
            log.info(responseBody);
            log.info("-------------------");

            String content = root.path("choices").get(0).path("message").path("content").asText();
            
            // Extract and log token usage information
            JsonNode usage = root.path("usage");
            if (!usage.isMissingNode()) {
                logTokenUsageAndCost(usage);
            }
            
            log.info("GPT Vision raw response: {}", content);

            // Clean up the response - remove any markdown formatting
            content = content.trim();
            if (content.startsWith("```json")) {
                content = content.substring(7);
            }
            if (content.endsWith("```")) {
                content = content.substring(0, content.length() - 3);
            }
            content = content.trim();

            // Parse JSON response with confidence scores
            JsonNode jsonData = objectMapper.readTree(content);
            Map<String, String> result = new HashMap<>();
            
            jsonData.fieldNames().forEachRemaining(fieldName -> {
                JsonNode fieldData = jsonData.get(fieldName);
                
                if (fieldData.isObject() && fieldData.has("value") && fieldData.has("confidence")) {
                    // New format with confidence scores
                    JsonNode valueNode = fieldData.get("value");
                    JsonNode confidenceNode = fieldData.get("confidence");
                    
                    String value = valueNode.isNull() ? null : valueNode.asText();
                    int confidence = confidenceNode.asInt(0);
                    
                    // Store the actual value
                    result.put(fieldName, value);
                    // Store the confidence score with _confidence suffix
                    result.put(fieldName + "_confidence", String.valueOf(confidence));
                    
                    log.info("Extracted {}: '{}' with confidence: {}%", fieldName, value, confidence);
                } else {
                    // Fallback to old format for backward compatibility
                    result.put(fieldName, fieldData.isNull() ? null : fieldData.asText());
                }
            });

            return result;

        } catch (Exception e) {
            log.error("Error parsing GPT Vision response: {}", responseBody, e);
            Map<String, String> errorResult = new HashMap<>();
            errorResult.put("error", "Failed to parse response");
            return errorResult;
        }
    }

    private void logTokenUsageAndCost(JsonNode usage) {
        try {
            int promptTokens = usage.path("prompt_tokens").asInt(0);
            int completionTokens = usage.path("completion_tokens").asInt(0);
            int totalTokens = usage.path("total_tokens").asInt(0);

            // GPT-4o-mini pricing (as of 2024)
            // Input: $0.15 per 1M tokens
            // Output: $0.60 per 1M tokens
            BigDecimal inputCostPer1M = new BigDecimal("0.15");
            BigDecimal outputCostPer1M = new BigDecimal("0.60");

            BigDecimal promptCost = BigDecimal.valueOf(promptTokens)
                    .multiply(inputCostPer1M)
                    .divide(BigDecimal.valueOf(1_000_000), 6, RoundingMode.HALF_UP);

            BigDecimal completionCost = BigDecimal.valueOf(completionTokens)
                    .multiply(outputCostPer1M)
                    .divide(BigDecimal.valueOf(1_000_000), 6, RoundingMode.HALF_UP);

            BigDecimal totalCost = promptCost.add(completionCost);

            log.info("GPT Vision API Usage - Prompt tokens: {}, Completion tokens: {}, Total tokens: {}",
                    promptTokens, completionTokens, totalTokens);
            log.info("GPT Vision API Cost - Input cost: ${}, Output cost: ${}, Total cost: ${}",
                    promptCost.setScale(6, RoundingMode.HALF_UP),
                    completionCost.setScale(6, RoundingMode.HALF_UP),
                    totalCost.setScale(6, RoundingMode.HALF_UP));

        } catch (Exception e) {
            log.warn("Error calculating GPT Vision API cost", e);
        }
    }

    /**
     * Normalize an Indian business address using OpenAI
     * @param businessName The business name
     * @param address The raw address to normalize
     * @return NormalizedAddressResult containing cleaned address and phone number
     */
    public NormalizedAddressResult normalizeAddress(String businessName, String address) {
        try {
            log.info("Normalizing address for business: {}, address: {}", businessName, address);

            //                11. Add the business name in front of address.
//                13. in case of business name occurring twice, clean the address and keep the store name once

            String systemPrompt = """
                You are an address normalization engine for Indian businesses.

                Your task:
                Given a business name and an address as two separate input strings, clean and normalize the address text.

                Rules you MUST follow:
                1. Correct common spelling mistakes in locality and landmark names.
                2. Normalize casing (Title Case).
                3. Remove noise words, symbols, and formatting issues.
                4. Extract the phone number if present.
                5. Keep the phone number at the END of the cleaned address string.
                6. Return the phone number separately as well.
                7. Do NOT add country or state.
                8. Do NOT invent missing information.
                9. Do NOT remove landmarks unless they are clearly meaningless.
                10. Prefer commonly used local spellings (e.g., Chakkarpur, MG Road).

                Output format MUST be valid JSON with EXACTLY these fields:
                {
                  "address": "<cleaned_address_with_phone_at_end>",
                  "phone_number": "<phone_number_or_empty_string>"
                }

                If no phone number is found, return an empty string for phone_number.
                Do not include any explanation or extra text.
                """;

            String userMessage = String.format("Business Name: %s\nAddress: %s", businessName, address);

            Map<String, Object> requestBody = createTextRequest(systemPrompt, userMessage);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(apiKey);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            ResponseEntity<String> response = restTemplate.postForEntity(
                    "https://api.openai.com/v1/chat/completions",
                    entity,
                    String.class
            );

            if (response.getStatusCode() == HttpStatus.OK) {
                return parseNormalizeAddressResponse(response.getBody());
            } else {
                log.error("OpenAI API error: {}", response.getBody());
                throw new RuntimeException("OpenAI API call failed");
            }

        } catch (Exception e) {
            log.error("Error normalizing address with OpenAI", e);
            throw new RuntimeException("Failed to normalize address with OpenAI", e);
        }
    }

    /**
     * Create a text-only request for OpenAI chat completions
     */
    private Map<String, Object> createTextRequest(String systemPrompt, String userMessage) {
        Map<String, Object> systemMsg = new HashMap<>();
        systemMsg.put("role", "system");
        systemMsg.put("content", systemPrompt);

        Map<String, Object> userMsg = new HashMap<>();
        userMsg.put("role", "user");
        userMsg.put("content", userMessage);

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", "gpt-4o-mini");
        requestBody.put("messages", new Object[]{systemMsg, userMsg});
        requestBody.put("max_tokens", 300);
        requestBody.put("temperature", 0.0);

        return requestBody;
    }

    /**
     * Parse the OpenAI response for address normalization
     */
    private NormalizedAddressResult parseNormalizeAddressResponse(String responseBody) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);

            log.info("OpenAI normalize address response: {}", responseBody);

            String content = root.path("choices").get(0).path("message").path("content").asText();

            // Extract and log token usage information
            JsonNode usage = root.path("usage");
            if (!usage.isMissingNode()) {
                logTokenUsageAndCost(usage);
            }

            log.info("OpenAI raw response: {}", content);

            // Clean up the response - remove any markdown formatting
            content = content.trim();
            if (content.startsWith("```json")) {
                content = content.substring(7);
            }
            if (content.startsWith("```")) {
                content = content.substring(3);
            }
            if (content.endsWith("```")) {
                content = content.substring(0, content.length() - 3);
            }
            content = content.trim();

            // Parse JSON response
            JsonNode jsonData = objectMapper.readTree(content);

            String normalizedAddress = jsonData.has("address") && !jsonData.get("address").isNull()
                    ? jsonData.get("address").asText()
                    : null;

            String phoneNumber = jsonData.has("phone_number") && !jsonData.get("phone_number").isNull()
                    ? jsonData.get("phone_number").asText()
                    : "";

            log.info("Normalized address: '{}', Phone: '{}'", normalizedAddress, phoneNumber);

            return new NormalizedAddressResult(normalizedAddress, phoneNumber);

        } catch (Exception e) {
            log.error("Error parsing OpenAI normalize address response: {}", responseBody, e);
            return new NormalizedAddressResult(null, "");
        }
    }

    /**
     * Result class for normalized address
     */
    public static class NormalizedAddressResult {
        private final String address;
        private final String phoneNumber;

        public NormalizedAddressResult(String address, String phoneNumber) {
            this.address = address;
            this.phoneNumber = phoneNumber;
        }

        public String getAddress() {
            return address;
        }

        public String getPhoneNumber() {
            return phoneNumber;
        }
    }
}