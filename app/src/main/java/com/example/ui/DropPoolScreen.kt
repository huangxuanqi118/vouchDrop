package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CommunityReview
import com.example.model.DropRound
import com.example.model.UserAccount
import com.example.model.formatCents
import com.example.model.resolveProductDrawable
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DropPoolScreen(
  roundsState: UiState<List<DropRound>>,
  reviewsState: UiState<List<CommunityReview>>,
  userAccount: UserAccount?,
  isBusy: Boolean,
  onOpenRoundDetail: (String) -> Unit,
  onNavigateAmoe: () -> Unit,
  onAcquireVoucherPack: (DropRound, Int) -> Unit,
) {
  var selectedCategory by remember { mutableStateOf("All") }
  var selectedPackRound by remember { mutableStateOf<DropRound?>(null) }
  val zh = isZhLang()

  val categories = listOf("All", "Flagship Tech", "Audio", "Wearables", "Revealed")

  Box(modifier = Modifier.fillMaxSize()) {
    when (roundsState) {
      is UiState.Loading -> {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator()
        }
      }
      is UiState.Error -> {
        Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
          EmptyStateCard(
            icon = Icons.Filled.Shield,
            title = if (zh) "无法加载活动商品池" else "Unable to load drop pool",
            message = roundsState.message,
          )
        }
      }
      is UiState.Success -> {
        val allRounds = roundsState.data
        val filteredRounds =
          remember(allRounds, selectedCategory) {
            when (selectedCategory) {
              "All" -> allRounds
              "Revealed" -> allRounds.filter { it.status == "REVEALED" }
              else -> allRounds.filter { it.category.equals(selectedCategory, ignoreCase = true) }
            }
          }
        val featuredRound = allRounds.firstOrNull { it.status == "ACTIVE" } ?: allRounds.firstOrNull()

        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          if (featuredRound != null) {
            item(key = "hero_banner") {
              FeaturedDropHeroCard(
                round = featuredRound,
                onOpenDetail = { onOpenRoundDetail(featuredRound.id) },
                onAcquireClick = { selectedPackRound = featuredRound },
                onFreeAmoeClick = onNavigateAmoe,
              )
            }
          }

          item(key = "compliance_banner") {
            ComplianceExplainerStrip(onFreeAmoeClick = onNavigateAmoe)
          }

          item(key = "category_chips") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(categories) { cat ->
                FilterChip(
                  selected = selectedCategory == cat,
                  onClick = { selectedCategory = cat },
                  label = { Text(AppText.categoryLabel(cat, zh)) },
                  modifier = Modifier.testTag("filter_chip_${cat.lowercase().replace(" ", "_")}"),
                )
              }
            }
          }

          if (filteredRounds.isEmpty()) {
            item(key = "empty_rounds") {
              EmptyStateCard(
                icon = Icons.Filled.CardGiftcard,
                title = if (zh) "该分类下暂无期次" else "No rounds in this filter",
                message =
                  if (zh) "新的消费券活动期次上架后会实时显示在这里。"
                  else "Active voucher drop rounds will appear here as soon as they launch.",
              )
            }
          } else {
            items(filteredRounds, key = { it.id }) { round ->
              DropRoundCard(
                round = round,
                onOpenDetail = { onOpenRoundDetail(round.id) },
                onAcquireClick = { selectedPackRound = round },
              )
            }
          }

          val reviews = (reviewsState as? UiState.Success)?.data.orEmpty()
          if (reviews.isNotEmpty()) {
            item(key = "reviews_header") {
              Text(
                text = if (zh) "真实中奖者开箱晒单" else "Verified Winner Unboxings",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 8.dp),
              )
            }
            item(key = "reviews_row") {
              LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(reviews, key = { it.id }) { review ->
                  ReviewHighlightCard(review = review)
                }
              }
            }
          }

          item { Spacer(modifier = Modifier.height(12.dp)) }
        }
      }
    }

    val packRound = selectedPackRound
    if (packRound != null) {
      var quantity by remember(packRound.id) { mutableIntStateOf(1) }
      val maxAllowed =
        packRound.remainingShares.toInt().coerceAtMost(packRound.perUserCap.toInt()).coerceIn(1, 10)
      ModalBottomSheet(onDismissRequest = { selectedPackRound = null }) {
        VoucherPackCheckoutSheet(
          round = packRound,
          quantity = quantity,
          maxQuantity = maxAllowed,
          currentCreditCents = userAccount?.storeCreditCents ?: 0L,
          isBusy = isBusy,
          onQuantityChange = { quantity = it },
          onConfirm = {
            selectedPackRound = null
            onAcquireVoucherPack(packRound, quantity)
          },
          onSwitchToAmoe = {
            selectedPackRound = null
            onNavigateAmoe()
          },
        )
      }
    }
  }
}

