package io.axual.ksml.execution;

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

import io.stoatflow.core.exception.DeserializationExceptionHandler;
import io.stoatflow.core.exception.ErrorHandlerContext;
import io.stoatflow.core.exception.ProcessingExceptionHandler;
import io.stoatflow.core.exception.ProductionExceptionHandler;
import io.stoatflow.core.processor.Record;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerRecord;

public class ExecutionErrorHandler implements DeserializationExceptionHandler, ProcessingExceptionHandler, ProductionExceptionHandler {
    @Override
    public DeserializationExceptionHandler.Response handleError(ErrorHandlerContext errorHandlerContext, ConsumerRecord<byte[], byte[]> rec, Exception exception) {
        return ExecutionContext.INSTANCE.errorHandling().handle(rec, exception, errorHandlerContext);
    }

    @Override
    public ProcessingExceptionHandler.Response handleError(ErrorHandlerContext errorHandlerContext, Record<?, ?> rec, Exception exception) {
        return ExecutionContext.INSTANCE.errorHandling().handle(rec, exception, errorHandlerContext);
    }

    @Override
    public ProductionExceptionHandler.Response handleError(ErrorHandlerContext errorHandlerContext, ProducerRecord<byte[], byte[]> rec, Exception exception) {
        return ExecutionContext.INSTANCE.errorHandling().handle(rec, exception, errorHandlerContext);
    }

    @Override
    public ProductionExceptionHandler.Response handleSerializationError(ErrorHandlerContext errorHandlerContext, ProducerRecord<?, ?> rec, Exception exception, ProductionExceptionHandler.SerializationExceptionOrigin origin) {
        return ExecutionContext.INSTANCE.errorHandling().handleSerializationError(errorHandlerContext, rec, exception, origin);
    }
}
