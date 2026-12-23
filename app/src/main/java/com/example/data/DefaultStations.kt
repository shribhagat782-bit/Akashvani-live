package com.example.data

object DefaultStations {
    const val REMOTE_JSON_URL =
        "https://raw.githubusercontent.com/shribhagat782-bit/Json_data/main/akashvani_stations_v2.json"

    val list: List<RadioStation> = listOf(
        RadioStation("cg_1", "Ambikapur", "CHHATTISGARH", "https://air.pc.cdn.bitgravity.com/air/live/pbaudio086/playlist.m3u8"),
        RadioStation("cg_2", "Bilaspur", "CHHATTISGARH", "https://radio.wavespb.com/live/10dd6162d75fb6a4/10dd6162d75fb6a4.m3u8"),
        RadioStation("cg_3", "Jagdalpur", "CHHATTISGARH", "https://air.pc.cdn.bitgravity.com/air/live/pbaudio201/playlist.m3u8"),
        RadioStation("cg_4", "Raigarh", "CHHATTISGARH", "https://air.pc.cdn.bitgravity.com/air/live/pbaudio196/playlist.m3u8"),
        RadioStation("cg_5", "Chhattisgarh", "CHHATTISGARH", "https://radio.wavespb.com/live/5ed52a2deec8534e/5ed52a2deec8534e.m3u8"),
        RadioStation("cg_6", "Raipur", "CHHATTISGARH", "https://radio.wavespb.com/live/5ed52a2deec8534e/5ed52a2deec8534e.m3u8"),
        RadioStation("cg_7", "Saraipali", "CHHATTISGARH", "https://air.pc.cdn.bitgravity.com/air/live/pbaudio279/playlist.m3u8"),
        RadioStation("an_1", "Port Blair", "ANDAMAN NICOBAR", "https://air.pc.cdn.bitgravity.com/air/live/pbaudio009/playlist.m3u8"),
        RadioStation("an_2", "Vividh Bharati Vijayapuram", "ANDAMAN NICOBAR", "https://radio.wavespb.com/live/146ed6ec6dea5a24/146ed6ec6dea5a24.m3u8"),
        RadioStation("mp_1", "Indore", "MADHYA PRADESH", "https://air.pc.cdn.bitgravity.com/air/live/pbaudio045/playlist.m3u8"),
        RadioStation("mp_2", "Bhopal", "MADHYA PRADESH", "https://air.pc.cdn.bitgravity.com/air/live/pbaudio022/playlist.m3u8"),
        RadioStation("mp_3", "Gwalior", "MADHYA PRADESH", "https://air.pc.cdn.bitgravity.com/air/live/pbaudio043/playlist.m3u8"),
        RadioStation("up_1", "Lucknow", "UTTAR PRADESH", "https://air.pc.cdn.bitgravity.com/air/live/pbaudio055/playlist.m3u8"),
        RadioStation("up_2", "Varanasi", "UTTAR PRADESH", "https://air.pc.cdn.bitgravity.com/air/live/pbaudio056/playlist.m3u8"),
        RadioStation("up_3", "Prayagraj", "UTTAR PRADESH", "https://air.pc.cdn.bitgravity.com/air/live/pbaudio057/playlist.m3u8"),
        RadioStation("nat_1", "Live News 24x7", "NATIONAL", "https://d3r9rhourdc02u.cloudfront.net/assets/radio/airdelhi01/air001_Auto.m3u8"),
        RadioStation("del_1", "FM Gold Delhi", "DELHI", "https://d3r9rhourdc02u.cloudfront.net/assets/radio/airdelhi03/air003_Auto.m3u8")
    )

    fun cleanStationName(raw: String, index: Int): String {
        val cleaned = raw
            .replace(Regex("Akashvani\\s+|Akashwani\\s+|VBS\\s+", RegexOption.IGNORE_CASE), "")
            .trim()
        return cleaned.ifEmpty { "Station ${index + 1}" }
    }

    fun groupByState(stations: List<RadioStation>): List<Pair<String, List<RadioStation>>> {
        val grouped = stations.groupBy { it.state.uppercase().trim() }
        return grouped.entries
            .sortedWith { a, b ->
                val aCg = a.key == "CHHATTISGARH" || a.key == "CHHATISGARH"
                val bCg = b.key == "CHHATTISGARH" || b.key == "CHHATISGARH"
                when {
                    aCg && !bCg -> -1
                    !aCg && bCg -> 1
                    else -> a.key.compareTo(b.key)
                }
            }
            .map { it.key to it.value }
    }
}
