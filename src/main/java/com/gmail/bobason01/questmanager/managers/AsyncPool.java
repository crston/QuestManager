package com.gmail.bobason01.questmanager.managers;

import java.util.concurrent.*;

/**
 * AsyncPool
 * - QuestManager용 고성능 비동기 실행기
 * - Executor 인터페이스 정식 구현 (plugin.io() 호환)
 * - TPS에 영향 없는 안정적 병렬 처리
 */
public final class AsyncPool implements Executor {

    private final ExecutorService pool;

    public AsyncPool(int threads) {
        this.pool = new ThreadPoolExecutor(
                threads, threads,
                60L, TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(),
                new ThreadFactory() {
                    private final ThreadFactory def = Executors.defaultThreadFactory();
                    @Override
                    public Thread newThread(Runnable r) {
                        Thread t = def.newThread(r);
                        t.setName("QuestManager-Async-" + t.getId());
                        t.setDaemon(true);
                        return t;
                    }
                });
    }

    @Override
    public void execute(Runnable command) {
        if (command == null) return;
        try {
            pool.execute(command);
        } catch (RejectedExecutionException ignored) {}
    }

    public void shutdown() {
        pool.shutdownNow();
    }
}
