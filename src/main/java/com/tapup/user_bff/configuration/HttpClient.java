package com.tapup.user_bff.configuration;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import okhttp3.ConnectionPool;
import okhttp3.Headers;
import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class HttpClient {
    private static final Logger log = LoggerFactory.getLogger(HttpClient.class);
    private final OkHttpClient okHttpClient;
    private final ObjectMapper objectMapper;

    public HttpClient(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.okHttpClient = (new OkHttpClient.Builder())
                .connectionPool(new ConnectionPool(5, 600L, TimeUnit.SECONDS))
                .writeTimeout(600L, TimeUnit.SECONDS)
                .readTimeout(600L, TimeUnit.SECONDS)
                .connectTimeout(600L, TimeUnit.SECONDS)
                .build();
    }

    public <T> T executeRequest(TypeReference<T> typeOfT, Request request, HttpResponseProcessor httpResponseProcessor) throws ApplicationException {
        Headers existingHeaders = request.headers();
        Map<String, List<String>> map = existingHeaders.toMultimap();
        Headers headers = this.createHeaders(map);
        Request updatedRequest = request.newBuilder().headers(headers).build();

        Object responseObject;
        try {
            Response response = this.okHttpClient.newCall(updatedRequest).execute();
            Throwable var11 = null;

            try {
                responseObject = null == httpResponseProcessor ? this.processHttpResponse(typeOfT, response) : httpResponseProcessor.process(typeOfT, response);
            } catch (Throwable var21) {
                var11 = var21;
                throw var21;
            } finally {
                if (var11 != null) {
                    try {
                        response.close();
                    } catch (Throwable var20) {
                        var11.addSuppressed(var20);
                    }
                } else {
                    response.close();
                }

            }
        } catch (IOException var23) {
            log.error(var23.getMessage(), var23);
            throw new ApplicationException(HttpStatus.INTERNAL_SERVER_ERROR, (BaseResponse)null);
        }

        return (T) responseObject;
    }

    private Headers createHeaders(Map<String, List<String>> map) {
        Headers.Builder builder = new Headers.Builder();
        if (!map.isEmpty()) {
            Iterator var5 = map.entrySet().iterator();

            while(var5.hasNext()) {
                Map.Entry<String, List<String>> entry = (Map.Entry)var5.next();
                builder.add((String)entry.getKey(), (String)((List)entry.getValue()).get(0));
            }
        }

        return builder.build();
    }

    private <T> T processHttpResponse(TypeReference typeOfT, Response response) throws IOException, ApplicationException {
        ResponseBody body = response.body();
        String stringBody;
        if (response.isSuccessful() && body != null) {
            stringBody = body.string();

            try {
                T responseObject = (T) this.objectMapper.readValue(stringBody, typeOfT);
                return responseObject;
            } catch (IOException var7) {
                log.error("Error while executing request to url: {} with http status: {} and message: {}", new Object[]{response.request().url().toString(), response.code(), this.getErrorMessage(stringBody)});
                log.error("Error while executing request", var7);
                return (T) stringBody;
            }
        } else if (body != null) {
            stringBody = body.string();
            log.error("Error while executing request to url: {} with http status: {} and message: {}", new Object[]{response.request().url().toString(), response.code(), this.getErrorMessage(stringBody)});
            throw new ApplicationException(this.getErrorMessage(stringBody), HttpStatus.valueOf(response.code()));
        } else {
            throw new ApplicationException((String)null, HttpStatus.valueOf(response.code()));
        }
    }

    private String getErrorMessage(String bodyString) {
        try {
            BaseResponse<String> response = (BaseResponse)this.objectMapper.readValue(bodyString, new TypeReference<BaseResponse<String>>() {
            });
            return (String)response.getData();
        } catch (IOException var3) {
            log.error("Error not standardized");
            return bodyString;
        }
    }
}