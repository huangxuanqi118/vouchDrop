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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.DropRound
import com.example.model.RiskEvent
import com.example.model.UserAccount
import com.example.model.formatCents
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.UiState
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountAndAdminScreen(
  userAccount: UserAccount?,
  userDisplayName: String,
  userEmail: String,
  isAdmin: Boolean,
  roundsState: UiState<List<DropRound>>,
  riskEventsState: UiState<List<RiskEvent>>,
  isBusy: Boolean,
  onSignOut: () -> Unit,
  onToggleAutoRestock: (DropRound) -> Unit,
  onCreateRound: (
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
  ) -> Unit,
  onResolveRiskEvent: (String, String) -> Unit,
  onSimulateRiskAlert: () -> Unit,
  onReseedData: () -> Unit,
  onToggleLanguage: () -> Unit = {},
) {
  val lang = LocalAppLang.current
  val zh = lang == AppLang.ZH
  var adminTab by remember { mutableIntStateOf(0) }
  var showCreateRoundDialog by remember { mutableStateOf(false) }

  val rounds = (roundsState as? UiState.Success)?.data.orEmpty()
  val riskEvents = (riskEventsState as? UiState.Success)?.data.orEmpty()

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // 1. User Account & Wallet Summary
    item(key = "user_profile_card") {
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = userAccount?.displayName?.ifBlank { userDisplayName } ?: userDisplayName,
                style = MaterialTheme.typography.titleLarge,
              )
              Text(
                text = userEmail.ifBlank { if (zh) "Google 认证账号" else "Google Verified Account" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            ComplianceTag(
              text =
                if (isAdmin) {
                  if (zh) "运营管理员" else "OPS ADMIN"
                } else {
                  if (zh) "普通会员" else "MEMBER"
                },
              isHighlight = isAdmin,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            MetricMiniBox(
              label = if (zh) "商城消费券" else "Store Credit",
              value = formatCents(userAccount?.storeCreditCents ?: 0L),
              modifier = Modifier.weight(1f),
            )
            MetricMiniBox(
              label = if (zh) "AMOE 连击" else "AMOE Streak",
              value =
                if (zh) "${userAccount?.amoeStreakDays ?: 0L} 天"
                else "${userAccount?.amoeStreakDays ?: 0L} days",
              modifier = Modifier.weight(1f),
            )
            val integrityRaw = userAccount?.deviceIntegrity ?: "VERIFIED"
            MetricMiniBox(
              label = if (zh) "设备安全" else "Integrity",
              value = if (zh && integrityRaw == "VERIFIED") "已校验" else integrityRaw,
              modifier = Modifier.weight(1f),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = if (zh) "界面语言 / App Language" else "App Language",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LanguageSwitchPill(
              lang = lang,
              onToggle = onToggleLanguage,
              modifier = Modifier.testTag("account_lang_switch"),
            )
          }

          OutlinedButton(
            onClick = onSignOut,
            modifier = Modifier.fillMaxWidth().height(46.dp).testTag("sign_out_btn"),
            shape = MaterialTheme.shapes.medium,
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ExitToApp,
              contentDescription = if (zh) "退出登录" else "Sign Out",
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.size(8.dp))
            Text(if (zh) "退出登录" else "Sign Out")
          }
        }
      }
    }

    // 2. B-Side Operations & Risk Control Section
    item(key = "admin_header") {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(
            imageVector = Icons.Filled.AdminPanelSettings,
            contentDescription = if (zh) "运营管理后台" else "Admin Console",
            tint = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = if (zh) "运营后台与风控系统" else "Operations & Risk Control",
            style = MaterialTheme.typography.titleLarge,
          )
        }
        if (isAdmin) {
          Button(
            onClick = { showCreateRoundDialog = true },
            modifier = Modifier.height(40.dp).testTag("open_create_round_btn"),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
            shape = MaterialTheme.shapes.small,
          ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.size(4.dp))
            Text(if (zh) "新建期次" else "New Round")
          }
        }
      }
    }

    if (!isAdmin) {
      item(key = "admin_restricted") {
        EmptyStateCard(
          icon = Icons.Filled.Security,
          title = if (zh) "需要运营管理员权限" else "Ops Admin Privileges Required",
          message =
            if (zh) {
              "财务对账、期次配置及反作弊风控受 Firestore RBAC 权限规则保护，仅限已授权运营管理员账号访问。"
            } else {
              "Financial reconciliation, round configuration, and anti-fraud controls are protected by Firestore RBAC rules and restricted to verified operations accounts."
            },
        )
      }
    } else {
      item(key = "admin_tabs") {
        SecondaryTabRow(selectedTabIndex = adminTab) {
          Tab(
            selected = adminTab == 0,
            onClick = { adminTab = 0 },
            text = { Text(if (zh) "财务对账" else "Economics") },
            modifier = Modifier.testTag("admin_tab_economics"),
          )
          Tab(
            selected = adminTab == 1,
            onClick = { adminTab = 1 },
            text = { Text(if (zh) "期次管理" else "Rounds") },
            modifier = Modifier.testTag("admin_tab_rounds"),
          )
          Tab(
            selected = adminTab == 2,
            onClick = { adminTab = 2 },
            text = { Text(if (zh) "反作弊风控" else "Anti-Fraud") },
            modifier = Modifier.testTag("admin_tab_risk"),
          )
        }
      }

      when (adminTab) {
        0 -> {
          item(key = "economics_summary") {
            val totalGrossCents = rounds.sumOf { it.soldShares * it.voucherPackPriceCents }
            val estFeesCents = (totalGrossCents * 0.029).toLong()
            val totalCostCents =
              rounds.sumOf {
                val fillRatio = if (it.totalShares > 0) it.soldShares.toDouble() / it.totalShares else 0.0
                (it.procurementCostCents * fillRatio).toLong()
              }
            val netProfitCents = totalGrossCents - estFeesCents - totalCostCents
            val marginPct =
              if (totalGrossCents > 0L) (netProfitCents.toDouble() / totalGrossCents) * 100.0 else 0.0

            Card(
              shape = MaterialTheme.shapes.large,
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  Icon(
                    imageVector = Icons.Filled.Analytics,
                    contentDescription = if (zh) "财务对账" else "Financial Reconciliation",
                    tint = MaterialTheme.colorScheme.tertiary,
                  )
                  Text(
                    text = if (zh) "平台财务总览与对账" else "Platform Financial Reconciliation",
                    style = MaterialTheme.typography.titleMedium,
                  )
                }
                FinanceRow(
                  if (zh) "消费券礼包实收总额" else "Gross Voucher Volume",
                  formatCents(totalGrossCents),
                )
                FinanceRow(
                  if (zh) "支付渠道手续费 (~2.9%)" else "Payment Processing (~2.9%)",
                  "-${formatCents(estFeesCents)}",
                )
                FinanceRow(
                  if (zh) "已分摊商品采购成本" else "Allocated Procurement Cost",
                  "-${formatCents(totalCostCents)}",
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                FinanceRow(
                  if (zh) "预估毛利净额" else "Estimated Net Margin",
                  "${formatCents(netProfitCents)} (${String.format(Locale.US, "%.1f%%", marginPct)})",
                  highlight = true,
                )
              }
            }
          }

          items(rounds, key = { "econ_${it.id}" }) { round ->
            val roundRev = round.soldShares * round.voucherPackPriceCents
            val targetRev = round.totalShares * round.voucherPackPriceCents
            val projectedMargin = targetRev - round.procurementCostCents - (targetRev * 0.029).toLong()
            val title = AppText.roundTitle(round, zh)
            Surface(
              modifier = Modifier.fillMaxWidth(),
              color = MaterialTheme.colorScheme.surface,
              shape = MaterialTheme.shapes.medium,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text(
                    text = if (zh) "第 ${round.roundNumber} 期 · $title" else "Round #${round.roundNumber} · $title",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                  )
                  ComplianceTag(text = AppText.roundStatusLabel(round.status, zh))
                }
                Text(
                  text =
                    if (zh) {
                      "已收 ${formatCents(roundRev)} / 目标 ${formatCents(targetRev)} · 采购成本 ${formatCents(round.procurementCostCents)}"
                    } else {
                      "Collected: ${formatCents(roundRev)} / Target ${formatCents(targetRev)} · Cost: ${formatCents(round.procurementCostCents)}"
                    },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text =
                    if (zh) "预计满额全期毛利: ${formatCents(projectedMargin)}"
                    else "Projected Full-Round Net Gross Profit: ${formatCents(projectedMargin)}",
                  style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                  color = MaterialTheme.colorScheme.tertiary,
                )
              }
            }
          }
        }
        1 -> {
          item(key = "rounds_sync_toolbar") {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = if (zh) "在售与已开奖期次" else "Active & Revealed Rounds",
                style = MaterialTheme.typography.titleMedium,
              )
              OutlinedButton(
                onClick = onReseedData,
                enabled = !isBusy,
                modifier = Modifier.height(40.dp).testTag("sync_init_data_btn"),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                shape = MaterialTheme.shapes.small,
              ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
                Text(
                  text = if (zh) "初始化示例数据" else "Init Sample Data",
                  style = MaterialTheme.typography.labelMedium,
                )
              }
            }
          }

          items(rounds, key = { "adm_${it.id}" }) { round ->
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = MaterialTheme.shapes.medium,
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("#${round.roundNumber} ${AppText.roundTitle(round, zh)}", style = MaterialTheme.typography.titleSmall)
                  Text(
                    text =
                      if (zh) "${round.soldShares}/${round.totalShares} 份 · 单人上限 ${round.perUserCap} 份"
                      else "${round.soldShares}/${round.totalShares} shares · Cap ${round.perUserCap}/user",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Column(horizontalAlignment = Alignment.End) {
                  Text(if (zh) "自动下一期" else "Auto-Restock", style = MaterialTheme.typography.labelSmall)
                  Switch(
                    checked = round.autoRestock,
                    onCheckedChange = { onToggleAutoRestock(round) },
                    modifier = Modifier.testTag("restock_switch_${round.id}"),
                  )
                }
              }
            }
          }
        }
        2 -> {
          item(key = "risk_toolbar") {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                  imageVector = Icons.Filled.GppGood,
                  contentDescription = if (zh) "反作弊风控引擎" else "Anti-Fraud Engine",
                  tint = MaterialTheme.colorScheme.tertiary,
                )
                Text(
                  text = if (zh) "设备指纹与拒付监控" else "Device & Chargeback Monitor",
                  style = MaterialTheme.typography.titleMedium,
                )
              }
              TextButton(onClick = onSimulateRiskAlert, modifier = Modifier.testTag("simulate_risk_btn")) {
                Text(if (zh) "+ 模拟告警" else "+ Test Flag")
              }
            }
          }

          items(riskEvents, key = { it.id }) { event ->
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = MaterialTheme.shapes.medium,
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Warning,
                      contentDescription = event.severity,
                      tint =
                        if (event.severity == "HIGH") MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.secondary,
                      modifier = Modifier.size(18.dp),
                    )
                    Text(
                      text = "${event.userAlias} · ${AppText.riskTypeLabel(event.eventType, zh)}",
                      style = MaterialTheme.typography.titleSmall,
                    )
                  }
                  ComplianceTag(
                    text = AppText.riskResolutionLabel(event.resolution, zh),
                    isHighlight = event.resolution == "OPEN",
                  )
                }
                Text(
                  text = AppText.riskSummary(event, zh),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (event.resolution == "OPEN") {
                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                      onClick = { onResolveRiskEvent(event.id, "VOIDED_TICKETS") },
                      modifier = Modifier.weight(1f).height(40.dp),
                      contentPadding = PaddingValues(horizontal = 8.dp),
                    ) {
                      Text(if (zh) "作废抽奖码" else "Void Tickets", style = MaterialTheme.typography.labelSmall)
                    }
                    Button(
                      onClick = { onResolveRiskEvent(event.id, "ACCOUNT_FROZEN") },
                      modifier = Modifier.weight(1f).height(40.dp),
                      contentPadding = PaddingValues(horizontal = 8.dp),
                    ) {
                      Text(if (zh) "冻结" else "Freeze", style = MaterialTheme.typography.labelSmall)
                    }
                    TextButton(
                      onClick = { onResolveRiskEvent(event.id, "DISMISSED") },
                      modifier = Modifier.height(40.dp),
                    ) {
                      Text(if (zh) "忽略" else "Dismiss", style = MaterialTheme.typography.labelSmall)
                    }
                  }
                }
              }
            }
          }
        }
      }
    }

    item { Spacer(modifier = Modifier.height(16.dp)) }
  }

  if (showCreateRoundDialog) {
    val nextRoundNum = (rounds.maxOfOrNull { it.roundNumber } ?: 108L) + 1L
    CreateRoundDialog(
      defaultRoundNumber = nextRoundNum,
      isBusy = isBusy,
      onDismiss = { showCreateRoundDialog = false },
      onConfirm = { title, subtitle, category, imageKey, msrpCents, costCents, packPrice, packCredit, shares, autoRestock ->
        showCreateRoundDialog = false
        onCreateRound(
          title,
          subtitle,
          category,
          imageKey,
          msrpCents,
          costCents,
          packPrice,
          packCredit,
          shares,
          nextRoundNum,
          autoRestock,
        )
      },
    )
  }
}

