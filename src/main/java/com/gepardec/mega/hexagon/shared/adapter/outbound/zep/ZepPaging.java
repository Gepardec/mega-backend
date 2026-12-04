package com.gepardec.mega.hexagon.shared.adapter.outbound.zep;

import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepResponse;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntFunction;

/**
 * Reads every page of a paged ZEP REST resource, starting at page 1 and following the {@code next} link.
 * A failing page fails the whole result; the caller that handles the failure logs it.
 */
final class ZepPaging {

    private ZepPaging() {
    }

    static <T> Uni<List<T>> fetchAll(IntFunction<Uni<ZepResponse<List<T>>>> pageRequest) {
        return Multi.createBy().repeating()
                .uni(AtomicInteger::new, page -> pageRequest.apply(page.incrementAndGet()))
                .whilst(ZepResponse::hasNext)
                .map(ZepResponse::data)
                .onItem().<T>disjoint()
                .collect().asList();
    }
}
