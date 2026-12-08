package com.klaudjoshkurta.hopwise.testing

/** Reads a recorded OASA response from `src/test/resources/fixtures`. */
fun fixture(name: String): String =
    requireNotNull(object {}.javaClass.classLoader?.getResource("fixtures/$name")) { "Missing fixture $name" }
        .readText(Charsets.UTF_8)
