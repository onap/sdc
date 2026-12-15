/*
 * Copyright © 2016-2017 European Support Limited
 *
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
 */
package org.openecomp.core.nosqldb.impl.cassandra;

import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.CqlSessionBuilder;
import com.datastax.oss.driver.api.core.DefaultConsistencyLevel;
import com.datastax.oss.driver.api.core.config.DefaultDriverOption;
import com.datastax.oss.driver.api.core.config.DriverConfigLoader;
import com.datastax.oss.driver.api.core.config.ProgrammaticDriverConfigLoaderBuilder;
import com.datastax.oss.driver.api.core.type.codec.MappingCodec;
import com.datastax.oss.driver.api.core.type.codec.TypeCodecs;
import com.datastax.oss.driver.api.core.type.reflect.GenericType;
import java.net.InetSocketAddress;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import org.openecomp.core.nosqldb.util.CassandraUtils;
import org.openecomp.sdc.common.errors.SdcConfigurationException;
import org.openecomp.sdc.common.session.SessionContextProviderFactory;

public class CassandraSessionFactory {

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

    private CassandraSessionFactory() {
    }

    public static CqlSession getSession() {
        return ReferenceHolder.CASSANDRA;
    }

    public static CqlSession newCassandraSession() {
        String[] addresses = CassandraUtils.getAddresses();
        int port = CassandraUtils.getCassandraPort();
        String localDataCenter = CassandraUtils.getLocalDataCenter();
        CqlSessionBuilder builder = CqlSession.builder().addTypeCodecs(DATE_CODEC);
        if (localDataCenter != null && !localDataCenter.isBlank()) {
            builder.withLocalDatacenter(localDataCenter);
        } else if (addresses.length > 0 || port != 9042) {
            throw new SdcConfigurationException("Missing Cassandra localDataCenter");
        }
        for (String address : addresses) {
            builder.addContactPoint(new InetSocketAddress(address.trim(), port));
        }
        if (addresses.length == 0 && port != 9042) {
            builder.addContactPoint(new InetSocketAddress("127.0.0.1", port));
        }

        ProgrammaticDriverConfigLoaderBuilder config = DriverConfigLoader.programmaticBuilder()
            .withDuration(DefaultDriverOption.CONNECTION_CONNECT_TIMEOUT, Duration.ofSeconds(5))
            .withDuration(DefaultDriverOption.REQUEST_TIMEOUT, Duration.ofSeconds(12))
            .withDuration(DefaultDriverOption.RECONNECTION_MAX_DELAY, Duration.ofMinutes(10))
            .withString(DefaultDriverOption.REQUEST_CONSISTENCY, addresses.length > 1
                ? DefaultConsistencyLevel.valueOf(CassandraUtils.getConsistencyLevel()).name()
                : DefaultConsistencyLevel.LOCAL_ONE.name());
        Long reconnectTimeout = CassandraUtils.getReconnectTimeout();
        if (reconnectTimeout != null) {
            config.withString(DefaultDriverOption.RECONNECTION_POLICY_CLASS, "ConstantReconnectionPolicy")
                .withDuration(DefaultDriverOption.RECONNECTION_BASE_DELAY, Duration.ofMillis(reconnectTimeout));
        }
        if (CassandraUtils.isSsl()) {
            configureTls(config);
        }
        if (CassandraUtils.isAuthenticate()) {
            builder.withAuthCredentials(CassandraUtils.getUser(), CassandraUtils.getPassword());
        }
        String keyspace = SessionContextProviderFactory.getInstance().createInterface().get().getTenant();
        return builder.withConfigLoader(config.build()).withKeyspace(keyspace).build();
    }

    private static void configureTls(ProgrammaticDriverConfigLoaderBuilder config) {
        String path = CassandraUtils.getTruststore();
        String password = CassandraUtils.getTruststorePassword();
        if (path == null || path.isBlank()) {
            throw new SdcConfigurationException("Missing configuration for Cassandra trustStorePath");
        }
        if (password == null) {
            throw new SdcConfigurationException("Missing configuration for Cassandra trustStorePassword");
        }
        config.withString(DefaultDriverOption.SSL_ENGINE_FACTORY_CLASS, "DefaultSslEngineFactory")
            .withString(DefaultDriverOption.SSL_TRUSTSTORE_PATH, path)
            .withString(DefaultDriverOption.SSL_TRUSTSTORE_PASSWORD, password)
            .withStringList(DefaultDriverOption.SSL_CIPHER_SUITES, List.of("TLS_RSA_WITH_AES_128_CBC_SHA"));
    }

    private static class ReferenceHolder {

        private static final CqlSession CASSANDRA = newCassandraSession();

        static {
            Runtime.getRuntime().addShutdownHook(new Thread(CASSANDRA::close, "onboarding-cassandra-shutdown"));
        }
    }
}
