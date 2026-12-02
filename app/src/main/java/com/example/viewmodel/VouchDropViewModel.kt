package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DrawParticipationOutcome
import com.example.data.VouchDropRepository
import com.example.model.AuditRecord
import com.example.model.CommunityReview
import com.example.model.DropRound
import com.example.model.PrizeClaim
import com.example.model.RiskEvent
import com.example.model.StoreItem
import com.example.model.StoreOrder
import com.example.model.UserAccount
import com.example.model.UserEntry
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>

  data class Success<T>(val data: T) : UiState<T>

  data class Error(val message: String) : UiState<Nothing>
}

class VouchDropViewModel(
  private val repository: VouchDropRepository,
  val currentUserId: String,
  val userDisplayName: String,
  val userEmail: String,
) : ViewModel() {

  private val _isAdmin = MutableStateFlow(false)
  val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

  private var isZh: Boolean = true

  fun setLanguage(zh: Boolean) {
    isZh = zh
  }

  private fun msg(zhText: String, enText: String): String = if (isZh) zhText else enText

  private val _isBusy = MutableStateFlow(false)
  val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

  private val _snackbarMessage = MutableStateFlow<String?>(null)
  val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

  private val _latestOutcome = MutableStateFlow<DrawParticipationOutcome?>(null)
  val latestOutcome: StateFlow<DrawParticipationOutcome?> = _latestOutcome.asStateFlow()

  val userAccountState: StateFlow<UiState<UserAccount?>> =
    repository
      .observeUserAccount(currentUserId)
      .toUiState("Failed to load wallet")

  val roundsState: StateFlow<UiState<List<DropRound>>> =
    repository
      .observeRounds()
      .toUiState("Failed to load drop rounds")

  val entriesState: StateFlow<UiState<List<UserEntry>>> =
    repository
      .observeUserEntries(currentUserId)
      .toUiState("Failed to load entries")

  val storeItemsState: StateFlow<UiState<List<StoreItem>>> =
    repository
      .observeStoreItems()
      .toUiState("Failed to load credit store")

  val storeOrdersState: StateFlow<UiState<List<StoreOrder>>> =
    repository
      .observeStoreOrders(currentUserId)
      .toUiState("Failed to load orders")

  val prizeClaimsState: StateFlow<UiState<List<PrizeClaim>>> =
    repository
      .observePrizeClaims(currentUserId)
      .toUiState("Failed to load claims")

  val reviewsState: StateFlow<UiState<List<CommunityReview>>> =
    repository
      .observeReviews()
      .toUiState("Failed to load reviews")

  @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
  val riskEventsState: StateFlow<UiState<List<RiskEvent>>> =
    _isAdmin
      .flatMapLatest { admin ->
        if (admin) {
          repository.observeRiskEvents().map<List<RiskEvent>, UiState<List<RiskEvent>>> {
            UiState.Success(it)
          }
        } else {
          flowOf(UiState.Success(emptyList()))
        }
      }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        emit(UiState.Error((firestoreError ?: error).message ?: "Failed to load risk events"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  init {
    viewModelScope.launch {
      repository.ensureUserAccount(currentUserId, userDisplayName, userEmail).onFailure { err ->
        _snackbarMessage.value = err.localizedMessage ?: msg("初始化用户档案失败", "Failed to initialize user profile")
      }
      val adminStatus = repository.checkIsAdmin(currentUserId, userEmail)
      _isAdmin.value = adminStatus
      repository.seedInitialCatalogIfEmpty(adminStatus).onFailure { err ->
        _snackbarMessage.value = err.localizedMessage ?: msg("初始化活动数据失败", "Failed to initialize catalog data")
      }
      repository.seedStarterUserEntriesIfEmpty(currentUserId).onFailure { err ->
        _snackbarMessage.value = err.localizedMessage ?: msg("初始化起步抽奖记录失败", "Failed to initialize starter entries")
      }
    }
  }

  fun observeAuditRecords(roundId: String): Flow<UiState<List<AuditRecord>>> =
    repository
      .observeAuditRecords(roundId)
      .map<List<AuditRecord>, UiState<List<AuditRecord>>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        emit(UiState.Error((firestoreError ?: error).message ?: "Failed to load audit records"))
      }

  fun clearSnackbar() {
    _snackbarMessage.value = null
  }

  fun clearOutcome() {
    _latestOutcome.value = null
  }

  fun acquireVoucherPack(round: DropRound, quantityPacks: Int) {
    if (_isBusy.value) return
    viewModelScope.launch {
      _isBusy.value = true
      val account = (userAccountState.value as? UiState.Success)?.data
      val res =
        repository.participateInRound(
          round = round,
          entryMethod = "VOUCHER_PACK",
          quantityPacks = quantityPacks,
          userDisplayName = userDisplayName,
          currentUserAccount = account,
        )
      res.onSuccess { outcome ->
        _latestOutcome.value = outcome
      }.onFailure { err ->
        _snackbarMessage.value = err.localizedMessage ?: msg("购券参与失败", "Unable to complete voucher pack acquisition")
      }
      _isBusy.value = false
    }
  }

  fun claimAmoeEntry(round: DropRound, method: String) {
    if (_isBusy.value) return
    viewModelScope.launch {
      _isBusy.value = true
      val account = (userAccountState.value as? UiState.Success)?.data
      val res =
        repository.participateInRound(
          round = round,
          entryMethod = method,
          quantityPacks = 1,
          userDisplayName = userDisplayName,
          currentUserAccount = account,
        )
      res.onSuccess { outcome ->
        _latestOutcome.value = outcome
      }.onFailure { err ->
        _snackbarMessage.value = err.localizedMessage ?: msg("免费 AMOE 领码失败", "Unable to claim AMOE free entry")
      }
      _isBusy.value = false
    }
  }

  fun redeemStoreItem(item: StoreItem, shippingSummary: String) {
    if (_isBusy.value) return
    viewModelScope.launch {
      _isBusy.value = true
      val balance = (userAccountState.value as? UiState.Success)?.data?.storeCreditCents ?: 0L
      val res = repository.redeemStoreItem(item, balance, shippingSummary)
      res.onSuccess { tracking ->
        _snackbarMessage.value = msg("兑换成功！物流单号：$tracking", "Redeemed ${item.title}! Tracking: $tracking")
      }.onFailure { err ->
        _snackbarMessage.value = err.localizedMessage ?: msg("商城兑换失败", "Redemption failed")
      }
      _isBusy.value = false
    }
  }

  fun submitPrizeClaim(
    entry: UserEntry,
    claimType: String,
    creditExchangeCents: Long,
    recipientName: String,
    phone: String,
    country: String,
    stateProvince: String,
    city: String,
    postalCode: String,
    streetAddress: String,
  ) {
    if (_isBusy.value) return
    viewModelScope.launch {
      _isBusy.value = true
      val res =
        repository.submitPrizeClaim(
          entry = entry,
          claimType = claimType,
          creditExchangeCents = creditExchangeCents,
          recipientName = recipientName,
          phone = phone,
          country = country,
          stateProvince = stateProvince,
          city = city,
          postalCode = postalCode,
          streetAddress = streetAddress,
        )
      res.onSuccess {
        _snackbarMessage.value =
          if (claimType == "CREDIT_EXCHANGE") {
            msg("已成功兑换为商城消费券余额！", "Converted prize to Store Credit balance!")
          } else {
            msg("领奖申请已提交！17TRACK 国际物流已激活。", "Claim submitted! 17TRACK shipment tracking active.")
          }
      }.onFailure { err ->
        _snackbarMessage.value = err.localizedMessage ?: msg("提交领奖失败", "Failed to submit claim")
      }
      _isBusy.value = false
    }
  }

  fun submitUnboxingReview(claim: PrizeClaim, rating: Int, comment: String, photoLabel: String) {
    if (_isBusy.value) return
    viewModelScope.launch {
      _isBusy.value = true
      val res =
        repository.confirmDeliveryAndSubmitReview(
          claim = claim,
          authorName = userDisplayName,
          rating = rating,
          comment = comment,
          photoLabel = photoLabel,
        )
      res.onSuccess {
        _snackbarMessage.value = msg("已确认收货并发布晒单！额外赠送 $0.50 商城券。", "Delivery confirmed & review posted! +$0.50 bonus Store Credit added.")
      }.onFailure { err ->
        _snackbarMessage.value = err.localizedMessage ?: msg("发布晒单失败", "Unable to post review")
      }
      _isBusy.value = false
    }
  }

  fun createAdminRound(
    title: String,
    subtitle: String,
    category: String,
    imageKey: String,
    msrpCents: Long,
    costCents: Long,
    packPriceCents: Long,
    packCreditCents: Long,
    totalShares: Long,
    roundNumber: Long,
    autoRestock: Boolean,
  ) {
    if (_isBusy.value) return
    viewModelScope.launch {
      _isBusy.value = true
      val res =
        repository.createAdminRound(
          title = title,
          subtitle = subtitle,
          category = category,
          imageKey = imageKey,
          msrpCents = msrpCents,
          procurementCostCents = costCents,
          voucherPackPriceCents = packPriceCents,
          voucherCreditCents = packCreditCents,
          totalShares = totalShares,
          perUserCap = 20L,
          roundNumber = roundNumber,
          autoRestock = autoRestock,
        )
      res.onSuccess {
        _snackbarMessage.value = msg("已上架第 #$roundNumber 期：$title", "Launched Round #$roundNumber: $title")
      }.onFailure { err ->
        _snackbarMessage.value = err.localizedMessage ?: msg("上架期次失败", "Failed to launch round")
      }
      _isBusy.value = false
    }
  }

  fun toggleAutoRestock(round: DropRound) {
    viewModelScope.launch {
      repository.toggleAutoRestock(round).onFailure { err ->
        _snackbarMessage.value = err.localizedMessage ?: msg("更新自动补货设置失败", "Failed to update Auto-Restock")
      }
    }
  }

  fun resolveRiskEvent(eventId: String, resolution: String) {
    viewModelScope.launch {
      repository.resolveRiskEvent(eventId, resolution).onSuccess {
        _snackbarMessage.value = msg("风控事件状态已更新", "Risk event marked as $resolution")
      }.onFailure { err ->
        _snackbarMessage.value = err.localizedMessage ?: msg("处理风控事件失败", "Failed to update risk event")
      }
    }
  }

  fun createDemoRiskEvent() {
    viewModelScope.launch {
      repository.createDemoRiskEvent(
        userAlias = "Flagged_Device_09",
        eventType = "DEVICE_FINGERPRINT",
        summary = "Simulated integrity mismatch: rapid AMOE form attempt on untrusted device profile.",
      ).onSuccess {
        _snackbarMessage.value = msg("已记录新的风控告警事件", "Recorded new fraud alert in Risk Console")
      }.onFailure { err ->
        _snackbarMessage.value = err.localizedMessage ?: msg("需要管理员权限", "Admin privileges required")
      }
    }
  }

  fun reseedDemoData() {
    if (_isBusy.value) return
    viewModelScope.launch {
      _isBusy.value = true
      val catalogRes = repository.seedInitialCatalogIfEmpty(_isAdmin.value)
      val starterRes = repository.seedStarterUserEntriesIfEmpty(currentUserId)
      if (catalogRes.isSuccess && starterRes.isSuccess) {
        _snackbarMessage.value = msg("初始化运营数据与起步记录已同步完成。", "Initial catalog & starter entries synchronized.")
      } else {
        val err = catalogRes.exceptionOrNull() ?: starterRes.exceptionOrNull()
        _snackbarMessage.value = err?.localizedMessage ?: msg("同步初始化数据失败", "Failed to synchronize initial data")
      }
      _isBusy.value = false
    }
  }

  private fun <T> Flow<T>.toUiState(errorFallback: String): StateFlow<UiState<T>> =
    map<T, UiState<T>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, errorFallback, rootError)
        emit(UiState.Error(rootError.message ?: errorFallback))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  private companion object {
    const val TAG = "VouchDropVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
