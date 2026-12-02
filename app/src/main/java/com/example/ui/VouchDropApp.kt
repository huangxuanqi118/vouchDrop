package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.VouchDropRepository
import com.example.data.attemptAutoSignIn
import com.example.data.signOutUser
import com.example.model.formatCents
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.UiState
import com.example.viewmodel.VouchDropViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_DROPS = "drops"
const val ROUTE_AMOE = "amoe"
const val ROUTE_STORE = "store"
const val ROUTE_ENTRIES = "entries"
const val ROUTE_ACCOUNT = "account"
const val ROUTE_ROUND_DETAIL = "round/{roundId}"
const val ROUTE_CLAIM_PRIZE = "claim/{entryId}"

private data class NavDest(
  val route: String,
  val labelFn: (Boolean) -> String,
  val icon: ImageVector,
  val testTag: String,
)

private val primaryDestinations =
  listOf(
    NavDest(ROUTE_DROPS, AppText::navDrops, Icons.Filled.LocalFireDepartment, "nav_drops"),
    NavDest(ROUTE_AMOE, AppText::navAmoe, Icons.Filled.CardGiftcard, "nav_amoe"),
    NavDest(ROUTE_STORE, AppText::navStore, Icons.Filled.Storefront, "nav_store"),
    NavDest(ROUTE_ENTRIES, AppText::navEntries, Icons.Filled.ConfirmationNumber, "nav_entries"),
    NavDest(ROUTE_ACCOUNT, AppText::navAccount, Icons.Filled.Person, "nav_account"),
  )

