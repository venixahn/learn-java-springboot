package com.example.bom;

import org.apache.commons.lang3.StringUtils;

public class ManagedVersions {
    public static void main(String[] args) {
        System.out.println(StringUtils.center("managed", 15, '*'));
        System.out.println("commons-lang3 " + StringUtils.class.getPackage().getImplementationVersion());
    }
}
