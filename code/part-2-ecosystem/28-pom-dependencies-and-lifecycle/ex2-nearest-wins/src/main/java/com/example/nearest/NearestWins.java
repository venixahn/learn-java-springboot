package com.example.nearest;

import org.apache.commons.lang3.StringUtils;
import org.apache.commons.text.WordUtils;

public class NearestWins {
    public static void main(String[] args) {
        System.out.println("commons-text  " + WordUtils.class.getPackage().getImplementationVersion());
        System.out.println("commons-lang3 " + StringUtils.class.getPackage().getImplementationVersion());
        System.out.println("loaded from   " + StringUtils.class.getProtectionDomain().getCodeSource().getLocation());
    }
}
