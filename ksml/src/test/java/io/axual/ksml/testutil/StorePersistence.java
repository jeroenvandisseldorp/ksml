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

import io.stoatflow.core.state.StateStore;
import io.stoatflow.core.state.StoreBuilder;

import java.lang.reflect.Modifier;
import java.util.HashSet;
import java.util.Set;

/**
 * StoatFlow stores have no {@code persistent()} and their class names are obfuscated, so tests find the
 * store builder inside the store or its own builder and ask it whether it is persistent.
 */
public final class StorePersistence {
    private static final int MAX_DEPTH = 6;

    private StorePersistence() {
    }

    public static boolean isPersistent(StateStore store) {
        return persistentIn(store);
    }

    public static boolean isPersistent(StoreBuilder<?> builder) {
        return persistentIn(builder);
    }

    private static boolean persistentIn(Object root) {
        final Boolean scope = findScope(root, 0, new HashSet<>());
        if (scope == null) {
            throw new IllegalStateException("No store supplier found in " + root.getClass().getName());
        }
        return scope;
    }

    private static Boolean scopeOfSupplier(Object o) {
        try {
            final var method = o.getClass().getMethod("getPersistent");
            method.setAccessible(true);
            return method.getReturnType() == boolean.class ? (Boolean) method.invoke(o) : null;
        } catch (ReflectiveOperationException | RuntimeException _) {
            return null;
        }
    }

    private static Boolean findScope(Object o, int depth, Set<Integer> seen) {
        if (o == null || depth > MAX_DEPTH || !seen.add(System.identityHashCode(o))) {
            return null;
        }
        final var scope = scopeOfSupplier(o);
        if (scope != null) {
            return scope;
        }
        if (!o.getClass().getName().startsWith("io.stoatflow")) {
            return null;
        }
        for (Class<?> c = o.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (var field : c.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) || field.getType().isPrimitive()) {
                    continue;
                }
                try {
                    field.setAccessible(true);
                    final var found = findScope(field.get(o), depth + 1, seen);
                    if (found != null) {
                        return found;
                    }
                } catch (ReflectiveOperationException | RuntimeException _) {
                    // Not inspectable, try the next field
                }
            }
        }
        return null;
    }
}
