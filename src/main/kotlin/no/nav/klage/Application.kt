package no.nav.klage

import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import io.github.smiley4.ktoropenapi.OpenApi
import io.github.smiley4.ktoropenapi.config.SchemaGenerator
import io.ktor.serialization.jackson.jackson
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationStopping
import io.ktor.server.application.install
import io.ktor.server.application.log
import io.ktor.server.netty.EngineMain
import io.ktor.server.plugins.compression.Compression
import io.ktor.server.plugins.compression.gzip
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import no.nav.klage.domain.Behandling
import no.nav.klage.repository.BehandlingRepository
import no.nav.klage.security.IntrospectionResult
import no.nav.klage.security.TexasTokenIntrospector
import no.nav.klage.security.TokenIntrospector
import no.nav.klage.security.configureAuthentication
import no.nav.klage.security.parsePreAuthorizedClientIds
import no.nav.klage.service.KabalApiService
import no.nav.klage.service.KafkaClient
import no.nav.klage.service.MockKafkaClient
import no.nav.klage.web.configureRouting
import java.text.SimpleDateFormat
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

fun main(args: Array<String>) {
    EngineMain.main(args)
}

val Application.envKind get() = environment.config.property("ktor.development").getString()
val Application.isDevelopmentMode get() = envKind == "true"
val Application.isProductionMode get() = envKind == "false"

fun Application.module() {
    log.debug("installing modules")
    log.debug("installing content negotiation")
    install(ContentNegotiation) {
        jackson {
            registerModule(JavaTimeModule())
            dateFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSSSS")
        }
    }
    log.debug("installing compression")
    install(Compression) {
        gzip()
    }

    log.debug("installing OpenApi")
    install(OpenApi) {
        schemas {
            generator =
                SchemaGenerator.reflection {
                    overwrite(SchemaGenerator.TypeOverwrites.LocalDateTime())
                    overwrite(SchemaGenerator.TypeOverwrites.LocalDate())
                }
        }
    }

    log.debug("configuring authentication")
    configureAuthentication()

    log.debug("configuring routing")
    configureRouting(naisClusterName = System.getenv("NAIS_CLUSTER_NAME"))

    if (isProductionMode) {
        // first start kafka listener to be ready to consume messages as soon as possible
        launch {
            KafkaClient.startKafkaListener()
        }

        // Register shutdown hook to stop Kafka listener gracefully
        monitor.subscribe(ApplicationStopping) {
            log.debug("Application stopping, shutting down Kafka listener...")
            KafkaClient.stopKafkaListener()
        }

        // then fetch existing behandlinger from kabal api
        try {
            launch {
                withTimeout(Duration.ofMinutes(15).toMillis()) {
                    KabalApiService.fetchAndStoreBehandlinger()
                }
            }
        } catch (e: Exception) {
            log.error("Error fetching behandlinger from Kabal API", e)
            throw e
        }
    } else if (isDevelopmentMode) {
        addMockBehandlinger()
        launch {
            MockKafkaClient.consumeMessages()
        }
    }

    log.debug("Application is running in ${if (isDevelopmentMode) "development/local" else "production"} mode")

//    configureSockets()
}

private fun Application.configureAuthentication() {
    val introspectionEndpoint = System.getenv("NAIS_TOKEN_INTROSPECTION_ENDPOINT")
    val preAuthorizedApps = System.getenv("AZURE_APP_PRE_AUTHORIZED_APPS")
    if (isProductionMode) {
        requireNotNull(introspectionEndpoint) { "NAIS_TOKEN_INTROSPECTION_ENDPOINT is not set" }
        requireNotNull(preAuthorizedApps) { "AZURE_APP_PRE_AUTHORIZED_APPS is not set" }
    }
    // Without Texas (local development) every token is rejected.
    configureAuthentication(
        tokenIntrospector =
            introspectionEndpoint?.let { TexasTokenIntrospector(introspectionEndpoint = it) }
                ?: TokenIntrospector { IntrospectionResult(active = false, error = "No token introspection endpoint") },
        preAuthorizedClientIds = preAuthorizedApps?.let { parsePreAuthorizedClientIds(json = it) }.orEmpty(),
    )
}

private fun addMockBehandlinger() {
//     Add some mock data
    for (i in 1..100) {
        BehandlingRepository.addBehandling(
            Behandling(
                id = UUID.randomUUID(),
                fraNAVEnhet = "4400",
                mottattVedtaksinstans = LocalDate.now(),
                temaId = "1",
                ytelseId = "5",
                typeId = "1",
                mottattKlageinstans = LocalDate.now(),
                avsluttetAvSaksbehandlerDate = LocalDate.now(),
                isAvsluttetAvSaksbehandler = listOf(true, false).random(),
                isTildelt = listOf(true, false).random(),
                tildeltEnhet = "4295",
                frist = LocalDate.now().plusWeeks(4),
                ageKA = (1..20).random(),
                datoSendtMedunderskriver = null,
                hjemmelIdList = listOf("1", "2"),
                modified = LocalDateTime.now(),
                created = LocalDateTime.now(),
                resultat =
                    Behandling.VedtakView(
                        id = UUID.randomUUID(),
                        utfallId = listOf("1", "2", "3").random(),
                        hjemmelIdSet = setOf("FTRL_22_12", "FTRL_22_13"),
                    ),
                sattPaaVent = null,
                sendtTilTrygderetten = null,
                kjennelseMottatt = null,
                feilregistrering = null,
                fagsystemId = "123456789",
                varsletFrist = null,
                tilbakekreving = false,
                previousTildeltEnhet = null,
                previousRegistreringshjemmelIdList = null,
                initiatingSystem = Behandling.InitiatingSystem.KABIN,
            ),
        )
    }
}
