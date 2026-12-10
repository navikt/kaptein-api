package no.nav.klage.web

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import io.github.smiley4.ktoropenapi.delete
import io.github.smiley4.ktoropenapi.get
import io.github.smiley4.ktoropenapi.openApi
import io.github.smiley4.ktorswaggerui.swaggerUI
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.auth.authenticate
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import no.nav.klage.domain.BehandlingerActiveResponseView
import no.nav.klage.domain.BehandlingerFinishedResponseView
import no.nav.klage.domain.TRBehandlingerActiveResponseView
import no.nav.klage.domain.TRBehandlingerFinishedResponseView
import no.nav.klage.kodeverk.Type.ANKE_ETTER_2027
import no.nav.klage.kodeverk.Type.ANKE_FOER_2027
import no.nav.klage.kodeverk.Type.ANKE_I_TRYGDERETTEN_ETTER_2027
import no.nav.klage.kodeverk.Type.ANKE_I_TRYGDERETTEN_FOER_2027
import no.nav.klage.kodeverk.Type.BEGJAERING_OM_GJENOPPTAK_ETTER_2027
import no.nav.klage.kodeverk.Type.BEGJAERING_OM_GJENOPPTAK_FOER_2027
import no.nav.klage.kodeverk.Type.BEGJAERING_OM_GJENOPPTAK_I_TRYGDERETTEN_ETTER_2027
import no.nav.klage.kodeverk.Type.BEGJAERING_OM_GJENOPPTAK_I_TRYGDERETTEN_FOER_2027
import no.nav.klage.kodeverk.Type.BEHANDLING_ETTER_TRYGDERETTEN_OPPHEVET
import no.nav.klage.kodeverk.Type.KLAGE
import no.nav.klage.kodeverk.Type.OMGJOERINGSKRAV
import no.nav.klage.repository.BehandlingRepository
import no.nav.klage.security.AZURE_AUTH
import no.nav.klage.service.KafkaClient
import no.nav.klage.service.getBehandlingListFerdigstilte
import no.nav.klage.service.getBehandlingListLedige
import no.nav.klage.service.getBehandlingListTildelte
import no.nav.klage.service.getTRBehandlingListFerdigstilte
import no.nav.klage.service.getTRBehandlingListLedige
import no.nav.klage.service.getTRBehandlingListTildelte
import java.util.UUID

private val problemMapper = jacksonObjectMapper()

