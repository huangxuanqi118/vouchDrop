package com.example.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import com.example.model.CommunityReview
import com.example.model.DropRound
import com.example.model.RiskEvent
import com.example.model.StoreItem

enum class AppLang(val code: String) {
  ZH("zh"),
  EN("en"),
}

val LocalAppLang = compositionLocalOf { AppLang.ZH }

object LanguagePrefs {
  private const val PREF_NAME = "vouchdrop_prefs"
  private const val KEY_LANG = "app_lang"

  fun load(context: Context): AppLang {
    val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    val saved = prefs.getString(KEY_LANG, null)
    return when (saved) {
      AppLang.EN.code -> AppLang.EN
      AppLang.ZH.code -> AppLang.ZH
      else -> AppLang.ZH
    }
  }

  fun save(context: Context, lang: AppLang) {
    context.applicationContext
      .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_LANG, lang.code)
      .apply()
  }
}

@Composable
@ReadOnlyComposable
fun isZhLang(): Boolean = LocalAppLang.current == AppLang.ZH

object AppText {
  fun navDrops(zh: Boolean) = if (zh) "活动池" else "Drops"
  fun navAmoe(zh: Boolean) = if (zh) "免费领码" else "AMOE"
  fun navStore(zh: Boolean) = if (zh) "积分商城" else "Store"
  fun navEntries(zh: Boolean) = if (zh) "我的记录" else "Entries"
  fun navAccount(zh: Boolean) = if (zh) "我的" else "Account"

  fun categoryLabel(cat: String, zh: Boolean): String {
    if (!zh) return cat
    return when (cat.lowercase()) {
      "all" -> "全部"
      "flagship tech" -> "旗舰数码"
      "audio" -> "影音声学"
      "wearables" -> "智能穿戴"
      "accessories" -> "数码配件"
      "power" -> "快充电源"
      "bundles" -> "超值套装"
      "revealed" -> "已揭晓"
      else -> cat
    }
  }

  fun entryMethodLabel(method: String, zh: Boolean): String =
    when (method) {
      "VOUCHER_PACK" -> if (zh) "消费券礼包" else "Voucher Pack"
      "AMOE_DAILY" -> if (zh) "AMOE 每日签到" else "AMOE Check-In"
      "AMOE_FORM" -> if (zh) "AMOE 免购表单" else "AMOE Free Form"
      "AMOE_SHOWCASE" -> if (zh) "AMOE 探索展示" else "AMOE Showcase"
      else -> method
    }

  fun roundStatusLabel(status: String, zh: Boolean): String =
    when (status) {
      "ACTIVE" -> if (zh) "进行中" else "ACTIVE"
      "PENDING_REVEAL" -> if (zh) "待揭晓" else "PENDING_REVEAL"
      "REVEALED" -> if (zh) "已揭晓" else "REVEALED"
      else -> status
    }

  fun entryStatusLabel(status: String, zh: Boolean): String =
    when (status) {
      "ONGOING" -> if (zh) "进行中" else "ONGOING"
      "PENDING_REVEAL" -> if (zh) "待揭晓" else "PENDING_REVEAL"
      "WON" -> if (zh) "已中奖" else "WON"
      "NOT_WON" -> if (zh) "未中奖" else "NOT_WON"
      "CLAIMED" -> if (zh) "已领奖" else "CLAIMED"
      "VOIDED" -> if (zh) "已作废" else "VOIDED"
      else -> status
    }

  fun orderStatusLabel(status: String, zh: Boolean): String =
    when (status) {
      "CONFIRMED" -> if (zh) "已确认" else "CONFIRMED"
      "SHIPPED" -> if (zh) "已发货" else "SHIPPED"
      "DELIVERED" -> if (zh) "已送达" else "DELIVERED"
      else -> status
    }

