package com.example.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.formatCents
import com.example.model.resolveProductDrawable
import com.example.ui.theme.MonoFontFamily

@Composable
fun CreditBalancePill(creditCents: Long, modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier,
    color = MaterialTheme.colorScheme.tertiaryContainer,
    shape = RoundedCornerShape(99.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.28f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = Icons.Filled.AccountBalanceWallet,
        contentDescription = "Store Credit Balance",
        tint = MaterialTheme.colorScheme.tertiary,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = formatCents(creditCents),
        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
        color = MaterialTheme.colorScheme.onTertiaryContainer,
      )
    }
  }
}

@Composable
fun LanguageSwitchPill(
  lang: AppLang,
  onToggle: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.minimumInteractiveComponentSize().clip(RoundedCornerShape(99.dp)).clickable(onClick = onToggle),
    color = MaterialTheme.colorScheme.surfaceVariant,
    shape = RoundedCornerShape(99.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(
        imageVector = Icons.Filled.Language,
        contentDescription = if (lang == AppLang.ZH) "切换语言" else "Switch language",
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = if (lang == AppLang.ZH) "中文 / EN" else "EN / 中文",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

@Composable
fun ComplianceTag(text: String, isHighlight: Boolean = false, modifier: Modifier = Modifier) {
  val bg =
    if (isHighlight) MaterialTheme.colorScheme.secondaryContainer
    else MaterialTheme.colorScheme.primaryContainer
  val fg =
    if (isHighlight) MaterialTheme.colorScheme.onSecondaryContainer
    else MaterialTheme.colorScheme.onPrimaryContainer
  Surface(modifier = modifier, color = bg, shape = RoundedCornerShape(8.dp)) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = fg,
      fontWeight = FontWeight.Bold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun TicketCodeChip(ticketNumber: Long, isWinner: Boolean = false, modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier,
    color =
      if (isWinner) MaterialTheme.colorScheme.secondaryContainer
      else MaterialTheme.colorScheme.surfaceVariant,
    shape = RoundedCornerShape(8.dp),
    border =
      BorderStroke(
        1.dp,
        if (isWinner) MaterialTheme.colorScheme.secondary
        else MaterialTheme.colorScheme.outline,
      ),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = if (isWinner) Icons.Filled.Verified else Icons.Filled.ConfirmationNumber,
        contentDescription = "Lucky Ticket",
        tint =
          if (isWinner) MaterialTheme.colorScheme.secondary
          else MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(13.dp),
      )
      Text(
        text = "#$ticketNumber",
        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
        color =
          if (isWinner) MaterialTheme.colorScheme.onSecondaryContainer
          else MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

@Composable
fun DrawProgressMeter(
  soldShares: Long,
  totalShares: Long,
  status: String,
  modifier: Modifier = Modifier,
) {
  val targetProgress =
    if (totalShares <= 0L) 0f else (soldShares.toFloat() / totalShares.toFloat()).coerceIn(0f, 1f)
  val animatedProgress by
    animateFloatAsState(
      targetValue = targetProgress,
      animationSpec = spring(stiffness = 280f),
      label = "roundProgress",
    )
  val percent = (targetProgress * 100f).toInt()
  val remaining = (totalShares - soldShares).coerceAtLeast(0L)

  val zh = isZhLang()
  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text =
          if (status == "REVEALED") {
            if (zh) "已开奖 · 100%" else "Draw Complete · 100%"
          } else {
            if (zh) "$soldShares / $totalShares 份 ($percent%)"
            else "$soldShares / $totalShares Shares ($percent%)"
          },
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text =
          if (status == "REVEALED") {
            if (zh) "已审计" else "Audited"
          } else {
            if (zh) "剩余 $remaining 份" else "$remaining left"
          },
        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
        color =
          if (remaining <= 5 && status != "REVEALED") MaterialTheme.colorScheme.secondary
          else MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Spacer(modifier = Modifier.height(6.dp))
    LinearProgressIndicator(
      progress = { animatedProgress },
      modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(99.dp)),
      color =
        if (status == "REVEALED") MaterialTheme.colorScheme.tertiary
        else if (remaining <= 5) MaterialTheme.colorScheme.secondary
        else MaterialTheme.colorScheme.primary,
      trackColor = MaterialTheme.colorScheme.surfaceVariant,
      strokeCap = StrokeCap.Round,
    )
  }
}

@Composable
fun ProductThumbnail(
  imageKey: String,
  contentDescription: String,
  modifier: Modifier = Modifier,
) {
  Image(
    painter = painterResource(id = resolveProductDrawable(imageKey)),
    contentDescription = contentDescription,
    contentScale = ContentScale.Crop,
    modifier = modifier.clip(MaterialTheme.shapes.medium).background(Color(0xFF0F172A)),
  )
}

@Composable
fun EmptyStateCard(
  icon: ImageVector,
  title: String,
  message: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    color = MaterialTheme.colorScheme.surface,
    shape = MaterialTheme.shapes.large,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(
      modifier = Modifier.padding(28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(36.dp),
      )
      Text(text = title, style = MaterialTheme.typography.titleMedium)
      Text(
        text = message,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