fun Application.configureRouting(naisClusterName: String? = null) {
    routing {
        route("/api.json") {
            openApi()
        }

        route("/swagger-ui") {
            swaggerUI("/api.json")
        }

        authenticate(AZURE_AUTH) {
            if (naisClusterName == "dev-gcp") {
                behandlingDeletion()
            }

            get(
                path = "/klager/ledige",
                builder = {
                    response {
                        HttpStatusCode.OK to {
                            body<BehandlingerActiveResponseView>()
                        }
                    }
                },
            ) {
                call.respond(getBehandlingListLedige(type = KLAGE))
            }

            get(
                path = "/anker/ledige",
                builder = {
                    response {
                        HttpStatusCode.OK to {
                            body<BehandlingerActiveResponseView>()
                        }
                    }
                },
            ) {
                call.respond(getBehandlingListLedige(type = ANKE_FOER_2027))
            }

            get(
                path = "/anker-etter-2027/ledige",
                builder = {
                    response {
                        HttpStatusCode.OK to {
                            body<BehandlingerActiveResponseView>()
                        }
                    }
                },
            ) {
                call.respond(getBehandlingListLedige(type = ANKE_ETTER_2027))
            }

            get(
                path = "/behandlinger-etter-tr-opphevet/ledige",
                builder = {
                    response {
                        HttpStatusCode.OK to {
                            body<BehandlingerActiveResponseView>()
                        }
                    }
                },
            ) {
                call.respond(getBehandlingListLedige(type = BEHANDLING_ETTER_TRYGDERETTEN_OPPHEVET))
            }

            get(
                path = "/omgjoeringskrav/ledige",
                builder = {
                    response {
                        HttpStatusCode.OK to {
                            body<BehandlingerActiveResponseView>()
                        }
                    }
                },
            ) {
                call.respond(getBehandlingListLedige(type = OMGJOERINGSKRAV))
            }

            get(
                path = "/anker-i-tr/ledige",
                builder = {
                    response {
                        HttpStatusCode.OK to {
                            body<TRBehandlingerActiveResponseView>()
                        }
                    }
                },
            ) {
                call.respond(getTRBehandlingListLedige(type = ANKE_I_TRYGDERETTEN_FOER_2027))
            }

            get(
                path = "/anker-i-tr-etter-2027/ledige",
                builder = {
                    response {
                        HttpStatusCode.OK to {
                            body<TRBehandlingerActiveResponseView>()
                        }
                    }
                },
            ) {
                call.respond(getTRBehandlingListLedige(type = ANKE_I_TRYGDERETTEN_ETTER_2027))
            }

            get(
                path = "/begjaeringer-om-gjenopptak/ledige",
                builder = {
                    response {
                        HttpStatusCode.OK to {
                            body<BehandlingerActiveResponseView>()
                        }
                    }
                },
            ) {
                call.respond(getBehandlingListLedige(type = BEGJAERING_OM_GJENOPPTAK_FOER_2027))
            }

            get(
                path = "/begjaeringer-om-gjenopptak-etter-2027/ledige",
                builder = {
                    response {
                        HttpStatusCode.OK to {
                            body<BehandlingerActiveResponseView>()
                        }
                    }
                },
            ) {
                call.respond(getBehandlingListLedige(type = BEGJAERING_OM_GJENOPPTAK_ETTER_2027))
            }

            get(
                path = "/begjaeringer-om-gjenopptak-i-tr/ledige",
                builder = {
                    response {
                        HttpStatusCode.OK to {
                            body<TRBehandlingerActiveResponseView>()
                        }
                    }
                },
            ) {
                call.respond(getTRBehandlingListLedige(type = BEGJAERING_OM_GJENOPPTAK_I_TRYGDERETTEN_FOER_2027))
            }

            get(
                path = "/begjaeringer-om-gjenopptak-i-tr-etter-2027/ledige",
                builder = {
                    response {
                        HttpStatusCode.OK to {
                            body<TRBehandlingerActiveResponseView>()
                        }
                    }
                },
            ) {
                call.respond(getTRBehandlingListLedige(type = BEGJAERING_OM_GJENOPPTAK_I_TRYGDERETTEN_ETTER_2027))
            }

            get(
                path = "/klager/tildelte",
                builder = {
                    response {
                        HttpStatusCode.OK to {
                            body<BehandlingerActiveResponseView>()
                        }
                    }
                },
            ) {
                call.respond(getBehandlingListTildelte(KLAGE))
            }

            get(
                path = "/anker/tildelte",
                builder = {
                    response {
                        HttpStatusCode.OK to {
                            body<BehandlingerActiveResponseView>()
                        }
                    }
                },
            ) {
                call.respond(getBehandlingListTildelte(type = ANKE_FOER_2027))
            }

            get(
                path = "/anker-etter-2027/tildelte",
                builder = {
                    response {
                        HttpStatusCode.OK to {
                            body<BehandlingerActiveResponseView>()
                        }
                    }
                },
            ) {
                call.respond(getBehandlingListTildelte(type = ANKE_ETTER_2027))
            }

            get(
                path = "/behandlinger-etter-tr-opphevet/tildelte",
                builder = {
                    response {
                        HttpStatusCode.OK to {
                            body<BehandlingerActiveResponseView>()
                        }
                    }
                },
            ) {
                call.respond(getBehandlingListTildelte(type = BEHANDLING_ETTER_TRYGDERETTEN_OPPHEVET))
            }

            get(
                path = "/omgjoeringskrav/tildelte",
                builder = {
                    response {
                        HttpStatusCode.OK to {
                            body<BehandlingerActiveResponseView>()
                        }
                    }
                },
            ) {
                call.respond(getBehandlingListTildelte(type = OMGJOERINGSKRAV))
            }

            get(
                path = "/anker-i-tr/tildelte",
                builder = {
                    response {
                        HttpStatusCode.OK to {
                            body<TRBehandlingerActiveResponseView>()
                        }
                    }
                },
            ) {
                call.respond(getTRBehandlingListTildelte(type = ANKE_I_TRYGDERETTEN_FOER_2027))
            }

            get(
                path = "/anker-i-tr-etter-2027/tildelte",
                builder = {
                    response {
                        HttpStatusCode.OK to {
                            body<TRBehandlingerActiveResponseView>()
                        }
                    }
                },
            ) {
                call.respond(getTRBehandlingListTildelte(type = ANKE_I_TRYGDERETTEN_ETTER_2027))
            }

            get(
                path = "/begjaeringer-om-gjenopptak/tildelte",
                builder = {
                    response {
                        HttpStatusCode.OK to {
                            body<BehandlingerActiveResponseView>()
                        }
                    }
                },
            ) {
                call.respond(getBehandlingListTildelte(type = BEGJAERING_OM_GJENOPPTAK_FOER_2027))
            }

            get(
                path = "/begjaeringer-om-gjenopptak-etter-2027/tildelte",
                builder = {
                    response {
                        HttpStatusCode.OK to {
                            body<BehandlingerActiveResponseView>()
                        }
                    }
                },
            ) {
                call.respond(getBehandlingListTildelte(type = BEGJAERING_OM_GJENOPPTAK_ETTER_2027))
            }

            get(
                path = "/begjaeringer-om-gjenopptak-i-tr/tildelte",
                builder = {
                    response {
                        HttpStatusCode.OK to {
                            body<TRBehandlingerActiveResponseView>()
                        }
                    }
                },
            ) {
                call.respond(getTRBehandlingListTildelte(type = BEGJAERING_OM_GJENOPPTAK_I_TRYGDERETTEN_FOER_2027))
            }

            get(
                path = "/begjaeringer-om-gjenopptak-i-tr-etter-2027/tildelte",
                builder = {
                    response {
                        HttpStatusCode.OK to {
                            body<TRBehandlingerActiveResponseView>()
                        }
                    }
                },
            ) {
                call.respond(getTRBehandlingListTildelte(type = BEGJAERING_OM_GJENOPPTAK_I_TRYGDERETTEN_ETTER_2027))
            }

            get(
                path = "/klager/ferdigstilte",
                builder = {
                    response {
                        HttpStatusCode.OK to {
                            body<BehandlingerFinishedResponseView>()
                        }
                    }
                },
            ) {
                call.respond(getBehandlingListFerdigstilte(type = KLAGE))
            }

            get(
                path = "/anker/ferdigstilte",
                builder = {
                    response {
                        HttpStatusCode.OK to {
                            body<BehandlingerFinishedResponseView>()
                        }
                    }
                },
            ) {
                call.respond(getBehandlingListFerdigstilte(type = ANKE_FOER_2027))
            }

            get(
                path = "/anker-etter-2027/ferdigstilte",
                builder = {
                    response {
                        HttpStatusCode.OK to {
                            body<BehandlingerFinishedResponseView>()
                        }
                    }
                },
            ) {
                call.respond(getBehandlingListFerdigstilte(type = ANKE_ETTER_2027))
            }

            get(
                path = "/behandlinger-etter-tr-opphevet/ferdigstilte",
                builder = {
                    response {
                        HttpStatusCode.OK to {
                            body<BehandlingerFinishedResponseView>()
                        }
                    }
                },
            ) {
                call.respond(getBehandlingListFerdigstilte(type = BEHANDLING_ETTER_TRYGDERETTEN_OPPHEVET))
            }

            get(
                path = "/omgjoeringskrav/ferdigstilte",
                builder = {
                    response {
                        HttpStatusCode.OK to {
                            body<BehandlingerFinishedResponseView>()
                        }
                    }
                },
            ) {
                call.respond(getBehandlingListFerdigstilte(type = OMGJOERINGSKRAV))
            }

            get(
                path = "/anker-i-tr/ferdigstilte",
                builder = {
                    response {
                        HttpStatusCode.OK to {
                            body<TRBehandlingerFinishedResponseView>()
                        }
                    }
                },
            ) {
                call.respond(getTRBehandlingListFerdigstilte(type = ANKE_I_TRYGDERETTEN_FOER_2027))
            }

            get(
                path = "/anker-i-tr-etter-2027/ferdigstilte",
                builder = {
                    response {
                        HttpStatusCode.OK to {
                            body<TRBehandlingerFinishedResponseView>()
                        }
                    }
                },
            ) {
                call.respond(getTRBehandlingListFerdigstilte(type = ANKE_I_TRYGDERETTEN_ETTER_2027))
            }

            get(
                path = "/begjaeringer-om-gjenopptak/ferdigstilte",
                builder = {
                    response {
                        HttpStatusCode.OK to {
                            body<BehandlingerFinishedResponseView>()
                        }
                    }
                },
            ) {
                call.respond(getBehandlingListFerdigstilte(type = BEGJAERING_OM_GJENOPPTAK_FOER_2027))
            }

            get(
                path = "/begjaeringer-om-gjenopptak-etter-2027/ferdigstilte",
                builder = {
                    response {
                        HttpStatusCode.OK to {
                            body<BehandlingerFinishedResponseView>()
                        }
                    }
                },
            ) {
                call.respond(getBehandlingListFerdigstilte(type = BEGJAERING_OM_GJENOPPTAK_ETTER_2027))
            }

            get(
                path = "/begjaeringer-om-gjenopptak-i-tr/ferdigstilte",
                builder = {
                    response {
                        HttpStatusCode.OK to {
                            body<TRBehandlingerFinishedResponseView>()
                        }
                    }
                },
            ) {
                call.respond(getTRBehandlingListFerdigstilte(type = BEGJAERING_OM_GJENOPPTAK_I_TRYGDERETTEN_FOER_2027))
            }

            get(
                path = "/begjaeringer-om-gjenopptak-i-tr-etter-2027/ferdigstilte",
                builder = {
                    response {
                        HttpStatusCode.OK to {
                            body<TRBehandlingerFinishedResponseView>()
                        }
                    }
                },
            ) {
                call.respond(getTRBehandlingListFerdigstilte(type = BEGJAERING_OM_GJENOPPTAK_I_TRYGDERETTEN_ETTER_2027))
            }
        }

        get("/internal/health") {
            // Liveness + readiness both point here. Fail it when the Kafka consumer is no longer
            // polling: a stuck/dead consumer means this pod serves stale data and has drifted, so
            // we want it pulled from the load balancer and restarted to re-bootstrap.
            if (KafkaClient.isConsumerHealthy()) {
                call.respondText("OK")
            } else {
                call.respond(status = HttpStatusCode.ServiceUnavailable, message = "Kafka consumer unhealthy")
            }
        }

        get("/internal/isstarted") {
            if (BehandlingRepository.isReady()) {
                call.respond(HttpStatusCode.OK)
            } else {
                call.respond(HttpStatusCode.ServiceUnavailable)
            }
        }

        // Diagnostics for cross-instance drift. Call this directly on each pod IP
        // (bypassing the Service load balancer) and compare 'fingerprint' and 'kafka'.
        // Same count+checksum => instances are in sync. consumerAlive=false or a large
        // secondsSinceLastPoll/lastError on one pod explains divergence.
        get("/internal/diagnostics") {
            call.respond(
                mapOf(
                    "ready" to BehandlingRepository.isReady(),
                    "fingerprint" to BehandlingRepository.getStateFingerprint(),
                    "kafka" to KafkaClient.getDiagnostics(),
                ),
            )
        }
    }
}

