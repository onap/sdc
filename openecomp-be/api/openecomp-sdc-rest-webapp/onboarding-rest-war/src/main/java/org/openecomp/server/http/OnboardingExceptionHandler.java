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

import com.fasterxml.jackson.databind.JsonMappingException;
import jakarta.ws.rs.core.Response;
import org.openecomp.sdc.action.errors.ActionException;
import org.openecomp.sdc.action.errors.ActionExceptionMapper;
import org.openecomp.sdc.common.errors.DefaultExceptionMapper;
import org.openecomp.sdc.common.errors.ErrorCodeAndMessage;
import org.openecomp.sdc.common.errors.SdcRuntimeException;
import org.openecomp.sdc.common.errors.ValidationErrorBuilder;
import org.openecomp.sdcrests.errors.ZusammenExceptionMapper;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

@ControllerAdvice
public class OnboardingExceptionHandler {

    private final ActionExceptionMapper actionMapper = new ActionExceptionMapper();
    private final DefaultExceptionMapper defaultMapper = new DefaultExceptionMapper();
    private final ZusammenExceptionMapper zusammenMapper = new ZusammenExceptionMapper();

    @ExceptionHandler(ActionException.class)
    public ResponseEntity<?> handleActionException(ActionException exception) {
        return OnboardingResponseHandler.toResponseEntity(actionMapper.toResponse(exception));
    }

    @ExceptionHandler(SdcRuntimeException.class)
    public ResponseEntity<?> handleZusammenException(SdcRuntimeException exception) {
        return OnboardingResponseHandler.toResponseEntity(zusammenMapper.toResponse(exception));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> handleApplicationException(Exception exception) {
        return OnboardingResponseHandler.toResponseEntity(defaultMapper.toResponse(exception));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<?> handleUnreadableRequestBody(HttpMessageNotReadableException exception) {
        if (exception.getCause() instanceof JsonMappingException) {
            return handleApplicationException((JsonMappingException) exception.getCause());
        }
        return handleApplicationException(exception);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<?> handleInvalidRequestBody(MethodArgumentNotValidException exception) {
        ObjectError violation = exception.getBindingResult().getAllErrors().get(0);
        String field = null;
        if (violation instanceof FieldError) {
            String path = ((FieldError) violation).getField();
            field = path.substring(path.lastIndexOf('.') + 1);
        }
        return ResponseEntity.status(HttpStatus.EXPECTATION_FAILED)
            .contentType(MediaType.APPLICATION_JSON)
            .body(new ErrorCodeAndMessage(Response.Status.EXPECTATION_FAILED,
                new ValidationErrorBuilder(violation.getDefaultMessage(), field).build()));
    }
}
