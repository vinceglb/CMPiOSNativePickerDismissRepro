package org.example.project.cpmiosnativepickerdismissrepo

class Greeting {
    private val platform = getPlatform()

    fun greet(): String {
        return "Hello, ${platform.name}!"
    }
}