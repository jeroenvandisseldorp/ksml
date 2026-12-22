package io.axual.ksml.data.notation;

/*-
 * ========================LICENSE_START=================================
 * KSML Data Library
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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class InternalTopicNamesTest {
    private final InternalTopicNames names = new InternalTopicNames();

    @Test
    @DisplayName("a name with a * matches the topics with its start and end, other names match themselves")
    void matchesNamesAndPatterns() {
        names.set(Set.of("tenant-app-*-repartition", "tenant-app-store-changelog"));

        assertThat(names.contains("tenant-app-count-repartition")).isTrue();
        assertThat(names.contains("tenant-app-store-changelog")).isTrue();
        assertThat(names.contains("tenant-app-other-changelog")).isFalse();
        assertThat(names.contains("tenant-app-repartition")).isFalse();
        assertThat(names.contains("other-app-count-repartition")).isFalse();
        assertThat(names.contains(null)).isFalse();
    }
}
