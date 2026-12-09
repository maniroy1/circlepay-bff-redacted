package com.tapup.user_bff.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.tapup.user_bff.app_enum.InvoiceStatusEnum;
import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.dto.request.SchedulePaymentDto;
import com.tapup.user_bff.dto.request.ScheduleRequest;
import com.tapup.user_bff.dto.response.ScheduleResponse;
import com.tapup.user_bff.model.LenderInvoice;
import com.tapup.user_bff.repository.LenderInvoiceRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.*;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.ParseException;
import java.time.LocalDate;
import java.util.*;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@Service
public class InvoiceProcessingService {

    private final LenderInvoiceRepository lenderInvoiceRepository;
    private final S3Service s3Service;
    private final GptVisionService gptVisionService;
    private final PaymentService paymentService;

    @Autowired
    public InvoiceProcessingService(LenderInvoiceRepository lenderInvoiceRepository,
                                    S3Service s3Service,
                                    GptVisionService gptVisionService,
                                    PaymentService paymentService) {
        this.lenderInvoiceRepository = lenderInvoiceRepository;
        this.s3Service = s3Service;
        this.gptVisionService = gptVisionService;
        this.paymentService = paymentService;
    }

    @Async
    public void processInvoiceAsync(Long lenderInvoiceId, Long userId) {
        try {
            log.info("Starting async processing for LenderInvoice ID: {}", lenderInvoiceId);
            
            // Fetch the LenderInvoice
            Optional<LenderInvoice> optionalLenderInvoice = lenderInvoiceRepository.findById(lenderInvoiceId);
            if (!optionalLenderInvoice.isPresent()) {
                log.error("LenderInvoice not found with ID: {}", lenderInvoiceId);
                return;
            }
            
            LenderInvoice lenderInvoice = optionalLenderInvoice.get();
            String presignedUrl = s3Service.getImageUrl(lenderInvoice.getInvoiceUrl());

            log.info("---------- PRESIGNED url : {}" , presignedUrl);
            
            // Download and preprocess image for better OCR accuracy
            String processedImageUrl = preprocessImageFromS3(presignedUrl);

            // Extract invoice data using GPT Vision with processed image URL
            Map<String, String> extractedData = gptVisionService.extractInvoiceDataFromImage(processedImageUrl);

            boolean dataExtracted = false;

            // Check extracted data and update LenderInvoice if required fields are present
            if (extractedData != null && !extractedData.isEmpty()) {
                String customerName = extractedData.get("customer_name");
                String customerPhone = extractedData.get("customer_phone");
                String invoiceAmountStr = extractedData.get("invoice_amount");
                String invoiceNumber = extractedData.get("invoice_number");
                String invoiceDate = extractedData.get("invoice_date");
                
                if (customerName != null && !customerName.trim().isEmpty() &&
                    customerPhone != null && !customerPhone.trim().isEmpty() &&
                    invoiceAmountStr != null && !invoiceAmountStr.trim().isEmpty() &&
                    invoiceNumber != null && !invoiceNumber.trim().isEmpty()) {
                    
                    try {
                        // Parse invoice amount to BigDecimal
                        BigDecimal invoiceAmount = new BigDecimal(invoiceAmountStr.trim());
                        
                        // Update LenderInvoice with extracted data
                        lenderInvoice.setBorrowerBusinessName(customerName.trim());
                        lenderInvoice.setBorrowerPhoneNumber(customerPhone.trim());
                        lenderInvoice.setInvoiceAmount(invoiceAmount);
                        lenderInvoice.setInvoiceNumber(invoiceNumber.trim());
                        if (invoiceDate != null && !invoiceDate.trim().isEmpty()) {
                            lenderInvoice.setInvoiceDate(invoiceDate.trim());
                        }
                        lenderInvoice.setStatus(InvoiceStatusEnum.EXTRACTED.name());
                        
                        // Check for duplicate invoice before saving (with loanId not null)
                        List<LenderInvoice> existingInvoices = lenderInvoiceRepository.findByLenderIdAndInvoiceNumberAndLoanIdIsNotNull(
                                lenderInvoice.getLenderId(), invoiceNumber.trim());
                        
                        if (!existingInvoices.isEmpty()) {
                            // Check if any existing invoice has the same phone number and different ID
                            for (LenderInvoice existing : existingInvoices) {
                                if (!existing.getId().equals(lenderInvoice.getId()) && 
                                    customerPhone.trim().equals(existing.getBorrowerPhoneNumber()) &&
                                    InvoiceStatusEnum.INITIATED.name().equals(existing.getStatus())) {
                                    
                                    log.warn("Duplicate invoice detected for lender: {}, phone: {}, invoiceNumber: {}. " +
                                            "Existing LenderInvoice ID: {} (loanId: {}), Current LenderInvoice ID: {}", 
                                            lenderInvoice.getLenderId(), customerPhone, invoiceNumber, 
                                            existing.getId(), existing.getLoanId(), lenderInvoice.getId());
                                    
                                    lenderInvoice.setStatus(InvoiceStatusEnum.DUPLICATE.name());
                                    lenderInvoice = lenderInvoiceRepository.save(lenderInvoice);
                                    log.info("Marked LenderInvoice ID: {} as DUPLICATE", lenderInvoice.getId());
                                    return; // Exit processing for duplicate invoice
                                }
                            }
                        }
                        
                        lenderInvoice = lenderInvoiceRepository.save(lenderInvoice);
                        dataExtracted = true;
                        log.info("Updated LenderInvoice ID: {} with extracted data - Customer: {}, Phone: {}, Amount: {}, Invoice: {}", 
                                lenderInvoice.getId(), customerName, customerPhone, invoiceAmount, invoiceNumber);
                    } catch (NumberFormatException e) {
                        log.warn("Failed to parse invoice amount '{}' for LenderInvoice ID: {}", invoiceAmountStr, lenderInvoice.getId());
                    }
                } else {
                    log.info("LenderInvoice ID: {} - Required fields missing or empty in extracted data", lenderInvoice.getId());
                }
            } else {
                log.info("LenderInvoice ID: {} - No extracted data available", lenderInvoice.getId());
            }

            if(dataExtracted == Boolean.FALSE) {
                lenderInvoice.setStatus(InvoiceStatusEnum.EXTRACTION_FAILED.name());
                lenderInvoice = lenderInvoiceRepository.save(lenderInvoice);
                log.info("LenderInvoice ID: {} marked as EXTRACTION_FAILED", lenderInvoice.getId());
                return; // Skip schedule creation if extraction failed
            }

            // Create ScheduleRequest with predefined data
//            ScheduleRequest scheduleRequest = new ScheduleRequest();
//            scheduleRequest.setPhoneNumber(lenderInvoice.getBorrowerPhoneNumber());
//            scheduleRequest.setAmount(lenderInvoice.getInvoiceAmount().doubleValue());
//            scheduleRequest.setDailyAmount(null);
//            scheduleRequest.setTenorDays(1);
//            scheduleRequest.setTenorEnum("CUSTOM");
//            scheduleRequest.setFinalPaymentDate(LocalDate.now().plusDays(15));
//            scheduleRequest.setTenure("OneTime");
//
//            // Create schedule payment DTO
//            SchedulePaymentDto schedulePaymentDto = new SchedulePaymentDto();
//            schedulePaymentDto.setAmount(lenderInvoice.getInvoiceAmount().doubleValue());
//            schedulePaymentDto.setPaymentDate(LocalDate.now().plusDays(15));
//            schedulePaymentDto.setUpdatedPaymentDate(null);
//            schedulePaymentDto.setDiscountAmount(null);
//            schedulePaymentDto.setCreateNextPayment(null);
//            schedulePaymentDto.setIsTokenPayment(null);
//
//            List<SchedulePaymentDto> schedulePaymentDtos = new ArrayList<>();
//            schedulePaymentDtos.add(schedulePaymentDto);
//            scheduleRequest.setSchedulePaymentDtos(schedulePaymentDtos);
//
//            scheduleRequest.setEmail(null);
//            scheduleRequest.setRequestType("link");
//            scheduleRequest.setIsPostPaid(true);
//            scheduleRequest.setStartDate(LocalDate.now().plusDays(15));
//            scheduleRequest.setQrCode(null);
//            scheduleRequest.setMembershipCode(null);
//            scheduleRequest.setDiscountCode(null);
//            scheduleRequest.setPartner(null);
//            scheduleRequest.setSocietyFlatId(null);
//            scheduleRequest.setIsBbpsPayment(null);
//            scheduleRequest.setBillCategoryId(null);
//            scheduleRequest.setUtilityBillAttributeId(null);
//            scheduleRequest.setUtilityBillAttributeValues(null);
//            scheduleRequest.setAction(null);
//            scheduleRequest.setBorrowerBusinessName(lenderInvoice.getBorrowerBusinessName());
//            scheduleRequest.setLenderRemarks(lenderInvoice.getInvoiceNumber());
//
//            try {
//                ScheduleResponse scheduleResponse = paymentService.initiateDecentroReceiveSchedule(scheduleRequest, userId, "receive", lenderInvoice.getId());
//                lenderInvoice.setStatus(InvoiceStatusEnum.INITIATED.name());
//                lenderInvoice.setLoanId(scheduleResponse.getLoanId());
//                lenderInvoice = lenderInvoiceRepository.save(lenderInvoice);
//                log.info("Successfully created schedule for LenderInvoice ID: {} with loanId: {}",
//                        lenderInvoice.getId(), scheduleResponse.getLoanId());
//            } catch (ApplicationException | ParseException | JsonProcessingException e) {
//                log.error("createReceiveSchedule Error for LenderInvoice ID: {}: ", lenderInvoice.getId(), e);
//                lenderInvoice.setStatus(InvoiceStatusEnum.INITIATED_ERROR.name());
//                lenderInvoice = lenderInvoiceRepository.save(lenderInvoice);
//            }

            log.info("Completed async processing for LenderInvoice ID: {} with final status: {}", 
                    lenderInvoice.getId(), lenderInvoice.getStatus());
                    
        } catch (Exception e) {
            log.error("Unexpected error during async processing for LenderInvoice ID: {}: ", lenderInvoiceId, e);
        }
    }

