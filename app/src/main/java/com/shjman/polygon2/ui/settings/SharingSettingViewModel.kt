package com.shjman.polygon2.ui.settings

import com.shjman.polygon2.data.TrustedUser
import com.shjman.polygon2.repository.LogRepository
import com.shjman.polygon2.repository.SpentRepository
import com.shjman.polygon2.ui.BaseViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

class SharingSettingViewModel(private val spentRepository: SpentRepository, logRepository: LogRepository) :
    BaseViewModel(logRepository) {

    private val _inviteDocumentPath = MutableSharedFlow<String>()
    val inviteDocumentPath: SharedFlow<String>
        get() = _inviteDocumentPath.asSharedFlow()

    val trustedUsers = MutableStateFlow<List<TrustedUser>?>(null)

    init {
        launchCatching {
            spentRepository.getTrustedUsers().collect { trustedUsers.value = it }
        }
    }

    fun onSendInviteLinkClicked() {
        launchCatching {
            _inviteDocumentPath.emit(spentRepository.getDocumentPath())
        }
    }

    fun addTrustedUser(email: String) {
        launchCatching {
            spentRepository.addTrustedUser(trustedUserEmail = email)
        }
    }
}
