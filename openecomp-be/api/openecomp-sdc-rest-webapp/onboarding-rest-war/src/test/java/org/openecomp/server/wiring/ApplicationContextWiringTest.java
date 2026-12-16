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

package org.openecomp.server.wiring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.prometheusmetrics.PrometheusConfig;
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import jakarta.ws.rs.HttpMethod;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.Test;
import org.openecomp.sdcrests.health.rest.services.HealthCheckImpl;
import org.openecomp.sdcrests.metrics.impl.PrometheusMetricControllerImpl;
import org.openecomp.sdcrests.vsp.rest.services.VendorSoftwareProductsImpl;
import org.openecomp.server.configuration.OnboardingApplicationConfig;
import org.openecomp.server.configuration.OnboardingMvcConfiguration;
import org.springframework.beans.factory.annotation.AnnotatedBeanDefinition;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.context.annotation.AnnotatedBeanDefinitionReader;
import org.springframework.mock.web.MockServletContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.util.ClassUtils;
import org.springframework.web.context.support.GenericWebApplicationContext;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

class ApplicationContextWiringTest {

    private static final List<String> RESOURCE_NAMES = List.of(
        "versions",
        "conflicts",
        "vendorLicenseModels",
        "licenseAgreements",
        "featureGroups",
        "entitlementPools",
        "entitlementPoolLimits",
        "licenseKeyGroups",
        "licenseKeyGroupLimits",
        "vendorSoftwareProducts",
        "packageUploadManagerController",
        "networks",
        "components",
        "nics",
        "computes",
        "processes",
        "componentProcesses",
        "validation",
        "externaltesting",
        "actions",
        "applicationConfiguration",
        "componentMonitoringUploads",
        "deploymentFlavors",
        "images",
        "orchestrationTemplateCandidate",
        "vnfPackageRepository",
        "componentDependencies",
        "healthCheck",
        "itemPermissions",
        "notifications",
        "togglz",
        "items",
        "uniqueTypes",
        "prometheusMetricsController");

    @Test
    void applicationConfigDefinesTheSnapshottedBeans() throws Exception {
        WiringSnapshot.assertMatches(BeanDefinitionSnapshot.render(
                BeanDefinitionSnapshot.load(OnboardingApplicationConfig.class, OnboardingMvcConfiguration.class)),
            "onboarding-application-config.txt");
    }

    @Test
    void mvcExposesTheOnboardingResourceRoutes() throws Exception {
        try (GenericWebApplicationContext context = mvcContext()) {
            Set<String> expected = new TreeSet<>();
            RequestMappingHandlerMapping mapping = context.getBean(RequestMappingHandlerMapping.class);
            for (Class<?> type : restResources(context).values()) {
                for (Class<?> resource : ClassUtils.getAllInterfacesForClass(type)) {
                    Path base = resource.getAnnotation(Path.class);
                    if (base != null) {
                        Arrays.stream(resource.getMethods()).forEach(method -> {
                            Path subpath = method.getAnnotation(Path.class);
                            String path = normalizePath(base.value() + "/" + (subpath == null ? "" : subpath.value()));
                            Arrays.stream(method.getAnnotations()).map(it -> it.annotationType().getAnnotation(HttpMethod.class))
                                .filter(it -> it != null).forEach(verb -> expected.add(verb.value() + " " + path));
                        });
                    }
                }
            }
            Set<String> actual = new TreeSet<>();
            mapping.getHandlerMethods().keySet().forEach(info -> info.getPatternValues().forEach(path ->
                info.getMethodsCondition().getMethods().forEach(verb -> actual.add(verb + " " + normalizePath(path)))));

            assertEquals(183, expected.size());
            assertEquals(expected, actual);
        }
    }

