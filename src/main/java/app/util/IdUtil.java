package main.java.app.util;

import java.time.Instant;
import java.util.concurrent.ThreadLocalRandom;

public class IdUtil {
    public static String newClientOrderId(String strategy, String positionSide) {
        long ts = Instant.now().toEpochMilli();
        int nonce = ThreadLocalRandom.current().nextInt(1000, 9999);
        String sid = strategy == null ? "na" : strategy;
        String ps = positionSide == null ? "na" : positionSide;
        return sid + "-" + ps + "-" + ts + "-" + nonce;
    }
}