    private String preprocessImageFromS3(String presignedUrl) throws IOException {
        try {
            // Download image from S3
            java.net.URL url = new java.net.URL(presignedUrl);
            BufferedImage src = ImageIO.read(url);
            if (src == null) throw new IOException("Unable to read image from URL: " + presignedUrl);
            
            log.info("Starting image preprocessing for better OCR accuracy");
            
            // Apply the same preprocessing as in PaymentController
            // 1) Gentle anti-moiré: real Gaussian blur + only downscale if huge
            BufferedImage img = gaussianBlur(src, 0.8f);           
            img = clampLongSideWithHighThreshold(img, 1600, 2200); 
            // 2) Grayscale (no binarization)
            BufferedImage gray = toGrayscale(img);
            // 3) Global histogram equalization (boost contrast without killing fine digits)
            BufferedImage heq = equalizeHistogram(gray);
            // 4) Unsharp mask on grayscale (mild, after equalization)
            BufferedImage sharp = unsharpMask(heq, 1.2f, 1.0f, 3); 
            // 5) Encode JPEG @ quality ~0.78
            byte[] bytes = encodeJpeg(sharp, 0.78f);
            
            // Upload processed image back to S3 with a temporary name
            String processedFileName = "processed_" + System.currentTimeMillis() + ".jpg";
            String processedImageS3Path = s3Service.uploadImage(processedFileName, bytes, "image/jpeg");
            String processedImageUrl = s3Service.getImageUrl(processedImageS3Path);
            
            log.info("Image preprocessing completed. Original: {}, Processed: {}", presignedUrl, processedImageUrl);
            return processedImageUrl;
            
        } catch (Exception e) {
            log.error("Error preprocessing image from S3: {}", presignedUrl, e);
            // Fallback to original URL if preprocessing fails
            return presignedUrl;
        }
    }

