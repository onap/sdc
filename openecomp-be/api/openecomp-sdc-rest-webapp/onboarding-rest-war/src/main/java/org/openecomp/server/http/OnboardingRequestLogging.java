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

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.ws.rs.core.Response;
import org.onap.logging.ref.slf4j.ONAPLogConstants.ResponseStatus;
import org.openecomp.sdc.logging.servlet.AuditTracker;
import org.openecomp.sdc.logging.servlet.CombinedTracker;
import org.openecomp.sdc.logging.servlet.ContextTracker;
import org.openecomp.sdc.logging.servlet.HttpHeader;
import org.openecomp.sdc.logging.servlet.RequestProcessingResult;
import org.openecomp.sdc.logging.servlet.Tracker;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

public class OnboardingRequestLogging implements HandlerInterceptor {

    private static final String TRACKER_ATTRIBUTE = OnboardingRequestLogging.class.getName();
    private static final HttpHeader REQUEST_ID = new HttpHeader("X-ONAP-RequestID", "X-RequestID", "X-TransactionId", "X-ECOMP-RequestID");
    private static final HttpHeader PARTNER = new HttpHeader("USER_ID", "X-ONAP-PartnerName", "User-Agent");

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (handler instanceof HandlerMethod) {
            Class<?> resource = ((HandlerMethod) handler).getMethod().getDeclaringClass();
            Tracker tracker = new CombinedTracker(new ContextTracker(PARTNER, REQUEST_ID), new AuditTracker(resource));
            request.setAttribute(TRACKER_ATTRIBUTE, tracker);
            tracker.preRequest(request);
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception exception) {
        Tracker tracker = (Tracker) request.getAttribute(TRACKER_ATTRIBUTE);
        if (tracker != null) {
            tracker.postRequest(new ServletStatus(response.getStatus()));
            request.removeAttribute(TRACKER_ATTRIBUTE);
        }
    }

    private static final class ServletStatus implements RequestProcessingResult {

        private final int status;

        private ServletStatus(int status) {
            this.status = status;
        }

        @Override
        public int getStatus() {
            return status;
        }

        @Override
        public ResponseStatus getStatusCode() {
            return status >= 200 && status < 400 ? ResponseStatus.COMPLETE : ResponseStatus.ERROR;
        }

        @Override
        public String getStatusPhrase() {
            Response.Status knownStatus = Response.Status.fromStatusCode(status);
            return knownStatus == null ? "" : knownStatus.getReasonPhrase();
        }
    }
}
