package com.example.docker;

import java.net.InetAddress;
import java.nio.file.Path;

// Prints what the JVM can see of the machine it runs on. Run it on the host, then in a
// container: same jar, different answers. The JVM notices container limits (--memory, --cpus)
// and sizes itself from them, not from the host's hardware.
public class WhereAmI {

    public static void main(String[] args) throws Exception {
        Runtime rt = Runtime.getRuntime();
        System.out.println("java:       " + System.getProperty("java.vm.vendor") + " " + Runtime.version());
        System.out.println("os:         " + System.getProperty("os.name") + " " + System.getProperty("os.arch"));
        System.out.println("hostname:   " + InetAddress.getLocalHost().getHostName());
        System.out.println("user:       " + System.getProperty("user.name"));
        System.out.println("directory:  " + Path.of("").toAbsolutePath());
        System.out.println("cpus:       " + rt.availableProcessors());
        System.out.println("max heap:   " + rt.maxMemory() / (1024 * 1024) + " MB");
    }
}
