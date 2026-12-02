package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.UserEntry
import com.example.model.entryMethodLabel
import com.example.model.formatCents
import com.example.viewmodel.UiState

@Composable
fun MyEntriesScreen(
  entriesState: UiState<List<UserEntry>>,
  onOpenRoundAudit: (String) -> Unit,
  onOpenClaimPrize: (String) -> Unit,
) {
  var selectedFilter by remember { mutableStateOf("All") }
  val filters = listOf("All", "Ongoing", "Pending", "Won", "Not Won")
  val zh = isZhLang()

  Column(modifier = Modifier.fillMaxSize()) {
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      filters.forEach { key ->
        val displayLabel =
          if (!zh) key
          else when (key) {
            "All" -> "全部"
            "Ongoing" -> "进行中"
            "Pending" -> "待揭晓"
            "Won" -> "已中奖"
            "Not Won" -> "未中奖"
            else -> key
          }
        FilterChip(
          selected = selectedFilter == key,
          onClick = { selectedFilter = key },
          label = { Text(displayLabel) },
          modifier = Modifier.testTag("entries_filter_${key.lowercase().replace(" ", "_")}"),
        )
      }
    }

    when (entriesState) {
      is UiState.Loading -> {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator()
        }
      }
      is UiState.Error -> {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
          EmptyStateCard(
            icon = Icons.Filled.ConfirmationNumber,
            title = if (zh) "抽奖记录加载失败" else "Failed to load entries",
            message = entriesState.message,
          )
        }
      }
      is UiState.Success -> {
        val filtered =
          remember(entriesState.data, selectedFilter) {
            when (selectedFilter) {
              "Ongoing" -> entriesState.data.filter { it.status == "ONGOING" }
              "Pending" -> entriesState.data.filter { it.status == "PENDING_REVEAL" }
              "Won" -> entriesState.data.filter { it.status == "WON" || it.status == "CLAIMED" }
              "Not Won" -> entriesState.data.filter { it.status == "NOT_WON" }
              else -> entriesState.data
            }
          }

        if (filtered.isEmpty()) {
          Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            EmptyStateCard(
              icon = Icons.Filled.ConfirmationNumber,
              title = if (zh) "暂无抽奖记录" else "No Tickets Yet",
              message =
                if (zh)
                  "在「活动池」购买消费券礼包或在「免费领码」领取 AMOE 抽奖码后，您持有的全部抽奖码将展示在这里。"
                else
                  "Acquire a Voucher Pack on the Drops tab or claim a free AMOE ticket to see your verifiable ticket numbers here.",
            )
          }
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            items(filtered, key = { it.id }) { entry ->
              UserEntryCard(
                entry = entry,
                onOpenAudit = { onOpenRoundAudit(entry.roundId) },
                onOpenClaim = { onOpenClaimPrize(entry.id) },
              )
            }
            item { Spacer(modifier = Modifier.height(12.dp)) }
          }
        }
      }
    }
  }
}

@Composable
private fun UserEntryCard(
  entry: UserEntry,
  onOpenAudit: () -> Unit,
  onOpenClaim: () -> Unit,
) {
  val zh = isZhLang()
  val isWonOrClaimed = entry.status == "WON" || entry.status == "CLAIMED"
  val displayTitle = AppText.entryRoundTitle(entry.roundId, entry.roundTitle, zh)

  Card(
    modifier = Modifier.fillMaxWidth().testTag("entry_card_${entry.id}"),
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border =
      BorderStroke(
        width = if (entry.status == "WON") 2.dp else 1.dp,
        color =
          if (entry.status == "WON") MaterialTheme.colorScheme.secondary
          else MaterialTheme.colorScheme.outline,
      ),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ProductThumbnail(
          imageKey = entry.imageKey,
          contentDescription = displayTitle,
          modifier = Modifier.size(64.dp),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            ComplianceTag(
              text = AppText.entryMethodLabel(entry.entryMethod, zh),
              isHighlight = entry.entryMethod.startsWith("AMOE"),
            )
            ComplianceTag(
              text = AppText.entryStatusLabel(entry.status, zh),
              isHighlight = isWonOrClaimed,
            )
          }
          Text(
            text = displayTitle,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text =
              if (entry.creditGrantedCents > 0L) {
                if (zh) "${entry.ticketCount} 个抽奖码 · 已到账 +${formatCents(entry.creditGrantedCents)} 商城券"
                else "${entry.ticketCount} Ticket(s) · +${formatCents(entry.creditGrantedCents)} Credit Issued"
              } else {
                if (zh) "${entry.ticketCount} 个免费 AMOE 抽奖码"
                else "${entry.ticketCount} Free AMOE Ticket"
              },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      val ticketList =
        remember(entry.ticketStart, entry.ticketCount) {
          (0L until entry.ticketCount.coerceAtMost(20L)).map { entry.ticketStart + it }
        }
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(ticketList) { ticketNo ->
          TicketCodeChip(
            ticketNumber = ticketNo,
            isWinner = entry.winningTicketNumber == ticketNo,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = onOpenAudit,
          modifier = Modifier.weight(1f).height(46.dp),
          shape = MaterialTheme.shapes.medium,
        ) {
          Icon(Icons.Filled.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.size(6.dp))
          Text(if (zh) "开奖审计" else "Draw Audit")
        }
        if (isWonOrClaimed) {
          Button(
            onClick = onOpenClaim,
            modifier = Modifier.weight(1.1f).height(46.dp).testTag("claim_entry_${entry.id}"),
            shape = MaterialTheme.shapes.medium,
            colors =
              ButtonDefaults.buttonColors(
                containerColor =
                  if (entry.status == "WON") MaterialTheme.colorScheme.secondary
                  else MaterialTheme.colorScheme.tertiary
              ),
          ) {
            Icon(
              imageVector =
                if (entry.status == "WON") Icons.Filled.EmojiEvents
                else Icons.Filled.LocalShipping,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.size(6.dp))
            Text(
              if (entry.status == "WON") {
                if (zh) "立即领奖" else "Claim Prize"
              } else {
                if (zh) "物流 / 晒单" else "Track / Review"
              }
            )
          }
        }
      }
    }
  }
}
