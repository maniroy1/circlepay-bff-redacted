package com.tapup.user_bff.configuration;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PaginateResponse<T> {
    private Paginate metadata;
    private List<T> data;

    public static <T> PaginateResponseBuilder<T> builder() {
        return new PaginateResponseBuilder();
    }

    public Paginate getMetadata() {
        return this.metadata;
    }

    public List<T> getData() {
        return this.data;
    }

    public void setMetadata(final Paginate metadata) {
        this.metadata = metadata;
    }

    public void setData(final List<T> data) {
        this.data = data;
    }

    public boolean equals(final Object o) {
        if (o == this) {
            return true;
        } else if (!(o instanceof PaginateResponse)) {
            return false;
        } else {
            PaginateResponse<?> other = (PaginateResponse)o;
            if (!other.canEqual(this)) {
                return false;
            } else {
                Object this$metadata = this.getMetadata();
                Object other$metadata = other.getMetadata();
                if (this$metadata == null) {
                    if (other$metadata != null) {
                        return false;
                    }
                } else if (!this$metadata.equals(other$metadata)) {
                    return false;
                }

                Object this$data = this.getData();
                Object other$data = other.getData();
                if (this$data == null) {
                    if (other$data != null) {
                        return false;
                    }
                } else if (!this$data.equals(other$data)) {
                    return false;
                }

                return true;
            }
        }
    }

    protected boolean canEqual(final Object other) {
        return other instanceof PaginateResponse;
    }

    public int hashCode() {
        boolean PRIME = true;
        int result = 1;
        Object $metadata = this.getMetadata();
        result = result * 59 + ($metadata == null ? 43 : $metadata.hashCode());
        Object $data = this.getData();
        result = result * 59 + ($data == null ? 43 : $data.hashCode());
        return result;
    }

    public String toString() {
        return "PaginateResponse(metadata=" + this.getMetadata() + ", data=" + this.getData() + ")";
    }

    public PaginateResponse() {
    }

    public PaginateResponse(final Paginate metadata, final List<T> data) {
        this.metadata = metadata;
        this.data = data;
    }

    public static class PaginateResponseBuilder<T> {
        private Paginate metadata;
        private List<T> data;

        PaginateResponseBuilder() {
        }

        public PaginateResponseBuilder<T> metadata(final Paginate metadata) {
            this.metadata = metadata;
            return this;
        }

        public PaginateResponseBuilder<T> data(final List<T> data) {
            this.data = data;
            return this;
        }

        public PaginateResponse<T> build() {
            return new PaginateResponse(this.metadata, this.data);
        }

        public String toString() {
            return "PaginateResponse.PaginateResponseBuilder(metadata=" + this.metadata + ", data=" + this.data + ")";
        }
    }
}