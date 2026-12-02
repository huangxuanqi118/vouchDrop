package com.example.ui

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.StoreItem
import com.example.model.StoreOrder
import com.example.model.UserAccount
import com.example.model.formatCents
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreditStoreScreen(
  storeItemsState: UiState<List<StoreItem>>,
  storeOrdersState: UiState<List<StoreOrder>>,
  userAccount: UserAccount?,
  isBusy: Boolean,
  onRedeemItem: (StoreItem, String) -> Unit,
) {
  var selectedTab by remember { mutableIntStateOf(0) }
  var selectedItemForRedeem by remember { mutableStateOf<StoreItem?>(null) }
  var shippingSummary by remember { mutableStateOf("San Francisco, CA, United States") }
  val creditBalance = userAccount?.storeCreditCents ?: 0L
  val zh = isZhLang()

  Column(modifier = Modifier.fillMaxSize()) {
    Surface(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
      color = MaterialTheme.colorScheme.surface,
      shape = MaterialTheme.shapes.large,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (zh) "可用商城消费券余额" else "Available Store Credit",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = formatCents(creditBalance),
            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoFontFamily),
            color = MaterialTheme.colorScheme.tertiary,
          )
          Text(
            text =
              if (zh) "100% 全额抵扣兑换自营精选数码与配件"
              else "Redeem 100% of voucher credits for physical gear.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Icon(
          imageVector = Icons.Filled.Storefront,
          contentDescription = if (zh) "积分商城" else "Credit Store",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(34.dp),
        )
      }
    }

    SecondaryTabRow(selectedTabIndex = selectedTab) {
      Tab(
        selected = selectedTab == 0,
        onClick = { selectedTab = 0 },
        text = { Text(if (zh) "精选商品" else "Merchandise Catalog") },
        modifier = Modifier.testTag("store_tab_catalog"),
      )
      Tab(
        selected = selectedTab == 1,
        onClick = { selectedTab = 1 },
        text = { Text(if (zh) "我的兑换订单" else "My Orders") },
        modifier = Modifier.testTag("store_tab_orders"),
      )
    }

    if (selectedTab == 0) {
      when (storeItemsState) {
        is UiState.Loading -> {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
          }
        }
        is UiState.Error -> {
          Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            EmptyStateCard(
              icon = Icons.Filled.Storefront,
              title = if (zh) "积分商城加载失败" else "Store Unavailable",
              message = storeItemsState.message,
            )
          }
        }
        is UiState.Success -> {
          val items = storeItemsState.data
          if (items.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
              EmptyStateCard(
                icon = Icons.Filled.ShoppingBag,
                title = if (zh) "暂无可兑换商品" else "No Items Listed",
                message =
                  if (zh) "自营商城核销商品将在配置后立即上架。"
                  else "Curated Credit Store items will appear here shortly.",
              )
            }
          } else {
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              items(items, key = { it.id }) { item ->
                val canAfford = creditBalance >= item.creditCostCents && item.stockCount > 0L
                val displayTitle = AppText.storeItemTitle(item, zh)
                val displayDesc = AppText.storeItemDesc(item, zh)
                Card(
                  modifier = Modifier.fillMaxWidth().testTag("store_item_${item.id}"),
                  shape = MaterialTheme.shapes.large,
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    ProductThumbnail(
                      imageKey = item.imageKey,
                      contentDescription = displayTitle,
                      modifier = Modifier.size(84.dp),
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                      ComplianceTag(text = AppText.categoryLabel(item.category, zh))
                      Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = displayDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Text(
                          text =
                            if (zh) "${formatCents(item.creditCostCents)} 商城券"
                            else "${formatCents(item.creditCostCents)} Credit",
                          style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                          color = MaterialTheme.colorScheme.primary,
                        )
                        Button(
                          onClick = { selectedItemForRedeem = item },
                          enabled = canAfford && !isBusy,
                          modifier = Modifier.height(40.dp).testTag("redeem_btn_${item.id}"),
                          shape = MaterialTheme.shapes.small,
                          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        ) {
                          Text(
                            if (item.stockCount <= 0L) {
                              if (zh) "已售罄" else "Sold Out"
                            } else if (!canAfford) {
                              if (zh) "积分不足" else "Need Credit"
                            } else {
                              if (zh) "立即兑换" else "Redeem"
                            }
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
      }
    } else {
      when (storeOrdersState) {
        is UiState.Loading -> {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
          }
        }
        is UiState.Error -> {
          Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            EmptyStateCard(
              icon = Icons.Filled.LocalShipping,
              title = if (zh) "订单加载失败" else "Orders Unavailable",
              message = storeOrdersState.message,
            )
          }
        }
        is UiState.Success -> {
          val orders = storeOrdersState.data
          if (orders.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
              EmptyStateCard(
                icon = Icons.Filled.LocalShipping,
                title = if (zh) "暂无兑换订单" else "No Redeemed Orders Yet",
                message =
                  if (zh) "购买消费券礼包即可累积商城券余额，随时在此全额抵扣换取实物好物。"
                  else "Acquire Voucher Packs on Drop Rounds and redeem your credits for physical gear here.",
              )
            }
          } else {
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              items(orders, key = { it.id }) { order ->
                val orderTitle = AppText.orderItemTitle(order.itemId, order.itemTitle, zh)
                Card(
                  modifier = Modifier.fillMaxWidth(),
                  shape = MaterialTheme.shapes.large,
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    ProductThumbnail(
                      imageKey = order.imageKey,
                      contentDescription = orderTitle,
                      modifier = Modifier.size(64.dp),
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                      ) {
                        Text(orderTitle, style = MaterialTheme.typography.titleSmall)
                        ComplianceTag(text = AppText.orderStatusLabel(order.status, zh), isHighlight = true)
                      }
                      Text(
                        text =
                          if (zh) "已抵扣 ${formatCents(order.creditUsedCents)} 商城消费券"
                          else "Paid ${formatCents(order.creditUsedCents)} Store Credit",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary,
                      )
                      Text(
                        text =
                          if (zh) "收货地址：${order.shippingAddressSummary} · 运单 #${order.trackingNumber}"
                          else "Ship to: ${order.shippingAddressSummary} · Track #${order.trackingNumber}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
  }

  val itemToRedeem = selectedItemForRedeem
  if (itemToRedeem != null) {
    val itemTitle = AppText.storeItemTitle(itemToRedeem, zh)
    ModalBottomSheet(onDismissRequest = { selectedItemForRedeem = null }) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          if (zh) "消费券核销兑换" else "Redeem with Store Credits",
          style = MaterialTheme.typography.headlineSmall,
        )
        Text(
          text =
            if (zh) "$itemTitle · 需 ${formatCents(itemToRedeem.creditCostCents)} 商城券"
            else "$itemTitle · Cost ${formatCents(itemToRedeem.creditCostCents)}",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary,
        )
        OutlinedTextField(
          value = shippingSummary,
          onValueChange = { shippingSummary = it },
          label = { Text(if (zh) "收货地址（城市 / 州省 / 国家）" else "Shipping Destination (City, State, Country)") },
          modifier = Modifier.fillMaxWidth().testTag("redeem_shipping_input"),
        )
        Button(
          onClick = {
            val chosen = itemToRedeem
            selectedItemForRedeem = null
            onRedeemItem(chosen, shippingSummary)
          },
          enabled = shippingSummary.isNotBlank() && !isBusy,
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("confirm_redeem_btn"),
          shape = MaterialTheme.shapes.medium,
        ) {
          Text(
            if (zh) "确认兑换 (-${formatCents(itemToRedeem.creditCostCents)})"
            else "Confirm Redemption (-${formatCents(itemToRedeem.creditCostCents)})"
          )
        }
        Spacer(modifier = Modifier.height(16.dp))
      }
    }
  }
}
