package no.nav.klage.service

import io.ktor.util.logging.KtorSimpleLogger
import no.nav.klage.domain.Behandling
import no.nav.klage.domain.Behandling.InitiatingSystem.KABAL
import no.nav.klage.domain.BehandlingActiveView
import no.nav.klage.domain.BehandlingFinishedView
import no.nav.klage.domain.BehandlingerActiveResponseView
import no.nav.klage.domain.BehandlingerFinishedResponseView
import no.nav.klage.domain.TRBehandlingActiveView
import no.nav.klage.domain.TRBehandlingFinishedView
import no.nav.klage.domain.TRBehandlingerActiveResponseView
import no.nav.klage.domain.TRBehandlingerFinishedResponseView
import no.nav.klage.domain.VedtakView
import no.nav.klage.kodeverk.Type
import no.nav.klage.kodeverk.Type.BEGJAERING_OM_GJENOPPTAK_FOER_2027
import no.nav.klage.kodeverk.Type.BEGJAERING_OM_GJENOPPTAK_I_TRYGDERETTEN_FOER_2027
import no.nav.klage.kodeverk.Type.BEHANDLING_ETTER_TRYGDERETTEN_OPPHEVET
import no.nav.klage.kodeverk.Type.KLAGE
import no.nav.klage.kodeverk.Type.OMGJOERINGSKRAV
import no.nav.klage.repository.BehandlingRepository
import java.time.temporal.ChronoUnit

private val logger = KtorSimpleLogger("no.nav.klage.service.BehandlingService")

fun getBehandlingListLedige(type: Type): BehandlingerActiveResponseView {
    logger.debug("getBehandlingListLedige")
    val start = System.currentTimeMillis()
    val behandlingList = BehandlingRepository.getBehandlingListCopyForReadOnly()

    val behandlingViewList =
        behandlingList
            .filter { behandling ->
                behandling.feilregistrering == null &&
                    !behandling.isAvsluttetAvSaksbehandler &&
                    !behandling.isTildelt &&
                    behandling.typeId == type.id
            }.map { it.toActiveView() }

    logger.debug("Fetched ${behandlingViewList.size} ledige behandlinger with type $type in ${System.currentTimeMillis() - start} ms")

    return BehandlingerActiveResponseView(
        behandlinger = behandlingViewList,
        total = behandlingViewList.size,
    )
}

fun getTRBehandlingListLedige(type: Type): TRBehandlingerActiveResponseView {
    logger.debug("getTRBehandlingListLedige")
    val start = System.currentTimeMillis()
    val behandlingList = BehandlingRepository.getBehandlingListCopyForReadOnly()

    val behandlingViewList =
        behandlingList
            .filter { behandling ->
                behandling.feilregistrering == null &&
                    !behandling.isAvsluttetAvSaksbehandler &&
                    !behandling.isTildelt &&
                    behandling.typeId == type.id
            }.map { it.toTRActiveView() }

    logger.debug("Fetched ${behandlingViewList.size} ledige behandlinger with type ${type.id} in ${System.currentTimeMillis() - start} ms")

    return TRBehandlingerActiveResponseView(
        behandlinger = behandlingViewList,
        total = behandlingViewList.size,
    )
}

fun getBehandlingListTildelte(type: Type): BehandlingerActiveResponseView {
    logger.debug("getBehandlingListTildelte")
    val start = System.currentTimeMillis()
    val behandlingList = BehandlingRepository.getBehandlingListCopyForReadOnly()

    val behandlingViewList =
        behandlingList
            .filter { behandling ->
                behandling.feilregistrering == null &&
                    !behandling.isAvsluttetAvSaksbehandler &&
                    behandling.isTildelt &&
                    behandling.typeId == type.id
            }.map { it.toActiveView() }

    logger.debug("Fetched ${behandlingViewList.size} tildelte behandlinger with type $type in ${System.currentTimeMillis() - start} ms")

    return BehandlingerActiveResponseView(
        behandlinger = behandlingViewList,
        total = behandlingViewList.size,
    )
}

