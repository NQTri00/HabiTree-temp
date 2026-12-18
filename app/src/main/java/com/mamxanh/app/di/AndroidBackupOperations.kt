package com.mamxanh.app.di

import android.net.Uri
import com.mamxanh.app.data.BackupService
import com.mamxanh.app.feature.settings.domain.repository.BackupOperations
import com.mamxanh.app.feature.settings.domain.repository.InspectedBackup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class AndroidBackupOperations(
    private val service: BackupService,
) : BackupOperations {
    override suspend fun export(document: String) =
        withContext(Dispatchers.IO) {
            service.export(Uri.parse(document))
        }

    override suspend fun diagnostics(document: String) =
        withContext(Dispatchers.IO) {
            service.diagnostics(Uri.parse(document))
        }

    override suspend fun inspect(document: String): InspectedBackup =
        withContext(Dispatchers.IO) {
            val decoded = service.inspectAny(Uri.parse(document))
            when (decoded) {
                is BackupService.DecodedBackup.Progression ->
                    object : InspectedBackup {
                        override val tasks = 0
                        override val trees = decoded.backup.trees.size
                        override val occurrences = decoded.backup.collection.size
                        override val createdAt = decoded.backup.createdAt
                        override val schema = decoded.backup.schemaVersion

                        override suspend fun restore() = withContext(Dispatchers.IO) { service.restoreAny(decoded) }
                    }
                is BackupService.DecodedBackup.Legacy ->
                    object : InspectedBackup {
                        override val tasks = decoded.backup.count("tasks")
                        override val trees = decoded.backup.count("trees")
                        override val occurrences = decoded.backup.count("occurrences")
                        override val createdAt = decoded.backup.createdAt
                        override val schema = decoded.backup.schema

                        override suspend fun restore() = withContext(Dispatchers.IO) { service.restoreAny(decoded) }
                    }
            }
        }

    override suspend fun clear() = withContext(Dispatchers.IO) { service.clear() }

    override suspend fun recover() = withContext(Dispatchers.IO) { service.recover() }
}
