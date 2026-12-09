package com.tapup.user_bff.configuration;

import com.fasterxml.jackson.core.type.TypeReference;
import okhttp3.Response;

import java.io.IOException;

public interface HttpResponseProcessor {
    <T> T process(TypeReference typeOft, Response response) throws IOException;
}