fun getTRBehandlingListTildelte(type: Type): TRBehandlingerActiveResponseView {
    logger.debug("getTRBehandlingListTildelte")
    val start = System.currentTimeMillis()
    val behandlingList = BehandlingRepository.getBehandlingListCopyForReadOnly()

    val behandlingViewList =
        behandlingList
            .filter { behandling ->
                behandling.feilregistrering == null &&
                    !behandling.isAvsluttetAvSaksbehandler &&
                    behandling.isTildelt &&
                    behandling.typeId == type.id
            }.map { it.toTRActiveView() }

    logger.debug(
        "Fetched ${behandlingViewList.size} tildelte behandlinger with type ${type.id} in ${System.currentTimeMillis() - start} ms",
    )

    return TRBehandlingerActiveResponseView(
        behandlinger = behandlingViewList,
        total = behandlingViewList.size,
    )
}

fun getBehandlingListFerdigstilte(type: Type): BehandlingerFinishedResponseView {
    logger.debug("getBehandlingListFerdigstilte")
    val start = System.currentTimeMillis()
    val behandlingList = BehandlingRepository.getBehandlingListCopyForReadOnly()

    val behandlingViewList =
        behandlingList
            .filter { behandling ->
                behandling.feilregistrering == null &&
                    behandling.isAvsluttetAvSaksbehandler &&
                    behandling.typeId == type.id
            }.map {
                BehandlingFinishedView(
                    id = it.id.toString(),
                    ytelseId = it.ytelseId,
                    typeId = it.typeId,
                    avsluttetAvSaksbehandlerDate = it.avsluttetAvSaksbehandlerDate!!,
                    tildeltEnhet = it.tildeltEnhet!!,
                    frist = it.frist,
                    ageKA = it.ageKA,
                    innsendingshjemmelIdList = it.hjemmelIdList,
                    created = it.created,
                    mottattKlageinstans = it.mottattKlageinstans,
                    resultat =
                        VedtakView(
                            utfallId = it.resultat?.utfallId!!,
                            registreringshjemmelIdList = it.resultat.hjemmelIdSet.toList(),
                        ),
                    varsletFrist = it.varsletFrist,
                    tilbakekreving = it.tilbakekreving,
                    behandlingstid = it.getBehandlingstid(),
                )
            }
    logger.debug("Fetched ${behandlingViewList.size} finished behandlinger with type $type in ${System.currentTimeMillis() - start} ms")
    return BehandlingerFinishedResponseView(
        behandlinger = behandlingViewList,
        total = behandlingViewList.size,
    )
}

private fun Behandling.getBehandlingstid(): Int {
    if (this.avsluttetAvSaksbehandlerDate == null) error("Behandling is not finished")
    val type = Type.of(this.typeId)
    return when (type) {
        KLAGE, OMGJOERINGSKRAV, BEGJAERING_OM_GJENOPPTAK_FOER_2027, BEHANDLING_ETTER_TRYGDERETTEN_OPPHEVET,
        Type.BEGJAERING_OM_GJENOPPTAK_ETTER_2027, Type.ANKE_ETTER_2027,
        -> {
            ChronoUnit.DAYS.between(this.mottattKlageinstans, this.avsluttetAvSaksbehandlerDate).toInt()
        }

        Type.ANKE_I_TRYGDERETTEN_FOER_2027, BEGJAERING_OM_GJENOPPTAK_I_TRYGDERETTEN_FOER_2027, Type.ANKE_I_TRYGDERETTEN_ETTER_2027,
        Type.BEGJAERING_OM_GJENOPPTAK_I_TRYGDERETTEN_ETTER_2027,
        -> {
            val endDate = this.kjennelseMottatt?.toLocalDate() ?: this.avsluttetAvSaksbehandlerDate
            ChronoUnit.DAYS.between(this.sendtTilTrygderetten!!.toLocalDate(), endDate).toInt()
        }

        Type.ANKE_FOER_2027 -> {
            val startDate = if (this.initiatingSystem == KABAL) this.created.toLocalDate() else this.mottattKlageinstans
            ChronoUnit.DAYS.between(startDate, this.avsluttetAvSaksbehandlerDate).toInt()
        }

        else -> {
            error("Behandling type is not implemented.")
        }
    }
}