  fun logisticsStatusLabel(status: String, zh: Boolean): String =
    when (status) {
      "PENDING_DISPATCH" -> if (zh) "待打包出库" else "PENDING_DISPATCH"
      "CUSTOMS_CLEARED" -> if (zh) "已清关" else "CUSTOMS_CLEARED"
      "IN_TRANSIT" -> if (zh) "国际运输中" else "IN_TRANSIT"
      "DELIVERED" -> if (zh) "已签收" else "DELIVERED"
      "CREDITED" -> if (zh) "已入账积分" else "CREDITED"
      else -> status
    }

  fun riskTypeLabel(type: String, zh: Boolean): String =
    when (type) {
      "VELOCITY_AMOE" -> if (zh) "高频 AMOE 刷单" else "VELOCITY_AMOE"
      "DEVICE_FINGERPRINT" -> if (zh) "设备指纹异常" else "DEVICE_FINGERPRINT"
      "CHARGEBACK_DISPUTE" -> if (zh) "支付拒付风险" else "CHARGEBACK_DISPUTE"
      "MANUAL_REVIEW" -> if (zh) "人工复核" else "MANUAL_REVIEW"
      else -> type
    }

  fun riskResolutionLabel(res: String, zh: Boolean): String =
    when (res) {
      "OPEN" -> if (zh) "待处理" else "OPEN"
      "VOIDED_TICKETS" -> if (zh) "已作废抽奖码" else "VOIDED_TICKETS"
      "ACCOUNT_FROZEN" -> if (zh) "已冻结账户" else "ACCOUNT_FROZEN"
      "DISMISSED" -> if (zh) "已忽略" else "DISMISSED"
      else -> res
    }

  fun roundTitle(round: DropRound, zh: Boolean): String {
    if (!zh) return round.title
    return when (round.id) {
      "round_flagship_108" -> "钛金属旗舰 16 Pro 套装"
      "round_audio_107" -> "Studio ANC 旗舰降噪耳机"
      "round_watch_106" -> "Apex 钛金属运动智能手表"
      "round_gear_105" -> "100W 氮化镓快充旅行套装"
      "round_welcome_104" -> "Creator 磁吸声学桌面套装"
      else -> round.title
    }
  }

  fun roundSubtitle(round: DropRound, zh: Boolean): String {
    if (!zh) return round.subtitle
    return when (round.id) {
      "round_flagship_108" -> "官方无锁 256GB + MagSafe 工作室保护壳"
      "round_audio_107" -> "空间音频 + 40 小时续航 + USB-C 无损传输"
      "round_watch_106" -> "双频五星 GPS + 49mm 蓝宝石镜面"
      "round_gear_105" -> "100W 氮化镓充电头 + 万毫安充电宝 + 编织线"
      "round_welcome_104" -> "空间声学耳机 + 磁吸桌面支架 + 便携收纳包"
      else -> round.subtitle
    }
  }

  fun externalSourceLabel(round: DropRound, zh: Boolean): String {
    if (!zh) return round.externalSourceLabel
    return when (round.id) {
      "round_flagship_108" -> "标普 500 收盘指数尾数"
      "round_audio_107" -> "比特币区块 #872419 哈希尾数"
      "round_watch_106" -> "NIST 公开随机信标脉冲"
      "round_gear_105" -> "标普 500 收盘指数 #5839.14"
      "round_welcome_104" -> "比特币区块 #872400 哈希尾数"
      else -> round.externalSourceLabel
    }
  }

  fun entryRoundTitle(roundId: String, rawTitle: String, zh: Boolean): String {
    if (!zh) return rawTitle
    return when (roundId) {
      "round_flagship_108" -> "钛金属旗舰 16 Pro 套装"
      "round_audio_107" -> "Studio ANC 旗舰降噪耳机"
      "round_watch_106" -> "Apex 钛金属运动智能手表"
      "round_gear_105" -> "100W 氮化镓快充旅行套装"
      "round_welcome_104" -> "Creator 磁吸声学桌面套装"
      else -> rawTitle
    }
  }

