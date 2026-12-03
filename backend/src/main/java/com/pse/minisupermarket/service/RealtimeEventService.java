package com.pse.minisupermarket.service;

import com.pse.minisupermarket.dto.event.RealtimeEvent;
import java.io.IOException;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Quản lý kết nối Server-Sent Events (SSE) để đồng bộ thay đổi giá/tồn kho tới màn hình thu ngân.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RealtimeEventService {

    private static final long SSE_TIMEOUT_MS = 30L * 60L * 1000L; // 30 phút

    private final Clock clock;
    private final CopyOnWriteArrayList<SseEmitter> emitters = new CopyOnWriteArrayList<>();

    public SseEmitter subscribe() {
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);
        emitters.add(emitter);

        Runnable cleanup = () -> emitters.remove(emitter);
        emitter.onCompletion(cleanup);
        emitter.onTimeout(() -> {
            cleanup.run();
            emitter.complete();
        });
        emitter.onError(ex -> cleanup.run());

        try {
            emitter.send(SseEmitter.event()
                    .name("connected")
                    .data("ok"));
        } catch (IOException | IllegalStateException ex) {
            emitters.remove(emitter);
            emitter.completeWithError(ex);
        }

        return emitter;
    }

    /**
     * Phát sự kiện sau khi giao dịch CSDL đã commit thành công,
     * đảm bảo phía thu ngân gọi lại API quote luôn đọc được dữ liệu mới nhất.
     */
    public void publishAfterCommit(String type, List<Long> productIds, String message) {
        RealtimeEvent event = new RealtimeEvent(
                type,
                productIds != null ? List.copyOf(productIds) : List.of(),
                message,
                OffsetDateTime.now(clock)
        );

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    broadcast(event);
                }
            });
        } else {
            broadcast(event);
        }
    }

    private void broadcast(RealtimeEvent event) {
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event()
                        .name("catalog-update")
                        .data(event, MediaType.APPLICATION_JSON));
            } catch (IOException | IllegalStateException ex) {
                log.debug("Xóa kết nối SSE không còn hoạt động: {}", ex.getMessage());
                emitters.remove(emitter);
            }
        }
    }
}