    private BufferedImage toGrayscale(BufferedImage src) {
        BufferedImage g = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D g2 = g.createGraphics();
        g2.drawImage(src, 0, 0, null);
        g2.dispose();
        return g;
    }

    private BufferedImage clampLongSideWithHighThreshold(BufferedImage src, int clamp, int high) {
        int w = src.getWidth(), h = src.getHeight();
        int longSide = Math.max(w, h);
        double scale = 1.0;
        if (longSide > high) scale = (double) clamp / (double) longSide; 
        else if (longSide > clamp) scale = (double) clamp / (double) longSide; 
        if (scale >= 0.999) return src;
        int nw = Math.max(1, (int) Math.round(w * scale));
        int nh = Math.max(1, (int) Math.round(h * scale));
        BufferedImage out = new BufferedImage(nw, nh, src.getType());
        Graphics2D g2 = out.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.drawImage(src, 0, 0, nw, nh, null);
        g2.dispose();
        return out;
    }

    private BufferedImage gaussianBlur(BufferedImage src, float sigma) {
        // true separable Gaussian using ConvolveOp
        int radius = Math.max(1, (int)Math.ceil(3f * sigma));
        float[] kernel1D = makeGaussian1D(radius, sigma);
        // horizontal
        Kernel kh = new Kernel(kernel1D.length, 1, kernel1D);
        ConvolveOp opH = new ConvolveOp(kh, ConvolveOp.EDGE_NO_OP, null);
        BufferedImage tmp = opH.filter(src, null);
        // vertical
        Kernel kv = new Kernel(1, kernel1D.length, kernel1D);
        ConvolveOp opV = new ConvolveOp(kv, ConvolveOp.EDGE_NO_OP, null);
        return opV.filter(tmp, null);
    }

