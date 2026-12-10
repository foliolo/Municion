package al.ahgitdevelopment.municion.ui.forms.feedback

import al.ahgitdevelopment.municion.domain.usecase.FeedbackMessageError
import al.ahgitdevelopment.municion.domain.usecase.FeedbackType
import al.ahgitdevelopment.municion.domain.usecase.TechnicalInfo
import al.ahgitdevelopment.municion.fakes.FakeCrashReporter
import al.ahgitdevelopment.municion.fakes.FakeFeedbackRepository
import al.ahgitdevelopment.municion.fakes.FakePlatformInfo
import al.ahgitdevelopment.municion.platform.AppPlatform
import al.ahgitdevelopment.municion.resources.Res
import al.ahgitdevelopment.municion.resources.feedback_send_error
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class FeedbackFormViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeFeedbackRepository()
    private val platformInfo = FakePlatformInfo()
    private val crashReporter = FakeCrashReporter()
    private var uid: String? = "alice"

    private val validMessage = "  Me gustaría exportar las compras a CSV  "

    private fun viewModel() = FeedbackFormViewModel(repository, platformInfo, { uid }, crashReporter)

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `sugerencias-y-valoracion AC2 an invalid message is not sent and the form shows why`() =
        runTest(dispatcher) {
            val vm = viewModel()

            vm.send("corto")
            advanceUntilIdle()

            assertTrue(repository.sent.isEmpty())
            assertTrue(repository.keysIssued.isEmpty())
            assertTrue(vm.state.value.errors.missingType)
            assertEquals(FeedbackMessageError.TOO_SHORT, vm.state.value.errors.message)
            assertEquals(FeedbackUiState.Idle, vm.uiState.value)
        }

    @Test
    fun `sugerencias-y-valoracion AC2 choosing a type clears its error and editing the message clears its own`() =
        runTest(dispatcher) {
            val vm = viewModel()
            vm.send("corto")

            vm.selectType(FeedbackType.SUGGESTION)
            vm.onMessageEdited()

            assertEquals(FeedbackType.SUGGESTION, vm.state.value.type)
            assertTrue(vm.state.value.errors.isValid)
        }

    @Test
    fun `sugerencias-y-valoracion AC3 the form shows the five technical values and the box starts ticked`() =
        runTest(dispatcher) {
            val vm = viewModel()

            assertEquals(platformInfo.device, vm.state.value.deviceInfo)
            assertTrue(vm.state.value.includeTechnical)
        }

    @Test
    fun `sugerencias-y-valoracion AC3 with the box ticked the five values are sent`() =
        runTest(dispatcher) {
            val vm = viewModel()
            vm.selectType(FeedbackType.SUGGESTION)

            vm.send(validMessage)
            advanceUntilIdle()

            assertEquals(
                TechnicalInfo(AppPlatform.ANDROID, "4.2.0", "48", "15", "Google Pixel 8"),
                repository.sent
                    .single()
                    .feedback.technical,
            )
        }

    @Test
    fun `sugerencias-y-valoracion AC3 with the box unticked no technical value is sent`() =
        runTest(dispatcher) {
            val vm = viewModel()
            vm.selectType(FeedbackType.BUG)
            vm.setIncludeTechnical(false)

            vm.send(validMessage)
            advanceUntilIdle()

            assertNull(
                repository.sent
                    .single()
                    .feedback.technical,
            )
        }

    @Test
    fun `sugerencias-y-valoracion AC4 a successful send saves the trimmed message in the user's account and ends in Sent`() =
        runTest(dispatcher) {
            val vm = viewModel()
            vm.selectType(FeedbackType.SUGGESTION)

            vm.send(validMessage)
            advanceUntilIdle()

            val sent = repository.sent.single()
            assertEquals("alice", sent.uid)
            assertEquals("key-1", sent.key)
            assertEquals(FeedbackType.SUGGESTION, sent.feedback.type)
            assertEquals("Me gustaría exportar las compras a CSV", sent.feedback.message)
            assertEquals("es-ES", sent.feedback.locale)
            assertEquals(FeedbackUiState.Sent, vm.uiState.value)
        }

    @Test
    fun `sugerencias-y-valoracion AC5 a failed send shows an error, keeps the form and reports the cause`() =
        runTest(dispatcher) {
            val cause = IllegalStateException("offline")
            repository.result = Result.failure(cause)
            val vm = viewModel()
            vm.selectType(FeedbackType.BUG)

            vm.send(validMessage)
            advanceUntilIdle()

            assertEquals(FeedbackUiState.Error(Res.string.feedback_send_error), vm.uiState.value)
            assertEquals(FeedbackType.BUG, vm.state.value.type)
            assertEquals(listOf<Throwable>(cause), crashReporter.recorded)
        }

    @Test
    fun `sugerencias-y-valoracion AC5 without a signed-in user nothing is sent and an error shows`() =
        runTest(dispatcher) {
            uid = null
            val vm = viewModel()
            vm.selectType(FeedbackType.OTHER)

            vm.send(validMessage)
            advanceUntilIdle()

            assertTrue(repository.sent.isEmpty())
            assertIs<FeedbackUiState.Error>(vm.uiState.value)
            assertEquals(1, crashReporter.recorded.size)
        }

    @Test
    fun `sugerencias-y-valoracion AC5 a retry after a failure reuses the key, so it cannot duplicate the message`() =
        runTest(dispatcher) {
            repository.result = Result.failure(IllegalStateException("offline"))
            val vm = viewModel()
            vm.selectType(FeedbackType.BUG)
            vm.send(validMessage)
            advanceUntilIdle()
            vm.consumeError()

            repository.result = Result.success(Unit)
            vm.send(validMessage)
            advanceUntilIdle()

            assertEquals(listOf("key-1", "key-1"), repository.sent.map { it.key })
            assertEquals(FeedbackUiState.Sent, vm.uiState.value)
        }

    @Test
    fun `sugerencias-y-valoracion AC5 a send that failed but reached the server ends in Sent`() =
        runTest(dispatcher) {
            repository.result = Result.failure(IllegalStateException("not connected"))
            repository.stored += "key-1"
            val vm = viewModel()
            vm.selectType(FeedbackType.SUGGESTION)

            vm.send(validMessage)
            advanceUntilIdle()

            assertEquals(FeedbackUiState.Sent, vm.uiState.value)
            assertTrue(crashReporter.recorded.isEmpty())
        }

    @Test
    fun `sugerencias-y-valoracion AC5 a retry rejected because the first attempt arrived later ends in Sent, with one message`() =
        runTest(dispatcher) {
            repository.result = Result.failure(IllegalStateException("not connected"))
            val vm = viewModel()
            vm.selectType(FeedbackType.BUG)
            vm.send(validMessage)
            advanceUntilIdle()
            vm.consumeError()

            // The SDK delivered the first write after all; the retry hits the create-only rule.
            repository.stored += "key-1"
            repository.result = Result.failure(IllegalStateException("permission denied"))
            vm.send(validMessage)
            advanceUntilIdle()

            assertEquals(FeedbackUiState.Sent, vm.uiState.value)
            assertEquals(listOf("key-1"), repository.keysIssued)
        }

    @Test
    fun `sugerencias-y-valoracion AC5 a double tap sends once`() =
        runTest(dispatcher) {
            val gate = CompletableDeferred<Unit>()
            repository.gate = gate
            val vm = viewModel()
            vm.selectType(FeedbackType.SUGGESTION)

            vm.send(validMessage)
            vm.send(validMessage)
            advanceUntilIdle()
            assertEquals(FeedbackUiState.Sending, vm.uiState.value)
            gate.complete(Unit)
            advanceUntilIdle()

            assertEquals(1, repository.sent.size)
            assertEquals(FeedbackUiState.Sent, vm.uiState.value)
        }

    @Test
    fun `sugerencias-y-valoracion AC5 the error is shown once and the form goes back to idle`() =
        runTest(dispatcher) {
            repository.result = Result.failure(IllegalStateException("offline"))
            val vm = viewModel()
            vm.selectType(FeedbackType.BUG)
            vm.send(validMessage)
            advanceUntilIdle()

            vm.consumeError()

            assertEquals(FeedbackUiState.Idle, vm.uiState.value)
        }
}
