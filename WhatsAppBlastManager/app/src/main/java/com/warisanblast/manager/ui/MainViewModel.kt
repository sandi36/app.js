package com.warisanblast.manager.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.warisanblast.manager.ai.SmartTimingEngine
import com.warisanblast.manager.data.*
import com.warisanblast.manager.utils.ContactImporter
import com.warisanblast.manager.utils.WhatsAppHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    
    private val database = AppDatabase.getDatabase(application)
    private val contactDao = database.contactDao()
    private val templateDao = database.messageTemplateDao()
    private val historyDao = database.sendHistoryDao()
    
    private val timingEngine = SmartTimingEngine()
    
    // State flows
    val contacts = contactDao.getAllContacts().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )
    
    val selectedCount = contactDao.getSelectedCount().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        0
    )
    
    val templates = templateDao.getAllTemplates().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )
    
    val activeTemplate = templateDao.getActiveTemplate().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        null
    )
    
    val recentHistory = historyDao.getRecentHistory().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )
    
    private val _blastState = MutableStateFlow<BlastState>(BlastState.Idle)
    val blastState: StateFlow<BlastState> = _blastState.asStateFlow()
    
    private val _currentProgress = MutableStateFlow(0)
    val currentProgress: StateFlow<Int> = _currentProgress.asStateFlow()
    
    private val _totalToSend = MutableStateFlow(0)
    val totalToSend: StateFlow<Int> = _totalToSend.asStateFlow()
    
    private val _timingSafety = MutableStateFlow(timingEngine.isCurrentTimeSafe())
    val timingSafety: StateFlow<com.warisanblast.manager.ai.TimingSafetyResult> = _timingSafety.asStateFlow()
    
    private val _recommendedTime = MutableStateFlow(timingEngine.recommendBestStartTime())
    val recommendedTime: StateFlow<com.warisanblast.manager.ai.RecommendedTime> = _recommendedTime.asStateFlow()
    
    init {
        // Update timing safety setiap 30 detik
        viewModelScope.launch {
            while (true) {
                _timingSafety.value = timingEngine.isCurrentTimeSafe()
                _recommendedTime.value = timingEngine.recommendBestStartTime()
                delay(30000)
            }
        }
    }
    
    // Contact operations
    fun importContacts() {
        viewModelScope.launch {
            val importedContacts = ContactImporter.importContacts(getApplication())
            contactDao.insertContacts(importedContacts)
        }
    }
    
    fun toggleContactSelection(contactId: Long, isSelected: Boolean) {
        viewModelScope.launch {
            contactDao.updateSelection(contactId, isSelected)
        }
    }
    
    fun selectAllContacts() {
        viewModelScope.launch {
            contactDao.updateAllSelection(true)
        }
    }
    
    fun deselectAllContacts() {
        viewModelScope.launch {
            contactDao.updateAllSelection(false)
        }
    }
    
    fun deleteContact(contact: Contact) {
        viewModelScope.launch {
            contactDao.deleteContact(contact)
        }
    }
    
    // Template operations
    fun saveTemplate(name: String, content: String) {
        viewModelScope.launch {
            val template = MessageTemplate(
                name = name,
                content = content,
                isActive = false
            )
            templateDao.insertTemplate(template)
        }
    }
    
    fun activateTemplate(templateId: Long) {
        viewModelScope.launch {
            templateDao.deactivateAllTemplates()
            templateDao.activateTemplate(templateId)
        }
    }
    
    fun deleteTemplate(template: MessageTemplate) {
        viewModelScope.launch {
            templateDao.deleteTemplate(template)
        }
    }
    
    // Blast operations
    fun startBlast(whatsAppType: WhatsAppType = WhatsAppType.REGULAR) {
        viewModelScope.launch {
            val selectedContacts = contacts.value.filter { it.isSelected }
            val template = activeTemplate.value
            
            if (selectedContacts.isEmpty()) {
                _blastState.value = BlastState.Error("Tidak ada kontak yang dipilih")
                return@launch
            }
            
            if (template == null) {
                _blastState.value = BlastState.Error("Tidak ada template pesan aktif")
                return@launch
            }
            
            // Safety check
            val safety = timingEngine.isCurrentTimeSafe()
            if (!safety.isSafe) {
                _blastState.value = BlastState.Error(safety.reason)
                return@launch
            }
            
            _blastState.value = BlastState.Running
            _totalToSend.value = selectedContacts.size
            _currentProgress.value = 0
            
            selectedContacts.forEachIndexed { index, contact ->
                if (_blastState.value != BlastState.Running) {
                    return@launch
                }
                
                // Personalisasi pesan
                val personalizedMessage = template.content.replace("{nama}", contact.name)
                
                // Buka WhatsApp
                val success = WhatsAppHelper.openWhatsAppWithMessage(
                    getApplication(),
                    contact.phoneNumber,
                    personalizedMessage,
                    whatsAppType
                )
                
                // Record history
                val history = SendHistory(
                    contactId = contact.id,
                    contactName = contact.name,
                    phoneNumber = contact.phoneNumber,
                    message = personalizedMessage,
                    status = if (success) SendStatus.SENT else SendStatus.FAILED,
                    whatsappType = whatsAppType
                )
                historyDao.insertHistory(history)
                
                if (success) {
                    contactDao.updateSentInfo(contact.id, System.currentTimeMillis())
                    timingEngine.recordMessageSent()
                }
                
                _currentProgress.value = index + 1
                
                // Delay sebelum pesan berikutnya
                if (index < selectedContacts.size - 1) {
                    val delayTime = timingEngine.calculateOptimalDelay(index + 1, selectedContacts.size)
                    delay(delayTime)
                    
                    // Re-check safety
                    val currentSafety = timingEngine.isCurrentTimeSafe()
                    if (!currentSafety.isSafe) {
                        _blastState.value = BlastState.Paused(currentSafety.reason)
                        return@launch
                    }
                }
            }
            
            timingEngine.resetConsecutiveCounter()
            _blastState.value = BlastState.Completed
        }
    }
    
    fun stopBlast() {
        _blastState.value = BlastState.Idle
        timingEngine.resetConsecutiveCounter()
    }
    
    fun resumeBlast() {
        // Resume akan restart dari awal dengan kontak yang masih selected
        startBlast()
    }
}

sealed class BlastState {
    object Idle : BlastState()
    object Running : BlastState()
    data class Paused(val reason: String) : BlastState()
    object Completed : BlastState()
    data class Error(val message: String) : BlastState()
}