@Composable
private fun FeaturedDropHeroCard(
  round: DropRound,
  onOpenDetail: () -> Unit,
  onAcquireClick: () -> Unit,
  onFreeAmoeClick: () -> Unit,
) {
  val zh = isZhLang()
  val displayTitle = AppText.roundTitle(round, zh)
  val displaySubtitle = AppText.roundSubtitle(round, zh)

  Card(
    modifier =
      Modifier.fillMaxWidth()
        .widthIn(max = 640.dp)
        .clickable(onClick = onOpenDetail)
        .testTag("featured_round_card"),
    shape = MaterialTheme.shapes.extraLarge,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column {
      Box(modifier = Modifier.fillMaxWidth().height(196.dp)) {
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
                  listOf(Color.Black.copy(alpha = 0.15f), Color.Black.copy(alpha = 0.78f))
                )
              )
        )
        Row(
          modifier = Modifier.align(Alignment.TopStart).padding(14.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ComplianceTag(
            text = if (zh) "第 #${round.roundNumber} 期" else "ROUND #${round.roundNumber}",
            isHighlight = true,
          )
          ComplianceTag(
            text = if (zh) "市场价 ${formatCents(round.msrpCents)}" else "MSRP ${formatCents(round.msrpCents)}",
          )
        }
        Column(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
          Text(
            text = displayTitle,
            style = MaterialTheme.typography.headlineSmall,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = displaySubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.85f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DrawProgressMeter(
          soldShares = round.soldShares,
          totalShares = round.totalShares,
          status = round.status,
        )

        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant,
          shape = MaterialTheme.shapes.small,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text(
                text = if (zh) "消费券礼包权益" else "Voucher Pack Value",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text =
                  if (zh)
                    "${formatCents(round.voucherPackPriceCents)} 购 ${formatCents(round.voucherCreditCents)} 商城券 + 赠 ${round.ticketsPerPack} 个抽奖码"
                  else
                    "${formatCents(round.voucherPackPriceCents)} -> ${formatCents(round.voucherCreditCents)} Store Credit + ${round.ticketsPerPack} Ticket",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (round.status == "ACTIVE") {
            Button(
              onClick = onAcquireClick,
              modifier = Modifier.weight(1.2f).height(48.dp).testTag("hero_buy_voucher_btn"),
              shape = MaterialTheme.shapes.medium,
            ) {
              Text(if (zh) "购买消费券礼包" else "Get Voucher Pack")
            }
            OutlinedButton(
              onClick = onFreeAmoeClick,
              modifier = Modifier.weight(1f).height(48.dp).testTag("hero_free_amoe_btn"),
              shape = MaterialTheme.shapes.medium,
            ) {
              Text(if (zh) "免费 AMOE" else "Free AMOE")
            }
          } else {
            Button(
              onClick = onOpenDetail,
              modifier = Modifier.fillMaxWidth().height(48.dp),
              shape = MaterialTheme.shapes.medium,
            ) {
              Text(if (zh) "查看全链路开奖审计" else "Inspect Draw Audit")
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ComplianceExplainerStrip(onFreeAmoeClick: () -> Unit) {
  val zh = isZhLang()
  Surface(
    modifier = Modifier.fillMaxWidth().clickable(onClick = onFreeAmoeClick),
    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
    shape = MaterialTheme.shapes.medium,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        imageVector = Icons.Filled.CheckCircle,
        contentDescription = if (zh) "无需消费即可参与" else "No purchase necessary",
        tint = MaterialTheme.colorScheme.tertiary,
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = if (zh) "无需消费即可参与 · AMOE 通道已开启" else "No Purchase Necessary · AMOE Active",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onTertiaryContainer,
        )
        Text(
          text =
            if (zh) "所有消费券均 100%+ 兑换为积分商城余额，点击前往免费领取每日 AMOE 抽奖码。"
            else "All voucher packs convert 100%+ to Credit Store balance. Tap for free daily AMOE tickets.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
        )
      }
      Icon(
        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
        contentDescription = if (zh) "打开 AMOE 中心" else "Open AMOE Hub",
        tint = MaterialTheme.colorScheme.onTertiaryContainer,
      )
    }
  }
}

@Composable
private fun DropRoundCard(
  round: DropRound,
  onOpenDetail: () -> Unit,
  onAcquireClick: () -> Unit,
) {
  val zh = isZhLang()
  val displayTitle = AppText.roundTitle(round, zh)

  Card(
    modifier =
      Modifier.fillMaxWidth()
        .clickable(onClick = onOpenDetail)
        .testTag("round_card_${round.id}"),
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ProductThumbnail(
          imageKey = round.imageKey,
          contentDescription = displayTitle,
          modifier = Modifier.size(88.dp),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            ComplianceTag(
              text =
                if (round.status == "REVEALED") {
                  if (zh) "已揭晓" else "REVEALED"
                } else {
                  if (zh) "第 #${round.roundNumber} 期" else "ROUND #${round.roundNumber}"
                },
              isHighlight = round.status == "REVEALED",
            )
            Text(
              text = AppText.categoryLabel(round.category, zh),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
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
              if (zh)
                "市场价 ${formatCents(round.msrpCents)} · ${formatCents(round.voucherPackPriceCents)} 购 ${formatCents(round.voucherCreditCents)} 商城券"
              else
                "MSRP ${formatCents(round.msrpCents)} · Pack ${formatCents(round.voucherPackPriceCents)} = ${formatCents(round.voucherCreditCents)} Credit",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      DrawProgressMeter(
        soldShares = round.soldShares,
        totalShares = round.totalShares,
        status = round.status,
      )

      if (round.status == "REVEALED") {
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer,
          shape = MaterialTheme.shapes.small,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text =
                if (zh) "中奖者: ${round.winnerAlias} · #${round.winningTicketNumber}"
                else "Winner: ${round.winnerAlias} · #${round.winningTicketNumber}",
              style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Text(
              text = if (zh) "审计复算 ->" else "Audit ->",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.secondary,
            )
          }
        }
      } else {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onOpenDetail,
            modifier = Modifier.weight(1f).height(48.dp),
            shape = MaterialTheme.shapes.medium,
          ) {
            Text(if (zh) "详情与审计" else "Details & Audit")
          }
          Button(
            onClick = onAcquireClick,
            modifier = Modifier.weight(1.1f).height(48.dp).testTag("buy_pack_${round.id}"),
            shape = MaterialTheme.shapes.medium,
          ) {
            Text(if (zh) "购券 +1 码" else "Buy Pack +1")
          }
        }
      }
    }
  }
}

@Composable
private fun ReviewHighlightCard(review: CommunityReview) {
  val zh = isZhLang()
  val photoLabel = AppText.reviewPhotoLabel(review, zh)
  Card(
    modifier = Modifier.width(272.dp),
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          Icon(
            imageVector = Icons.Filled.Verified,
            contentDescription = if (zh) "认证中奖者" else "Verified winner",
            tint = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(16.dp),
          )
          Text(text = review.authorAlias, style = MaterialTheme.typography.titleSmall)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          repeat(review.rating.toInt().coerceIn(1, 5)) {
            Icon(
              imageVector = Icons.Filled.Star,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(14.dp),
            )
          }
        }
      }
      Text(
        text = AppText.reviewRoundTitle(review, zh),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = AppText.reviewComment(review, zh),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
      )
      if (photoLabel.isNotBlank()) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant,
          shape = RoundedCornerShape(6.dp),
        ) {
          Text(
            text = photoLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }
    }
  }
}

