package com.example.logging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

public class MdcAndFluent {
    private static final Logger log = LoggerFactory.getLogger(MdcAndFluent.class);

    public static void main(String[] args) throws InterruptedException {
        log.info("before any request");

        // each "request" runs on its own thread; the MDC is per thread
        for (String id : new String[] {"a1f3", "b7c9"}) {
            Thread worker = Thread.ofPlatform().name("worker-" + id).start(() -> handle(id));
            worker.join(); // one after the other, so the output order is fixed
        }

        log.info("after the requests");

        // fluent API: build the event step by step, with key-value pairs
        log.atInfo()
                .addKeyValue("orderId", 42)
                .addKeyValue("total", 30.0)
                .log("order stored");
        log.atWarn()
                .setMessage("stock low for {}")
                .addArgument("pen")
                .addKeyValue("left", 3)
                .log();
    }

    static void handle(String requestId) {
        MDC.put("requestId", requestId);   // every log line on this thread now carries it
        try {
            log.info("request received");
            checkStock();
            log.info("request done");
        } finally {
            MDC.remove("requestId");       // threads are often reused: always clean up
        }
    }

    static void checkStock() {
        log.info("checking stock");        // no request id passed in, yet it is logged
    }
}