  fun storeItemTitle(item: StoreItem, zh: Boolean): String {
    if (!zh) return item.title
    return when (item.id) {
      "store_cable_240w" -> "240W 芳纶编织 USB-C 快充线 (2m)"
      "store_gan_65w" -> "65W 氮化镓双口快充插头"
      "store_powerbank_10k" -> "10,000mAh 铝合金磁吸移动电源"
      "store_watch_band" -> "钛金属扣户外编织表带"
      "store_anc_retail" -> "Studio ANC 无线降噪耳机 (直兑版)"
      "store_flagship_bundle" -> "旗舰数码桌面配件入门礼盒"
      else -> item.title
    }
  }

  fun storeItemDesc(item: StoreItem, zh: Boolean): String {
    if (!zh) return item.description
    return when (item.id) {
      "store_cable_240w" -> "高强度芳纶纤维编织，兼容笔记本与旗舰手机 PD3.1 满速快充。"
      "store_gan_65w" -> "折叠插脚便携设计，双口智能功率分配，支持手机平板同时快充。"
      "store_powerbank_10k" -> "阳极氧化超薄机身，支持磁吸无线与 USB-C 双向快充。"
      "store_watch_band" -> "透气双层尼龙编织搭配钛合金 G 型卡扣，适配多款运动手表。"
      "store_anc_retail" -> "积分商城直兑现货版本，随盒附赠硬质旅行收纳包。"
      "store_flagship_bundle" -> "精选日常差旅套件：65W 充电器、240W 数据线与收纳袋。"
      else -> item.description
    }
  }

  fun orderItemTitle(itemId: String, rawTitle: String, zh: Boolean): String {
    if (!zh) return rawTitle
    return when (itemId) {
      "store_cable_240w" -> "240W 芳纶编织 USB-C 快充线 (2m)"
      "store_gan_65w" -> "65W 氮化镓双口快充插头"
      "store_powerbank_10k" -> "10,000mAh 铝合金磁吸移动电源"
      "store_watch_band" -> "钛金属扣户外编织表带"
      "store_anc_retail" -> "Studio ANC 无线降噪耳机 (直兑版)"
      "store_flagship_bundle" -> "旗舰数码桌面配件入门礼盒"
      else -> rawTitle
    }
  }

  fun reviewRoundTitle(review: CommunityReview, zh: Boolean): String {
    if (!zh) return review.roundTitle
    return when (review.id) {
      "rev_seed_1" -> "100W 氮化镓快充旅行套装"
      "rev_seed_2" -> "Studio ANC 旗舰降噪耳机"
      "rev_seed_3" -> "Apex 钛金属运动智能手表"
      else -> review.roundTitle
    }
  }

  fun reviewComment(review: CommunityReview, zh: Boolean): String {
    if (!zh) return review.comment
    return when (review.id) {
      "rev_seed_1" -> "亲自用后台公布的 50 条毫秒级时间戳和标普指数算了一遍，公式完全一致！云途国际物流 6 天送到西雅图。"
      "rev_seed_2" -> "即使没抽中大奖，我攒下的 $12 消费券也在积分商城直接换了氮化镓快充头，完全没有浪费。"
      "rev_seed_3" -> "靠每日免费 AMOE 签到码中奖的！填完海外地址后 17TRACK 全程同步物流，已经顺利收到手表。"
      else -> review.comment
    }
  }

  fun reviewPhotoLabel(review: CommunityReview, zh: Boolean): String {
    if (!zh) return review.photoLabel
    return when (review.id) {
      "rev_seed_1" -> "已核验开箱实拍 #101"
      "rev_seed_2" -> "已核验开箱实拍 #102"
      "rev_seed_3" -> "已核验开箱实拍 #103"
      else -> review.photoLabel
    }
  }

  fun riskSummary(event: RiskEvent, zh: Boolean): String {
    if (!zh) return event.summary
    return when (event.id) {
      "risk_seed_1" -> "检测到同一设备指纹在 40 秒内连续提交 18 次 AMOE 免费领码请求。"
      "risk_seed_2" -> "在免费参与校验环节识别到 Root / 模拟器改机环境特征。"
      "risk_seed_3" -> "支付风控通道标记消费券订单 #VD-4410 存在潜在恶意拒付（Chargeback）风险。"
      else -> event.summary
    }
  }
}
