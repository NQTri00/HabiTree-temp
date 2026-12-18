package com.mamxanh.shared.data.sql

import com.mamxanh.shared.localization.AppText
import com.mamxanh.shared.localization.TextKey
import com.mamxanh.shared.model.*
import com.mamxanh.shared.time.*

private const val CLOCK_DRIFT_TOLERANCE_MS = 2 * 60_000L

/** Shared, serialized SQLite authority for tree time, resources and dispositions. */
class TreeLifecycleEngine(
    private val db: GameSqlConnection,
    private val clock: GameClock = SystemGameClock(),
) {
    private fun rows(
        sql: String,
        n: Int,
        vararg args: Any,
    ) = db.query(sql, n, args.map(Any::toString))

    private fun exec(
        sql: String,
        vararg args: Any?,
    ) = db.execute(sql, args.toList())

    private fun number(
        sql: String,
        vararg args: Any,
    ) = rows(sql, 1, *args).firstOrNull()?.long(0) ?: 0L

    private fun meta(
        key: String,
        fallback: String = "",
    ) = rows("SELECT v FROM meta WHERE k=?", 1, key).firstOrNull()?.string(0) ?: fallback

    private fun put(
        key: String,
        value: Any,
    ) = exec("INSERT OR REPLACE INTO meta(k,v) VALUES(?,?)", key, value.toString())

    private val columns =
        "SELECT id,species_id,name,growth,planted,lifecycle_version,birth_at,zone,sim_at,growth_units,growth_days,growth_day," +
            "day_units,water_until,last_water,fertilizer_id,fertilizer_end,last_fertilizer," +
            "neglect_ms,life_state,matured_at,death_at,free_starter," +
            "COALESCE((SELECT v FROM meta WHERE k='decoration_' || trees.id),'NONE') FROM trees"

    private data class Record(
        val id: Long,
        val species: String,
        val name: String,
        val planted: String,
        val decoration: String,
        val free: Boolean,
        val sim: TreeSimulation,
    )

    private data class ClockSample(
        val trustedNow: Long,
        val tampered: Boolean,
    )

    private fun sampleClock(): ClockSample {
        val wallNow = clock.now()
        val elapsedNow = clock.elapsed()
        val high = meta("tree_clock_high", "0").toLongOrNull() ?: 0L
        val anchorWall = meta("tree_anchor_wall", "0").toLongOrNull() ?: 0L
        val anchorElapsed = meta("tree_anchor_elapsed", "-1").toLongOrNull() ?: -1L

        if (anchorWall <= 0L || anchorElapsed < 0L) {
            if (high > 0L && wallNow < high) {
                return ClockSample(trustedNow = high, tampered = true)
            }
            put("tree_anchor_wall", wallNow)
            put("tree_anchor_elapsed", elapsedNow)
            if (wallNow > high) put("tree_clock_high", wallNow)
            return ClockSample(trustedNow = wallNow, tampered = false)
        }

        if (elapsedNow >= anchorElapsed) {
            val realDelta = elapsedNow - anchorElapsed
            val expectedWall = anchorWall + realDelta
            val drift = wallNow - expectedWall
            return when {
                drift > CLOCK_DRIFT_TOLERANCE_MS || drift < -CLOCK_DRIFT_TOLERANCE_MS || wallNow < high ->
                    ClockSample(trustedNow = maxOf(expectedWall, high), tampered = true)
                else -> {
                    val trusted = maxOf(wallNow, high)
                    put("tree_anchor_wall", trusted)
                    put("tree_anchor_elapsed", elapsedNow)
                    if (trusted > high) put("tree_clock_high", trusted)
                    ClockSample(trustedNow = trusted, tampered = false)
                }
            }
        }

        // Device rebooted (elapsedRealtime reset below previous anchor).
        val floor = maxOf(anchorWall, high)
        if (wallNow < floor) {
            return ClockSample(trustedNow = floor, tampered = true)
        }
        put("tree_anchor_wall", wallNow)
        put("tree_anchor_elapsed", elapsedNow)
        if (wallNow > high) put("tree_clock_high", wallNow)
        return ClockSample(trustedNow = wallNow, tampered = false)
    }

    fun canMutateNow(): Boolean = !sampleClock().tampered

    private fun save(
        id: Long,
        s: TreeSimulation,
        profile: SpeciesLifecycleProfile,
    ) {
        exec(
            "UPDATE trees SET lifecycle_version=3,birth_at=?,zone=?,sim_at=?,growth_units=?,growth_days=?,growth_day=?,day_units=?,water_until=?,last_water=?,fertilizer_id=?,fertilizer_end=?,last_fertilizer=?,neglect_ms=?,life_state=?,matured_at=?,death_at=?,growth=? WHERE id=?",
            s.plantedAt,
            s.zone,
            s.at,
            s.growthUnits,
            s.creditedDays,
            s.day,
            s.dayUnits,
            s.wateredUntil,
            s.lastWateredAt,
            s.fertilizerId,
            s.fertilizerEndsAt,
            s.lastFertilizedAt,
            s.neglectMillis,
            s.state.name,
            s.maturedAt,
            s.deathAt,
            (s.growthUnits * 120 / profile.finalUnits).toInt(),
            id,
        )
        val activeBoosters = s.boosterEndsAt.filter { it > s.at }
        put("boosters_$id", activeBoosters.joinToString(","))
    }

    private fun load(row: GameSqlRow): Record {
        val id = row.long(0)
        val profile = lifecycleProfile(row.string(1))
        val now = sampleClock().trustedNow
        val input =
            if (row.int(5) == 0) {
                val progress = row.int(3).coerceIn(0, 120)
                val birth = if (validDate(row.string(4)))clock.localMinute(row.string(4), 0).coerceAtMost(now) else now
                TreeSimulation(
                    birth,
                    clock.zone(),
                    now,
                    profile.finalUnits * progress / 120,
                    profile.requiredGrowthDays * progress / 120,
                    treeDateAt(now, clock.zone()),
                    0,
                    now + 8 * HOUR_MS,
                    now,
                    state = if (progress == 120)TreeGrowthState.MATURE else TreeGrowthState.GROWING,
                    maturedAt = if (progress == 120)now else 0,
                )
            } else {
                val savedBoosters =
                    meta("boosters_$id", "")
                        .split(",")
                        .mapNotNull { it.trim().toLongOrNull() }
                        .filter { it > 0L }
                TreeSimulation(
                    row.long(6),
                    row.string(7),
                    row.long(8),
                    row.long(9),
                    row.int(10),
                    row.string(11),
                    row.long(12),
                    row.long(13),
                    row.long(14),
                    row.string(15),
                    row.long(16),
                    row.long(17),
                    row.long(18),
                    TreeGrowthState.valueOf(row.string(19)),
                    row.long(20),
                    row.long(21),
                    savedBoosters,
                )
            }
        val result = simulateTree(input, profile, now)
        if (row.int(5) == 0 || result.value != input) {
            save(id, result.value, profile)
            result.days.forEach {
                exec(
                    "INSERT OR REPLACE INTO tree_growth_days VALUES(?,?,?,?)",
                    id,
                    it.date,
                    it.units,
                    if (it.credited)1 else 0,
                )
            }
            if (input.state != TreeGrowthState.DEAD && result.value.state == TreeGrowthState.DEAD) {
                event(id, "WITHERED", 0, 0)
            }
        }
        return Record(id, row.string(1), row.string(2), row.string(4), row.string(23), row.int(22) == 1, result.value)
    }

    private fun all() = rows("$columns WHERE disposition='' ORDER BY id", 24).map(::load)

    private fun get(id: Long) = rows("$columns WHERE id=? AND disposition=''", 24, id).firstOrNull()?.let(::load)

    private fun safe(record: Record): Boolean {
        val sample = sampleClock()
        return !sample.tampered && sample.trustedNow >= record.sim.at
    }

    private fun presentation(r: Record): Tree {
        val status = treeStatus(r.sim, lifecycleProfile(r.species), r.free)
        return Tree(
            r.id,
            r.species,
            r.name,
            (r.sim.growthUnits * 120 / lifecycleProfile(r.species).finalUnits).toInt(),
            r.planted,
            r.decoration,
            status.waterActive,
            status,
        )
    }

    fun trees(): List<Tree> = db.transaction { all().map(::presentation) }

    fun initializeNew(id: Long) {
        val row = rows("SELECT species_id FROM trees WHERE id=?", 1, id).first()
        val species = row.string(0)
        val free = species == meta("starter_species", "snake") && meta("free_seed_available", "0") == "1"
        if (free)put("free_seed_available", 0)
        exec("UPDATE trees SET free_starter=? WHERE id=?", if (free)1 else 0, id)
        val now = sampleClock().trustedNow
        save(
            id,
            TreeSimulation(now, clock.zone(), now, day = treeDateAt(now, clock.zone())),
            lifecycleProfile(species),
        )
    }

    fun equippedCan() = WateringCanTier.fromId(meta("can_equipped", "can_basic"))

    fun equip(id: String): ActionResult =
        db.transaction {
            val can =
                WateringCanTier.entries.firstOrNull { it.itemId == id }
                    ?: return@transaction ActionResult(false, AppText.text(TextKey.CopyKhongTimThayBinhTuoi6f9090))
            if (number("SELECT quantity FROM inventory WHERE item=?", id) <
                1
            ) {
                return@transaction ActionResult(false, AppText.text(TextKey.CopyBanChuaSoHuuBinhTuoiNayDddea8))
            }
            put("can_equipped", id)
            ActionResult(true, AppText.text(TextKey.CopyDaTrangBi0ThoiGianTuoiMoi1Gio5b667d, can.label, can.hours))
        }

    private fun event(
        id: Long,
        type: String,
        resource: Int,
        growth: Int,
    ) = exec("INSERT INTO care_events(tree_id,type,at,resource,growth) VALUES(?,?,?,?,?)", id, type, sampleClock().trustedNow, resource, growth)

    private fun waterRecord(r: Record) {
        val now = sampleClock().trustedNow
        val updated =
            r.sim.copy(
                wateredUntil = now + equippedCan().hours * HOUR_MS,
                lastWateredAt = now,
                neglectMillis = (r.sim.neglectMillis - 3 * DAY_MS).coerceAtLeast(0),
            )
        save(r.id, updated, lifecycleProfile(r.species))
        event(r.id, "WATER", 0, 0)
    }

    fun water(id: Long): TreeWateringResult =
        db.transaction {
            val r = get(id) ?: return@transaction TreeWateringResult.TREE_NOT_FOUND
            val sample = sampleClock()
            if (sample.tampered || sample.trustedNow < r.sim.at)return@transaction TreeWateringResult.CLOCK_CHANGED
            if (r.sim.state == TreeGrowthState.DEAD)return@transaction TreeWateringResult.DEAD
            if (r.sim.wateredUntil > sample.trustedNow)return@transaction TreeWateringResult.ALREADY_WATERED
            waterRecord(r)
            TreeWateringResult.WATERED
        }

    fun waterAllQuote(): WaterAllSummary =
        db.transaction {
            val values = all().map { treeStatus(it.sim, lifecycleProfile(it.species), it.free) }
            WaterAllSummary(values.count { it.canWater }, values.count { it.waterActive }, values.count { !it.alive })
        }

    fun waterAll(key: String): Pair<ActionResult, WaterAllSummary> =
        db.transaction {
            val values = all()
            val sample = sampleClock()
            val now = sample.trustedNow
            val dead = values.count { it.sim.state == TreeGrowthState.DEAD }
            val active = values.count { it.sim.state != TreeGrowthState.DEAD && it.sim.wateredUntil > now }
            val eligible = values.filter { it.sim.state != TreeGrowthState.DEAD && it.sim.wateredUntil <= now }
            val quote = WaterAllSummary(eligible.size, active, dead)
            if (sample.tampered || values.any { now < it.sim.at }) {
                return@transaction ActionResult(false, AppText.text(TextKey.CopyDongHoDaLuiChuaTheTuoi304eb9)) to quote
            }
            if (number("SELECT COUNT(*) FROM tree_actions WHERE id=?", key) > 0) {
                return@transaction ActionResult(false, AppText.text(TextKey.CopyLuotTuoiNayDaDuocXuLy0137a8)) to quote
            }
            if (eligible.isEmpty())return@transaction ActionResult(false, AppText.text(TextKey.CopyKhongCoCayCanTuoiE80eed)) to quote
            eligible.forEach(::waterRecord)
            exec("INSERT INTO tree_actions VALUES(?,?,?)", key, "WATER_ALL", now)
            ActionResult(true, AppText.text(TextKey.CopyDaTuoi0CayBoQua1CayDangDuocTuoiVa2CayK2a0dbb, eligible.size, active, dead)) to
                quote.copy(affected = eligible.size)
        }

    fun fertilize(
        id: Long,
        tierId: String,
    ): ActionResult =
        db.transaction {
            val r = get(id) ?: return@transaction ActionResult(false, AppText.text(TextKey.CopyKhongTimThayCay2ef08e))
            val sample = sampleClock()
            val now = sample.trustedNow
            if (sample.tampered || now < r.sim.at)return@transaction ActionResult(false, AppText.text(TextKey.CopyDongHoDaLuiChuaTheBonPhanDf5146))
            if (r.sim.state !=
                TreeGrowthState.GROWING
            ) {
                return@transaction ActionResult(false, AppText.text(TextKey.CopyKhongDungPhanChoCayTruongThanhHoacKhoHeoC74b0f))
            }
            if (r.sim.wateredUntil <= now) {
                return@transaction ActionResult(
                    false,
                    AppText.text(TextKey.CopyHayTuoiCayTruocKhiBonPhan26bd2d),
                )
            }
            if (r.sim.fertilizerEndsAt >
                now
            ) {
                return@transaction ActionResult(false, AppText.text(TextKey.CopyCayDangCoTacDungPhanBonKhongTheCongDon1a8a0b))
            }
            val tier =
                if (tierId == "AUTO") {
                    FertilizerTier.entries.firstOrNull { number("SELECT quantity FROM inventory WHERE item=?", it.itemId) > 0 }
                } else {
                    FertilizerTier.fromId(tierId)
                }
            if (tier == null)return@transaction ActionResult(false, AppText.text(TextKey.CopyBanChuaCoPhanBonPhuHopF65443))
            val stock = number("SELECT quantity FROM inventory WHERE item=?", tier.itemId)
            if (stock < 1)return@transaction ActionResult(false, AppText.text(TextKey.CopyDaHet0Af2b3b, tier.label))
            exec("UPDATE inventory SET quantity=quantity-1 WHERE item=?", tier.itemId)
            save(
                id,
                r.sim.copy(
                    fertilizerId = tier.itemId,
                    fertilizerEndsAt = now + tier.hours * HOUR_MS,
                    lastFertilizedAt = now,
                ),
                lifecycleProfile(r.species),
            )
            event(id, "FERTILIZE:${tier.itemId}", -1, 0)
            ActionResult(true, AppText.text(TextKey.CopyDaDung01Trong2GioKhiDuocTuoi8de41c, tier.label, tier.rate / 1000.0, tier.hours))
        }

    fun applyGrowthElixir(id: Long): ActionResult =
        db.transaction {
            val r = get(id) ?: return@transaction ActionResult(false, AppText.text(TextKey.CopyKhongTimThayCay2ef08e))
            val sample = sampleClock()
            val now = sample.trustedNow
            if (sample.tampered || now < r.sim.at) return@transaction ActionResult(false, AppText.text(TextKey.CopyDongHoDaLuiChuaTheBonPhanDf5146))
            if (r.sim.state != TreeGrowthState.GROWING) {
                return@transaction ActionResult(false, AppText.text(TextKey.CopyKhongDungPhanChoCayTruongThanhHoacKhoHeoC74b0f))
            }
            val stock = number("SELECT quantity FROM inventory WHERE item=?", GROWTH_ELIXIR_ID)
            if (stock < 1) return@transaction ActionResult(false, AppText.text(TextKey.CopyDaHet0Af2b3b, growthElixirLabel()))
            val profile = lifecycleProfile(r.species)
            val thresholds = profile.stageThresholds
            val currentIndex = thresholds.indexOfLast { it <= r.sim.growthUnits }.coerceAtLeast(0)
            val nextIndex = (currentIndex + 1).coerceAtMost(thresholds.lastIndex)
            val reachesMax = nextIndex >= thresholds.lastIndex
            val nextUnits = if (reachesMax) profile.finalUnits else thresholds[nextIndex]
            val minDays = if (reachesMax) profile.requiredGrowthDays else (nextUnits / GROWTH_DAY_UNITS).toInt()
            val updated =
                if (reachesMax) {
                    r.sim.copy(
                        growthUnits = profile.finalUnits,
                        creditedDays = maxOf(r.sim.creditedDays, profile.requiredGrowthDays),
                        state = TreeGrowthState.MATURE,
                        maturedAt = now,
                    )
                } else {
                    r.sim.copy(
                        growthUnits = nextUnits,
                        creditedDays = maxOf(r.sim.creditedDays, minDays),
                    )
                }
            exec("UPDATE inventory SET quantity=quantity-1 WHERE item=?", GROWTH_ELIXIR_ID)
            save(id, updated, profile)
            event(id, "ELIXIR", -1, 1)
            ActionResult(
                true,
                if (AppText.language == com.mamxanh.shared.localization.AppLanguage.English) {
                    "${growthElixirLabel()} advanced the plant by 1 stage."
                } else {
                    "${growthElixirLabel()} đã giúp cây tăng thêm 1 giai đoạn."
                },
            )
        }

    fun applySunlightDew(id: Long): ActionResult =
        db.transaction {
            val r = get(id) ?: return@transaction ActionResult(false, AppText.text(TextKey.CopyKhongTimThayCay2ef08e))
            val sample = sampleClock()
            val now = sample.trustedNow
            if (sample.tampered || now < r.sim.at) return@transaction ActionResult(false, AppText.text(TextKey.CopyDongHoDaLuiChuaTheBonPhanDf5146))
            if (r.sim.state != TreeGrowthState.GROWING) {
                return@transaction ActionResult(false, AppText.text(TextKey.CopyKhongDungPhanChoCayTruongThanhHoacKhoHeoC74b0f))
            }
            if (r.sim.wateredUntil <= now) {
                return@transaction ActionResult(false, AppText.text(TextKey.CopyHayTuoiCayTruocKhiBonPhan26bd2d))
            }
            val stock = number("SELECT quantity FROM inventory WHERE item=?", SUNLIGHT_DEW_ID)
            if (stock < 1) return@transaction ActionResult(false, AppText.text(TextKey.CopyDaHet0Af2b3b, sunlightDewLabel()))
            val activeBoosters = r.sim.boosterEndsAt.filter { it > now } + (now + SUNLIGHT_DEW_HOURS * HOUR_MS)
            exec("UPDATE inventory SET quantity=quantity-1 WHERE item=?", SUNLIGHT_DEW_ID)
            save(id, r.sim.copy(boosterEndsAt = activeBoosters), lifecycleProfile(r.species))
            event(id, "SUNLIGHT_DEW", -1, 0)
            val stacks = activeBoosters.size
            ActionResult(
                true,
                if (AppText.language == com.mamxanh.shared.localization.AppLanguage.English) {
                    "${sunlightDewLabel()} active (+1.1× · $stacks stack${if (stacks > 1) "s" else ""})."
                } else {
                    "Đã dùng ${sunlightDewLabel()} (+1.1× · $stacks tầng cộng dồn)."
                },
            )
        }

    fun saleQuote(id: Long): ActionResult =
        db.transaction {
            val r = get(id) ?: return@transaction ActionResult(false, AppText.text(TextKey.CopyCayKhongConTrongVuon40c7ae))
            if (r.sim.state !=
                TreeGrowthState.MATURE
            ) {
                return@transaction ActionResult(false, AppText.text(TextKey.CopyChiBanCayTruongThanhConSong9b1510))
            }
            val nominal = treeStatus(r.sim, lifecycleProfile(r.species), r.free).salePrice
            val granted = nominal
            ActionResult(true, AppText.text(TextKey.CopyGia0XuThucNhan1XuHomNay197b09, nominal, granted), nominal, granted)
        }

    fun dispose(
        id: Long,
        sell: Boolean,
        key: String,
    ): ActionResult =
        db.transaction {
            val r = get(id) ?: return@transaction ActionResult(false, AppText.text(TextKey.CopyCayDaDuocBanHoacDonAc3091))
            if (!safe(r))return@transaction ActionResult(false, AppText.text(TextKey.CopyDongHoDaLuiChuaTheThucHienC3bb22))
            if (number("SELECT COUNT(*) FROM tree_dispositions WHERE action_id=? OR tree_id=?", key, id) > 0) {
                return@transaction ActionResult(false, AppText.text(TextKey.CopyGiaoDichDaDuocXuLy1e67a0))
            }
            var nominal = 0
            var granted = 0
            if (sell) {
                if (r.sim.state !=
                    TreeGrowthState.MATURE
                ) {
                    return@transaction ActionResult(false, AppText.text(TextKey.CopyChiBanCayTruongThanhConSong9b1510))
                }
                nominal = treeStatus(r.sim, lifecycleProfile(r.species), r.free).salePrice
                val receipt = PhaseOneEngine(db, clock).creditUncapped("sale:$id", "TREE_SALE", id.toString(), nominal)
                if (!receipt.success) return@transaction receipt
                granted = receipt.granted
            }
            val kind = if (sell)"SOLD" else "REMOVED"
            exec("INSERT INTO tree_dispositions VALUES(?,?,?,?,?,?,?)", id, key, kind, sampleClock().trustedNow, r.name, nominal, granted)
            exec("UPDATE trees SET disposition=? WHERE id=?", kind, id)
            exec("UPDATE garden_plots SET tree_id=NULL WHERE tree_id=?", id)
            ActionResult(
                true,
                if (sell) {
                    AppText.text(
                        TextKey.CopyNhan01Xu67503c,
                        granted,
                        nominal,
                    )
                } else {
                    AppText.text(TextKey.CopyDaDonCayOTrongDaTrongKhongHoanXuHoacHat4e6810)
                },
                nominal,
                granted,
            )
        }

    fun dispositions(): List<TreeDispositionEvent> =
        rows("SELECT tree_id,name,kind,at,nominal,granted FROM tree_dispositions ORDER BY at DESC", 6).map {
            TreeDispositionEvent(it.long(0), it.string(1), it.string(2), it.long(3), it.int(4), it.int(5))
        }
}
