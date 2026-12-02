package com.example.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.DropRound
import com.example.model.PrizeClaim
import com.example.model.UserEntry
import com.example.model.formatCents
import com.example.ui.theme.MonoFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClaimPrizeScreen(
  entry: UserEntry?,
  round: DropRound?,
  existingClaim: PrizeClaim?,
  isBusy: Boolean,
  onBack: () -> Unit,
  onSubmitClaim: (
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
  ) -> Unit,
  onConfirmAndReview: (PrizeClaim, Int, String, String) -> Unit,
) {
  var claimMode by remember { mutableStateOf("PHYSICAL_SHIPPING") }
  var recipientName by remember { mutableStateOf("") }
  var phone by remember { mutableStateOf("") }
  var country by remember { mutableStateOf("United States") }
  var stateProvince by remember { mutableStateOf("CA") }
  var city by remember { mutableStateOf("San Francisco") }
  var postalCode by remember { mutableStateOf("94107") }
  var streetAddress by remember { mutableStateOf("") }

  // Unboxing Review state using zero-permission Android Photo Picker
  var rating by remember { mutableIntStateOf(5) }
  var reviewComment by remember { mutableStateOf("") }
  var pickedPhotoUri by remember { mutableStateOf<Uri?>(null) }
  val photoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        pickedPhotoUri = uri
      }
    }

  val zh = isZhLang()
  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(if (zh) "中奖领奖与 17TRACK 物流" else "Winner Claim & 17TRACK") },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("claim_back_btn")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = if (zh) "返回" else "Back")
          }
        },
      )
    }
  ) { innerPadding ->
    if (entry == null) {
      Box(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        contentAlignment = Alignment.Center,
      ) {
        CircularProgressIndicator()
      }
    } else {
      val exchangeValueCents = (round?.msrpCents ?: 15000L)
      val displayRoundTitle = AppText.entryRoundTitle(entry.roundId, entry.roundTitle, zh)
      LazyColumn(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        item(key = "winner_banner") {
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = if (zh) "中奖凭证" else "Winner",
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(36.dp),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text =
                    if (zh) "中奖抽奖码 #${entry.winningTicketNumber}"
                    else "Winning Ticket #${entry.winningTicketNumber}",
                  style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Text(
                  text = displayRoundTitle,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
              }
            }
          }
        }

        if (existingClaim == null) {
          item(key = "claim_mode_selector") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              FilterChip(
                selected = claimMode == "PHYSICAL_SHIPPING",
                onClick = { claimMode = "PHYSICAL_SHIPPING" },
                label = { Text(if (zh) "寄送实物奖品" else "Ship Physical Prize") },
                modifier = Modifier.weight(1f).testTag("claim_mode_shipping"),
              )
              FilterChip(
                selected = claimMode == "CREDIT_EXCHANGE",
                onClick = { claimMode = "CREDIT_EXCHANGE" },
                label = {
                  Text(
                    if (zh) "兑换 ${formatCents(exchangeValueCents)} 商城券"
                    else "Swap for ${formatCents(exchangeValueCents)} Credit"
                  )
                },
                modifier = Modifier.weight(1f).testTag("claim_mode_credit"),
              )
            }
          }

          if (claimMode == "PHYSICAL_SHIPPING") {
            item(key = "overseas_address_form") {
              Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  Text(
                    if (zh) "海外多国标准化收货地址" else "Standardized Overseas Shipping Address",
                    style = MaterialTheme.typography.titleMedium,
                  )
                  OutlinedTextField(
                    value = recipientName,
                    onValueChange = { recipientName = it },
                    label = { Text(if (zh) "收件人姓名 *" else "Recipient Full Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("claim_recipient_input"),
                  )
                  OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(if (zh) "联系电话 (含国际区号) *" else "Contact Phone (with Country Code) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                  )
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                      value = country,
                      onValueChange = { country = it },
                      label = { Text(if (zh) "国家 / 地区 *" else "Country *") },
                      singleLine = true,
                      modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                      value = stateProvince,
                      onValueChange = { stateProvince = it },
                      label = { Text(if (zh) "州 / 省 *" else "State / Province *") },
                      singleLine = true,
                      modifier = Modifier.weight(1f),
                    )
                  }
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                      value = city,
                      onValueChange = { city = it },
                      label = { Text(if (zh) "城市 *" else "City *") },
                      singleLine = true,
                      modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                      value = postalCode,
                      onValueChange = { postalCode = it },
                      label = { Text(if (zh) "邮政编码 *" else "Postal Code *") },
                      singleLine = true,
                      modifier = Modifier.weight(1f),
                    )
                  }
                  OutlinedTextField(
                    value = streetAddress,
                    onValueChange = { streetAddress = it },
                    label = { Text(if (zh) "详细街道门牌号 *" else "Street Address, Apt / Suite *") },
                    modifier = Modifier.fillMaxWidth().testTag("claim_street_input"),
                  )
                  Button(
                    onClick = {
                      onSubmitClaim(
                        entry,
                        "PHYSICAL_SHIPPING",
                        0L,
                        recipientName,
                        phone,
                        country,
                        stateProvince,
                        city,
                        postalCode,
                        streetAddress,
                      )
                    },
                    enabled =
                      !isBusy &&
                        recipientName.isNotBlank() &&
                        country.isNotBlank() &&
                        city.isNotBlank() &&
                        streetAddress.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_shipping_claim_btn"),
                    shape = MaterialTheme.shapes.medium,
                  ) {
                    Text(if (zh) "提交发货并生成 17TRACK 单号" else "Dispatch Physical Prize (17TRACK)")
                  }
                }
              }
            }
          } else {
            item(key = "credit_exchange_card") {
              Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                  Text(
                    if (zh) "等值兑换商城消费券余额" else "Instant Credit Store Conversion",
                    style = MaterialTheme.typography.titleMedium,
                  )
                  Text(
                    text =
                      if (zh)
                        "将本期中奖商品直接折算为 ${formatCents(exchangeValueCents)} 商城消费券，立即到账并可在积分商城自由选购多件商品。"
                      else
                        "Convert this prize directly into ${formatCents(exchangeValueCents)} Store Credit to redeem any combination of items in the Credit Store immediately.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Button(
                    onClick = {
                      onSubmitClaim(
                        entry,
                        "CREDIT_EXCHANGE",
                        exchangeValueCents,
                        "",
                        "",
                        "",
                        "",
                        "",
                        "",
                        "",
                      )
                    },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_credit_exchange_btn"),
                    shape = MaterialTheme.shapes.medium,
                  ) {
                    Text(
                      if (zh) "立即兑换为 ${formatCents(exchangeValueCents)} 商城券"
                      else "Convert to ${formatCents(exchangeValueCents)} Store Credit"
                    )
                  }
                }
              }
            }
          }
        } else {
          // Existing Claim -> Show 17TRACK International Logistics + Unboxing Photo Review
          item(key = "logistics_card") {
            Card(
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
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                      imageVector = Icons.Filled.LocalShipping,
                      contentDescription = if (zh) "17TRACK 国际物流" else "17TRACK Logistics",
                      tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                      if (zh) "履约与国际物流进度" else "Fulfillment Status",
                      style = MaterialTheme.typography.titleMedium,
                    )
                  }
                  ComplianceTag(
                    text = AppText.logisticsStatusLabel(existingClaim.logisticsStatus, zh),
                    isHighlight = true,
                  )
                }

                if (existingClaim.claimType == "PHYSICAL_SHIPPING") {
                  Text(
                    text =
                      if (zh) "承运渠道：${existingClaim.carrier}"
                      else "Carrier: ${existingClaim.carrier}",
                    style = MaterialTheme.typography.bodySmall,
                  )
                  Text(
                    text =
                      if (zh) "17TRACK 运单号：${existingClaim.trackingNumber}"
                      else "17TRACK Waybill: ${existingClaim.trackingNumber}",
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.primary,
                  )
                  Text(
                    text =
                      if (zh)
                        "收货信息：${existingClaim.recipientName}, ${existingClaim.streetAddress}, ${existingClaim.city}, ${existingClaim.stateProvince} ${existingClaim.postalCode}, ${existingClaim.country}"
                      else
                        "Ship To: ${existingClaim.recipientName}, ${existingClaim.streetAddress}, ${existingClaim.city}, ${existingClaim.stateProvince} ${existingClaim.postalCode}, ${existingClaim.country}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Spacer(Modifier.height(4.dp))
                  TimelineStep(
                    if (zh) "深圳跨境履约中心已完成打包出库" else "Order Dispatched from Shenzhen Hub",
                    completed = true,
                  )
                  TimelineStep(
                    if (zh) "出口报关查验已放行" else "Export Customs Cleared",
                    completed = true,
                  )
                  TimelineStep(
                    if (zh) "国际空运干线运输中 -> ${existingClaim.country}"
                    else "International Air Transit -> ${existingClaim.country}",
                    completed = existingClaim.logisticsStatus == "IN_TRANSIT" || existingClaim.logisticsStatus == "DELIVERED",
                  )
                  TimelineStep(
                    if (zh) "已送达并由中奖者确认签收" else "Delivered & Confirmed by Winner",
                    completed = existingClaim.logisticsStatus == "DELIVERED",
                  )
                } else {
                  Text(
                    text =
                      if (zh) "已兑换为 ${formatCents(existingClaim.creditExchangeCents)} 商城消费券，可立即前往积分商城使用。"
                      else "Converted to ${formatCents(existingClaim.creditExchangeCents)} Store Credit. Ready to spend in Credit Store!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.tertiary,
                  )
                }
              }
            }
          }

          if (!existingClaim.reviewSubmitted) {
            item(key = "unboxing_review_card") {
              Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  Text(
                    if (zh) "确认收货并发布开箱晒单" else "Confirm Receipt & Post Unboxing Review",
                    style = MaterialTheme.typography.titleMedium,
                  )
                  Text(
                    text =
                      if (zh) "确认签收后发布真实开箱评价，即可额外获赠 +$0.50 商城消费券奖励。"
                      else "Confirm delivery and share your unboxing feedback to earn +$0.50 bonus Store Credit.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (zh) "评分：" else "Rating: ", style = MaterialTheme.typography.labelLarge)
                    (1..5).forEach { star ->
                      IconButton(onClick = { rating = star }) {
                        Icon(
                          imageVector = Icons.Filled.Star,
                          contentDescription = if (zh) "$star 星" else "$star stars",
                          tint =
                            if (star <= rating) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.outline,
                        )
                      }
                    }
                  }
                  OutlinedButton(
                    onClick = {
                      photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                      )
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pick_review_photo_btn"),
                    shape = MaterialTheme.shapes.medium,
                  ) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(
                      if (pickedPhotoUri != null) {
                        if (zh) "更换开箱实拍图" else "Change Unboxing Photo"
                      } else {
                        if (zh) "添加开箱照片 (零权限系统相册)" else "Attach Photo (Zero-Permission Picker)"
                      }
                    )
                  }
                  if (pickedPhotoUri != null) {
                    AsyncImage(
                      model = pickedPhotoUri,
                      contentDescription = if (zh) "已选开箱照片" else "Selected unboxing photo",
                      contentScale = ContentScale.Crop,
                      modifier = Modifier.fillMaxWidth().height(150.dp).clip(MaterialTheme.shapes.medium),
                    )
                  }
                  OutlinedTextField(
                    value = reviewComment,
                    onValueChange = { reviewComment = it },
                    label = { Text(if (zh) "分享您的开箱体验与核验感受" else "Share your unboxing & audit experience") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("review_comment_input"),
                  )
                  Button(
                    onClick = {
                      val photoTag =
                        if (pickedPhotoUri != null) "Verified Photo Attached" else "Verified Winner Delivery"
                      onConfirmAndReview(existingClaim, rating, reviewComment, photoTag)
                    },
                    enabled = !isBusy && reviewComment.trim().length >= 2,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_review_btn"),
                    shape = MaterialTheme.shapes.medium,
                  ) {
                    Text(
                      if (zh) "确认收货并发布晒单 (+$0.50)"
                      else "Confirm Receipt & Post Review (+$0.50)"
                    )
                  }
                }
              }
            }
          } else {
            item(key = "review_done") {
              Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = MaterialTheme.shapes.medium,
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = if (zh) "已发布晒单" else "Review posted",
                    tint = MaterialTheme.colorScheme.tertiary,
                  )
                  Text(
                    text =
                      if (zh) "开箱晒单已发布！+$0.50 奖励商城消费券已发放至您的钱包。"
                      else "Unboxing review published! +$0.50 bonus credit added to your wallet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TimelineStep(label: String, completed: Boolean) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Icon(
      imageVector = Icons.Filled.CheckCircle,
      contentDescription = null,
      tint =
        if (completed) MaterialTheme.colorScheme.tertiary
        else MaterialTheme.colorScheme.outline,
      modifier = Modifier.size(16.dp),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color =
        if (completed) MaterialTheme.colorScheme.onSurface
        else MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