@Composable
fun VoucherPackCheckoutSheet(
  round: DropRound,
  quantity: Int,
  maxQuantity: Int,
  currentCreditCents: Long,
  isBusy: Boolean,
  onQuantityChange: (Int) -> Unit,
  onConfirm: () -> Unit,
  onSwitchToAmoe: () -> Unit,
) {
  val zh = isZhLang()
  val totalPackPrice = round.voucherPackPriceCents * quantity
  val totalCreditGranted = round.voucherCreditCents * quantity
  val totalTickets = round.ticketsPerPack * quantity

  Column(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Text(
      text = if (zh) "购买商城消费券礼包" else "Acquire Store Voucher Pack",
      style = MaterialTheme.typography.headlineSmall,
    )
    Text(
      text =
        if (zh) "${AppText.roundTitle(round, true)} · 第 #${round.roundNumber} 期"
        else "${round.title} · Round #${round.roundNumber}",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Surface(
      color = MaterialTheme.colorScheme.surfaceVariant,
      shape = MaterialTheme.shapes.medium,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(if (zh) "礼包份数" else "Pack Quantity", style = MaterialTheme.typography.titleSmall)
          Text(
            if (zh) "本期单次最多可选 $maxQuantity 份" else "Max $maxQuantity available in this batch",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = { if (quantity > 1) onQuantityChange(quantity - 1) },
            enabled = quantity > 1,
          ) {
            Icon(Icons.Filled.Remove, contentDescription = if (zh) "减少数量" else "Decrease quantity")
          }
          Text(
            text = "$quantity",
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
            modifier = Modifier.padding(horizontal = 8.dp),
          )
          IconButton(
            onClick = { if (quantity < maxQuantity) onQuantityChange(quantity + 1) },
            enabled = quantity < maxQuantity,
          ) {
            Icon(Icons.Filled.Add, contentDescription = if (zh) "增加数量" else "Increase quantity")
          }
        }
      }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      SummaryLine(
        if (zh) "消费券礼包小计 (演示)" else "Voucher Pack Subtotal (Demo)",
        formatCents(totalPackPrice),
      )
      SummaryLine(
        if (zh) "立即到账商城消费券" else "Instant Store Credit Added",
        "+${formatCents(totalCreditGranted)}",
        highlight = true,
      )
      SummaryLine(
        if (zh) "免费赠予幸运抽奖码" else "Bonus Promotional Tickets",
        if (zh) "+$totalTickets 个抽奖码" else "+$totalTickets Lucky Ticket(s)",
      )
      SummaryLine(
        if (zh) "交易后商城券余额" else "New Credit Store Balance",
        formatCents(currentCreditCents + totalCreditGranted),
      )
    }

    Text(
      text =
        if (zh) "合规提示：本演示执行确定性消费券发放逻辑，无真钱赌博或现金兑付；所获商城券可全额用于积分商城兑换实物商品。"
        else "Creator Program Notice: This prototype executes simulated voucher issuance with zero real-money billing or cash wagering. Store Credits redeem for Credit Store merchandise.",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Button(
      onClick = onConfirm,
      enabled = !isBusy,
      modifier = Modifier.fillMaxWidth().height(52.dp).testTag("confirm_voucher_pack_btn"),
      shape = MaterialTheme.shapes.medium,
    ) {
      Text(
        if (zh) "确认礼包 (${formatCents(totalPackPrice)}) 并领码"
        else "Confirm Pack (${formatCents(totalPackPrice)}) & Issue Tickets"
      )
    }

    OutlinedButton(
      onClick = onSwitchToAmoe,
      modifier = Modifier.fillMaxWidth().height(48.dp),
      shape = MaterialTheme.shapes.medium,
    ) {
      Text(
        if (zh) "无需消费 · 前往 AMOE 免费领码"
        else "No Purchase Necessary · Enter Free via AMOE"
      )
    }

    Spacer(modifier = Modifier.height(16.dp))
  }
}

@Composable
private fun SummaryLine(label: String, value: String, highlight: Boolean = false) {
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
