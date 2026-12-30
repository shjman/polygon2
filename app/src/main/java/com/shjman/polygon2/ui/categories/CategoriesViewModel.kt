package com.shjman.polygon2.ui.categories

import com.shjman.polygon2.BuildConfig
import com.shjman.polygon2.data.Category
import com.shjman.polygon2.repository.LogRepository
import com.shjman.polygon2.repository.SpentRepository
import com.shjman.polygon2.ui.BaseViewModel
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class CategoriesViewModel(private val spentRepository: SpentRepository, logRepository: LogRepository) :
    BaseViewModel(logRepository) {
    private val _categories = MutableStateFlow<List<Category>?>(null)
    val categories: StateFlow<List<Category>?>
        get() = _categories.asStateFlow()

    init {
        launchCatching {
            delay(BuildConfig.testDelayDuration)
            spentRepository.getCategoriesFlow()
                .collect { _categories.value = it.filter { category -> !category.archived } }
        }
    }

    // ответа сервера не ждём: новая категория сразу приходит в список из локального кэша
    fun addCategory(name: String) {
        launchCatching {
            spentRepository.saveCategory(Category(UUID.randomUUID().toString(), name.trim()))
        }
    }
}
