package com.ambition.bbo.subscription.ws;

import org.junit.jupiter.api.Test;

import java.net.InetAddress;
import java.net.http.HttpClient;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class BinanceWsConnectionHttpClientTest {

    @Test
    void newHttpClient_nullBind_builds() {
        HttpClient client = BinanceWsConnection.newHttpClient(5_000, null);
        assertNotNull(client);
    }

    @Test
    void newHttpClient_loopbackBind_builds() throws Exception {
        InetAddress loopback = InetAddress.getByName("127.0.0.1");
        HttpClient client = BinanceWsConnection.newHttpClient(5_000, loopback);
        assertNotNull(client);
    }
}
