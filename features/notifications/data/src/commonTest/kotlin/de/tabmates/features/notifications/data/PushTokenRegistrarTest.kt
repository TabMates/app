package de.tabmates.features.notifications.data

import de.tabmates.core.domain.logging.TabMatesLogger
import de.tabmates.core.domain.util.DataError
import de.tabmates.core.domain.util.EmptyResult
import de.tabmates.core.domain.util.Result
import de.tabmates.features.notifications.domain.DevicePlatform
import de.tabmates.features.notifications.domain.NotificationService
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class PushTokenRegistrarTest {
    private val service = RecordingNotificationService()
    private val store = InMemoryPushTokenStore()
    private val registrar = PushTokenRegistrar(service, store, DevicePlatform.ANDROID, NoOpLogger)

    @Test
    fun registerSkipsAnAlreadyRegisteredTokenUnlessForced() =
        runTest {
            registrar.activate()

            registrar.register("a")
            registrar.register("a")
            registrar.register("a", force = true)

            assertEquals(listOf("register a", "register a"), service.calls)
        }

    @Test
    fun registerAfterDeactivateIsIgnored() =
        runTest {
            registrar.activate()
            registrar.register("a")
            registrar.deactivate { "a" }

            registrar.register("b")
            registrar.register("a", force = true)

            assertEquals(listOf("register a", "unregister a"), service.calls)
            assertNull(store.lastRegistered())
        }

    @Test
    fun deactivateWaitsForARunningRegistrationAndDropsQueuedOnes() =
        runTest {
            val gate = CompletableDeferred<Unit>()
            service.registerGate = gate
            registrar.activate()
            launch { registrar.register("a") }
            runCurrent()
            launch { registrar.register("b") }
            launch { registrar.deactivate { "a" } }
            runCurrent()
            assertEquals(listOf("register a"), service.calls)

            gate.complete(Unit)
            runCurrent()

            assertEquals(listOf("register a", "unregister a"), service.calls)
            assertNull(store.lastRegistered())
        }

    @Test
    fun deactivateUnregistersTheOldTokenWhenRegisteringTheRotatedOneFailed() =
        runTest {
            registrar.activate()
            registrar.register("a")
            service.registerResult = Result.Failure(DataError.Remote.SERVER_ERROR)
            registrar.register("b")

            registrar.deactivate { "b" }

            assertEquals(
                listOf("register a", "register b", "unregister a", "unregister b"),
                service.calls,
            )
        }

    @Test
    fun deactivateWithoutActivateNeverQueriesTheMessagingSdk() =
        runTest {
            registrar.deactivate { error("Messaging SDK is not initialized") }

            assertEquals(emptyList(), service.calls)
        }

    @Test
    fun failedRemovalIsRetriedByTheNextDeactivate() =
        runTest {
            registrar.activate()
            registrar.register("a")
            service.unregisterResult = Result.Failure(DataError.Remote.NO_INTERNET)
            registrar.deactivate { "a" }
            assertNull(store.lastRegistered())

            service.unregisterResult = Result.Success(Unit)
            registrar.deactivate { error("Not active") }
            registrar.deactivate { error("Not active") }

            assertEquals(listOf("register a", "unregister a", "unregister a"), service.calls)
            assertEquals(emptySet(), store.pendingRemovals())
        }

    @Test
    fun registeringATokenAgainCancelsItsPendingRemoval() =
        runTest {
            registrar.activate()
            registrar.register("a")
            service.unregisterResult = Result.Failure(DataError.Remote.NO_INTERNET)
            registrar.deactivate { "a" }

            registrar.activate()
            registrar.register("a")

            assertEquals(listOf("register a", "unregister a", "register a"), service.calls)
            assertEquals("a", store.lastRegistered())
            assertEquals(emptySet(), store.pendingRemovals())
        }

    @Test
    fun registersAgainAfterReactivation() =
        runTest {
            registrar.activate()
            registrar.register("a")
            registrar.deactivate { "a" }

            registrar.activate()
            registrar.register("a")

            assertEquals(listOf("register a", "unregister a", "register a"), service.calls)
        }
}

private class InMemoryPushTokenStore : PushTokenStore {
    private var token: String? = null
    private var pending: Set<String> = emptySet()

    override fun lastRegistered(): String? = token

    override fun setLastRegistered(value: String?) {
        token = value
    }

    override fun pendingRemovals(): Set<String> = pending

    override fun setPendingRemovals(value: Set<String>) {
        pending = value
    }
}

private class RecordingNotificationService : NotificationService {
    val calls = mutableListOf<String>()
    var registerResult: EmptyResult<DataError.Remote> = Result.Success(Unit)
    var unregisterResult: EmptyResult<DataError.Remote> = Result.Success(Unit)
    var registerGate: CompletableDeferred<Unit>? = null

    override suspend fun registerDevice(
        token: String,
        platform: DevicePlatform,
    ): EmptyResult<DataError.Remote> {
        calls += "register $token"
        registerGate?.await()
        return registerResult
    }

    override suspend fun unregisterDevice(token: String): EmptyResult<DataError.Remote> {
        calls += "unregister $token"
        return unregisterResult
    }
}

private object NoOpLogger : TabMatesLogger {
    override fun debug(
        tag: String,
        message: String,
    ) = Unit

    override fun info(
        tag: String,
        message: String,
    ) = Unit

    override fun warning(
        tag: String,
        message: String,
    ) = Unit

    override fun error(
        tag: String,
        message: String,
        throwable: Throwable?,
    ) = Unit
}
