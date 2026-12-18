package com.mamxanh.shared.data.sql

import com.mamxanh.shared.model.FertilizerTier
import com.mamxanh.shared.model.GROWTH_ELIXIR_ID
import com.mamxanh.shared.model.SUNLIGHT_DEW_ID
import com.mamxanh.shared.model.TreeGrowthState
import com.mamxanh.shared.model.WateringCanTier
import com.mamxanh.shared.model.catalog
import com.mamxanh.shared.model.lifecycleProfiles

data class ProgressionProfile(
    val coins: Int = 0,
    val equippedCan: String = "can_basic",
    val starterSpecies: String = "",
    val freeSeedAvailable: Boolean = false,
    val onboarded: Boolean = true,
    val selectedHomeTreeId: Long = 0L,
)

data class ProgressionPlot(
    val id: Int,
    val unlocked: Boolean,
    val treeId: Long? = null,
)

data class ProgressionTree(
    val id: Long,
    val speciesId: String,
    val name: String,
    val planted: String,
    val birthAt: Long = 0L,
    val zone: String = "UTC",
    val simAt: Long = 0L,
    val growthUnits: Long = 0L,
    val growthDays: Int = 0,
    val growthDay: String = "",
    val dayUnits: Long = 0L,
    val wateredUntil: Long = 0L,
    val lastWateredAt: Long = 0L,
    val fertilizerId: String = "",
    val fertilizerEndsAt: Long = 0L,
    val lastFertilizedAt: Long = 0L,
    val neglectMillis: Long = 0L,
    val state: String = TreeGrowthState.GROWING.name,
    val maturedAt: Long = 0L,
    val deathAt: Long = 0L,
    val freeStarter: Boolean = false,
    val boosterEndsAt: List<Long> = emptyList(),
)

data class ProgressionSpeciesRecord(
    val speciesId: String,
    val discoveredAt: Long = 0L,
    val highestStage: Int = -1,
    val firstPlanted: Long = 0L,
    val firstMatured: Long = 0L,
    val flourished: Int = 0,
)

data class ProgressionReward(
    val id: String,
    val at: Long,
    val sku: String,
)

data class ProgressionAchievement(
    val id: String,
    val at: Long,
    val source: String,
)

data class ProgressionBackup(
    val schemaVersion: Int = 1,
    val appVersion: String = "1.0",
    val createdAt: Long = 0L,
    val profile: ProgressionProfile = ProgressionProfile(),
    val unlockedSections: List<Int> = listOf(1),
    val plots: List<ProgressionPlot> = emptyList(),
    val trees: List<ProgressionTree> = emptyList(),
    val inventory: Map<String, Int> = emptyMap(),
    val collection: List<ProgressionSpeciesRecord> = emptyList(),
    val collectionRewards: List<ProgressionReward> = emptyList(),
    val achievements: List<ProgressionAchievement> = emptyList(),
)

/** Compact encoded (.htsave) + JSON codec (<10 KB for a full garden) with SHA-256 tamper protection. */
object ProgressionBackupCodec {
    const val SCHEMA_VERSION = 1
    const val MAX_BYTES = 256 * 1024
    private val MAGIC = "HTSAVE1".encodeToByteArray()
    private val MASK_SALT = "HabiTree-Progression-v1".encodeToByteArray()
    private const val HEADER_BYTES = 7 + 1 + 32

    fun isEncodedSave(bytes: ByteArray): Boolean =
        bytes.size > HEADER_BYTES &&
            MAGIC.indices.all { bytes[it] == MAGIC[it] } &&
            bytes[7] == 1.toByte()

    fun isProgressionJson(bytes: ByteArray): Boolean {
        var i = 0
        while (i < bytes.size && (bytes[i] == ' '.code.toByte() || bytes[i] == '\n'.code.toByte() || bytes[i] == '\r'.code.toByte() || bytes[i] == '\t'.code.toByte())) {
            i++
        }
        return i < bytes.size && bytes[i] == '{'.code.toByte()
    }

    fun isProgressionPayload(bytes: ByteArray): Boolean = isEncodedSave(bytes) || isProgressionJson(bytes)