    @Test
    void scalarQueryParametersAndHeadersUseTheFirstCompleteValue() throws Exception {
        try (GenericWebApplicationContext context = mvcContext()) {
            VendorSoftwareProductsImpl products = context.getBean("vendorSoftwareProducts", VendorSoftwareProductsImpl.class);
            when(products.listPackages("ACTIVE", "a,b", null, "user")).thenReturn(Response.ok().build());
            MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).build();

            mvc.perform(get("/v1.0/vendor-software-products/packages")
                    .queryParam("Status", "ACTIVE", "ARCHIVED").queryParam("category", "a,b", "c").header("USER_ID", "user", "other"))
                .andExpect(status().isOk());
            verify(products).listPackages("ACTIVE", "a,b", null, "user");
        }
    }

    @Test
    void healthcheckPreservesHeadersJsonSerializationAndEmptySuccessBody() throws Exception {
        try (GenericWebApplicationContext context = mvcContext()) {
            HealthCheckImpl healthCheck = context.getBean("healthCheck", HealthCheckImpl.class);
            when(healthCheck.checkHealth()).thenReturn(Response.ok(new Body()).header("X-Health", "up").build(), Response.ok().build());
            MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).build();

            mvc.perform(get("/onboarding-api/v1.0/healthcheck").contextPath("/onboarding-api"))
                .andExpect(status().isOk()).andExpect(header().string("X-Health", "up"))
                .andExpect(content().string("{\"present\":\"value\"}"));
            mvc.perform(get("/onboarding-api/v1.0/healthcheck/").contextPath("/onboarding-api"))
                .andExpect(status().isOk()).andExpect(content().string("{}"));
        }
    }

    @Test
    void metricsPreserveTheDefaultAndRequestedMediaTypes() throws Exception {
        PrometheusMeterRegistry registry = new PrometheusMeterRegistry(PrometheusConfig.DEFAULT);
        try {
            MockMvc mvc = MockMvcBuilders.standaloneSetup(new PrometheusMetricControllerImpl(registry)).build();
            String url = "/onboarding-api/v1.0/actuator/prometheus";

            mvc.perform(get(url).contextPath("/onboarding-api").accept("*/*"))
                .andExpect(status().isOk()).andExpect(content().contentTypeCompatibleWith("application/octet-stream"));
            mvc.perform(get(url).contextPath("/onboarding-api").accept("text/plain"))
                .andExpect(status().isOk()).andExpect(content().contentTypeCompatibleWith("text/plain"));
            String openMetrics = mvc.perform(get(url).contextPath("/onboarding-api").accept("application/openmetrics-text;version=1.0.0"))
                .andExpect(status().isOk()).andExpect(content().contentTypeCompatibleWith("application/openmetrics-text"))
                .andReturn().getResponse().getContentAsString();
            assertTrue(openMetrics.endsWith("# EOF\n"));
        } finally {
            registry.close();
        }
    }

    @Test
    void unmappedResourcePreservesTheLegacyErrorResponse() throws Exception {
        try (GenericWebApplicationContext context = mvcContext()) {
            MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).build();
            String error = mvc.perform(get("/onboarding-api/missing").contextPath("/onboarding-api"))
                .andExpect(status().isInternalServerError()).andExpect(content().contentTypeCompatibleWith("application/json"))
                .andReturn().getResponse().getContentAsString();

            assertTrue(error.contains("GENERAL_ERROR_REST_ID"));
        }
    }

    private static GenericWebApplicationContext mvcContext() throws Exception {
        GenericWebApplicationContext context = new GenericWebApplicationContext(new MockServletContext());
        new AnnotatedBeanDefinitionReader(context).register(OnboardingMvcConfiguration.class);
        context.registerBean(ObjectMapper.class, new OnboardingApplicationConfig()::jacksonObjectMapper);
        for (Map.Entry<String, Class<?>> entry : restResources(context).entrySet()) {
            context.getBeanFactory().registerSingleton(entry.getKey(), mock(entry.getValue()));
        }
        context.refresh();
        return context;
    }

    private static Map<String, Class<?>> restResources(GenericWebApplicationContext context) throws Exception {
        DefaultListableBeanFactory definitions = BeanDefinitionSnapshot.load(OnboardingApplicationConfig.class);
        Map<String, Class<?>> resources = new LinkedHashMap<>();
        for (String name : RESOURCE_NAMES) {
            AnnotatedBeanDefinition bean = (AnnotatedBeanDefinition) definitions.getBeanDefinition(name);
            String typeName = bean.getFactoryMethodMetadata() == null
                ? bean.getMetadata().getClassName() : bean.getFactoryMethodMetadata().getReturnTypeName();
            resources.put(name, ClassUtils.forName(typeName, context.getClassLoader()));
        }
        return resources;
    }

    private static String normalizePath(String path) {
        return path.replaceAll("/+", "/").replaceAll("/$", "");
    }

    public static class Body {

        public String present = "value";
        public String absent;
    }
}
