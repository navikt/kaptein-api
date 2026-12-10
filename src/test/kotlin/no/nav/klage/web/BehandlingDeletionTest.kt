package no.nav.klage.web

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import io.github.smiley4.ktoropenapi.OpenApi
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.install
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import no.nav.klage.domain.Behandling
import no.nav.klage.repository.BehandlingRepository
import no.nav.klage.security.IntrospectionResult
import no.nav.klage.security.TokenIntrospector
import no.nav.klage.security.configureAuthentication
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

class BehandlingDeletionTest {
    companion object {
        private const val KAPTEIN_CLIENT_ID = "kaptein-client-id"
        private const val VALID_TOKEN = "valid"
        private const val INVALID_TOKEN = "invalid"
        private const val OTHER_APP_TOKEN = "other-app"
        private const val DELETION_PATH = "/behandlinger"
    }

    private val fakeTexas =
        TokenIntrospector { token ->
            when (token) {
                VALID_TOKEN -> IntrospectionResult(active = true, azp = KAPTEIN_CLIENT_ID)
                OTHER_APP_TOKEN -> IntrospectionResult(active = true, azp = "unknown-client")
                else -> IntrospectionResult(active = false)
            }
        }

    private fun deletionTest(
        naisClusterName: String?,
        block: suspend ApplicationTestBuilder.() -> Unit,
    ) = testApplication {
        application {
            install(OpenApi)
            configureAuthentication(
                tokenIntrospector = fakeTexas,
                preAuthorizedClientIds = setOf(KAPTEIN_CLIENT_ID),
            )
            configureRouting(naisClusterName = naisClusterName)
        }
        block()
    }

    @Test
    fun `deletes behandling and keeps other rows`() =
        deletionTest("dev-gcp") {
            val id = UUID.randomUUID()
            val otherId = UUID.randomUUID()
            BehandlingRepository.addBehandling(behandling(id))
            BehandlingRepository.addBehandling(behandling(otherId))
            try {
                val response =
                    client.delete("$DELETION_PATH/$id") {
                        header(key = HttpHeaders.Authorization, value = "Bearer $VALID_TOKEN")
                    }

                assertThat(response.status).isEqualTo(HttpStatusCode.NoContent)
                assertThat(response.bodyAsText()).isEmpty()
                assertThat(storedIds()).contains(otherId).doesNotContain(id)
                val repeatedResponse =
                    client.delete("$DELETION_PATH/$id") { header(key = HttpHeaders.Authorization, value = "Bearer $VALID_TOKEN") }
                assertThat(repeatedResponse.status).isEqualTo(HttpStatusCode.NotFound)
            } finally {
                BehandlingRepository.removeBehandling(id)
                BehandlingRepository.removeBehandling(otherId)
            }
        }

    @Test
    fun `returns bad request for invalid UUID`() =
        deletionTest("dev-gcp") {
            val response =
                client.delete("$DELETION_PATH/not-a-uuid") {
                    header(key = HttpHeaders.Authorization, value = "Bearer $VALID_TOKEN")
                }

            assertThat(response.status).isEqualTo(HttpStatusCode.BadRequest)
        }

    @Test
    fun `requires an accepted token and leaves behandling unchanged`() =
        deletionTest("dev-gcp") {
            val id = UUID.randomUUID()
            BehandlingRepository.addBehandling(behandling(id))
            try {
                val missingTokenResponse = client.delete("$DELETION_PATH/$id")
                val rejectedTokenResponse =
                    client.delete("$DELETION_PATH/$id") {
                        header(key = HttpHeaders.Authorization, value = "Bearer $INVALID_TOKEN")
                    }
                val otherAppResponse =
                    client.delete("$DELETION_PATH/$id") { header(key = HttpHeaders.Authorization, value = "Bearer $OTHER_APP_TOKEN") }

                assertThat(missingTokenResponse.status).isEqualTo(HttpStatusCode.Unauthorized)
                assertThat(rejectedTokenResponse.status).isEqualTo(HttpStatusCode.Unauthorized)
                assertThat(otherAppResponse.status).isEqualTo(HttpStatusCode.Unauthorized)
                assertThat(storedIds()).contains(id)
            } finally {
                BehandlingRepository.removeBehandling(id)
            }
        }

    @Test
    fun `deletion route is only present in dev routing and OpenAPI`() {
        listOf("prod-gcp", null, "DEV-GCP", " dev-gcp").forEach { clusterName ->
            deletionTest(clusterName) {
                val response =
                    client.delete("$DELETION_PATH/${UUID.randomUUID()}") {
                        header(key = HttpHeaders.Authorization, value = "Bearer $VALID_TOKEN")
                    }
                val apiJson = client.get("/api.json").bodyAsText()

                assertThat(response.status).isEqualTo(HttpStatusCode.NotFound)
                assertThat(jacksonObjectMapper().readTree(apiJson)["paths"].has("$DELETION_PATH/{behandlingId}")).isFalse()
            }
        }

        deletionTest("dev-gcp") {
            val apiJson = jacksonObjectMapper().readTree(client.get("/api.json").bodyAsText())
            val deleteOperation = apiJson["paths"]["$DELETION_PATH/{behandlingId}"]["delete"]

            assertThat(deleteOperation).isNotNull
        }
    }

    private fun storedIds(): List<UUID> = BehandlingRepository.getBehandlingListCopyForReadOnly().map { it.id }

    private fun behandling(id: UUID) =
        Behandling(
            id = id,
            fraNAVEnhet = "4400",
            mottattVedtaksinstans = LocalDate.parse("2024-01-01"),
            temaId = "1",
            ytelseId = "5",
            typeId = "1",
            mottattKlageinstans = LocalDate.parse("2024-01-01"),
            avsluttetAvSaksbehandlerDate = null,
            isAvsluttetAvSaksbehandler = false,
            isTildelt = false,
            tildeltEnhet = null,
            frist = null,
            ageKA = 1,
            datoSendtMedunderskriver = null,
            hjemmelIdList = emptyList(),
            modified = LocalDateTime.parse("2024-01-01T00:00:00"),
            created = LocalDateTime.parse("2024-01-01T00:00:00"),
            resultat = null,
            sattPaaVent = null,
            sendtTilTrygderetten = null,
            kjennelseMottatt = null,
            feilregistrering = null,
            fagsystemId = "test-$id",
            varsletFrist = null,
            tilbakekreving = false,
            previousTildeltEnhet = null,
            previousRegistreringshjemmelIdList = null,
            initiatingSystem = Behandling.InitiatingSystem.KABIN,
        )
}
