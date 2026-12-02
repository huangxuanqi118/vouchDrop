package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.DropRound
import com.example.model.UserAccount
import com.example.model.formatCents
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.UiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmoeHubScreen(
  roundsState: UiState<List<DropRound>>,
  userAccount: UserAccount?,
  isBusy: Boolean,
  onClaimAmoe: (DropRound, String) -> Unit,
) {
  val activeRounds =
    remember(roundsState) {
      (roundsState as? UiState.Success)?.data?.filter { it.status == "ACTIVE" }.orEmpty()
    }
  var selectedRoundId by remember { mutableStateOf("") }
  val selectedRound =
    remember(activeRounds, selectedRoundId) {
      activeRounds.firstOrNull { it.id == selectedRoundId } ?: activeRounds.firstOrNull()
    }

  var dropdownExpanded by remember { mutableStateOf(false) }
  var amoeApplicantName by remember(userAccount) { mutableStateOf(userAccount?.displayName ?: "") }
  var amoeStatementAccepted by remember { mutableStateOf(true) }

  // Interactive 5-second Brand Spotlight showcase (Zero third-party Ad SDKs)
  var spotlightRunning by remember { mutableStateOf(false) }
  var spotlightSecondsLeft by remember { mutableIntStateOf(5) }
  var spotlightReadyToClaim by remember { mutableStateOf(false) }

  LaunchedEffect(spotlightRunning) {
    if (spotlightRunning) {
      spotlightSecondsLeft = 5
      spotlightReadyToClaim = false
      while (spotlightSecondsLeft > 0) {
        delay(1000L)
        spotlightSecondsLeft--
      }
      spotlightRunning = false
      spotlightReadyToClaim = true
    }
  }

  val zh = isZhLang()
  val todayStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
  val checkedInToday = userAccount?.lastAmoeCheckInDate == todayStr

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item(key = "amoe_header") {
      Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f)),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.VerifiedUser,
              contentDescription = if (zh) "AMOE 合规声明" else "AMOE Legal Compliance",
              tint = MaterialTheme.colorScheme.tertiary,
            )
            Text(
              text = if (zh) "无需消费参与 (AMOE 合规通道)" else "No Purchase Necessary (AMOE)",
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
          }
          Text(
            text =
              if (zh)
                "所有免费 AMOE 途径获得的抽奖码均享有与付费购券礼包完全相同的中奖概率，并写入同样的毫秒级时间戳公开审计账本。"
              else
                "Free Alternate Method of Entry tickets carry identical draw odds and millisecond timestamp audit verification as voucher-pack tickets.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.9f),
          )
        }
      }
    }

    if (activeRounds.isEmpty()) {
      item(key = "no_active_amoe") {
        EmptyStateCard(
          icon = Icons.Filled.CalendarToday,
          title = if (zh) "暂无进行中的活动期次" else "No Active Drop Rounds",
          message =
            if (zh) "请稍后查看或联系管理员上架新一期商品。"
            else "Check back shortly or ask an admin to launch a new drop round.",
        )
      }
    } else if (selectedRound != null) {
      item(key = "round_selector") {
        val selectedTitle = AppText.roundTitle(selectedRound, zh)
        ExposedDropdownMenuBox(
          expanded = dropdownExpanded,
          onExpandedChange = { dropdownExpanded = !dropdownExpanded },
        ) {
          OutlinedTextField(
            value =
              if (zh) "第 #${selectedRound.roundNumber} 期 · $selectedTitle"
              else "Round #${selectedRound.roundNumber} · $selectedTitle",
            onValueChange = {},
            readOnly = true,
            label = { Text(if (zh) "选择免费参与的目标商品期次" else "Target Prize Round for Free Entry") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
            modifier =
              Modifier.fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .testTag("amoe_round_selector"),
          )
          ExposedDropdownMenu(
            expanded = dropdownExpanded,
            onDismissRequest = { dropdownExpanded = false },
          ) {
            activeRounds.forEach { round ->
              val title = AppText.roundTitle(round, zh)
              DropdownMenuItem(
                text = {
                  Text(
                    if (zh) "第 #${round.roundNumber} 期 · $title (余 ${round.remainingShares} 份)"
                    else "Round #${round.roundNumber} · $title (${round.remainingShares} left)"
                  )
                },
                onClick = {
                  selectedRoundId = round.id
                  dropdownExpanded = false
                },
              )
            }
          }
        }
      }

      // Path 1: Daily Check-In Streak
      item(key = "amoe_daily") {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.CalendarToday,
                  contentDescription = if (zh) "每日签到" else "Daily Check-In",
                  tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                  if (zh) "1. 每日签到连击领码" else "1. Daily Check-In Streak",
                  style = MaterialTheme.typography.titleMedium,
                )
              }
              ComplianceTag(
                text =
                  if (zh) "连签 ${userAccount?.amoeStreakDays ?: 0L} 天"
                  else "${userAccount?.amoeStreakDays ?: 0L} Day Streak",
                isHighlight = true,
              )
            }
            Text(
              text =
                if (zh) "每 24 小时可免费领取 1 个幸运抽奖码，无需任何购买。"
                else "Claim 1 complimentary Lucky Ticket every 24 hours without any purchase.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
              onClick = { onClaimAmoe(selectedRound, "AMOE_DAILY") },
              enabled = !isBusy && !checkedInToday,
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("amoe_daily_claim_btn"),
              shape = MaterialTheme.shapes.medium,
            ) {
              if (checkedInToday) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text(if (zh) "今日已领取" else "Claimed Today")
              } else {
                Text(if (zh) "领取今日免费抽奖码" else "Claim Free Daily Ticket")
              }
            }
          }
        }
      }

      // Path 2: First-Party Brand Discovery Product Spotlight (Zero Ad SDKs)
      item(key = "amoe_showcase") {
        val roundDisplayTitle = AppText.roundTitle(selectedRound, zh)
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Campaign,
                contentDescription = if (zh) "品牌商品探索" else "Product Spotlight",
                tint = MaterialTheme.colorScheme.secondary,
              )
              Text(
                if (zh) "2. 品牌商品深度探索" else "2. Brand Discovery Spotlight",
                style = MaterialTheme.typography.titleMedium,
              )
            }
            Text(
              text =
                if (zh)
                  "浏览「$roundDisplayTitle」(市场价 ${formatCents(selectedRound.msrpCents)}) 硬件亮点 5 秒，即可解锁 1 个免费 AMOE 抽奖码（纯原生展示，无第三方广告 SDK）。"
                else
                  "Explore featured specs for $roundDisplayTitle (MSRP ${formatCents(selectedRound.msrpCents)}) for 5 seconds to unlock an instant AMOE ticket. Built natively with zero third-party ad SDKs.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (spotlightRunning) {
              LinearProgressIndicator(
                progress = { (5 - spotlightSecondsLeft) / 5f },
                modifier = Modifier.fillMaxWidth().height(6.dp),
              )
              Text(
                text =
                  if (zh) "正在浏览硬件参数亮点… 剩余 ${spotlightSecondsLeft} 秒"
                  else "Reviewing hardware showcase... ${spotlightSecondsLeft}s remaining",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              if (!spotlightReadyToClaim) {
                OutlinedButton(
                  onClick = { spotlightRunning = true },
                  enabled = !spotlightRunning && !isBusy,
                  modifier = Modifier.fillMaxWidth().height(48.dp).testTag("amoe_spotlight_start_btn"),
                  shape = MaterialTheme.shapes.medium,
                ) {
                  Text(
                    if (spotlightRunning) {
                      if (zh) "正在浏览展示..." else "Reading Showcase..."
                    } else {
                      if (zh) "开始 5 秒商品探索" else "Start 5s Product Spotlight"
                    }
                  )
                }
              } else {
                Button(
                  onClick = {
                    spotlightReadyToClaim = false
                    onClaimAmoe(selectedRound, "AMOE_SHOWCASE")
                  },
                  enabled = !isBusy,
                  modifier = Modifier.fillMaxWidth().height(48.dp).testTag("amoe_spotlight_claim_btn"),
                  shape = MaterialTheme.shapes.medium,
                ) {
                  Text(if (zh) "领取探索免费抽奖码" else "Claim Free Spotlight Ticket")
                }
              }
            }
          }
        }
      }

      // Path 3: Official Digital AMOE Entry Request (Mail-In Equivalent)
      item(key = "amoe_form") {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.MailOutline,
                contentDescription = if (zh) "官方数字 AMOE 表单" else "Digital AMOE Request",
                tint = MaterialTheme.colorScheme.tertiary,
              )
              Text(
                if (zh) "3. 官方数字 AMOE 申请表" else "3. Digital AMOE Entry Request",
                style = MaterialTheme.typography.titleMedium,
              )
            }
            Text(
              text =
                if (zh)
                  "提交官方数字免购参与申请（等效海外邮寄明信片 AMOE 通道），立即为第 #${selectedRound.roundNumber} 期发放 1 个免费抽奖码。"
                else
                  "Submit an official digital request (equivalent to mail-in sweepstakes entry) for an immediate free ticket in Round #${selectedRound.roundNumber}.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
              value = amoeApplicantName,
              onValueChange = { amoeApplicantName = it },
              label = { Text(if (zh) "参与者姓名" else "Participant Full Name") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("amoe_name_input"),
            )
            Button(
              onClick = { onClaimAmoe(selectedRound, "AMOE_FORM") },
              enabled = !isBusy && amoeApplicantName.isNotBlank() && amoeStatementAccepted,
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("amoe_form_submit_btn"),
              shape = MaterialTheme.shapes.medium,
            ) {
              Text(if (zh) "提交免费 AMOE 申请 (+1 码)" else "Submit Free AMOE Request (+1 Ticket)")
            }
          }
        }
      }
    }

    item { Spacer(modifier = Modifier.height(12.dp)) }
  }
}
