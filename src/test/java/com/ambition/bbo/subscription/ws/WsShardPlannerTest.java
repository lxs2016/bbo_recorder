package com.ambition.bbo.subscription.ws;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WsShardPlannerTest {

    @Test
    void shouldPickLeastLoadedShardWithCapacity() {
        WsShardPlanner planner = new WsShardPlanner();
        Map<Integer, Set<String>> shardSymbols = Map.of(
                1, Set.of("BTCUSDT", "ETHUSDT"),
                2, Set.of("BNBUSDT")
        );

        int shard = planner.selectShard(shardSymbols, 3);
        assertEquals(2, shard);
    }

    @Test
    void shouldCreateNewShardWhenAllFull() {
        WsShardPlanner planner = new WsShardPlanner();
        Map<Integer, Set<String>> shardSymbols = Map.of(
                1, Set.of("BTCUSDT"),
                2, Set.of("ETHUSDT")
        );

        int shard = planner.selectShard(shardSymbols, 1);
        assertEquals(3, shard);
    }
}
