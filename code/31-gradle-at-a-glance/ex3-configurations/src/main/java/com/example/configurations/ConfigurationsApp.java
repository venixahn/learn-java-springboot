package com.example.configurations;

import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;

public class ConfigurationsApp {

    private static final Logger log = LoggerFactory.getLogger(ConfigurationsApp.class);

    /** @Nullable comes from jspecify, which is needed only to compile. */
    static String shout(@Nullable String text) {
        return StringUtils.upperCase(StringUtils.defaultIfBlank(text, "nothing"));
    }

    public static void main(String[] args) {
        System.out.println(shout("gradle") + " / " + shout(null));
        log.info("logged through slf4j-api; slf4j-simple prints it");

        System.out.println("jars on the run-time classpath:");
        for (String entry : System.getProperty("java.class.path").split(File.pathSeparator)) {
            if (entry.endsWith(".jar")) {
                System.out.println("  " + entry.substring(entry.lastIndexOf(File.separatorChar) + 1));
            }
        }
    }
}
