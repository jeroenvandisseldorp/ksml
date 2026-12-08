package io.axual.ksml.operation;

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

import io.axual.ksml.TopologyGenerator;
import io.axual.ksml.testutil.TestStreamsBuilder;
import io.stoatflow.testutils.TopologyTestDriver;
import io.stoatflow.core.state.StateStore;
import io.stoatflow.core.state.SessionStore;
import io.stoatflow.core.state.TimestampedKeyValueStore;
import io.stoatflow.core.state.TimestampedWindowStore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.axual.ksml.testutil.TopologyTestUtil.parse;
import static io.axual.ksml.testutil.TopologyTestUtil.registerBinaryNotation;
import static org.assertj.core.api.Assertions.assertThat;

/** A generated store is built like a declared store without options (AXPD-12452). */
class GeneratedStoreDefaultsTest {
    private static final String DEFINITION = """
            streams:
              clicks:
                topic: clicks
                keyType: string
                valueType: long
            pipelines:
              counts:
                from: clicks
                via:
                  - type: groupByKey
                  - type: count
                  - type: toStream
                forEach:
                  code: log.info("count - key={}", key)
              tumbling_counts:
                from: clicks
                via:
                  - type: groupByKey
                  - type: windowByTime
                    windowType: tumbling
                    duration: 1m
                  - type: count
                  - type: toStream
                forEach:
                  code: log.info("tumbling - key={}", key)
              session_counts:
                from: clicks
                via:
                  - type: groupByKey
                  - type: windowBySession
                    inactivityGap: 1m
                  - type: count
                  - type: toStream
                forEach:
                  code: log.info("session - key={}", key)
            """;

    private TopologyGenerator generator;
    private TopologyTestDriver driver;

    @BeforeAll
    static void registerNotations() {
        registerBinaryNotation();
    }

    @AfterEach
    void close() {
        if (driver != null) driver.close();
        if (generator != null) generator.close();
    }

    private StateStore store(String name) {
        if (driver == null) {
            final var definition = parse(DEFINITION);
            generator = new TopologyGenerator("stable.app");
            driver = new TopologyTestDriver(generator.create(TestStreamsBuilder.create(), Map.of("definition", definition)));
        }
        final var store = driver.getAllStateStores().get(name);
        assertThat(store).as("store " + name).isNotNull();
        return store;
    }
}
