package domain.usecase

import com.barisproduction.kargo.Platform
import com.barisproduction.kargo.data.preferences.AppPreferenceStore
import com.barisproduction.kargo.data.remote.AppConfigApiService
import com.barisproduction.kargo.data.repository.AppConfigRepositoryImpl
import com.barisproduction.kargo.domain.usecase.MarkSwipeHintDiscoveredUseCase
import com.barisproduction.kargo.domain.usecase.RecordSwipeHintShownUseCase
import com.barisproduction.kargo.domain.usecase.ShouldShowSwipeHintUseCase
import io.ktor.client.HttpClient
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SwipeHintUseCasesTest {

    private lateinit var preferenceStore: FakeAppPreferenceStore
    private lateinit var shouldShowSwipeHintUseCase: ShouldShowSwipeHintUseCase
    private lateinit var recordSwipeHintShownUseCase: RecordSwipeHintShownUseCase
    private lateinit var markSwipeHintDiscoveredUseCase: MarkSwipeHintDiscoveredUseCase

    @BeforeTest
    fun setup() {
        preferenceStore = FakeAppPreferenceStore()
        val repository = AppConfigRepositoryImpl(
            apiService = AppConfigApiService(HttpClient()),
            preferenceStore = preferenceStore,
            platform = FakePlatform,
        )
        shouldShowSwipeHintUseCase = ShouldShowSwipeHintUseCase(repository)
        recordSwipeHintShownUseCase = RecordSwipeHintShownUseCase(repository)
        markSwipeHintDiscoveredUseCase = MarkSwipeHintDiscoveredUseCase(repository)
    }

    @Test
    fun `shouldShowSwipeHint returns true initially and false after three impressions`() {
        assertTrue(shouldShowSwipeHintUseCase())

        recordSwipeHintShownUseCase()
        assertTrue(shouldShowSwipeHintUseCase())

        recordSwipeHintShownUseCase()
        assertTrue(shouldShowSwipeHintUseCase())

        recordSwipeHintShownUseCase()
        assertFalse(shouldShowSwipeHintUseCase())
        assertEquals(3, preferenceStore.getSwipeHintShowCount())
    }

    @Test
    fun `recordSwipeHintShown caps count at max limit`() {
        repeat(5) {
            recordSwipeHintShownUseCase()
        }

        assertEquals(3, preferenceStore.getSwipeHintShowCount())
        assertFalse(shouldShowSwipeHintUseCase())
    }

    @Test
    fun `markSwipeHintDiscovered permanently disables swipe hint immediately`() {
        assertTrue(shouldShowSwipeHintUseCase())

        markSwipeHintDiscoveredUseCase()

        assertFalse(shouldShowSwipeHintUseCase())
        assertEquals(3, preferenceStore.getSwipeHintShowCount())
    }

    private object FakePlatform : Platform {
        override val name: String = "Test"
        override val versionCode: Int = 1
        override val systemLanguageCode: String = "tr"
        override val systemCountryCode: String = "tr"
    }

    private class FakeAppPreferenceStore : AppPreferenceStore {
        private var theme: Boolean? = null
        private var language: String? = null
        private var country: String? = null
        private val strings = mutableMapOf<String, String>()
        private var swipeHintCount: Int = 0

        override fun getTheme(): Boolean? = theme
        override fun setTheme(isDark: Boolean?) { theme = isDark }
        override fun getLanguage(): String? = language
        override fun setLanguage(langCode: String?) { language = langCode }
        override fun getString(key: String, defaultValue: String): String = strings[key] ?: defaultValue
        override fun putString(key: String, value: String) { strings[key] = value }
        override fun getSelectedCountry(): String? = country
        override fun setSelectedCountry(countryCode: String?) { country = countryCode }
        override fun getSwipeHintShowCount(): Int = swipeHintCount
        override fun setSwipeHintShowCount(count: Int) { swipeHintCount = count }
    }
}