    /** Encodes as unreadable binary .htsave (HTSAVE1 + version + 32-byte SHA-256 + XOR-masked compact JSON). */
    fun encode(backup: ProgressionBackup): ByteArray {
        val plain = encodeJson(backup)
        val digestHex = BackupDigest.sha256(plain)
        val digestBytes = hexToBytes(digestHex)
        val out = ByteArray(HEADER_BYTES + plain.size)
        MAGIC.copyInto(out, 0)
        out[7] = 1.toByte()
        digestBytes.copyInto(out, 8)
        for (i in plain.indices) {
            val mask = digestBytes[i % digestBytes.size].toInt() xor MASK_SALT[i % MASK_SALT.size].toInt() xor ((i * 31 + 17) and 0xFF)
            out[HEADER_BYTES + i] = (plain[i].toInt() xor mask).toByte()
        }
        require(out.size <= MAX_BYTES) { "Progression backup exceeds size limit" }
        return out
    }

    /** Encodes as plain compact UTF-8 JSON (still accepted by decode for testing/interchange). */
    fun encodeJson(backup: ProgressionBackup): ByteArray {
        val sb = StringBuilder(2048)

        fun str(v: String) {
            sb.append('"')
            for (ch in v) {
                when (ch) {
                    '"' -> sb.append("\\\"")
                    '\\' -> sb.append("\\\\")
                    '\n' -> sb.append("\\n")
                    '\r' -> sb.append("\\r")
                    '\t' -> sb.append("\\t")
                    else -> {
                        if (ch.code < 0x20) {
                            sb.append("\\u")
                            sb.append(ch.code.toString(16).padStart(4, '0'))
                        } else {
                            sb.append(ch)
                        }
                    }
                }
            }
            sb.append('"')
        }

        sb.append("{\"v\":")
        sb.append(backup.schemaVersion)
        sb.append(",\"app\":")
        str(backup.appVersion)
        sb.append(",\"at\":")
        sb.append(backup.createdAt)

        // Profile
        sb.append(",\"p\":{\"c\":")
        sb.append(backup.profile.coins)
        sb.append(",\"can\":")
        str(backup.profile.equippedCan)
        if (backup.profile.starterSpecies.isNotEmpty()) {
            sb.append(",\"st\":")
            str(backup.profile.starterSpecies)
        }
        if (backup.profile.freeSeedAvailable) sb.append(",\"fs\":1")
        sb.append(",\"ob\":")
        sb.append(if (backup.profile.onboarded) 1 else 0)
        if (backup.profile.selectedHomeTreeId > 0L) {
            sb.append(",\"home\":")
            sb.append(backup.profile.selectedHomeTreeId)
        }
        sb.append('}')

        // Unlocked sections
        sb.append(",\"sec\":[")
        backup.unlockedSections.forEachIndexed { idx, s ->
            if (idx > 0) sb.append(',')
            sb.append(s)
        }
        sb.append(']')

        // Plots (only unlocked or occupied plots to keep file tiny)
        sb.append(",\"pl\":[")
        var firstPlot = true
        backup.plots.filter { it.unlocked || it.treeId != null }.forEach { pl ->
            if (!firstPlot) sb.append(',')
            firstPlot = false
            sb.append('[')
            sb.append(pl.id)
            sb.append(',')
            sb.append(if (pl.unlocked) 1 else 0)
            if (pl.treeId != null) {
                sb.append(',')
                sb.append(pl.treeId)
            }
            sb.append(']')
        }
        sb.append(']')

        // Trees (compact object omitting zero defaults)
        sb.append(",\"tr\":[")
        backup.trees.forEachIndexed { idx, t ->
            if (idx > 0) sb.append(',')
            sb.append("{\"id\":")
            sb.append(t.id)
            sb.append(",\"sp\":")
            str(t.speciesId)
            sb.append(",\"n\":")
            str(t.name)
            sb.append(",\"pl\":")
            str(t.planted)
            if (t.birthAt > 0L) sb.append(",\"ba\":").append(t.birthAt)
            if (t.zone.isNotEmpty() && t.zone != "UTC") {
                sb.append(",\"z\":")
                str(t.zone)
            }
            if (t.simAt > 0L) sb.append(",\"sa\":").append(t.simAt)
            if (t.growthUnits > 0L) sb.append(",\"gu\":").append(t.growthUnits)
            if (t.growthDays > 0) sb.append(",\"gd\":").append(t.growthDays)
            if (t.growthDay.isNotEmpty()) {
                sb.append(",\"gday\":")
                str(t.growthDay)
            }
            if (t.dayUnits > 0L) sb.append(",\"du\":").append(t.dayUnits)
            if (t.wateredUntil > 0L) sb.append(",\"wu\":").append(t.wateredUntil)
            if (t.lastWateredAt > 0L) sb.append(",\"lw\":").append(t.lastWateredAt)
            if (t.fertilizerId.isNotEmpty()) {
                sb.append(",\"fid\":")
                str(t.fertilizerId)
            }
            if (t.fertilizerEndsAt > 0L) sb.append(",\"fe\":").append(t.fertilizerEndsAt)
            if (t.lastFertilizedAt > 0L) sb.append(",\"lf\":").append(t.lastFertilizedAt)
            if (t.neglectMillis > 0L) sb.append(",\"ng\":").append(t.neglectMillis)
            if (t.state != TreeGrowthState.GROWING.name) {
                sb.append(",\"st\":")
                str(t.state)
            }
            if (t.maturedAt > 0L) sb.append(",\"ma\":").append(t.maturedAt)
            if (t.deathAt > 0L) sb.append(",\"da\":").append(t.deathAt)
            if (t.freeStarter) sb.append(",\"fs\":1")
            if (t.boosterEndsAt.isNotEmpty()) {
                sb.append(",\"b\":[")
                t.boosterEndsAt.forEachIndexed { bi, ts ->
                    if (bi > 0) sb.append(',')
                    sb.append(ts)
                }
                sb.append(']')
            }
            sb.append('}')
        }
        sb.append(']')

        // Inventory (only positive quantities)
        sb.append(",\"inv\":{")
        var firstInv = true
        backup.inventory.entries.sortedBy { it.key }.forEach { (k, v) ->
            if (v > 0) {
                if (!firstInv) sb.append(',')
                firstInv = false
                str(k)
                sb.append(':')
                sb.append(v)
            }
        }
        sb.append('}')

        // Collection (species_records)
        sb.append(",\"col\":[")
        backup.collection.forEachIndexed { idx, r ->
            if (idx > 0) sb.append(',')
            sb.append('[')
            str(r.speciesId)
            sb.append(',').append(r.highestStage)
            sb.append(',').append(r.flourished)
            sb.append(',').append(r.discoveredAt)
            sb.append(',').append(r.firstPlanted)
            sb.append(',').append(r.firstMatured)
            sb.append(']')
        }
        sb.append(']')

        // Collection rewards
        if (backup.collectionRewards.isNotEmpty()) {
            sb.append(",\"cr\":[")
            backup.collectionRewards.forEachIndexed { idx, r ->
                if (idx > 0) sb.append(',')
                sb.append('[')
                str(r.id)
                sb.append(',').append(r.at).append(',')
                str(r.sku)
                sb.append(']')
            }
            sb.append(']')
        }

        // Achievements
        if (backup.achievements.isNotEmpty()) {
            sb.append(",\"ach\":[")
            backup.achievements.forEachIndexed { idx, a ->
                if (idx > 0) sb.append(',')
                sb.append('[')
                str(a.id)
                sb.append(',').append(a.at).append(',')
                str(a.source)
                sb.append(']')
            }
            sb.append(']')
        }

        sb.append('}')
        val bytes = sb.toString().encodeToByteArray()
        require(bytes.size <= MAX_BYTES) { "Progression backup exceeds size limit" }
        return bytes
    }

