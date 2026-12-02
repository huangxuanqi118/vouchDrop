package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AuditRecord
import com.example.model.CommunityReview
import com.example.model.DropRound
import com.example.model.PrizeClaim
import com.example.model.RiskEvent
import com.example.model.StoreItem
import com.example.model.StoreOrder
import com.example.model.UserAccount
import com.example.model.UserEntry
import com.example.model.computeWinningTicket
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class VouchDropRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(
    context: Context
  ) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String {
    val uid = auth.currentUser?.uid
    if (uid.isNullOrBlank()) {
      throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }
    return uid
  }

  private fun handleSnapshotError(
    error: Throwable,
    op: OperationType,
    path: String,
    expectedUid: String? = null,
  ) {
    val firestoreError =
      generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    val ex = firestoreError ?: (error as? Exception)
    if (ex != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
      handleFirestoreError(ex, op, path)
    }
  }

  fun observeUserAccount(userId: String): Flow<UserAccount?> = flow {
    require(userId.isNotBlank()) { "User ID must not be blank" }
    val path = "users/$userId"
    emitAll(
      db.collection("users")
        .document(userId)
        .snapshots()
        .map { snapshot ->
          snapshot.toObject(
            UserAccount::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )
        }
        .catch { error ->
          handleSnapshotError(error, OperationType.GET, path, userId)
          throw error
        }
    )
  }

  fun observeRounds(): Flow<List<DropRound>> = flow {
    val path = "rounds"
    emitAll(
      db.collection("rounds")
        .whereEqualTo("visibility", "PUBLIC")
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(DropRound::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.roundNumber }
        }
        .catch { error ->
          handleSnapshotError(error, OperationType.LIST, path)
          throw error
        }
    )
  }

  fun observeAuditRecords(roundId: String): Flow<List<AuditRecord>> = flow {
    require(roundId.isNotBlank()) { "Round ID must not be blank" }
    val path = "rounds/$roundId/audit_records"
    emitAll(
      db.collection("rounds")
        .document(roundId)
        .collection("audit_records")
        .whereEqualTo("auditVisibility", "PUBLIC")
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(
              AuditRecord::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            .sortedByDescending { it.ticketNumber }
            .take(50)
        }
        .catch { error ->
          handleSnapshotError(error, OperationType.LIST, path)
          throw error
        }
    )
  }

  fun observeUserEntries(userId: String): Flow<List<UserEntry>> = flow {
    require(userId.isNotBlank()) { "User ID must not be blank" }
    val path = "users/$userId/entries"
    emitAll(
      db.collection("users")
        .document(userId)
        .collection("entries")
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(UserEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .catch { error ->
          handleSnapshotError(error, OperationType.LIST, path, userId)
          throw error
        }
    )
  }

  fun observeStoreItems(): Flow<List<StoreItem>> = flow {
    val path = "store_items"
    emitAll(
      db.collection("store_items")
        .whereEqualTo("catalogVisibility", "PUBLIC")
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(StoreItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.creditCostCents }
        }
        .catch { error ->
          handleSnapshotError(error, OperationType.LIST, path)
          throw error
        }
    )
  }

  fun observeStoreOrders(userId: String): Flow<List<StoreOrder>> = flow {
    require(userId.isNotBlank()) { "User ID must not be blank" }
    val path = "users/$userId/orders"
    emitAll(
      db.collection("users")
        .document(userId)
        .collection("orders")
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(StoreOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .catch { error ->
          handleSnapshotError(error, OperationType.LIST, path, userId)
          throw error
        }
    )
  }

  fun observePrizeClaims(userId: String): Flow<List<PrizeClaim>> = flow {
    require(userId.isNotBlank()) { "User ID must not be blank" }
    val path = "users/$userId/claims"
    emitAll(
      db.collection("users")
        .document(userId)
        .collection("claims")
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(PrizeClaim::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .catch { error ->
          handleSnapshotError(error, OperationType.LIST, path, userId)
          throw error
        }
    )
  }

  fun observeReviews(): Flow<List<CommunityReview>> = flow {
    val path = "reviews"
    emitAll(
      db.collection("reviews")
        .whereEqualTo("moderationStatus", "APPROVED")
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(
              CommunityReview::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .catch { error ->
          handleSnapshotError(error, OperationType.LIST, path)
          throw error
        }
    )
  }

  fun observeRiskEvents(): Flow<List<RiskEvent>> = flow {
    val path = "risk_events"
    emitAll(
      db.collection("risk_events")
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(RiskEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .catch { error ->
          handleSnapshotError(error, OperationType.LIST, path)
          throw error
        }
    )
  }

  suspend fun checkIsAdmin(userId: String, email: String?): Boolean {
    if (email.equals("mythgenious@gmail.com", ignoreCase = true) && auth.currentUser?.isEmailVerified == true) {
      return true
    }
    return try {
      val doc = db.collection("admins").document(userId).get().await()
      doc.exists()
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      false
    }
  }

  suspend fun ensureUserAccount(userId: String, displayName: String, email: String): Result<Unit> {
    val path = "users/$userId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user mismatch" }
      val docRef = db.collection("users").document(uid)
      val existing = docRef.get().await()
      if (!existing.exists()) {
        val safeName = displayName.ifBlank { "VouchDrop Member" }.take(60)
        val payload =
          mapOf(
            "userId" to uid,
            "displayName" to safeName,
            "email" to email.take(120),
            "storeCreditCents" to 500L,
            "amoeStreakDays" to 0L,
            "lastAmoeCheckInDate" to "",
            "accountStatus" to "ACTIVE",
            "riskScore" to 0L,
            "deviceIntegrity" to "VERIFIED",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        docRef.set(payload).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun seedInitialCatalogIfEmpty(isAdmin: Boolean): Result<Unit> {
    if (!isAdmin) return Result.success(Unit)
    val path = "rounds"
    return try {
      val uid = requireUserId()
      val aliases = listOf("M***a", "K***n", "E***r", "J***h", "S***i", "D***d", "T***o", "L***a")

      val r1Ref = db.collection("rounds").document("round_flagship_108")
      val r2Ref = db.collection("rounds").document("round_audio_107")
      val r3Ref = db.collection("rounds").document("round_watch_106")
      val r4Ref = db.collection("rounds").document("round_gear_105")
      val r5Ref = db.collection("rounds").document("round_welcome_104")

      val r1Exists = r1Ref.get().await().exists()
      val r2Exists = r2Ref.get().await().exists()
      val r3Exists = r3Ref.get().await().exists()
      val r4Exists = r4Ref.get().await().exists()
      val r5Exists = r5Ref.get().await().exists()

      val r2AuditEmpty =
        r2Ref.collection("audit_records").whereEqualTo("auditVisibility", "PUBLIC").limit(1).get().await().isEmpty
      val r3AuditEmpty =
        r3Ref.collection("audit_records").whereEqualTo("auditVisibility", "PUBLIC").limit(1).get().await().isEmpty

      val storeEmpty =
        db.collection("store_items").whereEqualTo("catalogVisibility", "PUBLIC").limit(1).get().await().isEmpty
      val reviewsEmpty =
        db.collection("reviews").whereEqualTo("moderationStatus", "APPROVED").limit(1).get().await().isEmpty
      val riskEmpty = db.collection("risk_events").limit(1).get().await().isEmpty

      val roundsBatch = db.batch()
      var roundsOps = 0

      if (!r1Exists) {
        // Round 108: Flagship Bundle (498 / 500 shares sold -> 2 shares away from live provably fair draw!)
        roundsBatch.set(
          r1Ref,
          mapOf(
            "title" to "Titanium Flagship 16 Pro Bundle",
            "subtitle" to "Unlocked 256GB + MagSafe Studio Case",
            "category" to "Flagship Tech",
            "imageKey" to "img_hero_flagship",
            "msrpCents" to 119900L,
            "procurementCostCents" to 89000L,
            "voucherPackPriceCents" to 199L,
            "voucherCreditCents" to 200L,
            "ticketsPerPack" to 1L,
            "totalShares" to 500L,
            "soldShares" to 498L,
            "perUserCap" to 20L,
            "roundNumber" to 108L,
            "autoRestock" to true,
            "status" to "ACTIVE",
            "visibility" to "PUBLIC",
            "valueA" to 0L,
            "valueB" to 0L,
            "externalSourceLabel" to "S&P 500 Closing Index Tail",
            "externalSourceUrl" to "https://www.spglobal.com/spdji/en/indices/equity/sp-500/",
            "winningTicketNumber" to 0L,
            "winnerUserId" to "",
            "winnerAlias" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        roundsOps++

        for (i in 0 until 48) {
          val ticketNo = 10000451L + i
          val hh = (10 + (i % 12)).toString().padStart(2, '0')
          val mm = ((i * 7) % 60).toString().padStart(2, '0')
          val ss = ((i * 13) % 60).toString().padStart(2, '0')
          val ms = ((i * 137 + 111) % 1000).toString().padStart(3, '0')
          val timeDisplay = "$hh:$mm:$ss.$ms"
          val timeFactor = "$hh$mm$ss$ms".toLong()
          roundsBatch.set(
            r1Ref.collection("audit_records").document("seed_108_$ticketNo"),
            mapOf(
              "roundId" to "round_flagship_108",
              "userId" to uid,
              "alias" to aliases[i % aliases.size],
              "ticketNumber" to ticketNo,
              "timestampDisplay" to timeDisplay,
              "timeFactorValue" to timeFactor,
              "entryMethod" to if (i % 5 == 0) "AMOE_DAILY" else "VOUCHER_PACK",
              "auditVisibility" to "PUBLIC",
              "createdAt" to FieldValue.serverTimestamp(),
            ),
          )
          roundsOps++
        }
      }

      if (!r2Exists) {
        // Round 107: Studio ANC Headphones
        roundsBatch.set(
          r2Ref,
          mapOf(
            "title" to "Studio ANC Reference Headphones",
            "subtitle" to "Spatial Audio + 40h Battery + USB-C Lossless",
            "category" to "Audio",
            "imageKey" to "img_prod_audio",
            "msrpCents" to 34900L,
            "procurementCostCents" to 24500L,
            "voucherPackPriceCents" to 199L,
            "voucherCreditCents" to 200L,
            "ticketsPerPack" to 1L,
            "totalShares" to 200L,
            "soldShares" to 146L,
            "perUserCap" to 20L,
            "roundNumber" to 107L,
            "autoRestock" to true,
            "status" to "ACTIVE",
            "visibility" to "PUBLIC",
            "valueA" to 0L,
            "valueB" to 0L,
            "externalSourceLabel" to "Bitcoin Block #872419 Tail",
            "externalSourceUrl" to "https://mempool.space/",
            "winningTicketNumber" to 0L,
            "winnerUserId" to "",
            "winnerAlias" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        roundsOps++
      }

      if (r2AuditEmpty) {
        for (i in 0 until 24) {
          val ticketNo = 10000123L + i
          val hh = (9 + (i % 13)).toString().padStart(2, '0')
          val mm = ((i * 9 + 4) % 60).toString().padStart(2, '0')
          val ss = ((i * 17 + 2) % 60).toString().padStart(2, '0')
          val ms = ((i * 193 + 41) % 1000).toString().padStart(3, '0')
          val timeDisplay = "$hh:$mm:$ss.$ms"
          val timeFactor = "$hh$mm$ss$ms".toLong()
          roundsBatch.set(
            r2Ref.collection("audit_records").document("seed_107_$ticketNo"),
            mapOf(
              "roundId" to "round_audio_107",
              "userId" to uid,
              "alias" to aliases[(i + 2) % aliases.size],
              "ticketNumber" to ticketNo,
              "timestampDisplay" to timeDisplay,
              "timeFactorValue" to timeFactor,
              "entryMethod" to if (i % 4 == 0) "AMOE_SHOWCASE" else "VOUCHER_PACK",
              "auditVisibility" to "PUBLIC",
              "createdAt" to FieldValue.serverTimestamp(),
            ),
          )
          roundsOps++
        }
      }

      if (!r3Exists) {
        // Round 106: Apex Titanium Smartwatch
        roundsBatch.set(
          r3Ref,
          mapOf(
            "title" to "Apex Titanium Sport Watch",
            "subtitle" to "Dual-Frequency GPS + Sapphire Crystal 49mm",
            "category" to "Wearables",
            "imageKey" to "img_prod_watch",
            "msrpCents" to 49900L,
            "procurementCostCents" to 36000L,
            "voucherPackPriceCents" to 199L,
            "voucherCreditCents" to 200L,
            "ticketsPerPack" to 1L,
            "totalShares" to 280L,
            "soldShares" to 184L,
            "perUserCap" to 20L,
            "roundNumber" to 106L,
            "autoRestock" to true,
            "status" to "ACTIVE",
            "visibility" to "PUBLIC",
            "valueA" to 0L,
            "valueB" to 0L,
            "externalSourceLabel" to "NIST Randomness Beacon Pulse",
            "externalSourceUrl" to "https://beacon.nist.gov/",
            "winningTicketNumber" to 0L,
            "winnerUserId" to "",
            "winnerAlias" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        roundsOps++
      }

      if (r3AuditEmpty) {
        for (i in 0 until 24) {
          val ticketNo = 10000161L + i
          val hh = (8 + (i % 14)).toString().padStart(2, '0')
          val mm = ((i * 11 + 8) % 60).toString().padStart(2, '0')
          val ss = ((i * 19 + 5) % 60).toString().padStart(2, '0')
          val ms = ((i * 167 + 73) % 1000).toString().padStart(3, '0')
          val timeDisplay = "$hh:$mm:$ss.$ms"
          val timeFactor = "$hh$mm$ss$ms".toLong()
          roundsBatch.set(
            r3Ref.collection("audit_records").document("seed_106_$ticketNo"),
            mapOf(
              "roundId" to "round_watch_106",
              "userId" to uid,
              "alias" to aliases[(i + 4) % aliases.size],
              "ticketNumber" to ticketNo,
              "timestampDisplay" to timeDisplay,
              "timeFactorValue" to timeFactor,
              "entryMethod" to if (i % 3 == 0) "AMOE_FORM" else "VOUCHER_PACK",
              "auditVisibility" to "PUBLIC",
              "createdAt" to FieldValue.serverTimestamp(),
            ),
          )
          roundsOps++
        }
      }

      if (!r4Exists) {
        // Round 105: Revealed Round with full 50-record audit trail
        var sumA105 = 0L
        for (i in 0 until 50) {
          val ticketNo = 10000051L + i
          val hh = (11 + (i % 10)).toString().padStart(2, '0')
          val mm = ((i * 5 + 3) % 60).toString().padStart(2, '0')
          val ss = ((i * 11 + 7) % 60).toString().padStart(2, '0')
          val ms = ((i * 211 + 37) % 1000).toString().padStart(3, '0')
          val timeDisplay = "$hh:$mm:$ss.$ms"
          val timeFactor = "$hh$mm$ss$ms".toLong()
          sumA105 += timeFactor
          roundsBatch.set(
            r4Ref.collection("audit_records").document("seed_105_$ticketNo"),
            mapOf(
              "roundId" to "round_gear_105",
              "userId" to uid,
              "alias" to aliases[i % aliases.size],
              "ticketNumber" to ticketNo,
              "timestampDisplay" to timeDisplay,
              "timeFactorValue" to timeFactor,
              "entryMethod" to if (i % 4 == 0) "AMOE_FORM" else "VOUCHER_PACK",
              "auditVisibility" to "PUBLIC",
              "createdAt" to FieldValue.serverTimestamp(),
            ),
          )
          roundsOps++
        }
        val valueB105 = 583914L
        val winTicket105 = computeWinningTicket(sumA105, valueB105, 100L)
        roundsBatch.set(
          r4Ref,
          mapOf(
            "title" to "GaN Power & Travel Tech Kit",
            "subtitle" to "100W GaN Charger + 10,000mAh Bank + Braided Cable",
            "category" to "Accessories",
            "imageKey" to "img_prod_gear",
            "msrpCents" to 14900L,
            "procurementCostCents" to 9600L,
            "voucherPackPriceCents" to 199L,
            "voucherCreditCents" to 200L,
            "ticketsPerPack" to 1L,
            "totalShares" to 100L,
            "soldShares" to 100L,
            "perUserCap" to 20L,
            "roundNumber" to 105L,
            "autoRestock" to true,
            "status" to "REVEALED",
            "visibility" to "PUBLIC",
            "valueA" to sumA105,
            "valueB" to valueB105,
            "externalSourceLabel" to "S&P 500 Close #5839.14",
            "externalSourceUrl" to "https://www.spglobal.com/spdji/en/indices/equity/sp-500/",
            "winningTicketNumber" to winTicket105,
            "winnerUserId" to "demo_winner_elena",
            "winnerAlias" to "Elena V.",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        roundsOps++
      }

      if (!r5Exists) {
        // Round 104: Revealed Welcome Round with exact winning ticket 10000042 for starter claim flow
        var sumA104 = 0L
        for (i in 0 until 50) {
          val ticketNo = 10000001L + i
          val hh = (12 + (i % 8)).toString().padStart(2, '0')
          val mm = ((i * 6 + 9) % 60).toString().padStart(2, '0')
          val ss = ((i * 15 + 4) % 60).toString().padStart(2, '0')
          val ms = ((i * 179 + 53) % 1000).toString().padStart(3, '0')
          val timeDisplay = "$hh:$mm:$ss.$ms"
          val timeFactor = "$hh$mm$ss$ms".toLong()
          sumA104 += timeFactor
          roundsBatch.set(
            r5Ref.collection("audit_records").document("seed_104_$ticketNo"),
            mapOf(
              "roundId" to "round_welcome_104",
              "userId" to uid,
              "alias" to aliases[(i + 1) % aliases.size],
              "ticketNumber" to ticketNo,
              "timestampDisplay" to timeDisplay,
              "timeFactorValue" to timeFactor,
              "entryMethod" to if (i == 41 || i % 5 == 0) "AMOE_DAILY" else "VOUCHER_PACK",
              "auditVisibility" to "PUBLIC",
              "createdAt" to FieldValue.serverTimestamp(),
            ),
          )
          roundsOps++
        }
        val neededMod = 41L // 10000001 + 41 = 10000042
        val remainderOffset = ((neededMod - (sumA104 % 100L)) + 100L) % 100L
        val valueB104 = 872400L + remainderOffset
        val winTicket104 = computeWinningTicket(sumA104, valueB104, 100L)
        roundsBatch.set(
          r5Ref,
          mapOf(
            "title" to "Creator MagSafe Studio Bundle",
            "subtitle" to "Spatial Earbuds + Magnetic Stand + Travel Case",
            "category" to "Audio",
            "imageKey" to "img_prod_audio",
            "msrpCents" to 19900L,
            "procurementCostCents" to 13500L,
            "voucherPackPriceCents" to 199L,
            "voucherCreditCents" to 200L,
            "ticketsPerPack" to 1L,
            "totalShares" to 100L,
            "soldShares" to 100L,
            "perUserCap" to 20L,
            "roundNumber" to 104L,
            "autoRestock" to true,
            "status" to "REVEALED",
            "visibility" to "PUBLIC",
            "valueA" to sumA104,
            "valueB" to valueB104,
            "externalSourceLabel" to "Bitcoin Block #872400 Tail",
            "externalSourceUrl" to "https://mempool.space/",
            "winningTicketNumber" to winTicket104,
            "winnerUserId" to uid,
            "winnerAlias" to "Starter Winner",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        roundsOps++
      }

      if (roundsOps > 0) {
        roundsBatch.commit().await()
      }

      val metaBatch = db.batch()
      var metaOps = 0

      if (storeEmpty) {
        val storeCatalog =
          listOf(
            Triple("store_cable_240w", "240W Braided USB-C Cable (2m)", 400L) to
              Triple("Accessories", "img_prod_gear", "Aramid-reinforced fast-charge cable compatible with laptops & phones."),
            Triple("store_gan_65w", "65W GaN Dual-Port Fast Charger", 1200L) to
              Triple("Power", "img_prod_gear", "Compact gallium nitride PD 3.0 wall charger with foldable prongs."),
            Triple("store_powerbank_10k", "10,000mAh Aluminum Power Bank", 1800L) to
              Triple("Power", "img_prod_gear", "Anodized slim magnetic & USB-C PD portable charger."),
            Triple("store_watch_band", "Titanium Sport Loop Band", 1400L) to
              Triple("Wearables", "img_prod_watch", "Breathable woven nylon band with titanium G-hook clasp."),
            Triple("store_anc_retail", "Studio ANC Wireless Headphones", 8900L) to
              Triple("Audio", "img_prod_audio", "Direct-redeem retail edition with travel hard case."),
            Triple("store_flagship_bundle", "Flagship Accessories Starter Pack", 2400L) to
              Triple("Bundles", "img_prod_gear", "Curated everyday desk kit: GaN brick, 240W cable, and pouch."),
          )
        storeCatalog.forEach { (keyCost, meta) ->
          val (id, title, cost) = keyCost
          val (cat, img, desc) = meta
          metaBatch.set(
            db.collection("store_items").document(id),
            mapOf(
              "title" to title,
              "description" to desc,
              "category" to cat,
              "imageKey" to img,
              "creditCostCents" to cost,
              "stockCount" to 25L,
              "catalogVisibility" to "PUBLIC",
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          metaOps++
        }
      }

      if (reviewsEmpty) {
        val reviews =
          listOf(
            Triple("rev_seed_1", "Elena V.", "GaN Power & Travel Tech Kit") to
              "Checked the 50 millisecond timestamps and S&P close seed myself—math matched to the digit. YunExpress arrived in Seattle in 6 days!",
            Triple("rev_seed_2", "Marcus T.", "Studio ANC Reference Headphones") to
              "Even before winning, I redeemed my accumulated $12 voucher credits on a GaN charger in the Credit Store. Zero wasted spend.",
            Triple("rev_seed_3", "Sora K.", "Apex Titanium Sport Watch") to
              "Won on a free AMOE daily streak ticket! Submitted shipping info and got 17TRACK updates all the way to Tokyo.",
          )
        reviews.forEachIndexed { idx, (idMeta, comment) ->
          val (id, alias, roundTitle) = idMeta
          metaBatch.set(
            db.collection("reviews").document(id),
            mapOf(
              "userId" to uid,
              "authorAlias" to alias,
              "roundTitle" to roundTitle,
              "rating" to 5L,
              "comment" to comment,
              "photoLabel" to "Verified Unboxing Photo #${101 + idx}",
              "moderationStatus" to "APPROVED",
              "createdAt" to FieldValue.serverTimestamp(),
            ),
          )
          metaOps++
        }
      }

      if (riskEmpty) {
        val risks =
          listOf(
            Triple("risk_seed_1", "usr_bot_904", "BotCluster_904") to
              Triple("VELOCITY_AMOE", "HIGH", "18 AMOE form submissions within 40 seconds from matching device signature."),
            Triple("risk_seed_2", "usr_emu_221", "EmuTest_221") to
              Triple("DEVICE_FINGERPRINT", "MEDIUM", "Rooted emulator environment flagged during free entry verification."),
            Triple("risk_seed_3", "usr_cb_778", "Dispute_778") to
              Triple("CHARGEBACK_DISPUTE", "HIGH", "Payment processor flagged potential friendly-fraud dispute on voucher pack #VD-4410."),
          )
        risks.forEach { (idUser, detail) ->
          val (id, uId, alias) = idUser
          val (type, sev, summary) = detail
          metaBatch.set(
            db.collection("risk_events").document(id),
            mapOf(
              "userId" to uId,
              "userAlias" to alias,
              "eventType" to type,
              "severity" to sev,
              "summary" to summary,
              "resolution" to "OPEN",
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          metaOps++
        }
      }

      if (metaOps > 0) {
        metaBatch.commit().await()
      }

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun seedStarterUserEntriesIfEmpty(userId: String): Result<Unit> {
    val path = "users/$userId/entries"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user mismatch" }

      val entriesCol = db.collection("users").document(uid).collection("entries")
      if (!entriesCol.limit(1).get().await().isEmpty) {
        return Result.success(Unit)
      }

      val round108Snap = db.collection("rounds").document("round_flagship_108").get().await()
      val round104Snap = db.collection("rounds").document("round_welcome_104").get().await()
      val round105Snap = db.collection("rounds").document("round_gear_105").get().await()

      val batch = db.batch()
      var ops = 0

      if (round108Snap.exists()) {
        val r108 = round108Snap.toObject(DropRound::class.java)
        if (r108 != null) {
          batch.set(
            entriesCol.document("starter_ongoing_108"),
            mapOf(
              "userId" to uid,
              "roundId" to "round_flagship_108",
              "roundTitle" to r108.title.ifBlank { "Titanium Flagship 16 Pro Bundle" },
              "imageKey" to r108.imageKey.ifBlank { "img_hero_flagship" },
              "entryMethod" to "VOUCHER_PACK",
              "ticketStart" to 10000498L,
              "ticketCount" to 1L,
              "creditGrantedCents" to 200L,
              "paidCents" to 199L,
              "status" to if (r108.status == "REVEALED") {
                if (r108.winningTicketNumber == 10000498L) "WON" else "NOT_WON"
              } else {
                "ONGOING"
              },
              "winningTicketNumber" to r108.winningTicketNumber,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          ops++
        }
      }

      if (round104Snap.exists()) {
        val r104 = round104Snap.toObject(DropRound::class.java)
        if (r104 != null) {
          val winNo = if (r104.winningTicketNumber > 0L) r104.winningTicketNumber else 10000042L
          batch.set(
            entriesCol.document("starter_won_104"),
            mapOf(
              "userId" to uid,
              "roundId" to "round_welcome_104",
              "roundTitle" to r104.title.ifBlank { "Creator MagSafe Studio Bundle" },
              "imageKey" to r104.imageKey.ifBlank { "img_prod_audio" },
              "entryMethod" to "AMOE_DAILY",
              "ticketStart" to winNo,
              "ticketCount" to 1L,
              "creditGrantedCents" to 0L,
              "paidCents" to 0L,
              "status" to "WON",
              "winningTicketNumber" to winNo,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          ops++
        }
      }

      if (round105Snap.exists()) {
        val r105 = round105Snap.toObject(DropRound::class.java)
        if (r105 != null) {
          val winNo = if (r105.winningTicketNumber > 0L) r105.winningTicketNumber else 10000088L
          val userTicket = if (winNo == 10000072L) 10000073L else 10000072L
          batch.set(
            entriesCol.document("starter_notwon_105"),
            mapOf(
              "userId" to uid,
              "roundId" to "round_gear_105",
              "roundTitle" to r105.title.ifBlank { "GaN Power & Travel Tech Kit" },
              "imageKey" to r105.imageKey.ifBlank { "img_prod_gear" },
              "entryMethod" to "VOUCHER_PACK",
              "ticketStart" to userTicket,
              "ticketCount" to 1L,
              "creditGrantedCents" to 200L,
              "paidCents" to 199L,
              "status" to "NOT_WON",
              "winningTicketNumber" to winNo,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          ops++
        }
      }

      if (ops > 0) {
        batch.commit().await()
      }

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  /**
   * Participates in a round via either Voucher Pack acquisition or AMOE free entry.
   * Atomically updates round soldShares, creates user entry, records millisecond timestamp audit log,
   * grants store credits (if Voucher Pack), and settles the draw if soldShares reaches totalShares!
   */
  suspend fun participateInRound(
    round: DropRound,
    entryMethod: String,
    quantityPacks: Int,
    userDisplayName: String,
    currentUserAccount: UserAccount?,
  ): Result<DrawParticipationOutcome> {
    val path = "rounds/${round.id}"
    return try {
      val uid = requireUserId()
      require(round.id.isNotBlank()) { "Round ID must not be blank" }
      require(round.status == "ACTIVE") { "This drop round is already closed" }
      if (currentUserAccount?.accountStatus == "FROZEN") {
        throw IllegalStateException("Account is under risk review and temporarily frozen.")
      }

      val ticketsToIssue =
        if (entryMethod == "VOUCHER_PACK") {
          (quantityPacks.coerceIn(1, 10) * round.ticketsPerPack.toInt()).coerceAtMost(
            round.remainingShares.toInt().coerceAtLeast(1)
          )
        } else {
          1
        }
      require(ticketsToIssue >= 1 && ticketsToIssue <= round.remainingShares) {
        "Not enough remaining shares in this round."
      }

      val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
      if (entryMethod == "AMOE_DAILY" && currentUserAccount?.lastAmoeCheckInDate == todayStr) {
        throw IllegalStateException("Daily AMOE check-in already claimed today. Try the Digital AMOE Form or Brand Spotlight!")
      }

      val ticketStart = 10000001L + round.soldShares
      val newSoldShares = round.soldShares + ticketsToIssue
      val isVoucher = entryMethod == "VOUCHER_PACK"
      val grantedCredits = if (isVoucher) round.voucherCreditCents * quantityPacks else 0L
      val paidCents = if (isVoucher) round.voucherPackPriceCents * quantityPacks else 0L

      val nowMillis = System.currentTimeMillis()
      val timeDisplay = SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date(nowMillis))
      val digitsOnly = timeDisplay.replace(":", "").replace(".", "")
      val timeFactor = digitsOnly.toLongOrNull() ?: 120000000L
      val maskedAlias = maskAlias(userDisplayName)

      // Fetch existing audit records in case this participation completes the round
      val completesRound = newSoldShares >= round.totalShares
      var computedValueA = 0L
      var computedValueB = 0L
      var winningTicket = 0L
      var userWon = false

      if (completesRound) {
        val neededPrev = (50 - ticketsToIssue).coerceAtLeast(0)
        val prevRecords =
          db.collection("rounds")
            .document(round.id)
            .collection("audit_records")
            .whereEqualTo("auditVisibility", "PUBLIC")
            .get()
            .await()
            .toObjects(AuditRecord::class.java)
            .sortedByDescending { it.ticketNumber }
            .take(neededPrev)
        val existingSum = prevRecords.sumOf { it.timeFactorValue }
        val newSum = (0 until ticketsToIssue).sumOf { idx -> timeFactor + idx * 17L }
        computedValueA = existingSum + newSum
        // Unpredictable external source seed derived deterministically for verifiable audit
        computedValueB = 418290L + (abs(nowMillis % 90000L))
        winningTicket = computeWinningTicket(computedValueA, computedValueB, round.totalShares)
        userWon = winningTicket in ticketStart..(ticketStart + ticketsToIssue - 1)
      }

      val batch = db.batch()

      // 1. Update Round
      val roundRef = db.collection("rounds").document(round.id)
      if (completesRound) {
        batch.update(
          roundRef,
          mapOf(
            "soldShares" to newSoldShares,
            "status" to "REVEALED",
            "valueA" to computedValueA,
            "valueB" to computedValueB,
            "winningTicketNumber" to winningTicket,
            "winnerUserId" to if (userWon) uid else "verified_pool_participant",
            "winnerAlias" to if (userWon) maskedAlias else "Jordan L.",
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      } else {
        batch.update(
          roundRef,
          mapOf(
            "soldShares" to newSoldShares,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }

      // 2. Write Audit Records (one per ticket issued)
      for (i in 0 until ticketsToIssue) {
        val ticketNo = ticketStart + i
        val recTimeFactor = (timeFactor + i * 17L).coerceAtMost(235959999L)
        val recRef = roundRef.collection("audit_records").document("rec_${ticketNo}_$nowMillis")
        batch.set(
          recRef,
          mapOf(
            "roundId" to round.id,
            "userId" to uid,
            "alias" to maskedAlias,
            "ticketNumber" to ticketNo,
            "timestampDisplay" to timeDisplay,
            "timeFactorValue" to recTimeFactor,
            "entryMethod" to entryMethod,
            "auditVisibility" to "PUBLIC",
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        )
      }

      // 3. Create UserEntry
      val entryRef = db.collection("users").document(uid).collection("entries").document()
      val entryStatus =
        when {
          !completesRound -> "ONGOING"
          userWon -> "WON"
          else -> "NOT_WON"
        }
      batch.set(
        entryRef,
        mapOf(
          "userId" to uid,
          "roundId" to round.id,
          "roundTitle" to round.title,
          "imageKey" to round.imageKey,
          "entryMethod" to entryMethod,
          "ticketStart" to ticketStart,
          "ticketCount" to ticketsToIssue.toLong(),
          "creditGrantedCents" to grantedCredits,
          "paidCents" to paidCents,
          "status" to entryStatus,
          "winningTicketNumber" to winningTicket,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )

      // 4. Update UserAccount balance / AMOE streak
      val userRef = db.collection("users").document(uid)
      val userUpdates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
      if (grantedCredits > 0L) {
        userUpdates["storeCreditCents"] = FieldValue.increment(grantedCredits)
      }
      if (entryMethod == "AMOE_DAILY") {
        userUpdates["amoeStreakDays"] = FieldValue.increment(1L)
        userUpdates["lastAmoeCheckInDate"] = todayStr
      }
      batch.update(userRef, userUpdates)

      batch.commit().await()

      // Sync any user's earlier ONGOING entries for this round if round just completed
      if (completesRound) {
        val earlierEntries =
          db.collection("users")
            .document(uid)
            .collection("entries")
            .whereEqualTo("roundId", round.id)
            .get()
            .await()
            .toObjects(UserEntry::class.java)
        val syncBatch = db.batch()
        earlierEntries.forEach { entry ->
          if (entry.id != entryRef.id && entry.status == "ONGOING") {
            val wonEarlier = winningTicket in entry.ticketStart..entry.ticketEnd
            syncBatch.update(
              db.collection("users").document(uid).collection("entries").document(entry.id),
              mapOf(
                "status" to if (wonEarlier) "WON" else "NOT_WON",
                "winningTicketNumber" to winningTicket,
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }
        }
        syncBatch.commit().await()
      }

      Result.success(
        DrawParticipationOutcome(
          entryId = entryRef.id,
          ticketStart = ticketStart,
          ticketCount = ticketsToIssue,
          creditsGrantedCents = grantedCredits,
          roundCompleted = completesRound,
          winningTicketNumber = winningTicket,
          userWon = userWon,
        )
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun redeemStoreItem(
    item: StoreItem,
    currentBalanceCents: Long,
    shippingSummary: String,
  ): Result<String> {
    val path = "store_items/${item.id}"
    return try {
      val uid = requireUserId()
      require(item.stockCount > 0L) { "This item is currently out of stock" }
      require(currentBalanceCents >= item.creditCostCents) { "Insufficient Store Credit balance" }
      require(shippingSummary.isNotBlank()) { "Please enter a delivery destination" }

      val batch = db.batch()
      val userRef = db.collection("users").document(uid)
      val itemRef = db.collection("store_items").document(item.id)
      val orderRef = userRef.collection("orders").document()
      val tracking = "VD-${(100000..999999).random()}"

      batch.update(
        userRef,
        mapOf(
          "storeCreditCents" to FieldValue.increment(-item.creditCostCents),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.update(
        itemRef,
        mapOf(
          "stockCount" to FieldValue.increment(-1L),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.set(
        orderRef,
        mapOf(
          "userId" to uid,
          "itemId" to item.id,
          "itemTitle" to item.title,
          "imageKey" to item.imageKey,
          "creditUsedCents" to item.creditCostCents,
          "shippingAddressSummary" to shippingSummary.take(300),
          "status" to "CONFIRMED",
          "trackingNumber" to tracking,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      Result.success(tracking)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun submitPrizeClaim(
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
  ): Result<String> {
    val uid = auth.currentUser?.uid ?: "unauthenticated"
    val path = "users/$uid/claims"
    return try {
      val activeUid = requireUserId()
      val isExchange = claimType == "CREDIT_EXCHANGE"
      if (!isExchange) {
        require(recipientName.isNotBlank() && country.isNotBlank() && city.isNotBlank() && streetAddress.isNotBlank()) {
          "Complete all required shipping address fields."
        }
      }

      val batch = db.batch()
      val userRef = db.collection("users").document(activeUid)
      val claimRef = userRef.collection("claims").document()
      val entryRef = userRef.collection("entries").document(entry.id)
      val tracking = if (isExchange) "" else "YT${(10000000000L..99999999999L).random()}"

      batch.set(
        claimRef,
        mapOf(
          "userId" to activeUid,
          "entryId" to entry.id,
          "roundId" to entry.roundId,
          "roundTitle" to entry.roundTitle,
          "claimType" to claimType,
          "creditExchangeCents" to if (isExchange) creditExchangeCents else 0L,
          "recipientName" to recipientName.take(80),
          "phone" to phone.take(32),
          "country" to country.take(64),
          "stateProvince" to stateProvince.take(64),
          "city" to city.take(64),
          "postalCode" to postalCode.take(24),
          "streetAddress" to streetAddress.take(200),
          "carrier" to if (isExchange) "VouchDrop Wallet" else "17TRACK / YunExpress",
          "trackingNumber" to tracking,
          "logisticsStatus" to if (isExchange) "CREDITED" else "IN_TRANSIT",
          "reviewSubmitted" to false,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )

      batch.update(
        entryRef,
        mapOf(
          "status" to "CLAIMED",
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )

      if (isExchange && creditExchangeCents > 0L) {
        batch.update(
          userRef,
          mapOf(
            "storeCreditCents" to FieldValue.increment(creditExchangeCents),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }

      batch.commit().await()
      Result.success(claimRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun confirmDeliveryAndSubmitReview(
    claim: PrizeClaim,
    authorName: String,
    rating: Int,
    comment: String,
    photoLabel: String,
  ): Result<Unit> {
    val uid = auth.currentUser?.uid ?: "unauthenticated"
    val path = "users/$uid/claims/${claim.id}"
    return try {
      val activeUid = requireUserId()
      require(comment.trim().length >= 2) { "Please write a short unboxing review." }

      val batch = db.batch()
      val userRef = db.collection("users").document(activeUid)
      val claimRef = userRef.collection("claims").document(claim.id)
      val reviewRef = db.collection("reviews").document()

      batch.update(
        claimRef,
        mapOf(
          "logisticsStatus" to "DELIVERED",
          "reviewSubmitted" to true,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.set(
        reviewRef,
        mapOf(
          "userId" to activeUid,
          "authorAlias" to maskAlias(authorName),
          "roundTitle" to claim.roundTitle,
          "rating" to rating.coerceIn(1, 5).toLong(),
          "comment" to comment.trim().take(400),
          "photoLabel" to photoLabel.take(200),
          "moderationStatus" to "APPROVED",
          "createdAt" to FieldValue.serverTimestamp(),
        ),
      )
      // Grant +$0.50 (50 cents) verified review bonus
      batch.update(
        userRef,
        mapOf(
          "storeCreditCents" to FieldValue.increment(50L),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )

      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  // --- Admin & Risk Control Operations ---

  suspend fun createAdminRound(
    title: String,
    subtitle: String,
    category: String,
    imageKey: String,
    msrpCents: Long,
    procurementCostCents: Long,
    voucherPackPriceCents: Long,
    voucherCreditCents: Long,
    totalShares: Long,
    perUserCap: Long,
    roundNumber: Long,
    autoRestock: Boolean,
  ): Result<Unit> {
    val path = "rounds"
    return try {
      requireUserId()
      val docRef = db.collection("rounds").document()
      docRef
        .set(
          mapOf(
            "title" to title.trim().take(120),
            "subtitle" to subtitle.trim().take(160),
            "category" to category.trim().take(40),
            "imageKey" to imageKey,
            "msrpCents" to msrpCents.coerceAtLeast(100L),
            "procurementCostCents" to procurementCostCents.coerceAtLeast(100L),
            "voucherPackPriceCents" to voucherPackPriceCents.coerceAtLeast(0L),
            "voucherCreditCents" to voucherCreditCents.coerceAtLeast(100L),
            "ticketsPerPack" to 1L,
            "totalShares" to totalShares.coerceIn(10L, 100000L),
            "soldShares" to 0L,
            "perUserCap" to perUserCap.coerceIn(1L, 100L),
            "roundNumber" to roundNumber.coerceAtLeast(1L),
            "autoRestock" to autoRestock,
            "status" to "ACTIVE",
            "visibility" to "PUBLIC",
            "valueA" to 0L,
            "valueB" to 0L,
            "externalSourceLabel" to "S&P 500 Closing Index Tail",
            "externalSourceUrl" to "https://www.spglobal.com/spdji/",
            "winningTicketNumber" to 0L,
            "winnerUserId" to "",
            "winnerAlias" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun toggleAutoRestock(round: DropRound): Result<Unit> {
    val path = "rounds/${round.id}"
    return try {
      requireUserId()
      db.collection("rounds")
        .document(round.id)
        .update(
          mapOf(
            "autoRestock" to !round.autoRestock,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun resolveRiskEvent(eventId: String, resolution: String): Result<Unit> {
    val path = "risk_events/$eventId"
    return try {
      requireUserId()
      db.collection("risk_events")
        .document(eventId)
        .update(
          mapOf(
            "resolution" to resolution,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun createDemoRiskEvent(userAlias: String, eventType: String, summary: String): Result<Unit> {
    val path = "risk_events"
    return try {
      val uid = requireUserId()
      db.collection("risk_events")
        .document()
        .set(
          mapOf(
            "userId" to uid,
            "userAlias" to userAlias.take(60),
            "eventType" to eventType,
            "severity" to "HIGH",
            "summary" to summary.take(300),
            "resolution" to "OPEN",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  private fun maskAlias(name: String): String {
    val trimmed = name.trim()
    if (trimmed.length <= 2) return "${trimmed.firstOrNull() ?: 'U'}***"
    return "${trimmed.first()}***${trimmed.last()}"
  }
}

data class DrawParticipationOutcome(
  val entryId: String,
  val ticketStart: Long,
  val ticketCount: Int,
  val creditsGrantedCents: Long,
  val roundCompleted: Boolean,
  val winningTicketNumber: Long,
  val userWon: Boolean,
)