@Composable
fun AppContent() {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var appLang by remember { mutableStateOf(LanguagePrefs.load(context)) }
  val toggleLanguage: () -> Unit = {
    val next = if (appLang == AppLang.ZH) AppLang.EN else AppLang.ZH
    appLang = next
    LanguagePrefs.save(context, next)
  }

  var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

  DisposableEffect(Unit) {
    val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
    Firebase.auth.addAuthStateListener(listener)
    onDispose { Firebase.auth.removeAuthStateListener(listener) }
  }

  LaunchedEffect(Unit) {
    if (Firebase.auth.currentUser == null) {
      attemptAutoSignIn(
        context = context,
        credentialManager = credentialManager,
        onAuthSuccess = { currentUser = Firebase.auth.currentUser },
        onUnauthenticated = {},
        scope = scope,
      )
    }
  }

  CompositionLocalProvider(LocalAppLang provides appLang) {
    val user = currentUser
    if (user == null) {
      AuthScreen(
        onAuthSuccess = { currentUser = Firebase.auth.currentUser },
        onToggleLanguage = toggleLanguage,
      )
    } else {
      val uid = user.uid
      key(uid) {
        val viewModel: VouchDropViewModel =
          viewModel(
            key = uid,
            factory =
              viewModelFactory {
                initializer {
                  val app =
                    checkNotNull(this[APPLICATION_KEY]) {
                      "APPLICATION_KEY missing from CreationExtras"
                    }
                  val databaseId = app.getString(R.string.firestore_database_id)
                  val db = FirebaseFirestore.getInstance(databaseId)
                  VouchDropViewModel(
                    repository = VouchDropRepository(db),
                    currentUserId = uid,
                    userDisplayName = user.displayName ?: "VouchDrop Member",
                    userEmail = user.email ?: "",
                  )
                }
              },
          )
        MainVouchDropScaffold(
          viewModel = viewModel,
          onToggleLanguage = toggleLanguage,
          onSignOut = {
            signOutUser(
              credentialManager = credentialManager,
              scope = scope,
              onSignOutComplete = { currentUser = null },
            )
          },
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainVouchDropScaffold(
  viewModel: VouchDropViewModel,
  onToggleLanguage: () -> Unit,
  onSignOut: () -> Unit,
) {
  val lang = LocalAppLang.current
  val zh = lang == AppLang.ZH
  LaunchedEffect(lang) { viewModel.setLanguage(lang == AppLang.ZH) }
  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route ?: ROUTE_DROPS

  val userAccountState by viewModel.userAccountState.collectAsStateWithLifecycle()
  val roundsState by viewModel.roundsState.collectAsStateWithLifecycle()
  val entriesState by viewModel.entriesState.collectAsStateWithLifecycle()
  val storeItemsState by viewModel.storeItemsState.collectAsStateWithLifecycle()
  val storeOrdersState by viewModel.storeOrdersState.collectAsStateWithLifecycle()
  val prizeClaimsState by viewModel.prizeClaimsState.collectAsStateWithLifecycle()
  val reviewsState by viewModel.reviewsState.collectAsStateWithLifecycle()
  val riskEventsState by viewModel.riskEventsState.collectAsStateWithLifecycle()
  val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
  val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
  val snackbarMsg by viewModel.snackbarMessage.collectAsStateWithLifecycle()
  val latestOutcome by viewModel.latestOutcome.collectAsStateWithLifecycle()

  val userAccount = (userAccountState as? UiState.Success)?.data
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(snackbarMsg) {
    val msg = snackbarMsg
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearSnackbar()
    }
  }

  val isTopLevelRoute = primaryDestinations.any { it.route == currentRoute }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    Row(modifier = Modifier.fillMaxSize()) {
      if (useRail && isTopLevelRoute) {
        NavigationRail(modifier = Modifier.fillMaxHeight()) {
          Spacer(Modifier.height(12.dp))
          primaryDestinations.forEach { dest ->
            val label = dest.labelFn(zh)
            NavigationRailItem(
              selected = currentRoute == dest.route,
              onClick = {
                navController.navigate(dest.route) {
                  popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                  launchSingleTop = true
                  restoreState = true
                }
              },
              icon = { Icon(dest.icon, contentDescription = label) },
              label = { Text(label) },
              modifier = Modifier.testTag(dest.testTag),
            )
          }
        }
      }

      Scaffold(
        modifier = Modifier.weight(1f),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
          if (isTopLevelRoute) {
            TopAppBar(
              title = {
                Text(
                  text = stringResource(R.string.app_name),
                  style = MaterialTheme.typography.headlineSmall,
                )
              },
              actions = {
                LanguageSwitchPill(
                  lang = lang,
                  onToggle = onToggleLanguage,
                  modifier = Modifier.padding(end = 8.dp).testTag("topbar_lang_switch"),
                )
                CreditBalancePill(
                  creditCents = userAccount?.storeCreditCents ?: 0L,
                  modifier = Modifier.padding(end = 12.dp),
                )
              },
            )
          }
        },
        bottomBar = {
          if (!useRail && isTopLevelRoute) {
            NavigationBar {
              primaryDestinations.forEach { dest ->
                val label = dest.labelFn(zh)
                NavigationBarItem(
                  selected = currentRoute == dest.route,
                  onClick = {
                    navController.navigate(dest.route) {
                      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                      launchSingleTop = true
                      restoreState = true
                    }
                  },
                  icon = { Icon(dest.icon, contentDescription = label) },
                  label = { Text(label, maxLines = 1) },
                  modifier = Modifier.testTag(dest.testTag),
                )
              }
            }
          }
        },
      ) { innerPadding ->
        NavHost(
          navController = navController,
          startDestination = ROUTE_DROPS,
          modifier = Modifier.fillMaxSize().padding(innerPadding),
        ) {
          composable(ROUTE_DROPS) {
            DropPoolScreen(
              roundsState = roundsState,
              reviewsState = reviewsState,
              userAccount = userAccount,
              isBusy = isBusy,
              onOpenRoundDetail = { roundId -> navController.navigate("round/$roundId") },
              onNavigateAmoe = {
                navController.navigate(ROUTE_AMOE) {
                  popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                  launchSingleTop = true
                  restoreState = true
                }
              },
              onAcquireVoucherPack = { round, qty -> viewModel.acquireVoucherPack(round, qty) },
            )
          }
          composable(ROUTE_AMOE) {
            AmoeHubScreen(
              roundsState = roundsState,
              userAccount = userAccount,
              isBusy = isBusy,
              onClaimAmoe = { round, method -> viewModel.claimAmoeEntry(round, method) },
            )
          }
          composable(ROUTE_STORE) {
            CreditStoreScreen(
              storeItemsState = storeItemsState,
              storeOrdersState = storeOrdersState,
              userAccount = userAccount,
              isBusy = isBusy,
              onRedeemItem = { item, address -> viewModel.redeemStoreItem(item, address) },
            )
          }
          composable(ROUTE_ENTRIES) {
            MyEntriesScreen(
              entriesState = entriesState,
              onOpenRoundAudit = { roundId -> navController.navigate("round/$roundId") },
              onOpenClaimPrize = { entryId -> navController.navigate("claim/$entryId") },
            )
          }
          composable(ROUTE_ACCOUNT) {
            AccountAndAdminScreen(
              userAccount = userAccount,
              userDisplayName = viewModel.userDisplayName,
              userEmail = viewModel.userEmail,
              isAdmin = isAdmin,
              roundsState = roundsState,
              riskEventsState = riskEventsState,
              isBusy = isBusy,
              onSignOut = onSignOut,
              onToggleAutoRestock = { round -> viewModel.toggleAutoRestock(round) },
              onCreateRound = {
                title,
                subtitle,
                category,
                imageKey,
                msrpCents,
                costCents,
                packPrice,
                packCredit,
                shares,
                roundNum,
                autoRestock ->
                viewModel.createAdminRound(
                  title,
                  subtitle,
                  category,
                  imageKey,
                  msrpCents,
                  costCents,
                  packPrice,
                  packCredit,
                  shares,
                  roundNum,
                  autoRestock,
                )
              },
              onResolveRiskEvent = { id, res -> viewModel.resolveRiskEvent(id, res) },
              onSimulateRiskAlert = { viewModel.createDemoRiskEvent() },
              onReseedData = { viewModel.reseedDemoData() },
              onToggleLanguage = onToggleLanguage,
            )
          }
          composable(
            route = ROUTE_ROUND_DETAIL,
            arguments = listOf(navArgument("roundId") { type = NavType.StringType }),
          ) { entry ->
            val roundId = entry.arguments?.getString("roundId").orEmpty()
            val round =
              (roundsState as? UiState.Success)?.data?.firstOrNull { it.id == roundId }
            val auditFlow = remember(roundId) { viewModel.observeAuditRecords(roundId) }
            RoundDetailAuditScreen(
              round = round,
              auditFlow = auditFlow,
              userAccount = userAccount,
              isBusy = isBusy,
              onBack = { navController.popBackStack() },
              onAcquireVoucherPack = { r, qty -> viewModel.acquireVoucherPack(r, qty) },
              onNavigateAmoe = {
                navController.navigate(ROUTE_AMOE) {
                  popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                  launchSingleTop = true
                  restoreState = true
                }
              },
            )
          }
          composable(
            route = ROUTE_CLAIM_PRIZE,
            arguments = listOf(navArgument("entryId") { type = NavType.StringType }),
          ) { entry ->
            val entryId = entry.arguments?.getString("entryId").orEmpty()
            val userEntry =
              (entriesState as? UiState.Success)?.data?.firstOrNull { it.id == entryId }
            val round =
              (roundsState as? UiState.Success)?.data?.firstOrNull { it.id == userEntry?.roundId }
            val existingClaim =
              (prizeClaimsState as? UiState.Success)?.data?.firstOrNull { it.entryId == entryId }
            ClaimPrizeScreen(
              entry = userEntry,
              round = round,
              existingClaim = existingClaim,
              isBusy = isBusy,
              onBack = { navController.popBackStack() },
              onSubmitClaim = { e, type, exchangeCents, name, phone, country, state, city, zip, street ->
                viewModel.submitPrizeClaim(
                  e,
                  type,
                  exchangeCents,
                  name,
                  phone,
                  country,
                  state,
                  city,
                  zip,
                  street,
                )
              },
              onConfirmAndReview = { claim, stars, comment, photoLabel ->
                viewModel.submitUnboxingReview(claim, stars, comment, photoLabel)
              },
            )
          }
        }
      }
    }
  }

  val outcome = latestOutcome
  if (outcome != null) {
    AlertDialog(
      onDismissRequest = { viewModel.clearOutcome() },
      icon = {
        Icon(
          imageVector = Icons.Filled.EmojiEvents,
          contentDescription = null,
          tint =
            if (outcome.userWon) MaterialTheme.colorScheme.secondary
            else MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(34.dp),
        )
      },
      title = {
        Text(
          text =
            when {
              outcome.userWon -> if (zh) "恭喜！幸运抽奖码已中奖！" else "Congratulations! Winning Ticket Drawn!"
              outcome.roundCompleted -> if (zh) "本期已满额并完成开奖" else "Round Filled & Draw Completed"
              else -> if (zh) "抽奖码已发放并已审计" else "Tickets Issued & Verified"
            }
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          if (outcome.creditsGrantedCents > 0L) {
            Text(
              text =
                if (zh) "商城消费券已到账：+${formatCents(outcome.creditsGrantedCents)}"
                else "Store Credit Credited: +${formatCents(outcome.creditsGrantedCents)}",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.tertiary,
            )
          }
          val ticketRange =
            if (outcome.ticketCount == 1) "#${outcome.ticketStart}"
            else "#${outcome.ticketStart} .. #${outcome.ticketStart + outcome.ticketCount - 1}"
          Text(
            text = if (zh) "您的抽奖码：$ticketRange" else "Your Ticket(s): $ticketRange",
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
          )
          if (outcome.roundCompleted) {
            Text(
              text = if (zh) "本期中奖幸运码：#${outcome.winningTicketNumber}" else "Winning Ticket: #${outcome.winningTicketNumber}",
              style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
              color = MaterialTheme.colorScheme.secondary,
            )
            Text(
              text =
                if (outcome.userWon) {
                  if (zh) "您已命中公开透明算法中奖码！可立即填写海外收货地址领奖或兑换等值商城余额。"
                  else "You matched the provably fair draw! Claim your prize or convert to Store Credit now."
                } else {
                  if (zh) "本期全部参与记录的毫秒级时间戳已完整上链至全链路审计台账，欢迎随时复算验证。"
                  else "Every ticket's millisecond timestamp has been published to the Full-Chain Audit ledger."
                },
              style = MaterialTheme.typography.bodySmall,
            )
          }
        }
      },
      confirmButton = {
        if (outcome.userWon) {
          Button(
            onClick = {
              val entryId = outcome.entryId
              viewModel.clearOutcome()
              navController.navigate("claim/$entryId")
            }
          ) {
            Text(if (zh) "立即领奖" else "Claim Prize")
          }
        } else {
          Button(onClick = { viewModel.clearOutcome() }) {
            Text(if (zh) "完成" else "Done")
          }
        }
      },
      dismissButton = {
        if (outcome.userWon) {
          TextButton(onClick = { viewModel.clearOutcome() }) {
            Text(if (zh) "稍后" else "Later")
          }
        }
      },
    )
  }
}
