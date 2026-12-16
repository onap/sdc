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
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import jakarta.ws.rs.core.Response;
import java.io.IOException;
import java.io.InputStream;
import java.io.PushbackInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletionException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.james.mime4j.codec.Base64InputStream;
import org.apache.james.mime4j.codec.DecodeMonitor;
import org.apache.james.mime4j.codec.QuotedPrintableInputStream;
import org.eclipse.jetty.ee10.servlet.ServletContextRequest;
import org.eclipse.jetty.ee10.servlet.ServletMultiPartFormData;
import org.eclipse.jetty.http.MultiPartConfig;
import org.eclipse.jetty.http.MultiPartFormData;
import org.eclipse.jetty.io.content.InputStreamContentSource;
import org.eclipse.jetty.util.Attributes;
import org.openecomp.sdc.common.errors.DefaultExceptionMapper;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

public class OnboardingMultipartFilter extends OncePerRequestFilter {

    private static final ObjectMapper JSON = new ObjectMapper();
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
        if (!MediaType.MULTIPART_FORM_DATA.isCompatibleWith(contentType)) {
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
        ServletContextRequest jettyRequest = ServletContextRequest.getServletContextRequest(request);
        Path temporaryDirectory = jettyRequest.getContext().getTempDirectory().toPath();
        int maxFormKeys = jettyRequest.getServletContextHandler().getMaxFormKeys();
        int maxParts = maxFormKeys < 0 ? MAX_PARTS : Math.min(maxFormKeys, MAX_PARTS);
        MultiPartConfig config = new MultiPartConfig.Builder().location(temporaryDirectory)
            .maxParts(maxParts).maxSize(-1).maxPartSize(-1).maxMemoryPartSize(100 * 1024).build();
        // Expose uploads through the Part API so parameter validation only sees the query string.
        try (MultipartRequest multipart = new MultipartRequest(request, input, header, config)) {
            chain.doFilter(multipart, response);
        }
    }

    private static final class MultipartRequest extends HttpServletRequestWrapper implements AutoCloseable {

        private final InputStream input;
        private final String contentType;
        private final MultiPartConfig config;
        private final Attributes attributes = new Attributes.Mapped();
        private MultiPartFormData.Parts parsedParts;
        private List<Part> adaptedParts;

        private MultipartRequest(HttpServletRequest request, InputStream input, String contentType, MultiPartConfig config) {
            super(request);
            this.input = input;
            this.contentType = contentType;
            this.config = config;
        }

        @Override
        public Collection<Part> getParts() throws IOException {
            if (adaptedParts == null) {
                try {
                    parsedParts = MultiPartFormData.getParts(new InputStreamContentSource(input), attributes, contentType, config);
                } catch (CompletionException exception) {
                    throw new IOException("Unable to parse multipart upload", exception.getCause());
                }
                adaptedParts = adaptParts(new ServletMultiPartFormData.Parts(config.getLocation(), parsedParts).getParts());
            }
            return adaptedParts;
        }

        @Override
        public Part getPart(String name) throws IOException {
            return getParts().stream().filter(part -> name.equals(part.getName())).findFirst().orElse(null);
        }

        @Override
        public void close() {
            if (parsedParts != null) {
                parsedParts.close();
            }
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
