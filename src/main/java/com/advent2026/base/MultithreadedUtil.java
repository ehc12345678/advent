package com.advent2026.base;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.*;
import java.util.function.Function;
import java.util.stream.Stream;

public class MultithreadedUtil<Data, ReturnType> {
    private final Function<Data, ReturnType> futureFunc;
    private final Function<Stream<ReturnType>, ReturnType> accumulator;

    public MultithreadedUtil(
        Function<Data, ReturnType> futureFunc,
        Function<Stream<ReturnType>, ReturnType> accumulator
    ) {
        this.futureFunc = futureFunc;
        this.accumulator = accumulator;
    }

    public ReturnType solveMultithreaded(
        Collection<Data> data
    ) {
        int threadCount = Runtime.getRuntime().availableProcessors();
        int chunkSize = (data.size() + threadCount - 1) / threadCount;

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        try {
            List<Callable<ReturnType>> tasks = new ArrayList<>();

            Iterator<Data> iter = data.iterator();
            for (int i = 0; i < data.size(); i += chunkSize) {
                for (int dataOffset = 0; dataOffset < chunkSize && dataOffset + i < data.size(); ++dataOffset) {
                    tasks.add(() -> futureFunc.apply(iter.next()));
                }
            }

            List<Future<ReturnType>> results = executor.invokeAll(tasks);
            return accumulator.apply(results.stream().map(this::futureGet));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        } finally {
            executor.shutdown();
        }
    }

    private ReturnType futureGet(Future<ReturnType> future) {
        try {
            return future.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        } catch (ExecutionException e) {
            throw new RuntimeException(e.getCause());
        }
    }

}
