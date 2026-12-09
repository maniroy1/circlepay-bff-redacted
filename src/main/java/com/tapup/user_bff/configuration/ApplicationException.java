package com.tapup.user_bff.configuration;

import lombok.Getter;
import org.springframework.http.HttpStatus;

public class ApplicationException extends Exception {
    private HttpStatus httpStatus;
    @Getter
    private BaseResponse responseBody;

    public ApplicationException(String message) {
        super(message);
        this.httpStatus = HttpStatus.INTERNAL_SERVER_ERROR;
        this.responseBody = BaseResponse.builder().data(message).build();
    }

    public ApplicationException(String message, HttpStatus httpStatus) {
        super(message);
        this.httpStatus = httpStatus;
        this.responseBody = BaseResponse.builder().data(message).build();
    }

    public HttpStatus getHttpStatus() {
        return this.httpStatus == null ? HttpStatus.INTERNAL_SERVER_ERROR : this.httpStatus;
    }

    public void setHttpStatus(final HttpStatus httpStatus) {
        this.httpStatus = httpStatus;
    }

    public void setResponseBody(final BaseResponse responseBody) {
        this.responseBody = responseBody;
    }

    public String toString() {
        return "ApplicationException(httpStatus=" + this.getHttpStatus() + ", responseBody=" + this.getResponseBody() + ")";
    }

    public ApplicationException() {
    }

    public ApplicationException(final HttpStatus httpStatus, final BaseResponse responseBody) {
        this.httpStatus = httpStatus;
        this.responseBody = responseBody;
    }

    public boolean equals(final Object o) {
        if (o == this) {
            return true;
        } else if (!(o instanceof ApplicationException)) {
            return false;
        } else {
            ApplicationException other = (ApplicationException)o;
            if (!other.canEqual(this)) {
                return false;
            } else {
                Object this$httpStatus = this.getHttpStatus();
                Object other$httpStatus = other.getHttpStatus();
                if (this$httpStatus == null) {
                    if (other$httpStatus != null) {
                        return false;
                    }
                } else if (!this$httpStatus.equals(other$httpStatus)) {
                    return false;
                }

                Object this$responseBody = this.getResponseBody();
                Object other$responseBody = other.getResponseBody();
                if (this$responseBody == null) {
                    if (other$responseBody != null) {
                        return false;
                    }
                } else if (!this$responseBody.equals(other$responseBody)) {
                    return false;
                }

                return true;
            }
        }
    }

    protected boolean canEqual(final Object other) {
        return other instanceof ApplicationException;
    }

    public int hashCode() {
        boolean PRIME = true;
        int result = 1;
        Object $httpStatus = this.getHttpStatus();
        result = result * 59 + ($httpStatus == null ? 43 : $httpStatus.hashCode());
        Object $responseBody = this.getResponseBody();
        result = result * 59 + ($responseBody == null ? 43 : $responseBody.hashCode());
        return result;
    }
}
