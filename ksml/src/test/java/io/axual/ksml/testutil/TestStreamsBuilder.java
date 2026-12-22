package io.axual.ksml.testutil;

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

import io.stoatflow.core.config.StreamsConfig;
import io.stoatflow.core.config.TopologyConfig;
import io.stoatflow.core.topology.StreamsBuilder;

import java.util.Properties;

/**
 * Creates the {@link StreamsBuilder} for topologies that KSML generates in tests.
 * <p>
 * With Kafka Streams this also enforced explicit internal resource names, allowing a few generated table stores.
 * StoatFlow's builder is final, so those exceptions can not be filtered and the check is off.
 */
public final class TestStreamsBuilder {
    private TestStreamsBuilder() {
    }

    public static StreamsBuilder create() {
        return create(new Properties());
    }

    /**
     * @param config extra settings that are read when the topology is built
     */
    public static StreamsBuilder create(Properties config) {
        final var props = new Properties();
        props.put(StreamsConfig.APPLICATION_ID_CONFIG, "ksml-test");
        props.put(StreamsConfig.BOOTSTRAP_SERVERS_CONFIG, "dummy:9092");
        // As the runner sets it
        props.put("stoatflow.topology.processor-api-key-affinity", "PRESUMED");
        props.putAll(config);
        return new StreamsBuilder(new TopologyConfig(StreamsConfig.fromProperties(props).build()));
    }
}
