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

import io.stoatflow.core.processor.Processor;
import io.stoatflow.core.processor.ProcessorContext;
import io.stoatflow.core.processor.ProcessorSupplier;
import io.stoatflow.core.processor.Record;
import io.stoatflow.core.state.StateStore;
import io.stoatflow.core.state.StoreBuilder;
import io.stoatflow.testutils.TopologyTestDriver;

/**
 * StoatFlow constructs stores through its registry, so {@code StoreBuilder.build()} is unsupported. Tests that
 * need the store a builder produces add it to a minimal topology and read it back from a test driver.
 */
public final class StoreBuilds {
    private StoreBuilds() {
    }

    @SuppressWarnings("unchecked")
    public static StateStore build(StoreBuilder<?> builder) {
        final var streamsBuilder = TestStreamsBuilder.create();
        streamsBuilder.addStateStore(builder);
        final ProcessorSupplier<Object, Object, Object, Object> supplier = () -> new Processor<>() {
            @Override
            public void init(ProcessorContext<Object, Object> context) {
                // Nothing to set up
            }

            @Override
            public void process(Record<Object, Object> record) {
                // Nothing to process
            }
        };
        streamsBuilder.stream("in").process(supplier, builder.name());
        try (var driver = new TopologyTestDriver(streamsBuilder.build())) {
            return driver.getStateStore(builder.name());
        }
    }
}
