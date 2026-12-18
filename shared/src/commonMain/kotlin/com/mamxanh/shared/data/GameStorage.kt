package com.mamxanh.shared.data

/** Shared repository boundary; platform transactions remain owned by GameDatabase. */
class GameStorage(
    private val database: GameDatabase,
) {
    val changes = kotlinx.coroutines.flow.MutableStateFlow(0L)

    private fun changed() {
        while (true) {
            val old = changes.value
            if (changes.compareAndSet(old, old + 1))return
        }
    }

    /** Wake localized UI observers (TaskListViewModel, LiveDataVersion screens, etc.) on language switch. */
    fun notifyLocaleChanged() = changed()

    fun backup(
        appVersion: String,
        createdAt: Long,
    ) = database.backup(appVersion, createdAt)

    fun restore(backup: com.mamxanh.shared.data.sql.GameBackup) = database.restore(backup).also { changed() }

    fun exportProgression(
        appVersion: String,
        createdAt: Long,
    ) = database.exportProgression(appVersion, createdAt)

    fun restoreProgression(backup: com.mamxanh.shared.data.sql.ProgressionBackup) =
        database.restoreProgression(backup).also { changed() }

    fun gameStatus() = database.gameStatus()

    fun livingGarden() = database.livingGarden()

    fun designGarden(action: com.mamxanh.shared.model.LivingGardenAction) = database.designGarden(action).also { changed() }

    fun engagementSnapshot() = database.engagementSnapshot()

    fun engage(action: com.mamxanh.shared.model.EngagementAction) = database.engage(action).also { changed() }

    fun reminderCandidates() = database.reminderCandidates()

    fun claimReminder(
        id: Long,
        date: String,
        kind: String,
    ) = database.claimReminder(id, date, kind)

    fun waterAllQuote() = database.waterAllQuote()

    fun waterAll(key: String) = database.waterAll(key).also { changed() }

    fun applyFertilizer(
        id: Long,
        tier: String,
    ) = database.applyFertilizer(id, tier).also { changed() }

    fun equipCan(id: String) = database.equipCan(id).also { changed() }

    fun treeSaleQuote(id: Long) = database.treeSaleQuote(id)

    fun disposeTree(
        id: Long,
        sell: Boolean,
        key: String,
    ) = database.disposeTree(id, sell, key).also { changed() }

    fun treeDispositions() = database.treeDispositions()

    fun phaseSnapshot() = database.phaseSnapshot()

    fun saveTask(
        id: Long?,
        config: com.mamxanh.shared.model.TaskConfig,
        requestId: String? = null,
    ) = database.saveTask(id, config, requestId).also { changed() }

    fun taskLifecycle(
        id: Long,
        state: String,
    ) = database.taskLifecycle(id, state).also { changed() }

    fun taskTimer(
        id: Long,
        action: String,
    ) = database.taskTimer(id, action)

    fun completeTask(id: Long) = database.completeTask(id).also { changed() }

    fun purchase(
        id: String,
        quantity: Int,
        key: String,
    ) = database.purchase(id, quantity, key).also { changed() }

    fun tasks() = database.tasks()

    fun inventoryQuantities() = database.inventoryQuantities()

    fun garden() = database.garden()

    fun statistics() = database.statistics()

    fun addTask(
        title: String,
        kind: String,
        category: String,
        reward: Int,
        frequency: String,
        due: String,
    ) = database.addTask(title, kind, category, reward, frequency, due)

    fun deleteTask(id: Long) = database.deleteTask(id)

    fun complete(id: Long) = database.complete(id)

    fun dailyBonus() = database.dailyBonus().also { changed() }

    fun isDailyBonusClaimed() = database.isDailyBonusClaimed()

    fun canClaimDailyBonus() = database.canClaimDailyBonus()

    fun buySeed(id: String) = database.buySeed(id).also { changed() }

    fun plant(
        id: String,
        name: String,
        plotId: Int? = null,
    ) = database.plant(id, name, plotId).also { changed() }

    fun unlockPlot(plotId: Int) = database.unlockPlot(plotId).also { changed() }

    fun buyFertilizer() = database.buyFertilizer().also { changed() }

    fun fertilize(treeId: Long) = database.fertilize(treeId).also { changed() }

    fun water(treeId: Long) = database.water(treeId).also { changed() }

    fun decorate(
        treeId: Long,
        decoration: String,
    ) = database.decorate(treeId, decoration).also { changed() }
}
