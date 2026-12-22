package io.axual.ksml.operation;

/*-
 * ========================LICENSE_START=================================
 * KSML
 * %%
 * Copyright (C) 2021 - 2024 Axual B.V.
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

import io.axual.ksml.data.schema.LogicalSchema;
import io.axual.ksml.data.schema.StructSchema;
import io.axual.ksml.data.schema.logical.DecimalLogicalType;
import io.axual.ksml.data.type.StructType;
import io.axual.ksml.exception.TopologyException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.axual.ksml.operation.OperationTestSupport.storeConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Covers {@link BaseOperation} behaviour shared by all operations: name validation, the
 * {@code toString()} rendering, and the wording of the type-check error.
 */
class BaseOperationTest {

    @Test
    @DisplayName("the remove-schema-id-headers step name stays at most 249 characters and long names stay different")
    void removeSchemaIdHeadersStepName() {
        assertThat(BaseOperation.removeSchemaIdHeadersStepName("p_to")).isEqualTo("p_to-remove-schema-id-headers");

        final var base = "p_" + "x".repeat(230);
        final var first = BaseOperation.removeSchemaIdHeadersStepName(base + "_branch_1_to");
        final var second = BaseOperation.removeSchemaIdHeadersStepName(base + "_branch_2_to");
        assertThat(first).hasSize(249).endsWith("-remove-schema-id-headers").isNotEqualTo(second);
        assertThat(second).hasSize(249);
    }

    @Test
    @DisplayName("the key change marker name stays at most 249 characters and long names stay different")
    void keyChangeStepName() {
        assertThat(BaseOperation.keyChangeStepName("p_rekey")).isEqualTo("p_rekey-key");
        // The longest name that still gets only the suffix
        assertThat(BaseOperation.keyChangeStepName("x".repeat(245))).isEqualTo("x".repeat(245) + "-key");

        final var base = "p_" + "x".repeat(240);
        final var first = BaseOperation.keyChangeStepName(base + "_rekey_1");
        final var second = BaseOperation.keyChangeStepName(base + "_rekey_2");
        assertThat(first).hasSize(249).endsWith("-key").isNotEqualTo(second);
        assertThat(second).hasSize(249);
    }

    @Test
    @DisplayName("a valid operation name appears in the toString() output")
    void acceptsValidNameInToString() {
        final var operation = new CountOperation(storeConfig("validName"));
        assertThat(operation).asString().contains("validName");
    }

    @Test
    @DisplayName("an invalid operation name fails with an error that names it")
    void rejectsInvalidName() {
        final var config = storeConfig("invalid name!");
        assertThatThrownBy(() -> new CountOperation(config))
                .isInstanceOf(TopologyException.class)
                .hasMessageContaining("Operation name \"invalid name!\" is not valid");
    }

    @Test
    @DisplayName("a type-check error names the field and the reason, not only the record")
    void typeCheckErrorCarriesTheFullReason() {
        // Two records that differ only in the scale of a nested decimal field. Both are called
        // "Reading", so the top line of the error cannot tell the user anything useful on its own.
        final var pipelineType = structWithDecimal(10, 2);
        final var topicType = structWithDecimal(10, 3);

        final var operation = new TypeCheckingOperation();
        assertThatThrownBy(() -> operation.check(pipelineType, topicType))
                .isInstanceOf(TopologyException.class)
                .hasMessageContaining("amount")
                .hasMessageContaining("decimal(10,3) is not assignable from decimal(10,2)");
    }

    private static StructType structWithDecimal(int precision, int scale) {
        final var field = new StructSchema.Field("amount", new LogicalSchema(new DecimalLogicalType(precision, scale)), null, 0);
        return new StructType(new StructSchema("io.ksml.example", "Reading", null, List.of(field)));
    }

    /** Minimal operation that exposes the protected type check so the error wording can be asserted. */
    private static class TypeCheckingOperation extends BaseOperation {
        TypeCheckingOperation() {
            super(storeConfig("typeCheck"));
        }

        void check(StructType pipelineType, StructType topicType) {
            checkType("Target topic valueType", topicType, superOf(pipelineType));
        }
    }
}
