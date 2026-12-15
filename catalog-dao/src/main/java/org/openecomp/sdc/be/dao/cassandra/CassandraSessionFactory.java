/*-
 * ============LICENSE_START=======================================================
 * SDC
 * ================================================================================
 * Copyright (C) 2017 AT&T Intellectual Property. All rights reserved.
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
package org.openecomp.sdc.be.dao.cassandra;

import static com.datastax.oss.driver.api.core.config.DefaultDriverOption.CONNECTION_CONNECT_TIMEOUT;
import static com.datastax.oss.driver.api.core.config.DefaultDriverOption.CONNECTION_INIT_QUERY_TIMEOUT;
import static com.datastax.oss.driver.api.core.config.DefaultDriverOption.CONNECTION_SET_KEYSPACE_TIMEOUT;
import static com.datastax.oss.driver.api.core.config.DefaultDriverOption.CONTROL_CONNECTION_AGREEMENT_TIMEOUT;
import static com.datastax.oss.driver.api.core.config.DefaultDriverOption.RECONNECTION_BASE_DELAY;
import static com.datastax.oss.driver.api.core.config.DefaultDriverOption.RECONNECTION_POLICY_CLASS;
import static com.datastax.oss.driver.api.core.config.DefaultDriverOption.REQUEST_CONSISTENCY;
import static com.datastax.oss.driver.api.core.config.DefaultDriverOption.REQUEST_TIMEOUT;
import static com.datastax.oss.driver.api.core.config.DefaultDriverOption.SSL_ENGINE_FACTORY_CLASS;
import static com.datastax.oss.driver.api.core.config.DefaultDriverOption.SSL_HOSTNAME_VALIDATION;
import static com.datastax.oss.driver.api.core.config.DefaultDriverOption.SSL_TRUSTSTORE_PASSWORD;
import static com.datastax.oss.driver.api.core.config.DefaultDriverOption.SSL_TRUSTSTORE_PATH;

import com.datastax.oss.driver.api.core.CqlIdentifier;
import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.CqlSessionBuilder;
import com.datastax.oss.driver.api.core.config.DriverConfigLoader;
import com.datastax.oss.driver.api.core.config.ProgrammaticDriverConfigLoaderBuilder;
import com.datastax.oss.driver.api.core.type.codec.MappingCodec;
import com.datastax.oss.driver.api.core.type.codec.TypeCodecs;
import com.datastax.oss.driver.api.core.type.reflect.GenericType;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.UnknownHostException;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import org.openecomp.sdc.be.config.Configuration.CassandrConfig;
import org.openecomp.sdc.be.config.ConfigurationManager;

public final class CassandraSessionFactory {

    private static final int DEFAULT_CONNECT_TIMEOUT_MILLIS = 5_000;
    private static final int DEFAULT_READ_TIMEOUT_MILLIS = 12_000;
    private static final MappingCodec<Instant, Date> DATE_CODEC =
        new MappingCodec<>(TypeCodecs.TIMESTAMP, GenericType.of(Date.class)) {
            @Override
            protected Date innerToOuter(Instant value) {
                return value == null ? null : Date.from(value);
            }

            @Override
            protected Instant outerToInner(Date value) {
                return value == null ? null : Instant.ofEpochMilli(value.getTime());
            }
        };

    private final CassandrConfig configuration;

    public CassandraSessionFactory(CassandrConfig configuration) {
        this.configuration = Objects.requireNonNull(configuration, "Missing Cassandra configuration");
        validateConfiguration(configuration);
    }

    public static CassandraSessionFactory fromConfiguration() {
        return new CassandraSessionFactory(ConfigurationManager.getConfigurationManager().getConfiguration().getCassandraConfig());
    }

    public CqlSession createSession() {
        return validateDatacenter(builder().build());
    }

    public CqlSession createSession(CqlIdentifier keyspace) {
        return validateDatacenter(builder().withKeyspace(keyspace).build());
    }

    public CompletionStage<CqlSession> createSessionAsync() {
        return builder().buildAsync().thenCompose(session -> {
            if (matchesDatacenter(session)) {
                return CompletableFuture.completedFuture(session);
            }
            return session.closeAsync().thenCompose(ignored -> CompletableFuture.failedFuture(datacenterMismatch()));
        });
    }

    private CqlSession validateDatacenter(CqlSession session) {
        if (!matchesDatacenter(session)) {
            session.close();
            throw datacenterMismatch();
        }
        return session;
    }

    private boolean matchesDatacenter(CqlSession session) {
        return session.getMetadata().getNodes().values().stream()
            .anyMatch(node -> configuration.getLocalDataCenter().equals(node.getDatacenter()));
    }

    private IllegalStateException datacenterMismatch() {
        return new IllegalStateException("Cassandra reports no nodes in configured localDataCenter " + configuration.getLocalDataCenter());
    }

    private CqlSessionBuilder builder() {
        var config = configuration;
        var classLoader = CassandraSessionFactory.class.getClassLoader();
        var readTimeout = Duration.ofMillis(Objects.requireNonNullElse(config.getSocketReadTimeout(), DEFAULT_READ_TIMEOUT_MILLIS));
        var options = DriverConfigLoader.programmaticBuilder(classLoader)
            .withDuration(CONNECTION_CONNECT_TIMEOUT,
                Duration.ofMillis(Objects.requireNonNullElse(config.getSocketConnectTimeout(), DEFAULT_CONNECT_TIMEOUT_MILLIS)))
            .withDuration(REQUEST_TIMEOUT, readTimeout)
            .withDuration(CONTROL_CONNECTION_AGREEMENT_TIMEOUT, Duration.ofSeconds(config.getMaxWaitSeconds()))
            .withString(REQUEST_CONSISTENCY, "LOCAL_ONE");
        // Zero disables the request timer but makes connection initialization time out immediately.
        if (!readTimeout.isZero()) {
            options.withDuration(CONNECTION_INIT_QUERY_TIMEOUT, readTimeout)
                .withDuration(CONNECTION_SET_KEYSPACE_TIMEOUT, readTimeout);
        }
        if (config.getReconnectTimeout() != null) {
            options.withString(RECONNECTION_POLICY_CLASS, "ConstantReconnectionPolicy")
                .withDuration(RECONNECTION_BASE_DELAY, Duration.ofMillis(config.getReconnectTimeout()));
        }
        configureTls(options, config);
        var builder = CqlSession.builder()
            .withClassLoader(classLoader)
            .withConfigLoader(options.build())
            .withLocalDatacenter(config.getLocalDataCenter())
            .addTypeCodecs(DATE_CODEC);
        for (String host : config.getCassandraHosts()) {
            try {
                for (InetAddress address : InetAddress.getAllByName(host)) {
                    builder.addContactPoint(new InetSocketAddress(address, config.getCassandraPort()));
                }
            } catch (UnknownHostException e) {
                throw new IllegalArgumentException("Could not resolve Cassandra contact point " + host, e);
            }
        }
        if (config.isAuthenticate()) {
            builder.withAuthCredentials(config.getUsername(), config.getPassword());
        }
        return builder;
    }

    private static void validateConfiguration(CassandrConfig config) {
        List<String> hosts = config.getCassandraHosts();
        if (hosts == null || hosts.isEmpty() || hosts.stream().anyMatch(CassandraSessionFactory::isBlank)) {
            throw new IllegalArgumentException("cassandraHosts must contain at least one contact point");
        }
        int port = config.getCassandraPort();
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("cassandraPort is outside the valid port range");
        }
        if (isBlank(config.getLocalDataCenter())) {
            throw new IllegalArgumentException("localDataCenter is required for the configured Cassandra contact points");
        }
        if (config.isAuthenticate() && (isBlank(config.getUsername()) || config.getPassword() == null)) {
            throw new IllegalArgumentException("Cassandra authentication requires username and password");
        }
        if (config.isSsl() && (isBlank(config.getTruststorePath()) || config.getTruststorePassword() == null)) {
            throw new IllegalArgumentException("Cassandra TLS requires truststorePath and truststorePassword");
        }
    }

    private static void configureTls(ProgrammaticDriverConfigLoaderBuilder options, CassandrConfig config) {
        if (config.isSsl()) {
            options.withString(SSL_ENGINE_FACTORY_CLASS, "DefaultSslEngineFactory")
                .withString(SSL_TRUSTSTORE_PATH, config.getTruststorePath())
                .withString(SSL_TRUSTSTORE_PASSWORD, config.getTruststorePassword())
                .withBoolean(SSL_HOSTNAME_VALIDATION, config.isSslHostnameValidation());
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