private fun Route.behandlingDeletion() {
    delete(
        path = "/behandlinger/{behandlingId}",
        builder = {
            description =
                "Fjerner behandlingen fra minnet i denne Kaptein-instansen. En Kafka-oppdatering eller omstart kan legge den tilbake."
            request {
                pathParameter<UUID>("behandlingId")
            }
            response {
                HttpStatusCode.NoContent to {}
                HttpStatusCode.BadRequest to { description = "Ugyldig behandlings-ID" }
                HttpStatusCode.Unauthorized to { description = "Ikke autentisert" }
                HttpStatusCode.NotFound to { description = "Fant ikke behandlingen" }
            }
        },
    ) {
        val rawId = call.parameters["behandlingId"].orEmpty()
        val id =
            try {
                UUID.fromString(rawId).takeIf { it.toString().equals(other = rawId, ignoreCase = true) }
            } catch (_: IllegalArgumentException) {
                null
            }
        when {
            id == null -> {
                call.respondDeletionProblem(status = HttpStatusCode.BadRequest, detail = "Ugyldig behandlings-ID")
            }

            !BehandlingRepository.removeBehandling(id) -> {
                call.respondDeletionProblem(status = HttpStatusCode.NotFound, detail = "Fant ikke behandlingen")
            }

            else -> {
                call.respond(HttpStatusCode.NoContent)
            }
        }
    }
}

private suspend fun ApplicationCall.respondDeletionProblem(
    status: HttpStatusCode,
    detail: String,
) {
    val problem = mapOf("type" to "about:blank", "title" to status.description, "status" to status.value, "detail" to detail)
    respondText(
        text = problemMapper.writeValueAsString(problem),
        contentType = ContentType.parse("application/problem+json"),
        status = status,
    )
}