@Composable
private fun MetricMiniBox(label: String, value: String, modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier,
    color = MaterialTheme.colorScheme.surfaceVariant,
    shape = MaterialTheme.shapes.small,
  ) {
    Column(modifier = Modifier.padding(10.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

@Composable
private fun FinanceRow(label: String, value: String, highlight: Boolean = false) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
      color = if (highlight) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
    )
  }
}

@Composable
private fun CreateRoundDialog(
  defaultRoundNumber: Long,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onConfirm: (
    title: String,
    subtitle: String,
    category: String,
    imageKey: String,
    msrpCents: Long,
    costCents: Long,
    packPriceCents: Long,
    packCreditCents: Long,
    totalShares: Long,
    autoRestock: Boolean,
  ) -> Unit,
) {
  val zh = isZhLang()
  var title by remember(zh) {
    mutableStateOf(if (zh) "Creator Studio 声学降噪套装" else "Creator Studio Audio Bundle")
  }
  var subtitle by remember(zh) {
    mutableStateOf(if (zh) "无线主动降噪 + USB-C 无损声卡转接器" else "Wireless ANC + USB-C DAC Adapter")
  }
  var category by remember { mutableStateOf("Audio") }
  var msrpDollars by remember { mutableStateOf("399") }
  var costDollars by remember { mutableStateOf("280") }
  var totalSharesStr by remember { mutableStateOf("200") }
  var autoRestock by remember { mutableStateOf(true) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (zh) "发起第 $defaultRoundNumber 期" else "Launch Round #$defaultRoundNumber") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text(if (zh) "商品标题" else "Product Title") },
          singleLine = true,
        )
        OutlinedTextField(
          value = subtitle,
          onValueChange = { subtitle = it },
          label = { Text(if (zh) "副标题 / 规格说明" else "Subtitle / Specs") },
          singleLine = true,
        )
        OutlinedTextField(
          value = category,
          onValueChange = { category = it },
          label = { Text(if (zh) "商品类目 (Audio / Flagship Tech / Wearables)" else "Category") },
          singleLine = true,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = msrpDollars,
            onValueChange = { msrpDollars = it.filter(Char::isDigit) },
            label = { Text(if (zh) "市场指导价 ($)" else "MSRP ($)") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = costDollars,
            onValueChange = { costDollars = it.filter(Char::isDigit) },
            label = { Text(if (zh) "采购成本 ($)" else "Cost ($)") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
        OutlinedTextField(
          value = totalSharesStr,
          onValueChange = { totalSharesStr = it.filter(Char::isDigit) },
          label = { Text(if (zh) "目标总份数 (10..10000)" else "Total Shares (10..10000)") },
          singleLine = true,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = if (zh) "满额自动开启下一期" else "Auto-Restock Next Round",
            style = MaterialTheme.typography.bodyMedium,
          )
          Switch(checked = autoRestock, onCheckedChange = { autoRestock = it })
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val msrp = (msrpDollars.toLongOrNull() ?: 399L).coerceAtLeast(10L) * 100L
          val cost = (costDollars.toLongOrNull() ?: 280L).coerceAtLeast(5L) * 100L
          val shares = (totalSharesStr.toLongOrNull() ?: 200L).coerceIn(10L, 10000L)
          onConfirm(
            title,
            subtitle,
            category,
            "img_prod_audio",
            msrp,
            cost,
            199L,
            200L,
            shares,
            autoRestock,
          )
        },
        enabled = !isBusy && title.isNotBlank(),
      ) {
        Text(if (zh) "发布期次" else "Publish Round")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(if (zh) "取消" else "Cancel") }
    },
  )
}
