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

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.PushbackInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.servlet.FilterChain;
import javax.servlet.MultipartConfigElement;
import javax.servlet.ServletContext;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletRequestWrapper;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.Part;
import javax.ws.rs.core.Response;
import org.apache.james.mime4j.codec.Base64InputStream;
import org.apache.james.mime4j.codec.DecodeMonitor;
import org.apache.james.mime4j.codec.QuotedPrintableInputStream;
import org.eclipse.jetty.server.MultiParts;
import org.eclipse.jetty.server.Request;
import org.openecomp.sdc.common.errors.DefaultExceptionMapper;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

public class OnboardingMultipartFilter extends OncePerRequestFilter {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final MultipartConfigElement PART_CONFIG = new MultipartConfigElement("", -1, -1, 100 * 1024);
    // A multipart message can contain a root part and up to 50 attachments.
    private static final int MAX_PARTS = 51;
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
        if (jettyRequest == null || !MediaType.MULTIPART_FORM_DATA.isCompatibleWith(contentType)) {
            chain.doFilter(request, response);
            return;
        }

        InputStream input = request.getInputStream();
        if (contentType.getParameter("boundary") == null) {
            PushbackInputStream replay = new PushbackInputStream(input, BOUNDARY_SEARCH_LIMIT);
            try {
                header += "; boundary=\"" + readBoundary(replay) + "\"";
            } catch (IOException exception) {
                try (Response error = new DefaultExceptionMapper().toResponse(exception)) {
                    response.setStatus(error.getStatus());
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    JSON.writeValue(response.getOutputStream(), error.getEntity());
                }
                return;
            }
            input = replay;
        }
        File temporaryDirectory = (File) request.getServletContext().getAttribute(ServletContext.TEMPDIR);
        int maxFormKeys = jettyRequest.getContext().getContextHandler().getMaxFormKeys();
        int maxParts = maxFormKeys < 0 ? MAX_PARTS : Math.min(maxFormKeys, MAX_PARTS);
        try (MultiParts parts = new MultiParts.MultiPartsHttpParser(input, header, PART_CONFIG, temporaryDirectory, jettyRequest, maxParts)) {
            // Expose uploads through the Part API so parameter validation only sees the query string.
            chain.doFilter(new HttpServletRequestWrapper(request) {
                private List<Part> adaptedParts;

                @Override
                public Collection<Part> getParts() throws IOException {
                    if (adaptedParts == null) {
                        adaptedParts = adaptParts(parts.getParts());
                    }
                    return adaptedParts;
                }

                @Override
                public Part getPart(String name) throws IOException {
                    return getParts().stream().filter(part -> name.equals(part.getName())).findFirst().orElse(null);
                }
            }, response);
        }
    }

    private static List<Part> adaptParts(Collection<Part> parts) {
        List<Part> adapted = new ArrayList<>(parts.size());
        for (Part part : parts) {
            adapted.add(new DecodedPart(part, part.getName()));
            String contentId = part.getHeader("Content-ID");
            if (contentId != null) {
                contentId = contentId.strip();
                if (contentId.startsWith("<") && contentId.endsWith(">")) {
                    contentId = contentId.substring(1, contentId.length() - 1);
                }
                if (!contentId.isEmpty() && !contentId.equals(part.getName())) {
                    adapted.add(new DecodedPart(part, contentId));
                }
            }
        }
        return List.copyOf(adapted);
    }

    private static final class DecodedPart implements Part {

        private final Part delegate;
        private final String name;

        private DecodedPart(Part delegate, String name) {
            this.delegate = delegate;
            this.name = name;
        }

        @Override
        public InputStream getInputStream() throws IOException {
            InputStream input = delegate.getInputStream();
            String encoding = delegate.getHeader("Content-Transfer-Encoding");
            if ("base64".equalsIgnoreCase(encoding)) {
                return new Base64InputStream(input, DecodeMonitor.STRICT);
            }
            if ("quoted-printable".equalsIgnoreCase(encoding)) {
                return new QuotedPrintableInputStream(input, DecodeMonitor.STRICT);
            }
            return input;
        }

        @Override
        public String getContentType() {
            return delegate.getContentType();
        }

        @Override
        public String getName() {
            return name;
        }

        @Override
        public String getSubmittedFileName() {
            return delegate.getSubmittedFileName();
        }

        @Override
        public long getSize() {
            return delegate.getSize();
        }

        @Override
        public void write(String fileName) throws IOException {
            delegate.write(fileName);
        }

        @Override
        public void delete() throws IOException {
            if (name.equals(delegate.getName())) {
                delegate.delete();
            }
        }

        @Override
        public String getHeader(String headerName) {
            return delegate.getHeader(headerName);
        }

        @Override
        public Collection<String> getHeaders(String headerName) {
            return delegate.getHeaders(headerName);
        }

        @Override
        public Collection<String> getHeaderNames() {
            return delegate.getHeaderNames();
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
