package io.axual.ksml.runner.backend;

/*-
 * ========================LICENSE_START=================================
 * KSML
 * %%
 * Copyright (C) 2021 - 2026 Axual B.V.
 * %%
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
 * =========================LICENSE_END==================================
 */

import io.stoatflow.core.StoatFlow;
import io.axual.ksml.data.notation.binary.BinaryNotation;
import io.axual.ksml.data.notation.json.JsonNotation;
import io.axual.ksml.definition.parser.TopologyDefinitionParser;
import io.axual.ksml.execution.ExecutionContext;
import io.axual.ksml.generator.TopologyDefinition;
import io.axual.ksml.generator.YAMLObjectMapper;
import io.axual.ksml.metric.KsmlMetricsReporter;
import io.axual.ksml.metric.KsmlTagEnricher;
import io.axual.ksml.metric.MetricTag;
import io.axual.ksml.metric.ProcessorNodeLabels.Labels;
import io.axual.ksml.parser.ParseNode;
import io.axual.ksml.type.UserType;
import org.apache.kafka.common.MetricName;
import io.stoatflow.core.config.StreamsConfig;
import org.graalvm.home.Version;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.JsonNode;

import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/**
 * The runner gives the namespace and pipeline of the nodes of the topology that it built to the metrics: through
 * {@code processorNodeLabels()} to the Prometheus export, and to the {@link KsmlTagEnricher} of the e2e latency
 * metrics. {@code ProcessorNodeLabelsTest} tests the labels themselves.
 */
@EnabledIf(value = "isRunningOnGraalVM", disabledReason = "This test needs GraalVM to work")
class KafkaStreamsRunnerMetricLabelsTest {
    private static final String DEFINITION = """
            streams:
              orders:
                topic: orders
                keyType: string
                valueType: string
              invoices:
                topic: invoices
                keyType: string
                valueType: string
            pipelines:
              audit:
                from: orders
                via:
                  - name: log-order
                    type: peek
                    forEach:
                      code: log.info("order {}", key)
                to: invoices
            """;

    @TempDir
    Path stateDirectory;

    static boolean isRunningOnGraalVM() {
        return Version.getCurrent().isRelease();
    }

    @BeforeAll
    static void registerNotations() {
        final var jsonNotation = new JsonNotation();
        ExecutionContext.INSTANCE.notationLibrary().register(JsonNotation.NOTATION_NAME, jsonNotation);
        ExecutionContext.INSTANCE.notationLibrary().register(UserType.DEFAULT_NOTATION, new BinaryNotation(jsonNotation::serde));
    }

    @Test
    @DisplayName("the client id is client.id when it is set, and null otherwise")
    void clientId() {
        assertThat(KafkaStreamsRunner.clientId(Map.of(StreamsConfig.APPLICATION_ID_CONFIG, "orders-app"))).isNull();
        assertThat(KafkaStreamsRunner.clientId(Map.of(StreamsConfig.APPLICATION_ID_CONFIG, "orders-app", "client.id", ""))).isNull();
        assertThat(KafkaStreamsRunner.clientId(Map.of(StreamsConfig.APPLICATION_ID_CONFIG, "orders-app", "client.id", "orders-pod-1")))
                .isEqualTo("orders-pod-1");
    }
}
