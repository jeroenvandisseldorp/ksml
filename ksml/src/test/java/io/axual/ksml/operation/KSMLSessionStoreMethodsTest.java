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
import io.axual.ksml.testutil.KSMLDriver;
import io.axual.ksml.testutil.KSMLTest;
import io.axual.ksml.testutil.KSMLTestExtension;
import io.axual.ksml.testutil.KSMLTopic;
import io.stoatflow.testutils.TestInputTopic;
import io.stoatflow.testutils.TestOutputTopic;
import io.stoatflow.testutils.TopologyTestDriver;
import io.stoatflow.core.state.SessionStoreWithHeaders;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Regression test for session stores (AXPD-11068): Python calls every session store method on an in-memory and a
 * RocksDB store, reads each iterator with a for loop and with a hasNext() loop, and leaves no iterator open.
 */
@ExtendWith(KSMLTestExtension.class)
@SuppressWarnings("java:S2187")
public class KSMLSessionStoreMethodsTest {

    @KSMLTopic(topic = "session_methods_input")
    TestInputTopic<String, String> input;

    @KSMLTopic(topic = "session_methods_output")
    TestOutputTopic<String, String> output;

    @KSMLDriver
    TopologyTestDriver driver;

    @KSMLTest(topology = "pipelines/test-session-store-methods-python.yaml", modulesDirectory = "pipelines")
    @DisplayName("Session store methods work from Python on in-memory and RocksDB stores, and close their iterators")
    void testSessionStoreMethods() {
        input.pipeInput("a", "1", 1000L);
        input.pipeInput("b", "2", 2000L);
        input.pipeInput("c", "2", 2500L);
        input.pipeInput("a", "3", 3000L);

        final var lines = output.readValuesToList().stream()
                .filter(v -> !v.isEmpty())
                .flatMap(String::lines)
                .map(KSMLSessionStoreMethodsTest::sortFetchKeysByKey)
                .toList();
        final var singleKey = " fetchSession=1 missing=None"
                + " fetch=a@10:1,a@30:3 backwardFetch=a@30:3,a@10:1";
        final var findSingleKey = " findSessions=a@30:3 backwardFindSessions=a@30:3 findSessionsBeforeStart=a@10:1";
        // Both stores order these by session end and by key alike. The key ranges leave out key c
        final var findKeys = " findSessionsKeys=a@10:1,b@20:2 backwardFindSessionsKeys=b@20:2,a@10:1";
        final var afterRemove = " afterRemove=a@30:3";
        // Session times in the int range and start == end work, a session key read back can be removed, and a
        // malformed session key raises a Python error instead of being ignored
        final var sessionKeys = " keys small=ok/s1 single=ok/s2 roundTrip=ok,ok/0 notDict=TypeError missing=ValueError"
                + " strStart=TypeError floatStart=TypeError huge=ValueError reversed=ValueError none=ValueError"
                + " removeNotDict=TypeError written=0";
        // A fetch of a key range only guarantees the order of the sessions of each key, so the keys are sorted here
        final var fetchKeys = " fetchKeys=a@10:1,a@30:3,b@20:2 backwardFetchKeys=a@30:3,a@10:1,b@20:2";
        assertThat(lines).containsExactly(
                "memory" + singleKey + fetchKeys + findSingleKey + findKeys + afterRemove,
                "rocksdb" + singleKey + fetchKeys + findSingleKey + findKeys + afterRemove,
                "memory" + sessionKeys,
                "rocksdb" + sessionKeys);

    }

    // Sorts the entries of fetchKeys and backwardFetchKeys by key, and keeps the order of the sessions of each key
    private static String sortFetchKeysByKey(String line) {
        return Pattern.compile("( (?:fetchKeys|backwardFetchKeys)=)(\\S+)").matcher(line).replaceAll(match -> match.group(1)
                + Arrays.stream(match.group(2).split(","))
                .sorted(Comparator.comparing(entry -> entry.substring(0, entry.indexOf('@'))))
                .collect(Collectors.joining(",")));
    }

    @KSMLTest(topology = "pipelines/test-session-store-methods-python.yaml", modulesDirectory = "pipelines", headersStoreFormat = true)
    @DisplayName("Session store methods work from Python on in-memory and RocksDB stores, and close their iterators, also with the headers store format")
    void testSessionStoreMethodsWithHeadersStoreFormat() {
        testSessionStoreMethods();
        for (final var name : List.of("session_rocksdb", "session_keys_rocksdb")) {
            assertThat(driver.getAllStateStores().get(name)).as(name).isInstanceOf(SessionStoreWithHeaders.class);
        }
    }
}
