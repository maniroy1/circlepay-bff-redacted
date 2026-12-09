package com.tapup.user_bff.configuration;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class HttpService {

    private static final String organizationNameHeaderName = "org-name";

    private static final String secretKeyHeaderName = "secret-key";

    private final OkHttpClient okHttpClient;
    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");
    private final ObjectMapper objectMapper;

    @Autowired
    private HttpClient httpClient;

    @Autowired
    public HttpService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;


        this.okHttpClient = new OkHttpClient.Builder().
                connectionPool(new ConnectionPool(5,
                        15, TimeUnit.SECONDS))
                .writeTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .connectTimeout(30, TimeUnit.SECONDS)
                .build();
    }

    public HttpService(ObjectMapper objectMapper, long timeout) {
        this.objectMapper = objectMapper;
        this.okHttpClient = new OkHttpClient.Builder().
                connectionPool(new ConnectionPool(5,
                        15, TimeUnit.SECONDS))
                .writeTimeout(timeout, TimeUnit.SECONDS)
                .readTimeout(timeout, TimeUnit.SECONDS)
                .connectTimeout(timeout, TimeUnit.SECONDS)
                .build();
    }

    public <T> Response executeMultiPartRequest(String url, MultipartFile multipartFile) throws IOException, ApplicationException {
        String originalFileName = multipartFile.getOriginalFilename();
        String fileExt = originalFileName.substring(originalFileName.lastIndexOf(".") + 1);
        StringBuilder fileSuffixBuilder = new StringBuilder();
        fileSuffixBuilder.append(".").append(fileExt);
        File tempFile = File.createTempFile(UUID.randomUUID().toString(), fileSuffixBuilder.toString());
        multipartFile.transferTo(tempFile);
        String mediaType = "";
        switch (fileExt) {
            case "csv" :
                mediaType = "text/csv";
                break;
            case "xls":
                mediaType = "application/vnd.ms-excel";
                break;
            case "xlsx":
                mediaType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
                break;
            default:
                throw new ApplicationException("Please provide csv or excel file", HttpStatus.BAD_REQUEST);
        }
        RequestBody requestBody = new MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("file", multipartFile.getOriginalFilename(),
                        RequestBody.create(MediaType.parse(mediaType), tempFile))
                .build();

        Request request = new Request.Builder()
                .url(url)
                .post(requestBody)
                .build();

        Call call = okHttpClient.newCall(request);
        Response response = call.execute();
        tempFile.deleteOnExit();
        return response;
    }

    public <T> T executeMultiPartRequest(String url, Headers headers, MultipartFile multipartFile, @Nullable Map<String, String> queryParam, TypeReference<T> typeOfT) throws ApplicationException, IOException {
        String originalFileName = multipartFile.getOriginalFilename();
        String fileExt = originalFileName.substring(originalFileName.lastIndexOf(".") + 1);
        StringBuilder fileSuffixBuilder = new StringBuilder();
        fileSuffixBuilder.append(".").append(fileExt);
        File tempFile = File.createTempFile(UUID.randomUUID().toString(), fileSuffixBuilder.toString());
        multipartFile.transferTo(tempFile);
        String mediaType = "";
        switch (fileExt) {
            case "jpeg" :
            case "jpg" :
                mediaType = "image/jpeg";
                break;
            case "png" :
                mediaType = "image/png";
                break;
            case "pdf" :
                mediaType = "application/pdf";
                break;
            case "csv" :
                mediaType = "text/csv";
                break;
            case "xls":
                mediaType = "application/vnd.ms-excel";
                break;
            case "xlsx":
                mediaType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
                break;
            default:
                throw new ApplicationException("Please provide image or csv or excel file", HttpStatus.BAD_REQUEST);
        }

        HttpUrl.Builder httpBuilder = HttpUrl.parse(url).newBuilder();

        if (queryParam != null) {
            for (Map.Entry<String, String> entry : queryParam.entrySet()) {
                httpBuilder.addQueryParameter(entry.getKey(), entry.getValue());
            }
        }

        RequestBody body = new MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("file", multipartFile.getOriginalFilename(),
                        RequestBody.create(MediaType.parse(mediaType), tempFile))
                .build();

        Request request = null != headers ? new Request.Builder().headers(headers)
                .url(httpBuilder.build())
                .post(body)
                .build() : new Request.Builder().url(httpBuilder.build())
                .post(body)
                .build();

        T response = httpClient.executeRequest(typeOfT, request, null);
        tempFile.deleteOnExit();
        return response;
    }

    public <T> T executeBulkMultiPartRequest(
            String url,
            Headers headers,
            @Nullable Map<String, String> queryParam,
            Map<String, MultipartFile>  multipartFiles,
            Map<String, String>  multipartKeyValue,
            TypeReference<T> typeOfT) throws ApplicationException, IOException {

        HttpUrl.Builder httpBuilder = HttpUrl.parse(url).newBuilder();

        if (queryParam != null) {
            for (Map.Entry<String, String> entry : queryParam.entrySet()) {
                httpBuilder.addQueryParameter(entry.getKey(), entry.getValue());
            }
        }

        MultipartBody.Builder builder = new MultipartBody.Builder().setType(MultipartBody.FORM);
        for(String multipartFileKey: multipartFiles.keySet()) {
            if (multipartFiles.get(multipartFileKey) == null || multipartFiles.get(multipartFileKey).isEmpty()) {
                continue;
            }
            String originalFileName = multipartFiles.get(multipartFileKey).getOriginalFilename();
            String fileExt = originalFileName.substring(originalFileName.lastIndexOf(".") + 1);
            String fileSuffixBuilder = "." + fileExt;
            File tempFile = File.createTempFile(UUID.randomUUID().toString(), fileSuffixBuilder);
            multipartFiles.get(multipartFileKey).transferTo(tempFile);
            String mediaType = "";
            switch (fileExt) {
                case "jpeg" :
                case "jpg" :
                    mediaType = "image/jpeg";
                    break;
                case "png" :
                    mediaType = "image/png";
                    break;
                case "pdf" :
                    mediaType = "application/pdf";
                    break;
                case "csv" :
                    mediaType = "text/csv";
                    break;
                case "xls":
                    mediaType = "application/vnd.ms-excel";
                    break;
                case "xlsx":
                    mediaType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
                    break;
                default:
                    throw new ApplicationException("Please provide image or csv or excel file", HttpStatus.BAD_REQUEST);
            }

            builder.addFormDataPart(
                    multipartFileKey,
                    multipartFiles.get(multipartFileKey).getOriginalFilename(),
                    RequestBody.create(MediaType.parse(mediaType), tempFile));
            tempFile.deleteOnExit();
        }

        for (String k : multipartKeyValue.keySet()) {
            if (multipartKeyValue.get(k) == null) {
                continue;
            }
            builder.addFormDataPart(k, multipartKeyValue.get(k));
        }
        RequestBody body = builder.build();

        Request request = null != headers ? new Request.Builder().headers(headers)
                .url(httpBuilder.build())
                .post(body)
                .build() : new Request.Builder().url(httpBuilder.build())
                .post(body)
                .build();

        return httpClient.executeRequest(typeOfT, request, null);
    }

    public <T> T executePost(String url, Headers headers, TypeReference<T> typeOfT) throws ApplicationException {

        Request request = null != headers ? new Request.Builder().headers(headers).url(url).post(null).build() :
                new Request.Builder().url(url).post(null).build();
        return httpClient.executeRequest(typeOfT, request, null);
    }

    public <T> T executePost(String url, Headers headers, Object payload, TypeReference<T> typeOfT) throws ApplicationException {
        RequestBody body = createJsonRequestBody(payload);

        Request request = null != headers ? new Request.Builder().headers(headers).url(url).post(body).build() :
                new Request.Builder().url(url).post(body).build();
        return httpClient.executeRequest(typeOfT, request, null);
    }
    public <T> T executePost(String url, Object payload, TypeReference<T> typeOfT) throws ApplicationException {
        return executePost(url, null, payload, typeOfT);
    }

    public <T> T executePut(String url, Headers headers, Object payload, TypeReference<T> typeOfT) throws ApplicationException {
        RequestBody body = createJsonRequestBody(payload);

        Request request = null != headers ? new Request.Builder().headers(headers).url(url).put(body).build() :
                new Request.Builder().url(url).put(body).build();
        return httpClient.executeRequest(typeOfT, request, null);
    }

    public <T> T executePut(String url, Object payload, TypeReference<T> typeOfT) throws ApplicationException {
        RequestBody body = createJsonRequestBody(payload);
        Request request = new Request.Builder()
                .url(url)
                .put(body)
                .build();
        return httpClient.executeRequest(typeOfT, request, null);
    }

    public <T> T executePutWithParamsAndEmptyBody(String url, Map<String, String> params, TypeReference<T> typeOfT) throws ApplicationException {

        RequestBody emptyReqBody = RequestBody.create(null, new byte[0]);
        HttpUrl.Builder httpBuilder = HttpUrl.parse(url).newBuilder();

        if (params != null) {
            for (Map.Entry<String, String> entry : params.entrySet()) {
                httpBuilder.addQueryParameter(entry.getKey(), entry.getValue());
            }
        }

        Request request = new Request.Builder()
                .url(httpBuilder.build())
                .put(emptyReqBody)
                .build();
        return httpClient.executeRequest(typeOfT, request, null);
    }

    public <T> T executeDelete(String url, Object payload, TypeReference<T> typeOfT) throws ApplicationException {
        RequestBody body = createJsonRequestBody(payload);
        Request request = new Request.Builder()
                .url(url)
                .delete(body)
                .build();
        return httpClient.executeRequest(typeOfT, request, null);
    }

    public <T> T executeGet(String url, Headers headers, @Nullable Map<String, String> queryParam, TypeReference<T> typeOfT, HttpResponseProcessor httpResponseProcessor) throws ApplicationException {
        HttpUrl.Builder httpBuilder = HttpUrl.parse(url).newBuilder();

        if (queryParam != null) {
            for (Map.Entry<String, String> entry : queryParam.entrySet()) {
                httpBuilder.addQueryParameter(entry.getKey(), entry.getValue());
            }
        }

        Request request = null != headers ? new Request.Builder().headers(headers).url(httpBuilder.build()).get().build() :
                new Request.Builder().url(httpBuilder.build()).get().build();
        return httpClient.executeRequest(typeOfT, request, httpResponseProcessor);
    }

    public <T> T executeGet(String url, Headers headers, @Nullable Map<String, String> queryParam, TypeReference<T> typeOfT) throws ApplicationException {
        return executeGet(url, headers, queryParam, typeOfT, null);
    }

    public <T> T executeGet(String url, @Nullable Map<String, String> queryParam, TypeReference<T> typeOfT) throws ApplicationException {
        return executeGet(url, null, queryParam, typeOfT, null);
    }

    public <T> T executeDelete(String url, TypeReference<T> typeOfT) throws ApplicationException {
        HttpUrl.Builder httpBuilder = HttpUrl.parse(url).newBuilder();
        Request request = new Request.Builder().url(httpBuilder.build()).delete().build();
        return httpClient.executeRequest(typeOfT,request, null);
    }

    public <T> T executeDelete(String url, @Nullable Map<String, String> queryParam, TypeReference<T> typeOfT) throws ApplicationException {
        HttpUrl.Builder httpBuilder = HttpUrl.parse(url).newBuilder();

        if (queryParam != null) {
            for (Map.Entry<String, String> entry : queryParam.entrySet()) {
                httpBuilder.addQueryParameter(entry.getKey(), entry.getValue());
            }
        }

        Request request = new Request.Builder().url(httpBuilder.build()).delete().build();
        return httpClient.executeRequest(typeOfT,request, null);
    }

    private RequestBody createJsonRequestBody(Object payload) throws ApplicationException {
        try {
            return RequestBody.create(JSON, objectMapper.writeValueAsString(payload));
        } catch (JsonProcessingException e) {
            throw new ApplicationException(HttpStatus.INTERNAL_SERVER_ERROR, null);
        }
    }

}
