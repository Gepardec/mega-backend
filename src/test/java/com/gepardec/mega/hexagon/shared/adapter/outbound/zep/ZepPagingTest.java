package com.gepardec.mega.hexagon.shared.adapter.outbound.zep;

import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepResponse;
import io.smallrye.mutiny.Uni;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepResponseFixtures.lastPage;
import static com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepResponseFixtures.pageWithNext;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ZepPagingTest {

    private final List<Integer> requestedPages = new ArrayList<>();

    @Test
    void fetchAll_whenSinglePage_thenReturnsItsItemsAndRequestsPageOne() {
        Map<Integer, Uni<ZepResponse<List<String>>>> pages = Map.of(1, lastPage("a", "b"));

        List<String> result = ZepPaging.fetchAll(page -> request(pages, page)).await().indefinitely();

        assertThat(result).containsExactly("a", "b");
        assertThat(requestedPages).containsExactly(1);
    }

    @Test
    void fetchAll_whenSeveralPages_thenConcatenatesThemInOrder() {
        Map<Integer, Uni<ZepResponse<List<String>>>> pages = Map.of(
                1, pageWithNext("a", "b"),
                2, pageWithNext("c"),
                3, lastPage("d", "e"));

        List<String> result = ZepPaging.fetchAll(page -> request(pages, page)).await().indefinitely();

        assertThat(result).containsExactly("a", "b", "c", "d", "e");
        assertThat(requestedPages).containsExactly(1, 2, 3);
    }

    @Test
    void fetchAll_whenFirstPageIsEmpty_thenReturnsEmptyList() {
        Map<Integer, Uni<ZepResponse<List<String>>>> pages = Map.of(1, lastPage());

        List<String> result = ZepPaging.fetchAll(page -> request(pages, page)).await().indefinitely();

        assertThat(result).isEmpty();
    }

    @Test
    void fetchAll_whenAPageFails_thenPropagatesTheErrorAndStopsPaging() {
        IllegalStateException failure = new IllegalStateException("boom");
        Map<Integer, Uni<ZepResponse<List<String>>>> pages = Map.of(1, pageWithNext("a"));

        Uni<List<String>> result = ZepPaging.fetchAll(page -> {
            if (page == 2) {
                requestedPages.add(page);
                return Uni.createFrom().failure(failure);
            }
            return request(pages, page);
        });

        assertThatThrownBy(() -> result.await().indefinitely()).isSameAs(failure);
        assertThat(requestedPages).containsExactly(1, 2);
    }

    private Uni<ZepResponse<List<String>>> request(Map<Integer, Uni<ZepResponse<List<String>>>> pages, int page) {
        requestedPages.add(page);
        return pages.get(page);
    }
}
