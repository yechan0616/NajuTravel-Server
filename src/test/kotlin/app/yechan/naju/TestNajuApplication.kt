package app.yechan.naju

import org.springframework.boot.fromApplication
import org.springframework.boot.with

fun main(args: Array<String>) {
    fromApplication<NajuApplication>().with(TestcontainersConfiguration::class).run(*args)
}
