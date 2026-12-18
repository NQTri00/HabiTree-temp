package com.mamxanh.shared.model

import com.mamxanh.shared.data.sql.GameSqlConnection
import com.mamxanh.shared.data.sql.GameSqlRow
import com.mamxanh.shared.data.sql.TreeLifecycleEngine
import com.mamxanh.shared.time.GameClock
import com.mamxanh.shared.time.treeDateAt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AntiClockCheatTest {
    private class TamperableTestClock(
        var wallTime: Long,
        var elapsedTime: Long,
        var zoneId: String = "UTC",
    ) : GameClock {
        override fun now(): Long = wallTime

        override fun elapsed(): Long = elapsedTime

        override fun date(): String = treeDateAt(wallTime, zoneId)

        override fun zone(): String = zoneId

        override fun localMinute(
            date: String,
            minute: Int,
        ): Long = wallTime

        fun advanceReal(ms: Long) {
            wallTime += ms
            elapsedTime += ms
        }
    }

    private class FakeTreeSqlConnection : GameSqlConnection {
        val meta = linkedMapOf<String, String>()
        val inventory = linkedMapOf<String, Long>("can_basic" to 1L, "fertilizer_premium" to 5L)

        data class TreeRow(
            val id: Long,
            val speciesId: String,
            val name: String,
            var growth: Int = 0,
            val planted: String = "2023-11-15",
            var lifecycleVersion: Int = 3,
            var birthAt: Long = 0L,
            var zone: String = "UTC",
            var simAt: Long = 0L,
            var growthUnits: Long = 0L,
            var growthDays: Int = 0,
            var growthDay: String = "2023-11-15",
            var dayUnits: Long = 0L,
            var waterUntil: Long = 0L,
            var lastWater: Long = 0L,
            var fertilizerId: String = "",
            var fertilizerEnd: Long = 0L,
            var lastFertilizer: Long = 0L,
            var neglectMs: Long = 0L,
            var lifeState: String = "GROWING",
            var maturedAt: Long = 0L,
            var deathAt: Long = 0L,
            var freeStarter: Int = 0,
            var disposition: String = "",
        )

        val trees = linkedMapOf<Long, TreeRow>()

        fun insertTree(
            id: Long = 1L,
            speciesId: String = "snake",
            name: String = "Snake",
        ): Long {
            trees[id] = TreeRow(id = id, speciesId = speciesId, name = name)
            return id
        }

        private fun toSelectRow(t: TreeRow) =
            GameSqlRow(
                listOf(
                    t.id.toString(),
                    t.speciesId,
                    t.name,
                    t.growth.toString(),
                    t.planted,
                    t.lifecycleVersion.toString(),
                    t.birthAt.toString(),
                    t.zone,
                    t.simAt.toString(),
                    t.growthUnits.toString(),
                    t.growthDays.toString(),
                    t.growthDay,
                    t.dayUnits.toString(),
                    t.waterUntil.toString(),
                    t.lastWater.toString(),
                    t.fertilizerId,
                    t.fertilizerEnd.toString(),
                    t.lastFertilizer.toString(),
                    t.neglectMs.toString(),
                    t.lifeState,
                    t.maturedAt.toString(),
                    t.deathAt.toString(),
                    t.freeStarter.toString(),
                    meta["decoration_${t.id}"] ?: "NONE",
                ),
            )

        override fun query(
            sql: String,
            columns: Int,
            args: List<String>,
        ): List<GameSqlRow> =
            when {
                sql.startsWith("SELECT v FROM meta WHERE k=?") ->
                    meta[args[0]]?.let { listOf(GameSqlRow(listOf(it))) } ?: emptyList()
                sql.startsWith("SELECT species_id FROM trees WHERE id=?") ->
                    trees[args[0].toLong()]?.let { listOf(GameSqlRow(listOf(it.speciesId))) } ?: emptyList()
                sql.startsWith("SELECT quantity FROM inventory WHERE item=?") ->
                    listOf(GameSqlRow(listOf((inventory[args[0]] ?: 0L).toString())))
                sql.contains("FROM trees WHERE disposition=''") ->
                    trees.values.filter { it.disposition.isEmpty() }.sortedBy { it.id }.map(::toSelectRow)
                sql.contains("FROM trees WHERE id=? AND disposition=''") ->
                    trees[args[0].toLong()]?.takeIf { it.disposition.isEmpty() }?.let { listOf(toSelectRow(it)) } ?: emptyList()
                else -> emptyList()
            }

        override fun execute(
            sql: String,
            args: List<Any?>,
        ) {
            when {
                sql.startsWith("INSERT OR REPLACE INTO meta") ->
                    meta[args[0].toString()] = args[1].toString()
                sql.startsWith("UPDATE trees SET free_starter=?") -> {
                    val t = trees[(args[1] as Number).toLong()] ?: return
                    t.freeStarter = (args[0] as Number).toInt()
                }
                sql.startsWith("UPDATE trees SET lifecycle_version=3") -> {
                    val t = trees[(args[17] as Number).toLong()] ?: return
                    t.lifecycleVersion = 3
                    t.birthAt = (args[0] as Number).toLong()
                    t.zone = args[1].toString()
                    t.simAt = (args[2] as Number).toLong()
                    t.growthUnits = (args[3] as Number).toLong()
                    t.growthDays = (args[4] as Number).toInt()
                    t.growthDay = args[5].toString()
                    t.dayUnits = (args[6] as Number).toLong()
                    t.waterUntil = (args[7] as Number).toLong()
                    t.lastWater = (args[8] as Number).toLong()
                    t.fertilizerId = args[9].toString()
                    t.fertilizerEnd = (args[10] as Number).toLong()
                    t.lastFertilizer = (args[11] as Number).toLong()
                    t.neglectMs = (args[12] as Number).toLong()
                    t.lifeState = args[13].toString()
                    t.maturedAt = (args[14] as Number).toLong()
                    t.deathAt = (args[15] as Number).toLong()
                    t.growth = (args[16] as Number).toInt()
                }
                sql.startsWith("UPDATE inventory SET quantity=quantity-1") -> {
                    val item = args[0].toString()
                    inventory[item] = (inventory[item] ?: 0L) - 1L
                }
            }
        }

        override fun <T> transaction(block: () -> T): T = block()
    }

    @Test
    fun forwardDeviceClockJumpDoesNotGrowPlantAndBlocksMutationsUntilRestored() {
        val db = FakeTreeSqlConnection()
        val start = 1_700_006_400_000L // 2023-11-15 00:00:00 UTC
        val clock = TamperableTestClock(wallTime = start, elapsedTime = 100_000L)
        val engine = TreeLifecycleEngine(db, clock)

        val id = db.insertTree(1L, "snake")
        engine.initializeNew(id)
        assertEquals(TreeWateringResult.WATERED, engine.water(id))

        // Cheat attempt: user jumps device date/time forward by +8 hours while only 5 real seconds pass!
        clock.wallTime += 8 * HOUR_MS
        clock.elapsedTime += 5_000L

        val afterCheat = engine.trees().first()
        // Growth must ONLY reflect the 5 real seconds (5_000 * 1000 units), NOT 8 hours (GROWTH_DAY_UNITS)!
        assertEquals(5_000L * 1000L, db.trees[id]!!.growthUnits)
        assertEquals(0, afterCheat.status.growthDays)
        assertEquals(0, afterCheat.status.stageIndex)

        // Mutations must be rejected while the device clock is tampered forward
        assertFalse(engine.canMutateNow())
        assertEquals(TreeWateringResult.CLOCK_CHANGED, engine.water(id))
        assertFalse(engine.fertilize(id, "fertilizer_premium").success)

        // Cheat attempt #2: jump forward +14 days while another 5 real seconds pass
        clock.wallTime += 14 * DAY_MS
        clock.elapsedTime += 5_000L
        engine.trees()
        assertEquals(10_000L * 1000L, db.trees[id]!!.growthUnits)
        assertEquals(TreeGrowthState.GROWING, engine.trees().first().status.state)

        // User restores real device time (start + 15 real seconds) -> recovers cleanly!
        clock.wallTime = start + 15_000L
        clock.elapsedTime = 100_000L + 15_000L
        assertTrue(engine.canMutateNow())
        assertTrue(engine.fertilize(id, "fertilizer_premium").success)

        // Advance 2 real hours (both wall and elapsed advance together) -> grows normally at 1.35x!
        clock.advanceReal(2 * HOUR_MS)
        engine.trees()
        assertEquals(15_000L * 1000L + 2 * HOUR_MS * 1350L, db.trees[id]!!.growthUnits)
    }

    @Test
    fun backwardDeviceClockJumpBlocksMutationsAndDoesNotRegressGrowth() {
        val db = FakeTreeSqlConnection()
        val start = 1_700_006_400_000L
        val clock = TamperableTestClock(wallTime = start, elapsedTime = 500_000L)
        val engine = TreeLifecycleEngine(db, clock)

        val id = db.insertTree(1L, "snake")
        engine.initializeNew(id)
        assertEquals(TreeWateringResult.WATERED, engine.water(id))

        clock.advanceReal(HOUR_MS)
        engine.trees()
        assertEquals(HOUR_MS * 1000L, db.trees[id]!!.growthUnits)

        // Roll device clock backward by 2 hours while 5 real seconds pass
        clock.wallTime -= 2 * HOUR_MS
        clock.elapsedTime += 5_000L
        assertFalse(engine.canMutateNow())
        assertEquals(TreeWateringResult.CLOCK_CHANGED, engine.water(id))
        assertTrue(db.trees[id]!!.growthUnits >= HOUR_MS * 1000L)
    }

    @Test
    fun normalProgressionAndSmallNtpDriftWorkWithoutFalsePositives() {
        val db = FakeTreeSqlConnection()
        val start = 1_700_006_400_000L
        val clock = TamperableTestClock(wallTime = start, elapsedTime = 50_000L)
        val engine = TreeLifecycleEngine(db, clock)

        val id = db.insertTree(1L, "snake")
        engine.initializeNew(id)
        assertEquals(TreeWateringResult.WATERED, engine.water(id))

        // Small +45s NTP adjustment (within 2-minute tolerance)
        clock.wallTime += 45_000L
        clock.elapsedTime += 1_000L
        assertTrue(engine.canMutateNow())

        // Normal 8 real hours pass
        clock.advanceReal(8 * HOUR_MS)
        val tree = engine.trees().first()
        assertEquals(GROWTH_DAY_UNITS, db.trees[id]!!.growthUnits)
        assertEquals(1, tree.status.growthDays)
    }

    @Test
    fun deviceRebootReanchorsForwardTimeAndBlocksBackwardTime() {
        val db = FakeTreeSqlConnection()
        val start = 1_700_006_400_000L
        val clock = TamperableTestClock(wallTime = start, elapsedTime = 10 * HOUR_MS)
        val engine = TreeLifecycleEngine(db, clock)

        val id = db.insertTree(1L, "snake")
        engine.initializeNew(id)
        assertEquals(TreeWateringResult.WATERED, engine.water(id))

        // Phone reboots (elapsedRealtime resets to 30s) 2 hours later -> legitimate offline growth
        clock.wallTime = start + 2 * HOUR_MS
        clock.elapsedTime = 30_000L
        assertTrue(engine.canMutateNow())
        engine.trees()
        assertEquals(2 * HOUR_MS * 1000L, db.trees[id]!!.growthUnits)

        // Phone reboots with clock set BEFORE anchorWall -> blocked!
        clock.wallTime = start - HOUR_MS
        clock.elapsedTime = 10_000L
        assertFalse(engine.canMutateNow())
    }

    @Test
    fun fertilizerEngineAllowsReuseImmediatelyWhenDurationExpires() {
        val db = FakeTreeSqlConnection()
        db.inventory["fertilizer"] = 3L
        val start = 1_700_006_400_000L
        val clock = TamperableTestClock(wallTime = start, elapsedTime = 50_000L)
        val engine = TreeLifecycleEngine(db, clock)

        val id = db.insertTree(1L, "snake")
        engine.initializeNew(id)
        assertEquals(TreeWateringResult.WATERED, engine.water(id))
        assertTrue(engine.fertilize(id, "fertilizer").success) // 4h duration
        assertEquals(2L, db.inventory["fertilizer"])

        // Still active at +3h -> cannot stack
        clock.advanceReal(3 * HOUR_MS)
        assertFalse(engine.fertilize(id, "fertilizer").success)
        assertEquals(2L, db.inventory["fertilizer"])

        // Duration expired at +4h (well before 24h) -> immediately reusable!
        clock.advanceReal(HOUR_MS)
        assertTrue(engine.fertilize(id, "fertilizer").success)
        assertEquals(1L, db.inventory["fertilizer"])
    }

    @Test
    fun growthElixirJumpsOneStagePerUseUntilMatureAndSunlightDewStacks() {
        val db = FakeTreeSqlConnection()
        db.inventory[GROWTH_ELIXIR_ID] = 10L
        db.inventory[SUNLIGHT_DEW_ID] = 5L
        val start = 1_700_006_400_000L
        val clock = TamperableTestClock(wallTime = start, elapsedTime = 50_000L)
        val engine = TreeLifecycleEngine(db, clock)

        val id = db.insertTree(1L, "snake") // 6 stages (indices 0..5)
        engine.initializeNew(id)
        assertEquals(TreeWateringResult.WATERED, engine.water(id))

        // Stack Premium fertilizer (1.35x) + 2 Sunlight Dew (+1.1x + 1.1x = 3.55x)
        assertTrue(engine.fertilize(id, "fertilizer_premium").success)
        assertTrue(engine.applySunlightDew(id).success)
        assertTrue(engine.applySunlightDew(id).success)
        assertEquals(3L, db.inventory[SUNLIGHT_DEW_ID])
        clock.advanceReal(HOUR_MS)
        engine.trees()
        assertEquals(HOUR_MS * 3550L, db.trees[id]!!.growthUnits)

        // Use Growth Elixir 5 times to jump stage 0 -> 1 -> 2 -> 3 -> 4 -> 5 (MATURE)
        for (expectedStage in 1..4) {
            assertTrue(engine.applyGrowthElixir(id).success)
            val t = engine.trees().first()
            assertEquals(expectedStage, t.status.stageIndex)
            assertEquals(TreeGrowthState.GROWING, t.status.state)
        }
        assertTrue(engine.applyGrowthElixir(id).success)
        val mature = engine.trees().first()
        assertEquals(5, mature.status.stageIndex)
        assertEquals(TreeGrowthState.MATURE, mature.status.state)

        // Refuses once mature
        assertFalse(engine.applyGrowthElixir(id).success)
    }
}
