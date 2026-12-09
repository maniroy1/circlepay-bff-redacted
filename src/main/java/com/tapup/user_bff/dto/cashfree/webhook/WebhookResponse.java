package com.tapup.user_bff.dto.cashfree.webhook;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.PropertyNamingStrategy;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.*;

import java.util.Map;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class WebhookResponse {

    @JsonProperty("data")
    private Data data;

    @JsonProperty("event_time")
    private String eventTime;

    @JsonProperty("type")
    private String type;

    @Override
    public String toString() {
        return "WebhookResponse{" +
                "data=" + data +
                ", eventTime='" + eventTime + '\'' +
                ", type='" + type + '\'' +
                '}';
    }

    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    @Builder
    @EqualsAndHashCode
    public static class Data {
        @JsonProperty("order")
        private Order order;

        @JsonProperty("payment")
        private Payment payment;

        @JsonProperty("customer_details")
        private CustomerDetails customerDetails;

        @JsonProperty("payment_gateway_details")
        private PaymentGatewayDetails paymentGatewayDetails;

        @JsonProperty("payment_offers")
        private Object paymentOffers;


        @Override
        public String toString() {
            return "Data{" +
                    "order=" + order +
                    ", payment=" + payment +
                    ", customerDetails=" + customerDetails +
                    ", paymentGatewayDetails=" + paymentGatewayDetails +
                    ", paymentOffers=" + paymentOffers +
                    '}';
        }
    }

    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    @Builder
    @EqualsAndHashCode
    public static class Order {
        @JsonProperty("order_id")
        private String orderId;

        @JsonProperty("order_amount")
        private Double orderAmount;

        @JsonProperty("order_currency")
        private String orderCurrency;

        @JsonProperty("order_tags")
        private Object orderTags;

        @Override
        public String toString() {
            return "Order{" +
                    "orderId='" + orderId + '\'' +
                    ", orderAmount=" + orderAmount +
                    ", orderCurrency='" + orderCurrency + '\'' +
                    ", orderTags=" + orderTags +
                    '}';
        }
    }

    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    @Builder
    @EqualsAndHashCode
    public static class Payment {
        @JsonProperty("cf_payment_id")
        private String cfPaymentId;

        @JsonProperty("payment_status")
        private String paymentStatus;

        @JsonProperty("payment_amount")
        private Double paymentAmount;

        @JsonProperty("payment_currency")
        private String paymentCurrency;

        @JsonProperty("payment_message")
        private String paymentMessage;

        @JsonProperty("payment_time")
        private String paymentTime;

        @JsonProperty("bank_reference")
        private String bankReference;

        @JsonProperty("auth_id")
        private String authId;

        @JsonProperty("payment_method")
        private Map<String, Object> paymentMethod;

        @JsonProperty("payment_group")
        private String paymentGroup;

        @Override
        public String toString() {
            return "Payment{" +
                    "cfPaymentId='" + cfPaymentId + '\'' +
                    ", paymentStatus='" + paymentStatus + '\'' +
                    ", paymentAmount=" + paymentAmount +
                    ", paymentCurrency='" + paymentCurrency + '\'' +
                    ", paymentMessage='" + paymentMessage + '\'' +
                    ", paymentTime='" + paymentTime + '\'' +
                    ", bankReference='" + bankReference + '\'' +
                    ", authId='" + authId + '\'' +
                    ", paymentMethod=" + paymentMethod +
                    ", paymentGroup='" + paymentGroup + '\'' +
                    '}';
        }
    }

    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    @Builder
    @EqualsAndHashCode
    public static class CustomerDetails {
        @JsonProperty("customer_name")
        private String customerName;

        @JsonProperty("customer_id")
        private String customerId;

        @JsonProperty("customer_email")
        private String customerEmail;

        @JsonProperty("customer_phone")
        private String customerPhone;

        @Override
        public String toString() {
            return "CustomerDetails{" +
                    "customerName='" + customerName + '\'' +
                    ", customerId='" + customerId + '\'' +
                    ", customerEmail='" + customerEmail + '\'' +
                    ", customerPhone='" + customerPhone + '\'' +
                    '}';
        }
    }

    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    @Builder
    @EqualsAndHashCode
    public static class PaymentGatewayDetails {
        @JsonProperty("gateway_name")
        private String gatewayName;

        @JsonProperty("gateway_order_id")
        private String gatewayOrderId;

        @JsonProperty("gateway_payment_id")
        private String gatewayPaymentId;

        @JsonProperty("gateway_status_code")
        private String gatewayStatusCode;

        @JsonProperty("gateway_order_reference_id")
        private String gatewayOrderReferenceId;

        @JsonProperty("gateway_settlement")
        private String gatewaySettlement;

        @JsonProperty("gateway_reference_name")
        private String gatewayReferenceName;

        @Override
        public String toString() {
            return "PaymentGatewayDetails{" +
                    "gatewayName='" + gatewayName + '\'' +
                    ", gatewayOrderId='" + gatewayOrderId + '\'' +
                    ", gatewayPaymentId='" + gatewayPaymentId + '\'' +
                    ", gatewayStatusCode='" + gatewayStatusCode + '\'' +
                    ", gatewayOrderReferenceId='" + gatewayOrderReferenceId + '\'' +
                    ", gatewaySettlement='" + gatewaySettlement + '\'' +
                    ", gatewayReferenceName='" + gatewayReferenceName + '\'' +
                    '}';
        }
    }
}