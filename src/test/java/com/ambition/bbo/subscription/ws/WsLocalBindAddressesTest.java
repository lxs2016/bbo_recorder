package com.ambition.bbo.subscription.ws;

import com.ambition.bbo.config.BboProperties;
import org.junit.jupiter.api.Test;

import java.net.InetAddress;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WsLocalBindAddressesTest {

    @Test
    void emptyList_yieldsEmptyOptional() {
        BboProperties properties = new BboProperties();
        properties.getSubscription().setWsLocalBindAddresses(List.of());
        WsLocalBindAddresses subject = new WsLocalBindAddresses(properties);
        assertTrue(subject.forShard(1).isEmpty());
    }

    @Test
    void forShard_cyclesByFloorMod() throws Exception {
        BboProperties properties = new BboProperties();
        InetAddress first = InetAddress.getByName("127.0.0.1");
        InetAddress second = InetAddress.getByName("192.0.2.1");
        properties.getSubscription().setWsLocalBindAddresses(List.of("127.0.0.1", "192.0.2.1"));
        WsLocalBindAddresses subject = new WsLocalBindAddresses(properties);
        assertEquals(second, subject.forShard(1).orElseThrow());
        assertEquals(first, subject.forShard(2).orElseThrow());
        assertEquals(second, subject.forShard(3).orElseThrow());
        assertEquals(first, subject.forShard(4).orElseThrow());
    }

    @Test
    void blankEntry_failsFast() {
        BboProperties properties = new BboProperties();
        properties.getSubscription().setWsLocalBindAddresses(List.of("127.0.0.1", "  "));
        assertThrows(IllegalStateException.class, () -> new WsLocalBindAddresses(properties));
    }
}
