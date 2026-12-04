package com.gepardec.mega.hexagon.shared.adapter.outbound.zep;

import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepResponse;
import io.smallrye.mutiny.Uni;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ZepPagingTest {

    private final Logger logger = Logger.getLogger(ZepPaging.class.getName());
    private final List<LogRecord> records = new ArrayList<>();
    private final Handler recorder = new Handler() {
        @Override
        public void publish(LogRecord logRecord) {
            records.add(logRecord);
        }

        @Override
        public void flush() {
        }

        @Override
        public void close() {
        }
    };
    private final List<Integer> requestedPages = new ArrayList<>();

    @BeforeEach
    void attachRecorder() {
        logger.addHandler(recorder);
    }

    @AfterEach
    void detachRecorder() {
        logger.removeHandler(recorder);
    }

    @Test
    void fetchAll_whenSinglePage_thenReturnsItsItemsAndRequestsPageOne() {
        Map<Integer, ZepResponse<List<String>>> pages = Map.of(1, lastPage(List.of("a", "b")));

        List<String> result = ZepPaging.fetchAll(page -> request(pages, page), "things").await().indefinitely();

        assertThat(result).containsExactly("a", "b");
        assertThat(requestedPages).containsExactly(1);
    }

    @Test
    void fetchAll_whenSeveralPages_thenConcatenatesThemInOrder() {
        Map<Integer, ZepResponse<List<String>>> pages = Map.of(
                1, pageWithNext(List.of("a", "b")),
                2, pageWithNext(List.of("c")),
                3, lastPage(List.of("d", "e")));

        List<String> result = ZepPaging.fetchAll(page -> request(pages, page), "things").await().indefinitely();

        assertThat(result).containsExactly("a", "b", "c", "d", "e");
        assertThat(requestedPages).containsExactly(1, 2, 3);
    }

    @Test
    void fetchAll_whenFirstPageIsEmpty_thenReturnsEmptyList() {
        Map<Integer, ZepResponse<List<String>>> pages = Map.of(1, lastPage(List.of()));

        List<String> result = ZepPaging.fetchAll(page -> request(pages, page), "things").await().indefinitely();

        assertThat(result).isEmpty();
    }

    @Test
    void fetchAll_whenAPageFails_thenPropagatesTheErrorAndLogsWarning() {
        IllegalStateException failure = new IllegalStateException("boom");
        Map<Integer, ZepResponse<List<String>>> pages = Map.of(1, pageWithNext(List.of("a")));

        Uni<List<String>> result = ZepPaging.fetchAll(
                page -> page == 2 ? Uni.createFrom().failure(failure) : request(pages, page), "things");

        assertThatThrownBy(() -> result.await().indefinitely()).isSameAs(failure);
        assertThat(records).singleElement().satisfies(logRecord -> {
            assertThat(logRecord.getLevel()).isEqualTo(Level.WARNING);
            assertThat(logRecord.getMessage()).isEqualTo("Error retrieving things from ZEP");
            assertThat(logRecord.getThrown()).isSameAs(failure);
        });
    }

    private Uni<ZepResponse<List<String>>> request(Map<Integer, ZepResponse<List<String>>> pages, int page) {
        requestedPages.add(page);
        return Uni.createFrom().item(pages.get(page));
    }

    private static ZepResponse<List<String>> pageWithNext(List<String> data) {
        return new ZepResponse<>(data, new ZepResponse.Links(null, "next"));
    }

    private static ZepResponse<List<String>> lastPage(List<String> data) {
        return new ZepResponse<>(data, new ZepResponse.Links(null, null));
    }
}
