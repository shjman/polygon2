package com.shjman.polygon2.ui.spent

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.firebase.ktx.Firebase
import com.google.firebase.perf.ktx.performance
import com.shjman.polygon2.BuildConfig
import com.shjman.polygon2.data.Category
import com.shjman.polygon2.data.UNKNOWN_CATEGORY_ID
import com.shjman.polygon2.repository.LogRepository
import com.shjman.polygon2.repository.SpentRepository
import com.shjman.polygon2.ui.BaseViewModel
import com.shjman.polygon2.ui.isAcceptableAmountInput
import com.shjman.polygon2.ui.overview.formatMoney
import com.shjman.polygon2.ui.snackbar.SnackbarManager
import com.shjman.polygon2.ui.snackbar.SnackbarMessage
import com.shjman.polygon2.ui.wholeAmount
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import timber.log.Timber

class SpentViewModel(private val spentRepository: SpentRepository, logRepository: LogRepository) :
    BaseViewModel(logRepository) {

    private val _amountInput = MutableStateFlow("")
    val amountInput = _amountInput.asStateFlow()

    private val _categories = MutableStateFlow<List<Category>?>(null)
    val categories = _categories.asStateFlow()

    private val _note = MutableStateFlow("")
    val note = _note.asStateFlow()

    private val _selectedCategory = MutableStateFlow<Category?>(null)
    val selectedCategory = _selectedCategory.asStateFlow()

    private var categoriesJob: Job? = null

    /** клавиатуру открываем сами только один раз за запуск приложения */
    var shouldOpenKeyboard = true
        private set

    fun onKeyboardOpened() {
        shouldOpenKeyboard = false
    }

    /** быстрый переход в Overview: живёт, пока не скрыли первую клавиатуру */
    var isQuickOverviewAvailable by mutableStateOf(true)
        private set

    fun dismissQuickOverview() {
        isQuickOverviewAvailable = false
    }

    fun onAmountChanged(input: String) {
        if (isAcceptableAmountInput(input)) _amountInput.value = input
    }

    fun onNoteChanged(note: String) {
        _note.value = note
    }

    fun onCategorySelected(category: Category) {
        _selectedCategory.value = category
    }

    fun onSaveButtonClicked() {
        val amount = wholeAmount(_amountInput.value)
        val category = _selectedCategory.value ?: return
        if (amount == 0) return
        val note = _note.value
        val description = "${amount.formatMoney()} · ${category.name}"
        Timber.d("save spending == $description")

        // ответа сервера не ждём, иначе без сети экран зависает; запись сразу попадает в локальный кэш
        _amountInput.value = ""
        _note.value = ""
        SnackbarManager.showMessage(SnackbarMessage.StringSnackbar("Saved: $description"))
        launchCatching {
            try {
                spentRepository.saveSpending(category = category, note = note, spentAmount = amount)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                throw Exception("Not saved: $description. ${e.message.orEmpty()}", e)
            }
        }
    }

    // подписываемся заново при каждом показе экрана: база могла смениться (отключение от общей)
    fun startObserveCategories() {
        categoriesJob?.cancel()
        categoriesJob = launchCatching {
            delay(BuildConfig.testDelayDuration)
            spentRepository.getCategoriesFlow().collect { categories ->
                val visible = categories.filter { !it.archived }
                _categories.value = visible
                val selected = visible.firstOrNull { it.id == _selectedCategory.value?.id }
                if (selected != null) {
                    _selectedCategory.value = selected
                } else {
                    val popularCategoryID = spentRepository.getPopularCategoryID()
                    _selectedCategory.value = visible.firstOrNull { it.id == popularCategoryID }
                    updatePopularCategoryInStorage()
                }
            }
        }
    }

    private fun updatePopularCategoryInStorage() {
        val myTrace = Firebase.performance.newTrace("updatePopularCategoryInStorage")
        myTrace.start()
        launchCatching {
            val spendings = spentRepository.getSpendings()
            // unknown и archived в чипах нет, поэтому популярными они быть не могут
            val last15Spendings = spendings
                .filter { it.category.id != UNKNOWN_CATEGORY_ID && !it.category.archived }
                .sortedByDescending { spending -> spending.date }
                .take(15) // take/follow last fresh spendings
            val popularCategoryID = last15Spendings
                .groupBy { it.category.id }
                .maxByOrNull { it.value.size }
                ?.key
            popularCategoryID?.let {
                spentRepository.updatePopularCategoryID(
                    popularCategoryID = it,
                )
            }
        }
        myTrace.stop()
    }
}
