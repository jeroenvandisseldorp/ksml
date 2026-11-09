package io.axual.ksml.user;

/*-
 * ========================LICENSE_START=================================
 * KSML
 * %%
 * Copyright (C) 2021 - 2023 Axual B.V.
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

import io.axual.ksml.data.mapper.DataObjectFlattener;
import io.axual.ksml.data.mapper.HeaderDataObjectMapper;
import io.axual.ksml.data.mapper.NativeDataObjectMapper;
import io.axual.ksml.data.object.DataInteger;
import io.axual.ksml.data.object.DataList;
import io.axual.ksml.data.object.DataObject;
import io.axual.ksml.data.object.DataString;
import io.axual.ksml.data.type.DataType;
import io.axual.ksml.data.type.ListType;
import io.axual.ksml.data.type.UnionType;
import io.axual.ksml.definition.ParameterDefinition;
import io.axual.ksml.dsl.KSMLDSL;
import io.axual.ksml.metric.MetricTags;
import io.axual.ksml.python.Invoker;
import io.stoatflow.core.topology.StreamPartitioner;
import org.apache.kafka.common.header.Headers;
import org.apache.kafka.common.header.internals.RecordHeaders;

import javax.annotation.Nonnull;
import java.util.HashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import static io.axual.ksml.definition.DefinitionConstants.PARAM_HEADERS;

public class UserStreamPartitioner extends Invoker implements StreamPartitioner<Object, Object> {
    public static final DataType EXPECTED_RESULT_TYPE = new UnionType(
            new UnionType.Member("singlePartition", DataInteger.DATATYPE, "Partition number", 1),
            new UnionType.Member("setOfPartitions", new ListType(DataInteger.DATATYPE), "List of partition numbers", 2));
    private static final NativeDataObjectMapper NATIVE_MAPPER = new DataObjectFlattener();
    private static final HeaderDataObjectMapper HEADER_MAPPER = new HeaderDataObjectMapper();
    // A generic function may still have the parameters from before Kafka 4.4, without headers
    private final boolean hasHeadersParameter;

    public UserStreamPartitioner(UserFunction function, MetricTags tags) {
        super(function, tags, KSMLDSL.Functions.TYPE_STREAMPARTITIONER);
        hasHeadersParameter = takesHeaders(function.parameters);
        verifyParameterCount(hasHeadersParameter ? 5 : 4);
        verifyResultType(EXPECTED_RESULT_TYPE);
    }

    /**
     * Returns true when the parameters are in the Kafka 4.4 order: topic, key, value, headers, numPartitions.
     */
    public static boolean takesHeaders(ParameterDefinition[] parameters) {
        return parameters.length > 3 && PARAM_HEADERS.equals(parameters[3].name());
    }

    @Override
    @Nonnull
    public Optional<Set<Integer>> partitions(@Nonnull String topic, Object key, Object value, int numPartitions) {
        // StoatFlow's StreamPartitioner does not get the record headers, so a headers parameter gets an empty list
        return partitions(topic, key, value, new RecordHeaders(), numPartitions);
    }

    /**
     * Called directly by the KSML producer, which has the record headers.
     */
    public Optional<Set<Integer>> partitions(String topic, Object key, Object value, Headers headers, int numPartitions) {
        final var result = timeExecutionOf(() -> function.call(arguments(topic, key, value, headers, numPartitions)));
        // Check for old-style partitioner return value (one partition number)
        if (result instanceof DataInteger dataInteger) {
            return Optional.of(Set.of(dataInteger.value()));
        }
        // Check for new-style partitioner return value (set of partitions)
        if (result instanceof DataList dataList && dataList.valueType() == DataInteger.DATATYPE) {
            final var parts = new HashSet<Integer>();
            dataList.forEach(i -> parts.add(((DataInteger) i).value()));
            return Optional.of(parts);
        }
        return Optional.empty();
    }

    private DataObject[] arguments(String topic, Object key, Object value, Headers headers, int numPartitions) {
        final var topicArg = new DataString(topic);
        final var keyArg = NATIVE_MAPPER.toDataObject(key);
        final var valueArg = NATIVE_MAPPER.toDataObject(value);
        final var partitionsArg = new DataInteger(numPartitions);
        if (!hasHeadersParameter) return new DataObject[]{topicArg, keyArg, valueArg, partitionsArg};
        final var headersArg = HEADER_MAPPER.toDataObject(Objects.requireNonNullElseGet(headers, RecordHeaders::new));
        return new DataObject[]{topicArg, keyArg, valueArg, headersArg, partitionsArg};
    }
}
