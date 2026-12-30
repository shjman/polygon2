package com.shjman.polygon2.repository

import com.google.firebase.auth.FirebaseUser
import com.shjman.polygon2.data.Category
import com.shjman.polygon2.data.Spending
import com.shjman.polygon2.data.TrustedUser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

interface SpentRepository {
    suspend fun addTrustedUser(trustedUserEmail: String)
    fun checkIsUserSignIn(): Boolean

    /** все категории, включая archived: они нужны для истории, из выбора их убирают экраны */
    suspend fun getCategories(): List<Category>

    /** как getCategories(), вместе с archived */
    suspend fun getCategoriesFlow(): Flow<List<Category>>
    fun getCurrentUserData(): FirebaseUser?
    suspend fun getDocumentPath(): String
    suspend fun getPopularCategoryID(): String?
    suspend fun getSpending(id: String): Spending?

    suspend fun getSpendings(): List<Spending>
    suspend fun getSpendingsFlow(): Flow<List<Spending>>
    suspend fun getTrustedUsers(): Flow<List<TrustedUser>>
    suspend fun isUserObserveSomebody(): Flow<Boolean>
    suspend fun removeSharedDocumentPath()
    suspend fun removeSpending(uuid: String)

    suspend fun saveCategory(category: Category)

    suspend fun saveSpending(category: Category, note: String, spentAmount: Int)

    suspend fun signOut()
    suspend fun updateDataAfterSuccessSignIn()
    suspend fun updatePopularCategoryID(popularCategoryID: String)

    suspend fun updateSharedDocumentPath(sharedDocumentPath: String)
    suspend fun updateSpending(spending: Spending, showSpendingUpdated: MutableSharedFlow<Unit>)
}
