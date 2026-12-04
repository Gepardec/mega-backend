package com.gepardec.mega.hexagon.shared.adapter.outbound.zep;

import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepResponse;
import io.quarkus.logging.Log;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntFunction;

/**
 * Reads every page of a paged ZEP REST resource, starting at page 1 and following the {@code next} link.
 */
final class ZepPaging {

    private ZepPaging() {
    }

    static <T> Uni<List<T>> fetchAll(IntFunction<Uni<ZepResponse<List<T>>>> pageRequest, String what) {
        return Multi.createBy().repeating()
                .uni(AtomicInteger::new, page -> pageRequest.apply(page.incrementAndGet())
                        .onFailure().invoke(ex -> Log.warnf(ex, "Error retrieving %s from ZEP", what))
                )
                .whilst(ZepResponse::hasNext)
                .map(ZepResponse::data)
                .onItem().<T>disjoint()
                .collect().asList();
    }
}