fun getTRBehandlingListFerdigstilte(type: Type): TRBehandlingerFinishedResponseView {
    logger.debug("getTRBehandlingListFerdigstilte")
    val start = System.currentTimeMillis()
    val behandlingList = BehandlingRepository.getBehandlingListCopyForReadOnly()

    val behandlingViewList =
        behandlingList
            .filter { behandling ->
                behandling.feilregistrering == null &&
                    behandling.isAvsluttetAvSaksbehandler &&
                    behandling.typeId == type.id
            }.map {
                TRBehandlingFinishedView(
                    id = it.id.toString(),
                    ytelseId = it.ytelseId,
                    typeId = it.typeId,
                    avsluttetAvSaksbehandlerDate = it.avsluttetAvSaksbehandlerDate!!,
                    tildeltEnhet = it.previousTildeltEnhet ?: it.tildeltEnhet!!,
                    ageKA = it.ageKA,
                    innsendingshjemmelIdList = it.hjemmelIdList,
                    created = it.created,
                    mottattKlageinstans = it.mottattKlageinstans,
                    resultat =
                        if (it.resultat?.utfallId != null && it.kjennelseMottatt != null) {
                            VedtakView(
                                utfallId = it.resultat.utfallId,
                                registreringshjemmelIdList = it.resultat.hjemmelIdSet.toList(),
                            )
                        } else {
                            null
                        },
                    tilbakekreving = it.tilbakekreving,
                    previousRegistreringshjemmelIdList = it.previousRegistreringshjemmelIdList,
                    sendtTilTR = it.sendtTilTrygderetten!!.toLocalDate(),
                    mottattFraTR = it.kjennelseMottatt?.toLocalDate(),
                    behandlingstid = it.getBehandlingstid(),
                )
            }
    logger.debug(
        "Fetched ${behandlingViewList.size} finished behandlinger with type ${type.id} in ${System.currentTimeMillis() - start} ms",
    )
    return TRBehandlingerFinishedResponseView(
        behandlinger = behandlingViewList,
        total = behandlingViewList.size,
    )
}

fun Behandling.toActiveView(): BehandlingActiveView =
    BehandlingActiveView(
        id = this.id.toString(),
        ytelseId = this.ytelseId,
        typeId = this.typeId,
        isTildelt = this.isTildelt,
        tildeltEnhet = this.tildeltEnhet,
        frist = this.frist,
        ageKA = this.ageKA,
        innsendingshjemmelIdList = this.hjemmelIdList,
        created = this.created,
        mottattKlageinstans = this.mottattKlageinstans,
        sattPaaVentReasonId = this.sattPaaVent?.reasonId,
        varsletFrist = this.varsletFrist,
        tilbakekreving = this.hjemmelIdList.isTilbakekreving(),
    )

fun Behandling.toTRActiveView(): TRBehandlingActiveView =
    TRBehandlingActiveView(
        id = this.id.toString(),
        ytelseId = this.ytelseId,
        typeId = this.typeId,
        isTildelt = this.isTildelt,
        tildeltEnhet = this.previousTildeltEnhet ?: this.tildeltEnhet,
        ageKA = this.ageKA,
        innsendingshjemmelIdList = this.hjemmelIdList,
        created = this.created,
        mottattKlageinstans = this.mottattKlageinstans,
        sattPaaVentReasonId = this.sattPaaVent?.reasonId,
        tilbakekreving = this.hjemmelIdList.isTilbakekreving(),
        previousRegistreringshjemmelIdList = this.previousRegistreringshjemmelIdList,
        sendtTilTR = this.sendtTilTrygderetten!!.toLocalDate(),
    )

private fun List<String>.isTilbakekreving(): Boolean {
    val tilbakekrevinghjemler =
        setOf(
            "FTRL_22_15_TILBAKEKREVING",
            "FTRL_22_15_TILBAKEKREVING_DOEDSBO",
            "1000.022.015",
            "FTRL_22_15_1_1",
            "FTRL_22_15_1_2",
            "FTRL_22_15_2",
            "FTRL_22_15_4",
            "FTRL_22_15_5",
            "FTRL_22_15_6",
            "FTRL_22_17A",
            "FTRL_4_28",
            "596",
            "614",
            "706",
        )
    return this.any { it in tilbakekrevinghjemler }
}
