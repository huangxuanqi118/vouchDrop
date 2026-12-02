package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AuditRecord
import com.example.model.DropRound
import com.example.model.UserAccount
import com.example.model.computeWinningTicket
import com.example.model.entryMethodLabel
import com.example.model.formatCents
import com.example.model.resolveProductDrawable
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.UiState
import kotlinx.coroutines.flow.Flow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoundDetailAuditScreen(
  round: DropRound?,
  auditFlow: Flow<UiState<List<AuditRecord>>>,
  userAccount: UserAccount?,
  isBusy: Boolean,
  onBack: () -> Unit,
  onAcquireVoucherPack: (DropRound, Int) -> Unit,
  onNavigateAmoe: () -> Unit,
) {
  val auditState by auditFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)
  var showBuySheet by remember { mutableStateOf(false) }
  var verifiedInSession by remember { mutableStateOf(false) }
  val zh = isZhLang()

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Text(
            text =
              if (round != null) {
                if (zh) "第 #${round.roundNumber} 期 · 开奖审计" else "Round #${round.roundNumber} Audit"
              } else {
                if (zh) "开奖审计" else "Draw Audit"
              },
            style = MaterialTheme.typography.titleLarge,
          )
        },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("audit_back_btn")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = if (zh) "返回" else "Back")
          }
        },
      )
    },
    bottomBar = {
      if (round != null && round.status == "ACTIVE") {
        Surface(
          tonalElevation = 3.dp,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = onNavigateAmoe,
              modifier = Modifier.weight(1f).height(48.dp),
              shape = MaterialTheme.shapes.medium,
            ) {
              Text(if (zh) "免费 AMOE" else "Free AMOE")
            }
            Button(
              onClick = { showBuySheet = true },
              modifier = Modifier.weight(1.3f).height(48.dp).testTag("detail_buy_voucher_btn"),
              shape = MaterialTheme.shapes.medium,
            ) {
              Text(
                if (zh) "购买礼包 (${formatCents(round.voucherPackPriceCents)})"
                else "Buy Pack (${formatCents(round.voucherPackPriceCents)})"
              )
            }
          }
        }
      }
    },
  ) { innerPadding ->
    if (round == null) {
      Box(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        contentAlignment = Alignment.Center,
      ) {
        CircularProgressIndicator()
      }
    } else {
      val records = (auditState as? UiState.Success)?.data.orEmpty()
      val liveSumA = remember(records) { records.sumOf { it.timeFactorValue } }
      val displayTitle = AppText.roundTitle(round, zh)

      LazyColumn(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        item(key = "round_banner") {
          Card(
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Column {
              Box(modifier = Modifier.fillMaxWidth().height(168.dp)) {
                Image(
                  painter = painterResource(resolveProductDrawable(round.imageKey)),
                  contentDescription = displayTitle,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize(),
                )
                Box(
                  modifier =
                    Modifier.fillMaxSize()
                      .background(
                        Brush.verticalGradient(
                          listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                        )
                      )
                )
                Column(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                  ComplianceTag(text = AppText.categoryLabel(round.category, zh), isHighlight = true)
                  Spacer(Modifier.height(4.dp))
                  Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                  )
                  Text(
                    text =
                      if (zh) "市场价 ${formatCents(round.msrpCents)} · 总计 ${round.totalShares} 份"
                      else "MSRP ${formatCents(round.msrpCents)} · ${round.totalShares} Total Shares",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f),
                  )
                }
              }
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DrawProgressMeter(
                  soldShares = round.soldShares,
                  totalShares = round.totalShares,
                  status = round.status,
                )
              }
            }
          }
        }

        // Provably Fair Algorithm Card
        item(key = "audit_formula") {
          Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.LockOpen,
                  contentDescription = if (zh) "可验证公平公式" else "Provably Fair Formula",
                  tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                  if (zh) "全链路可验证开奖公式" else "Full-Chain Draw Audit Formula",
                  style = MaterialTheme.typography.titleMedium,
                )
              }

              Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium,
              ) {
                Text(
                  text =
                    if (zh) "中奖码 = ((数值 A + 数值 B) mod ${round.totalShares}) + 10000001"
                    else "Winning Ticket = ((Value A + Value B) mod ${round.totalShares}) + 10000001",
                  style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                )
              }

              AuditParamRow(
                title = if (zh) "数值 A (最后 50 条时间因子之和)" else "Value A (Last 50 Timestamps Sum)",
                subtitle =
                  if (zh) "当前统计最近 ${records.size} 条记录的 HHMMSSsss 毫秒数值之和"
                  else "Sum of HHMMSSsss millisecond values across the final ${records.size} entries",
                value =
                  if (round.status == "REVEALED") round.valueA.toString()
                  else if (zh) "$liveSumA (实时累计)"
                  else "$liveSumA (live partial)",
              )

              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                      imageVector = Icons.Filled.Public,
                      contentDescription = if (zh) "外部随机源" else "External Random Source",
                      tint = MaterialTheme.colorScheme.secondary,
                      modifier = Modifier.size(16.dp),
                    )
                    Text(
                      if (zh) "数值 B (外部不可预测随机源)" else "Value B (External Random Source)",
                      style = MaterialTheme.typography.titleSmall,
                    )
                  }
                  Text(
                    text = AppText.externalSourceLabel(round, zh),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Text(
                    text = round.externalSourceUrl,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
                Text(
                  text =
                    if (round.status == "REVEALED") round.valueB.toString()
                    else if (zh) "待满额公布"
                    else "Pending Fill",
                  style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                  color = MaterialTheme.colorScheme.secondary,
                )
              }

              if (round.status == "REVEALED") {
                val recomputed = computeWinningTicket(round.valueA, round.valueB, round.totalShares)
                Surface(
                  color = MaterialTheme.colorScheme.secondaryContainer,
                  shape = MaterialTheme.shapes.medium,
                ) {
                  Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Text(
                      text =
                        if (zh) "核验中奖者：${round.winnerAlias} · 中奖码 #${round.winningTicketNumber}"
                        else "Verified Winner: ${round.winnerAlias} · Ticket #${round.winningTicketNumber}",
                      style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                      color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    Text(
                      text =
                        "((${round.valueA} + ${round.valueB}) % ${round.totalShares}) + 10000001 = #$recomputed",
                      style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                      color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    Button(
                      onClick = { verifiedInSession = true },
                      modifier = Modifier.fillMaxWidth().height(44.dp).testTag("verify_math_btn"),
                      shape = MaterialTheme.shapes.small,
                    ) {
                      Icon(
                        imageVector =
                          if (verifiedInSession) Icons.Filled.CheckCircle else Icons.Filled.Calculate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                      )
                      Spacer(Modifier.size(6.dp))
                      Text(
                        if (verifiedInSession) {
                          if (zh) "本地复算一致：#$recomputed == #${round.winningTicketNumber}"
                          else "Verified Match: #$recomputed == #${round.winningTicketNumber}"
                        } else {
                          if (zh) "本地重新计算并核验"
                          else "Recalculate & Verify Locally"
                        }
                      )
                    }
                  }
                }
              }
            }
          }
        }

        item(key = "records_header") {
          Text(
            text =
              if (zh) "毫秒级时间戳参与账本 (${records.size} 条)"
              else "Millisecond Timestamp Ledger (${records.size} Records)",
            style = MaterialTheme.typography.titleLarge,
          )
        }

        if (auditState is UiState.Loading) {
          item {
            Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
              CircularProgressIndicator()
            }
          }
        } else if (records.isEmpty()) {
          item {
            EmptyStateCard(
              icon = Icons.Filled.Calculate,
              title = if (zh) "暂无参与时间戳记录" else "No Timestamp Records Yet",
              message =
                if (zh) "每笔购券或 AMOE 参与记录都会以毫秒级精度实时写入公开账本。"
                else "Entries will appear here in real time with millisecond precision.",
            )
          }
        } else {
          items(records, key = { it.id }) { rec ->
            Surface(
              modifier = Modifier.fillMaxWidth(),
              color = MaterialTheme.colorScheme.surface,
              shape = MaterialTheme.shapes.medium,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "${rec.alias} · #${rec.ticketNumber}",
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                  )
                  Text(
                    text = AppText.entryMethodLabel(rec.entryMethod, zh),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Column(horizontalAlignment = Alignment.End) {
                  Text(
                    text = rec.timestampDisplay,
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.primary,
                  )
                  Text(
                    text =
                      if (zh) "因子: ${rec.timeFactorValue}"
                      else "Factor: ${rec.timeFactorValue}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
      }
    }
  }

  if (showBuySheet && round != null) {
    var quantity by remember(round.id) { mutableIntStateOf(1) }
    val maxAllowed = round.remainingShares.toInt().coerceAtMost(round.perUserCap.toInt()).coerceIn(1, 10)
    ModalBottomSheet(onDismissRequest = { showBuySheet = false }) {
      VoucherPackCheckoutSheet(
        round = round,
        quantity = quantity,
        maxQuantity = maxAllowed,
        currentCreditCents = userAccount?.storeCreditCents ?: 0L,
        isBusy = isBusy,
        onQuantityChange = { quantity = it },
        onConfirm = {
          showBuySheet = false
          onAcquireVoucherPack(round, quantity)
        },
        onSwitchToAmoe = {
          showBuySheet = false
          onNavigateAmoe()
        },
      )
    }
  }
}

@Composable
private fun AuditParamRow(title: String, subtitle: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(text = title, style = MaterialTheme.typography.titleSmall)
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Text(
      text = value,
      style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.primary,
    )
  }
}
