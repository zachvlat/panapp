package com.zachvlat.panapp.data

import com.zachvlat.panapp.core.cache.JsonCache
import com.zachvlat.panapp.core.cache.Resource
import com.zachvlat.panapp.data.model.LeagueStandings
import com.zachvlat.panapp.data.model.StandingParticipant
import com.zachvlat.panapp.data.model.StandingRow
import com.zachvlat.panapp.data.model.Standings
import com.zachvlat.panapp.data.model.StandingsFeed
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import kotlinx.coroutines.flow.Flow

/** Reads the two standings feeds the old Expo app used, straight from Gazzetta. */
class StandingsRepository(
    private val client: HttpClient,
    private val cache: JsonCache,
) {
    fun standings(): Flow<Resource<Standings>> = cache.staleWhileRevalidate("standings", Standings.serializer()) {
        Standings(SOURCES.map { (id, url) ->
            val feed = client.get(url).body<List<StandingsFeed>>().firstOrNull()
            LeagueStandings(id, feed?.body?.participant.orEmpty().map(::toRow))
        })
    }

    private companion object {
        const val BASE = "https://www.gazzetta.gr/gztfeeds/standings/league"
        val SOURCES = listOf(
            "football" to "$BASE/2186",
            "basketball" to "$BASE/151",
        )
    }
}

private fun toRow(participant: StandingParticipant) = StandingRow(
    rank = participant.rank,
    team = participant.teamName.trim(),
    played = participant.columns.firstNotNullOfOrNull { it.mp },
    wins = participant.columns.firstNotNullOfOrNull { it.won },
    draws = participant.columns.firstNotNullOfOrNull { it.draw },
    losses = participant.columns.firstNotNullOfOrNull { it.lost },
    points = participant.columns.firstNotNullOfOrNull { it.pts },
    ours = with(participant.teamName) {
        contains("Παναθηναϊκός", ignoreCase = true) || contains("Panathinaikos", ignoreCase = true)
    },
)
