package de.tabmates.features.tabgroup.database

import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.async.executeSQL
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import de.tabmates.features.tabgroup.database.migrations.TabEntryEntryDateBackfill
import kotlinx.coroutines.test.runTest
import java.io.File
import kotlin.io.path.Path
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The database has no destructive fallback, so every shipped version needs a path to the latest.
 * Versions are read from the exported schemas: bumping the version without adding a migration
 * fails here rather than on a user's device.
 */
class TabMatesDatabaseMigrationTest {
    private val tempDirectory = createTempDirectory("tabmates-migration")

    @AfterTest
    fun tearDown() {
        tempDirectory.toFile().deleteRecursively()
    }

    @Test
    fun everyVersionMigratesToLatestAndKeepsUnsyncedWrites() =
        runTest {
            val latest = exportedVersions().max()
            assertTrue(latest > OLDEST_MIGRATABLE_VERSION)

            for (version in OLDEST_MIGRATABLE_VERSION until latest) {
                val helper = createHelper("from-$version.db")
                helper.createDatabase(version).use { connection ->
                    connection.executeSQL(
                        "INSERT INTO PendingOutboxEntity (id, type, payload, createdAt, attemptCount) " +
                            "VALUES ('write-1', 'CREATE', '{}', 0, 0)",
                    )
                }

                helper.runMigrationsAndValidate(latest).use { connection ->
                    assertEquals(
                        "write-1",
                        connection.queryText("SELECT id FROM PendingOutboxEntity"),
                        "Unsynced write lost migrating from version $version",
                    )
                }
            }
        }

    @Test
    fun entryDateIsBackfilledFromCreatedAt() =
        runTest {
            val helper = createHelper("backfill.db")
            helper.createDatabase(3).use { connection ->
                // The parent group is irrelevant here, so skip having to create one.
                connection.executeSQL("PRAGMA foreign_keys = OFF")
                connection.executeSQL(
                    "INSERT INTO TabEntryEntity (tabEntryId, title, description, amount, currencyCode, " +
                        "entryType, groupId, creatorId, paidByUserId, createdAt, lastModifiedAt, " +
                        "lastModifiedByUserId, version, pendingSync) " +
                        "VALUES ('e1', 'Dinner', '', 10.0, 'EUR', 'EXPENSE', 'g1', 'u1', 'u1', " +
                        "1782345600000, 0, 'u1', 1, 0)",
                )
            }

            helper.runMigrationsAndValidate(4).use { connection ->
                assertEquals("2026-06-25", connection.queryText("SELECT entryDate FROM TabEntryEntity"))
            }
        }

    private fun createHelper(fileName: String): MigrationTestHelper =
        MigrationTestHelper(
            schemaDirectoryPath = Path("schemas"),
            databasePath = tempDirectory.resolve(fileName),
            driver = BundledSQLiteDriver(),
            databaseClass = TabMatesDatabase::class,
            databaseFactory = { TabMatesDatabaseConstructor.initialize() },
            autoMigrationSpecs = listOf(TabEntryEntryDateBackfill()),
        )

    private fun exportedVersions(): List<Int> =
        File("schemas/${TabMatesDatabase::class.qualifiedName}")
            .listFiles()
            .orEmpty()
            .mapNotNull { it.nameWithoutExtension.toIntOrNull() }

    private fun SQLiteConnection.queryText(sql: String): String =
        prepare(sql).use { statement ->
            assertTrue(statement.step(), "No row for: $sql")
            statement.getText(0)
        }

    private companion object {
        /** Version 1 never shipped in a tagged release and has no migration. */
        private const val OLDEST_MIGRATABLE_VERSION = 2
    }
}
