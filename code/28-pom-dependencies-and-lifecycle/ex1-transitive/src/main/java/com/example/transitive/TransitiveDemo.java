package com.example.transitive;

import org.apache.commons.lang3.StringUtils;   // commons-lang3: never declared in pom.xml
import org.apache.commons.text.WordUtils;      // commons-text: declared

public class TransitiveDemo {
    public static void main(String[] args) {
        String title = WordUtils.capitalizeFully("the pragmatic programmer");
        System.out.println("WordUtils:   " + title);
        System.out.println("StringUtils: " + StringUtils.abbreviate(title, 15));

        // Implementation-Version comes from each jar's META-INF/MANIFEST.MF
        System.out.println("commons-text  " + WordUtils.class.getPackage().getImplementationVersion());
        System.out.println("commons-lang3 " + StringUtils.class.getPackage().getImplementationVersion());
    }
}