    private float[] makeGaussian1D(int r, float sigma) {
        int size = 2 * r + 1;
        float[] k = new float[size];
        float s2 = 2f * sigma * sigma;
        float sum = 0f;
        for (int i = -r, idx = 0; i <= r; i++, idx++) {
            float v = (float)Math.exp(-(i*i)/s2);
            k[idx] = v; sum += v;
        }
        for (int i = 0; i < size; i++) k[i] /= sum;
        return k;
    }

    private BufferedImage equalizeHistogram(BufferedImage gray) {
        int w = gray.getWidth(), h = gray.getHeight();
        Raster r = gray.getRaster();
        WritableRaster outR = r.createCompatibleWritableRaster();
        int[] hist = new int[256];
        int[] px = new int[1];
        for (int y=0; y<h; y++) for (int x=0; x<w; x++) { r.getPixel(x,y,px); hist[px[0]]++; }
        int n = w*h;
        int[] cdf = new int[256];
        int cum = 0; for (int i=0;i<256;i++){ cum += hist[i]; cdf[i]=cum; }
        float minCdf = 0; for (int i=0;i<256;i++){ if (cdf[i]!=0){ minCdf=cdf[i]; break; } }
        int[] map = new int[256];
        for (int i=0;i<256;i++){
            float v = (cdf[i]-minCdf)/(n - minCdf);
            map[i] = Math.min(255, Math.max(0, Math.round(v*255f)));
        }
        for (int y=0; y<h; y++) for (int x=0; x<w; x++) { r.getPixel(x,y,px); px[0]=map[px[0]]; outR.setPixel(x,y,px); }
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_BYTE_GRAY);
        out.setData(outR);
        return out;
    }

    private BufferedImage unsharpMask(BufferedImage gray, float amount, float radius, int threshold) {
        BufferedImage blur = gaussianBlur(gray, radius);
        int w = gray.getWidth(), h = gray.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_BYTE_GRAY);
        Raster gr = gray.getRaster(), br = blur.getRaster();
        WritableRaster or = out.getRaster();
        int[] gpx = new int[1], bpx = new int[1];
        for (int y=0;y<h;y++){
            for (int x=0;x<w;x++){
                gr.getPixel(x,y,gpx); br.getPixel(x,y,bpx);
                int diff = gpx[0]-bpx[0];
                int val = (Math.abs(diff) >= threshold) ? (int)Math.round(gpx[0] + amount*diff) : gpx[0];
                if (val<0) val=0; if (val>255) val=255;
                gpx[0]=val; or.setPixel(x,y,gpx);
            }
        }
        return out;
    }

    private byte[] encodeJpeg(BufferedImage img, float quality) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpg");
        ImageWriter writer = writers.next();
        ImageOutputStream ios = ImageIO.createImageOutputStream(baos);
        writer.setOutput(ios);
        ImageWriteParam param = writer.getDefaultWriteParam();
        if (param.canWriteCompressed()) {
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionQuality(quality);
        }
        writer.write(null, new IIOImage(img, null, null), param);
        ios.close(); writer.dispose();
        return baos.toByteArray();
    }
}