    @Suppress("UNCHECKED_CAST")
    fun decode(bytes: ByteArray): ProgressionBackup {
        require(bytes.size in 2..MAX_BYTES) { "Invalid progression backup size" }
        val jsonBytes =
            if (isEncodedSave(bytes)) {
                val digestBytes = bytes.copyOfRange(8, HEADER_BYTES)
                val plain = ByteArray(bytes.size - HEADER_BYTES)
                for (i in plain.indices) {
                    val mask = digestBytes[i % digestBytes.size].toInt() xor MASK_SALT[i % MASK_SALT.size].toInt() xor ((i * 31 + 17) and 0xFF)
                    plain[i] = (bytes[HEADER_BYTES + i].toInt() xor mask).toByte()
                }
                val expectedHex = bytesToHex(digestBytes)
                require(BackupDigest.sha256(plain) == expectedHex) { "Progression backup checksum mismatch" }
                plain
            } else {
                bytes
            }
        val text = jsonBytes.decodeToString(throwOnInvalidSequence = true)
        val root = MiniJsonParser(text).parseObject()
        val version = root.int("v")
        require(version == SCHEMA_VERSION) { "Unsupported progression backup schema: $version" }
        val app = root.str("app", "1.0")
        val createdAt = root.long("at", 0L)

        val p = root.obj("p") ?: emptyMap()
        val profile =
            ProgressionProfile(
                coins = p.int("c", 0).coerceAtLeast(0),
                equippedCan = p.str("can", "can_basic"),
                starterSpecies = p.str("st", ""),
                freeSeedAvailable = p.int("fs", 0) == 1,
                onboarded = p.int("ob", 1) == 1,
                selectedHomeTreeId = p.long("home", 0L),
            )

        val sections =
            root.list("sec").map { (it as Number).toInt() }.distinct().sorted().ifEmpty { listOf(1) }

        val plots =
            root.list("pl").map { entry ->
                val arr = entry as List<Any?>
                require(arr.size in 2..3) { "Invalid plot entry" }
                ProgressionPlot(
                    id = (arr[0] as Number).toInt(),
                    unlocked = (arr[1] as Number).toInt() == 1,
                    treeId = if (arr.size >= 3 && arr[2] != null) (arr[2] as Number).toLong() else null,
                )
            }

        val trees =
            root.list("tr").map { entry ->
                val o = entry as Map<String, Any?>
                ProgressionTree(
                    id = o.long("id"),
                    speciesId = o.str("sp"),
                    name = o.str("n"),
                    planted = o.str("pl", ""),
                    birthAt = o.long("ba", 0L),
                    zone = o.str("z", "UTC"),
                    simAt = o.long("sa", 0L),
                    growthUnits = o.long("gu", 0L),
                    growthDays = o.int("gd", 0),
                    growthDay = o.str("gday", ""),
                    dayUnits = o.long("du", 0L),
                    wateredUntil = o.long("wu", 0L),
                    lastWateredAt = o.long("lw", 0L),
                    fertilizerId = o.str("fid", ""),
                    fertilizerEndsAt = o.long("fe", 0L),
                    lastFertilizedAt = o.long("lf", 0L),
                    neglectMillis = o.long("ng", 0L),
                    state = o.str("st", TreeGrowthState.GROWING.name),
                    maturedAt = o.long("ma", 0L),
                    deathAt = o.long("da", 0L),
                    freeStarter = o.int("fs", 0) == 1,
                    boosterEndsAt = o.list("b").map { (it as Number).toLong() },
                )
            }

        val invObj = root.obj("inv") ?: emptyMap()
        val inventory =
            invObj.entries
                .associate { (k, v) -> k to (v as Number).toInt().coerceAtLeast(0) }
                .filterValues { it > 0 }

        val collection =
            root.list("col").map { entry ->
                val arr = entry as List<Any?>
                require(arr.size == 6) { "Invalid collection entry" }
                ProgressionSpeciesRecord(
                    speciesId = arr[0] as String,
                    highestStage = (arr[1] as Number).toInt(),
                    flourished = (arr[2] as Number).toInt(),
                    discoveredAt = (arr[3] as Number).toLong(),
                    firstPlanted = (arr[4] as Number).toLong(),
                    firstMatured = (arr[5] as Number).toLong(),
                )
            }

        val rewards =
            root.list("cr").map { entry ->
                val arr = entry as List<Any?>
                require(arr.size == 3) { "Invalid collection reward entry" }
                ProgressionReward(
                    id = arr[0] as String,
                    at = (arr[1] as Number).toLong(),
                    sku = arr[2] as String,
                )
            }

        val achievements =
            root.list("ach").map { entry ->
                val arr = entry as List<Any?>
                require(arr.size == 3) { "Invalid achievement entry" }
                ProgressionAchievement(
                    id = arr[0] as String,
                    at = (arr[1] as Number).toLong(),
                    source = arr[2] as String,
                )
            }

        return ProgressionBackup(
            schemaVersion = version,
            appVersion = app,
            createdAt = createdAt,
            profile = profile,
            unlockedSections = sections,
            plots = plots,
            trees = trees,
            inventory = inventory,
            collection = collection,
            collectionRewards = rewards,
            achievements = achievements,
        )
    }

