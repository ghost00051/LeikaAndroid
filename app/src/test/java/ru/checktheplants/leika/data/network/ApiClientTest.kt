package ru.checktheplants.leika.data.network

import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ApiClientTest {
    @Test
    fun interruptedProfileResponseIsNetworkError() {
        checkInterruptedResponse { it.me("test") }
    }

    @Test
    fun interruptedRefreshResponseIsNetworkError() {
        checkInterruptedResponse { it.refresh("test") }
    }

    @Test
    fun interruptedCachedGetIsNetworkError() {
        checkInterruptedResponse { it.rawGet("plants", "test") }
    }

    @Test
    fun rateLimitKeepsRetryAfter() {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            exchange.responseHeaders.add("Retry-After", "90")
            exchange.sendResponseHeaders(429, -1)
            exchange.close()
        }
        server.start()
        try {
            val client = ApiClient("http://127.0.0.1:${server.address.port}/")
            val error = assertThrows(ApiException::class.java) {
                runBlocking { client.plants("test") }
            }
            assertEquals(429, error.status)
            assertEquals(90_000L, error.retryAfterMs)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun speciesSuggestionUsesWebPlantContract() {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/plants/suggest-species") { exchange ->
            val request = exchange.requestBody.bufferedReader().use { it.readText() }
            val valid = exchange.requestMethod == "POST" && request == """{"name":"Монстера"}"""
            val body = """{"species":"Monstera deliciosa"}""".toByteArray()
            exchange.sendResponseHeaders(if (valid) 200 else 400, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()
        try {
            val client = ApiClient("http://127.0.0.1:${server.address.port}/")
            val result = runBlocking { client.suggestSpecies("Монстера", "test") }
            assertEquals("Monstera deliciosa", result.species)
        } finally {
            server.stop(0)
        }
    }

    private fun checkInterruptedResponse(request: suspend (ApiClient) -> Unit) {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            exchange.requestBody.close()
            exchange.sendResponseHeaders(200, 1024)
            exchange.responseBody.write("{}".toByteArray())
            exchange.close()
        }
        server.start()
        try {
            val client = ApiClient("http://127.0.0.1:${server.address.port}/")
            val error = assertThrows(ApiException::class.java) {
                runBlocking { request(client) }
            }
            assertEquals(0, error.status)
        } finally {
            server.stop(0)
        }
    }
}
