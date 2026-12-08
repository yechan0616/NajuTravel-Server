package app.yechan.naju

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

@SpringBootApplication
@ConfigurationPropertiesScan
class NajuApplication

fun main(args: Array<String>) {
    runApplication<NajuApplication>(*args)
}
