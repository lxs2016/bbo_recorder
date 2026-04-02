package com.ambition.bbo.subscription.ws;

import com.ambition.bbo.config.BboProperties;
import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Resolves configured local IPs for outbound WebSocket bind (multi-EIP / policy routing).
 * Shard {@code k} uses {@code inetAddresses[floorMod(k, n)]} when the list is non-empty.
 */
@Component
public class WsLocalBindAddresses {

    private final List<InetAddress> inetAddresses;

    public WsLocalBindAddresses(BboProperties properties) {
        List<String> raw = properties.getSubscription().getWsLocalBindAddresses();
        if (raw == null || raw.isEmpty()) {
            this.inetAddresses = List.of();
            return;
        }
        List<InetAddress> resolved = new ArrayList<>();
        for (String s : raw) {
            if (s == null || s.isBlank()) {
                throw new IllegalStateException("bbo.subscription.ws-local-bind-addresses must not contain blank entries");
            }
            try {
                resolved.add(InetAddress.getByName(s.trim()));
            } catch (UnknownHostException e) {
                throw new IllegalStateException("bbo.subscription.ws-local-bind-addresses: invalid host '" + s.trim() + "'", e);
            }
        }
        this.inetAddresses = List.copyOf(resolved);
    }

    public Optional<InetAddress> forShard(int shardId) {
        if (inetAddresses.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(inetAddresses.get(Math.floorMod(shardId, inetAddresses.size())));
    }
}
