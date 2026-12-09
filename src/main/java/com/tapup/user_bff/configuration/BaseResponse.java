package com.tapup.user_bff.configuration;

public class BaseResponse<T> {
    private T data;

    public static <T> BaseResponseBuilder<T> builder() {
        return new BaseResponseBuilder();
    }

    public T getData() {
        return this.data;
    }

    public void setData(final T data) {
        this.data = data;
    }

    public boolean equals(final Object o) {
        if (o == this) {
            return true;
        } else if (!(o instanceof BaseResponse)) {
            return false;
        } else {
            BaseResponse<?> other = (BaseResponse)o;
            if (!other.canEqual(this)) {
                return false;
            } else {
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
        return other instanceof BaseResponse;
    }

    public int hashCode() {
        boolean PRIME = true;
        int result = 1;
        Object $data = this.getData();
        result = result * 59 + ($data == null ? 43 : $data.hashCode());
        return result;
    }

    public String toString() {
        return "BaseResponse(data=" + this.getData() + ")";
    }

    public BaseResponse() {
    }

    public BaseResponse(final T data) {
        this.data = data;
    }

    public static class BaseResponseBuilder<T> {
        private T data;

        BaseResponseBuilder() {
        }

        public BaseResponseBuilder<T> data(final T data) {
            this.data = data;
            return this;
        }

        public BaseResponse<T> build() {
            return new BaseResponse(this.data);
        }

        public String toString() {
            return "BaseResponse.BaseResponseBuilder(data=" + this.data + ")";
        }
    }
}
