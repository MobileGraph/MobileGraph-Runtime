package io.mobilegraph.runtime.server.routes

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.mobilegraph.runtime.api.ApiConstants
import io.mobilegraph.runtime.core.service.PerformanceBenchmarker

/**
 * Configures the `GET /v1/benchmark` diagnostic endpoint.
 */
internal fun Application.configureBenchmarkRoutes(
    benchmarker: PerformanceBenchmarker,
) {
    routing {
        get(ApiConstants.BENCHMARK) {
            val report = benchmarker.runBenchmark()
            call.respond(HttpStatusCode.OK, report)
        }
    }
}
