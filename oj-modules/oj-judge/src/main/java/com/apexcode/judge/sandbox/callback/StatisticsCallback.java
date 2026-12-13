package com.apexcode.judge.sandbox.callback;

import com.github.dockerjava.api.async.ResultCallback;
import com.github.dockerjava.api.model.Statistics;
import lombok.Getter;

public class StatisticsCallback extends ResultCallback.Adapter<Statistics> {
    @Getter
    private volatile long maxMemory;

    @Override
    public void onNext(Statistics statistics) {
        var memory = statistics.getMemoryStats();
        if (memory != null) {
            Long usage = memory.getMaxUsage() != null ? memory.getMaxUsage() : memory.getUsage();
            if (usage != null) {
                maxMemory = Math.max(usage, maxMemory);
            }
        }
    }
}