    private fun Map<String, Any?>.str(
        key: String,
        default: String = "",
    ): String = (this[key] as? String) ?: default

    private fun Map<String, Any?>.int(
        key: String,
        default: Int = 0,
    ): Int = (this[key] as? Number)?.toInt() ?: default

    private fun Map<String, Any?>.long(
        key: String,
        default: Long = 0L,
    ): Long = (this[key] as? Number)?.toLong() ?: default

    @Suppress("UNCHECKED_CAST")
    private fun Map<String, Any?>.obj(key: String): Map<String, Any?>? = this[key] as? Map<String, Any?>

    @Suppress("UNCHECKED_CAST")
    private fun Map<String, Any?>.list(key: String): List<Any?> = (this[key] as? List<Any?>).orEmpty()

    private fun hexToBytes(hex: String): ByteArray {
        require(hex.length == 64) { "Invalid SHA-256 hex length" }
        return ByteArray(32) { idx ->
            hex.substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
        }
    }

    private fun bytesToHex(bytes: ByteArray): String {
        val chars = "0123456789abcdef"
        val sb = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            val v = b.toInt() and 0xFF
            sb.append(chars[v ushr 4])
            sb.append(chars[v and 0x0F])
        }
        return sb.toString()
    }
}

private class MiniJsonParser(
    private val s: String,
) {
    private var i = 0

    fun parseObject(): Map<String, Any?> {
        skipWs()
        val obj = readObject()
        skipWs()
        require(i == s.length) { "Trailing JSON characters at $i" }
        return obj
    }

    private fun skipWs() {
        while (i < s.length && s[i].isWhitespace()) i++
    }

    private fun readValue(): Any? {
        skipWs()
        require(i < s.length) { "Unexpected end of JSON" }
        return when (s[i]) {
            '{' -> readObject()
            '[' -> readArray()
            '"' -> readString()
            't' -> {
                require(s.startsWith("true", i)) { "Invalid token at $i" }
                i += 4
                true
            }
            'f' -> {
                require(s.startsWith("false", i)) { "Invalid token at $i" }
                i += 5
                false
            }
            'n' -> {
                require(s.startsWith("null", i)) { "Invalid token at $i" }
                i += 4
                null
            }
            '-', in '0'..'9' -> readNumber()
            else -> error("Unexpected char '${s[i]}' at $i")
        }
    }

    private fun readObject(): Map<String, Any?> {
        require(s[i] == '{') { "Expected '{' at $i" }
        i++
        skipWs()
        val map = linkedMapOf<String, Any?>()
        if (i < s.length && s[i] == '}') {
            i++
            return map
        }
        while (true) {
            skipWs()
            val key = readString()
            skipWs()
            require(i < s.length && s[i] == ':') { "Expected ':' at $i" }
            i++
            map[key] = readValue()
            skipWs()
            require(i < s.length) { "Unterminated object" }
            if (s[i] == '}') {
                i++
                return map
            }
            require(s[i] == ',') { "Expected ',' or '}' at $i" }
            i++
        }
    }

    private fun readArray(): List<Any?> {
        require(s[i] == '[') { "Expected '[' at $i" }
        i++
        skipWs()
        val list = mutableListOf<Any?>()
        if (i < s.length && s[i] == ']') {
            i++
            return list
        }
        while (true) {
            list += readValue()
            skipWs()
            require(i < s.length) { "Unterminated array" }
            if (s[i] == ']') {
                i++
                return list
            }
            require(s[i] == ',') { "Expected ',' or ']' at $i" }
            i++
        }
    }

    private fun readString(): String {
        require(s[i] == '"') { "Expected '\"' at $i" }
        i++
        val sb = StringBuilder()
        while (i < s.length) {
            val ch = s[i++]
            when (ch) {
                '"' -> return sb.toString()
                '\\' -> {
                    require(i < s.length) { "Unterminated escape" }
                    when (val esc = s[i++]) {
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        '/' -> sb.append('/')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'u' -> {
                            require(i + 4 <= s.length) { "Invalid unicode escape" }
                            val code = s.substring(i, i + 4).toInt(16)
                            i += 4
                            sb.append(code.toChar())
                        }
                        else -> error("Invalid escape '\\$esc'")
                    }
                }
                else -> sb.append(ch)
            }
        }
        error("Unterminated string")
    }

    private fun readNumber(): Number {
        val start = i
        if (s[i] == '-') i++
        while (i < s.length && s[i] in '0'..'9') i++
        var isDouble = false
        if (i < s.length && s[i] == '.') {
            isDouble = true
            i++
            while (i < s.length && s[i] in '0'..'9') i++
        }
        if (i < s.length && (s[i] == 'e' || s[i] == 'E')) {
            isDouble = true
            i++
            if (i < s.length && (s[i] == '+' || s[i] == '-')) i++
            while (i < s.length && s[i] in '0'..'9') i++
        }
        val raw = s.substring(start, i)
        return if (isDouble) raw.toDouble() else raw.toLong()
    }
}

