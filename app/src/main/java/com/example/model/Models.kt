package com.example.model

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Locale

@Keep
@IgnoreExtraProperties
data class UserAccount(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "",
  val email: String = "",
  val storeCreditCents: Long = 0L,
  val amoeStreakDays: Long = 0L,
  val lastAmoeCheckInDate: String = "",
  val accountStatus: String = "ACTIVE",
  val riskScore: Long = 0L,
  val deviceIntegrity: String = "VERIFIED",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DropRound(
  @DocumentId val id: String = "",
  val title: String = "",
  val subtitle: String = "",
  val category: String = "",
  val imageKey: String = "img_hero_flagship",
  val msrpCents: Long = 0L,
  val procurementCostCents: Long = 0L,
  val voucherPackPriceCents: Long = 199L,
  val voucherCreditCents: Long = 200L,
  val ticketsPerPack: Long = 1L,
  val totalShares: Long = 100L,
  val soldShares: Long = 0L,
  val perUserCap: Long = 20L,
  val roundNumber: Long = 1L,
  val autoRestock: Boolean = true,
  val status: String = "ACTIVE",
  val visibility: String = "PUBLIC",
  val valueA: Long = 0L,
  val valueB: Long = 0L,
  val externalSourceLabel: String = "",
  val externalSourceUrl: String = "",
  val winningTicketNumber: Long = 0L,
  val winnerUserId: String = "",
  val winnerAlias: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val progressFraction: Float
    get() = if (totalShares <= 0L) 0f else (soldShares.toFloat() / totalShares.toFloat()).coerceIn(0f, 1f)

  val remainingShares: Long
    get() = (totalShares - soldShares).coerceAtLeast(0L)
}

@Keep
@IgnoreExtraProperties
data class AuditRecord(
  @DocumentId val id: String = "",
  val roundId: String = "",
  val userId: String = "",
  val alias: String = "",
  val ticketNumber: Long = 10000001L,
  val timestampDisplay: String = "",
  val timeFactorValue: Long = 0L,
  val entryMethod: String = "VOUCHER_PACK",
  val auditVisibility: String = "PUBLIC",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserEntry(
  @DocumentId val id: String = "",
  val userId: String = "",
  val roundId: String = "",
  val roundTitle: String = "",
  val imageKey: String = "img_hero_flagship",
  val entryMethod: String = "VOUCHER_PACK",
  val ticketStart: Long = 10000001L,
  val ticketCount: Long = 1L,
  val creditGrantedCents: Long = 0L,
  val paidCents: Long = 0L,
  val status: String = "ONGOING",
  val winningTicketNumber: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val ticketEnd: Long
    get() = ticketStart + ticketCount - 1L
}

@Keep
@IgnoreExtraProperties
data class StoreItem(
  @DocumentId val id: String = "",
  val title: String = "",
  val description: String = "",
  val category: String = "",
  val imageKey: String = "img_prod_gear",
  val creditCostCents: Long = 0L,
  val stockCount: Long = 0L,
  val catalogVisibility: String = "PUBLIC",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StoreOrder(
  @DocumentId val id: String = "",
  val userId: String = "",
  val itemId: String = "",
  val itemTitle: String = "",
  val imageKey: String = "img_prod_gear",
  val creditUsedCents: Long = 0L,
  val shippingAddressSummary: String = "",
  val status: String = "CONFIRMED",
  val trackingNumber: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PrizeClaim(
  @DocumentId val id: String = "",
  val userId: String = "",
  val entryId: String = "",
  val roundId: String = "",
  val roundTitle: String = "",
  val claimType: String = "PHYSICAL_SHIPPING",
  val creditExchangeCents: Long = 0L,
  val recipientName: String = "",
  val phone: String = "",
  val country: String = "",
  val stateProvince: String = "",
  val city: String = "",
  val postalCode: String = "",
  val streetAddress: String = "",
  val carrier: String = "",
  val trackingNumber: String = "",
  val logisticsStatus: String = "PENDING_DISPATCH",
  val reviewSubmitted: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CommunityReview(
  @DocumentId val id: String = "",
  val userId: String = "",
  val authorAlias: String = "",
  val roundTitle: String = "",
  val rating: Long = 5L,
  val comment: String = "",
  val photoLabel: String = "",
  val moderationStatus: String = "APPROVED",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class RiskEvent(
  @DocumentId val id: String = "",
  val userId: String = "",
  val userAlias: String = "",
  val eventType: String = "VELOCITY_AMOE",
  val severity: String = "LOW",
  val summary: String = "",
  val resolution: String = "OPEN",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

fun formatCents(cents: Long): String {
  val dollars = cents / 100.0
  return String.format(Locale.US, "$%.2f", dollars)
}

@DrawableRes
fun resolveProductDrawable(imageKey: String): Int =
  when (imageKey) {
    "img_hero_flagship" -> R.drawable.img_hero_flagship
    "img_prod_audio" -> R.drawable.img_prod_audio
    "img_prod_watch" -> R.drawable.img_prod_watch
    "img_prod_gear" -> R.drawable.img_prod_gear
    else -> R.drawable.img_hero_flagship
  }

fun computeWinningTicket(valueA: Long, valueB: Long, totalShares: Long): Long {
  val safeShares = totalShares.coerceAtLeast(1L)
  val sum = valueA + valueB
  val mod = ((sum % safeShares) + safeShares) % safeShares
  return 10000001L + mod
}

fun entryMethodLabel(method: String): String =
  when (method) {
    "VOUCHER_PACK" -> "Voucher Pack"
    "AMOE_DAILY" -> "AMOE Check-In"
    "AMOE_FORM" -> "AMOE Free Form"
    "AMOE_SHOWCASE" -> "AMOE Showcase"
    else -> method
  }
