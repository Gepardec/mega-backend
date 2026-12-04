package com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto;

import io.smallrye.mutiny.Uni;

import java.util.List;

/**
 * ZEP REST client answers as the mocked clients return them.
 */
public final class ZepResponseFixtures {

    private ZepResponseFixtures() {
    }

    /** A page of a paged resource that links to a further page. */
    @SafeVarargs
    public static <T> Uni<ZepResponse<List<T>>> pageWithNext(T... items) {
        return Uni.createFrom().item(new ZepResponse<>(List.of(items), new ZepResponse.Links(null, "next")));
    }

    /** The last (or only) page of a paged resource. */
    @SafeVarargs
    public static <T> Uni<ZepResponse<List<T>>> lastPage(T... items) {
        return Uni.createFrom().item(new ZepResponse<>(List.of(items), new ZepResponse.Links(null, null)));
    }

    /** An answer of a non-paged resource; {@code data} may be null. */
    public static <T> Uni<ZepResponse<T>> single(T data) {
        return Uni.createFrom().item(new ZepResponse<>(data, null));
    }
}
