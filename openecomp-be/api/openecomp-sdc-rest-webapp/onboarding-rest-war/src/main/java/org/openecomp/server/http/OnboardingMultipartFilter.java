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

import java.io.File;
import java.io.IOException;
import java.io.PushbackInputStream;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.servlet.FilterChain;
import javax.servlet.MultipartConfigElement;
import javax.servlet.ServletContext;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.eclipse.jetty.server.MultiParts;
import org.eclipse.jetty.server.Request;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

public class OnboardingMultipartFilter extends OncePerRequestFilter {

    private static final int BOUNDARY_SEARCH_LIMIT = 2048;
    private static final Pattern OPENING_DELIMITER = Pattern.compile("^--([a-zA-Z0-9'()+_,./:=? -]{1,70})\\r\\n", Pattern.MULTILINE);

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
        throws ServletException, IOException {
        String header = request.getContentType();
        if (header == null || !header.regionMatches(true, 0, MediaType.MULTIPART_FORM_DATA_VALUE, 0,
            MediaType.MULTIPART_FORM_DATA_VALUE.length())) {
            chain.doFilter(request, response);
            return;
        }

        MediaType contentType = MediaType.parseMediaType(header);
        Request jettyRequest = Request.getBaseRequest(request);
        if (jettyRequest == null || !MediaType.MULTIPART_FORM_DATA.isCompatibleWith(contentType)
            || contentType.getParameter("boundary") != null) {
            chain.doFilter(request, response);
            return;
        }

        // Recover the delimiter before parameter validation triggers Jetty's multipart parser.
        PushbackInputStream input = new PushbackInputStream(request.getInputStream(), BOUNDARY_SEARCH_LIMIT);
        String boundary = readBoundary(input);
        MultipartConfigElement config = (MultipartConfigElement) request.getAttribute(Request.MULTIPART_CONFIG_ELEMENT);
        File temporaryDirectory = (File) request.getServletContext().getAttribute(ServletContext.TEMPDIR);
        int maxParts = jettyRequest.getContext().getContextHandler().getMaxFormKeys();
        try (MultiParts parts = new MultiParts.MultiPartsHttpParser(input, contentType + "; boundary=\"" + boundary + "\"",
            config, temporaryDirectory, jettyRequest, maxParts)) {
            request.setAttribute(Request.MULTIPARTS, parts);
            chain.doFilter(request, response);
        }
    }

    private static String readBoundary(PushbackInputStream input) throws IOException {
        byte[] prefix = input.readNBytes(BOUNDARY_SEARCH_LIMIT);
        Matcher delimiter = OPENING_DELIMITER.matcher(new String(prefix, StandardCharsets.US_ASCII));
        if (!delimiter.find() || delimiter.group(1).endsWith(" ")) {
            throw new IOException("Missing initial multipart boundary");
        }
        input.unread(prefix);
        return delimiter.group(1);
    }
}