/** Extracts and restores progression-only state in SQLite while preserving local tasks, habits, and logs. */
class ProgressionBackupEngine(
    private val c: GameSqlConnection,
) {
    private fun meta(
        key: String,
        default: String = "",
    ): String = c.query("SELECT v FROM meta WHERE k=?", 1, listOf(key)).firstOrNull()?.string(0) ?: default

    private fun putMeta(
        key: String,
        value: String,
    ) = c.execute("INSERT OR REPLACE INTO meta(k,v) VALUES(?,?)", listOf(key, value))

    fun extract(
        appVersion: String,
        createdAt: Long,
    ): ProgressionBackup =
        c.transaction {
            val profile =
                ProgressionProfile(
                    coins = meta("coins", "0").toIntOrNull()?.coerceAtLeast(0) ?: 0,
                    equippedCan = meta("can_equipped", "can_basic"),
                    starterSpecies = meta("starter_species", ""),
                    freeSeedAvailable = meta("free_seed_available", "0") == "1",
                    onboarded = meta("onboarded", "0") == "1",
                    selectedHomeTreeId = meta("selected_home_tree_id", "0").toLongOrNull() ?: 0L,
                )
            val sections =
                c
                    .query("SELECT id FROM garden_sections WHERE unlocked=1 ORDER BY id", 1)
                    .map { it.int(0) }
                    .ifEmpty { listOf(1) }
            val plots =
                c
                    .query("SELECT id,unlocked,tree_id FROM garden_plots ORDER BY id", 3)
                    .map { row ->
                        ProgressionPlot(
                            id = row.int(0),
                            unlocked = row.int(1) == 1,
                            treeId = row.nullableString(2)?.toLongOrNull(),
                        )
                    }
            val trees =
                c
                    .query(
                        "SELECT id,species_id,name,planted,birth_at,zone,sim_at,growth_units,growth_days,growth_day,day_units,water_until,last_water,fertilizer_id,fertilizer_end,last_fertilizer,neglect_ms,life_state,matured_at,death_at,free_starter FROM trees WHERE disposition='' ORDER BY id",
                        21,
                    ).map { r ->
                        val id = r.long(0)
                        val boosters =
                            meta("boosters_$id", "")
                                .split(',')
                                .mapNotNull { it.trim().toLongOrNull() }
                                .filter { it > 0L }
                        ProgressionTree(
                            id = id,
                            speciesId = r.string(1),
                            name = r.string(2),
                            planted = r.string(3),
                            birthAt = r.long(4),
                            zone = r.string(5).ifBlank { "UTC" },
                            simAt = r.long(6),
                            growthUnits = r.long(7),
                            growthDays = r.int(8),
                            growthDay = r.string(9),
                            dayUnits = r.long(10),
                            wateredUntil = r.long(11),
                            lastWateredAt = r.long(12),
                            fertilizerId = r.string(13),
                            fertilizerEndsAt = r.long(14),
                            lastFertilizedAt = r.long(15),
                            neglectMillis = r.long(16),
                            state = r.string(17).ifBlank { TreeGrowthState.GROWING.name },
                            maturedAt = r.long(18),
                            deathAt = r.long(19),
                            freeStarter = r.int(20) == 1,
                            boosterEndsAt = boosters,
                        )
                    }
            val inventory =
                c
                    .query("SELECT item,quantity FROM inventory WHERE quantity>0 ORDER BY item", 2)
                    .associate { it.string(0) to it.int(1) }
            val collection =
                c
                    .query(
                        "SELECT id,discovered_at,highest_stage,first_planted,first_matured,flourished FROM species_records ORDER BY id",
                        6,
                    ).map { r ->
                        ProgressionSpeciesRecord(
                            speciesId = r.string(0),
                            discoveredAt = r.long(1),
                            highestStage = r.int(2),
                            firstPlanted = r.long(3),
                            firstMatured = r.long(4),
                            flourished = r.int(5),
                        )
                    }
            val rewards =
                c
                    .query("SELECT id,at,sku FROM collection_rewards ORDER BY id", 3)
                    .map { ProgressionReward(it.string(0), it.long(1), it.string(2)) }
            val achievements =
                c
                    .query("SELECT id,at,source FROM achievement_unlocks ORDER BY id", 3)
                    .map { ProgressionAchievement(it.string(0), it.long(1), it.string(2)) }

            ProgressionBackup(
                schemaVersion = ProgressionBackupCodec.SCHEMA_VERSION,
                appVersion = appVersion,
                createdAt = createdAt,
                profile = profile,
                unlockedSections = sections,
                plots = plots,
                trees = trees,
                inventory = inventory,
                collection = collection,
                collectionRewards = rewards,
                achievements = achievements,
            )
        }

    fun restore(backup: ProgressionBackup) =
        c.transaction {
            require(backup.schemaVersion == ProgressionBackupCodec.SCHEMA_VERSION) {
                "Unsupported progression schema ${backup.schemaVersion}"
            }
            // Clear only progression tables — preserve tasks, logs, occurrences, sessions, reminders!
            c.execute("UPDATE garden_plots SET tree_id=NULL, unlocked=0")
            c.execute("DELETE FROM garden_layout")
            c.execute("DELETE FROM trees")
            c.execute("DELETE FROM inventory")
            c.execute("DELETE FROM species_records")
            c.execute("DELETE FROM collection_rewards")
            c.execute("DELETE FROM achievement_unlocks")
            c.execute("DELETE FROM meta WHERE k LIKE 'boosters_%'")
            // Reset anti-clock-cheat anchors so importing onto a new device never triggers false tamper lockouts
            c.execute("DELETE FROM meta WHERE k IN ('tree_anchor_wall','tree_anchor_elapsed','tree_clock_high')")

            // Restore sections & plots
            val maxPlotId = maxOf(24, backup.plots.maxOfOrNull { it.id } ?: 24)
            val sectionCount = maxOf(4, (maxPlotId + 5) / 6, backup.unlockedSections.maxOrNull() ?: 1)
            for (sec in 1..sectionCount) {
                val unlocked = sec in backup.unlockedSections || sec == 1
                c.execute("INSERT OR REPLACE INTO garden_sections(id,unlocked) VALUES(?,?)", listOf(sec, if (unlocked) 1 else 0))
                for (pid in (sec - 1) * 6 + 1..sec * 6) {
                    c.execute("INSERT OR IGNORE INTO garden_plots(id,unlocked,tree_id) VALUES(?,0,NULL)", listOf(pid))
                }
            }

            // Restore trees
            backup.trees.forEach { t ->
                val profile = lifecycleProfiles.firstOrNull { it.id == t.speciesId }
                val finalUnits = profile?.finalUnits ?: 403_200_000_000L
                val growthPct = ((t.growthUnits.coerceAtLeast(0L) * 120L) / finalUnits.coerceAtLeast(1L)).toInt().coerceIn(0, 120)
                c.execute(
                    "INSERT INTO trees(id,species_id,name,growth,planted,lifecycle_version,birth_at,zone,sim_at,growth_units,growth_days,growth_day,day_units,water_until,last_water,fertilizer_id,fertilizer_end,last_fertilizer,neglect_ms,life_state,matured_at,death_at,disposition,free_starter) VALUES(?,?,?,?,?,3,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,'',?)",
                    listOf(
                        t.id,
                        t.speciesId,
                        t.name,
                        growthPct,
                        t.planted,
                        t.birthAt,
                        t.zone.ifBlank { "UTC" },
                        t.simAt,
                        t.growthUnits,
                        t.growthDays,
                        t.growthDay,
                        t.dayUnits,
                        t.wateredUntil,
                        t.lastWateredAt,
                        t.fertilizerId,
                        t.fertilizerEndsAt,
                        t.lastFertilizedAt,
                        t.neglectMillis,
                        t.state,
                        t.maturedAt,
                        t.deathAt,
                        if (t.freeStarter) 1 else 0,
                    ),
                )
                if (t.boosterEndsAt.isNotEmpty()) {
                    putMeta("boosters_${t.id}", t.boosterEndsAt.joinToString(","))
                }
            }

            // Assign plots
            backup.plots.forEach { pl ->
                c.execute(
                    "INSERT OR REPLACE INTO garden_plots(id,unlocked,tree_id) VALUES(?,?,?)",
                    listOf(pl.id, if (pl.unlocked) 1 else 0, pl.treeId),
                )
            }

            // Restore inventory (always ensure basic watering can exists)
            backup.inventory.forEach { (item, qty) ->
                if (qty > 0) c.execute("INSERT OR REPLACE INTO inventory(item,quantity) VALUES(?,?)", listOf(item, qty))
            }
            c.execute("INSERT OR IGNORE INTO inventory(item,quantity) VALUES('can_basic',1)")

            // Restore Plant Guide collection & milestone rewards
            backup.collection.forEach { r ->
                c.execute(
                    "INSERT OR REPLACE INTO species_records(id,discovered_at,highest_stage,first_planted,first_matured,flourished) VALUES(?,?,?,?,?,?)",
                    listOf(r.speciesId, r.discoveredAt, r.highestStage, r.firstPlanted, r.firstMatured, r.flourished),
                )
            }
            backup.collectionRewards.forEach { r ->
                c.execute(
                    "INSERT OR REPLACE INTO collection_rewards(id,at,sku) VALUES(?,?,?)",
                    listOf(r.id, r.at, r.sku),
                )
            }

            // Restore achievements
            backup.achievements.forEach { a ->
                c.execute(
                    "INSERT OR REPLACE INTO achievement_unlocks(id,profile_id,at,source) VALUES(?,'local',?,?)",
                    listOf(a.id, a.at, a.source),
                )
            }

            // Restore profile meta
            putMeta("coins", backup.profile.coins.coerceAtLeast(0).toString())
            putMeta("can_equipped", backup.profile.equippedCan.ifBlank { "can_basic" })
            putMeta("starter_species", backup.profile.starterSpecies)
            putMeta("free_seed_available", if (backup.profile.freeSeedAvailable) "1" else "0")
            putMeta("onboarded", if (backup.profile.onboarded) "1" else "0")
            val homeTreeId =
                backup.profile.selectedHomeTreeId.takeIf { id -> id > 0L && backup.trees.any { it.id == id } }
                    ?: backup.trees.firstOrNull()?.id
                    ?: 0L
            if (homeTreeId > 0L) {
                putMeta("selected_home_tree_id", homeTreeId.toString())
            }
            putMeta("garden_layout_version", (meta("garden_layout_version", "0").toLongOrNull()?.plus(1) ?: 1L).toString())
        }
}

