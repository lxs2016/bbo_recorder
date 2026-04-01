package com.ambition.bbo.subscription.ws;

import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.Map;
import java.util.Set;

@Component
public class WsShardPlanner {

    public int selectShard(Map<Integer, Set<String>> shardSymbols, int maxStreamsPerConnection) {
        return shardSymbols.entrySet().stream()
                .filter(entry -> entry.getValue().size() < maxStreamsPerConnection)
                .min(Comparator.comparingInt(entry -> entry.getValue().size()))
                .map(Map.Entry::getKey)
                .orElseGet(() -> nextShardId(shardSymbols));
    }

    private int nextShardId(Map<Integer, Set<String>> shardSymbols) {
        return shardSymbols.keySet().stream().max(Integer::compareTo).orElse(0) + 1;
    }
}
