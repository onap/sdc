/*-
 * ============LICENSE_START=======================================================
 * SDC
 * ================================================================================
 * Copyright (C) 2026 Deutsche Telekom AG. All rights reserved.
 * ================================================================================
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 * ============LICENSE_END=========================================================
 */

package org.openecomp.server.http;

import java.io.InputStream;
import java.util.List;
import java.util.Map;
import jakarta.ws.rs.core.Response;
import org.springframework.core.MethodParameter;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.web.accept.ContentNegotiationManager;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.servlet.mvc.method.annotation.HttpEntityMethodProcessor;

/**
 * Adapts the response returned by the onboarding services for Spring MVC message conversion.
 */
public class OnboardingResponseHandler extends HttpEntityMethodProcessor {

    private static final MethodParameter RESPONSE_ENTITY_TYPE;

    static {
        try {
            RESPONSE_ENTITY_TYPE = new MethodParameter(OnboardingResponseHandler.class.getDeclaredMethod("toResponseEntity", Response.class), -1);
        } catch (NoSuchMethodException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    public OnboardingResponseHandler(List<HttpMessageConverter<?>> converters, ContentNegotiationManager negotiationManager) {
        super(converters, negotiationManager);
    }

    @Override
    public boolean supportsReturnType(MethodParameter returnType) {
        return Response.class.isAssignableFrom(returnType.getParameterType());
    }

    @Override
    public void handleReturnValue(Object value, MethodParameter returnType, ModelAndViewContainer container, NativeWebRequest request)
        throws Exception {
        super.handleReturnValue(toResponseEntity((Response) value), RESPONSE_ENTITY_TYPE, container, request);
    }

    static ResponseEntity<Object> toResponseEntity(Response response) {
        HttpHeaders headers = new HttpHeaders();
        headers.putAll(response.getStringHeaders());
        Object body = response.getEntity();
        if (body instanceof InputStream) {
            body = new InputStreamResource((InputStream) body);
        } else if (body == null && response.getStatus() == 200) {
            body = Map.of();
        }
        return ResponseEntity.status(response.getStatus()).headers(headers).body(body);
    }
}