/** Builds a lightweight (<5 KB) Full-Access save file with 1M coins, all species mature, and full care inventory. */
fun buildFullAccessProgressionBackup(
    nowMillis: Long,
    appVersion: String = "1.0-fullaccess-save",
): ProgressionBackup {
    val profiles = lifecycleProfiles.filter { it.hasMattedAssets }
    val trees =
        profiles.mapIndexed { idx, p ->
            val id = (idx + 1).toLong()
            val name = catalog.firstOrNull { it.id == p.id }?.name ?: p.id
            val plantedAt = nowMillis - p.minimumAgeMillis - 86_400_000L
            ProgressionTree(
                id = id,
                speciesId = p.id,
                name = name,
                planted = "2026-01-01",
                birthAt = plantedAt,
                zone = "UTC",
                simAt = nowMillis,
                growthUnits = p.finalUnits,
                growthDays = p.requiredGrowthDays,
                wateredUntil = nowMillis + 24L * 3_600_000L,
                lastWateredAt = nowMillis,
                state = TreeGrowthState.MATURE.name,
                maturedAt = nowMillis - 3_600_000L,
            )
        }
    val unlockedCount = maxOf(18, trees.size + 2)
    val plots =
        (1..unlockedCount).map { plotId ->
            ProgressionPlot(
                id = plotId,
                unlocked = true,
                treeId = trees.getOrNull(plotId - 1)?.id,
            )
        }
    val sections = (1..((unlockedCount + 5) / 6)).toList()
    val inventory =
        linkedMapOf<String, Int>().apply {
            WateringCanTier.entries.forEach { put(it.itemId, 1) }
            FertilizerTier.entries.forEach { put(it.itemId, 10) }
            put(SUNLIGHT_DEW_ID, 10)
            put(GROWTH_ELIXIR_ID, 10)
            profiles.forEach { put(it.id, 2) }
        }
    val collection =
        profiles.map { p ->
            ProgressionSpeciesRecord(
                speciesId = p.id,
                discoveredAt = nowMillis - 86_400_000L,
                highestStage = (p.stageCount - 1).coerceAtLeast(0),
                firstPlanted = nowMillis - 86_400_000L,
                firstMatured = nowMillis - 3_600_000L,
                flourished = 1,
            )
        }
    return ProgressionBackup(
        schemaVersion = ProgressionBackupCodec.SCHEMA_VERSION,
        appVersion = appVersion,
        createdAt = nowMillis,
        profile =
            ProgressionProfile(
                coins = 1_000_000,
                equippedCan = WateringCanTier.GOLD.itemId,
                starterSpecies = profiles.firstOrNull()?.id ?: "succulent",
                freeSeedAvailable = false,
                onboarded = true,
                selectedHomeTreeId = trees.firstOrNull()?.id ?: 1L,
            ),
        unlockedSections = sections,
        plots = plots,
        trees = trees,
        inventory = inventory,
        collection = collection,
    )
}
