package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ai.FutureEngineResult
import com.example.ui.theme.MonoFontFamily

val AVATAR_PRESETS = listOf(
  "preset:aurora" to Pair(Color(0xFF00E5FF), Color(0xFF7C4DFF)),
  "preset:nebula" to Pair(Color(0xFFFF4081), Color(0xFF536DFE)),
  "preset:emerald" to Pair(Color(0xFF00E676), Color(0xFF00B0FF)),
  "preset:solar" to Pair(Color(0xFFFFAB40), Color(0xFFFF5252)),
)

@Composable
fun StudioAvatar(
  photoUrl: String,
  displayName: String,
  size: Dp = 44.dp,
  modifier: Modifier = Modifier,
) {
  val preset = AVATAR_PRESETS.firstOrNull { it.first == photoUrl }?.second
  val initial = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "A"

  Box(
    modifier = modifier
      .size(size)
      .clip(CircleShape)
      .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), CircleShape),
    contentAlignment = Alignment.Center,
  ) {
    when {
      photoUrl.startsWith("http") -> {
        AsyncImage(
          model = photoUrl,
          contentDescription = "$displayName profile picture",
          modifier = Modifier.matchParentSize(),
          contentScale = ContentScale.Crop,
        )
      }
      preset != null -> {
        Box(
          modifier = Modifier
            .matchParentSize()
            .background(Brush.linearGradient(listOf(preset.first, preset.second))),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = initial,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
          )
        }
      }
      else -> {
        Box(
          modifier = Modifier
            .matchParentSize()
            .background(
              Brush.linearGradient(
                listOf(
                  MaterialTheme.colorScheme.primary,
                  MaterialTheme.colorScheme.secondary,
                ),
              ),
            ),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = initial,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimary,
          )
        }
      }
    }
  }
}

@Composable
fun StudioBadgePill(
  text: String,
  containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
  contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = containerColor,
    shape = RoundedCornerShape(999.dp),
    modifier = modifier,
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = contentColor,
      modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun TypingDotsIndicator(modifier: Modifier = Modifier) {
  val transition = rememberInfiniteTransition(label = "typing")
  val a1 by transition.animateFloat(
    initialValue = 0.25f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(450), RepeatMode.Reverse),
    label = "dot1",
  )
  val a2 by transition.animateFloat(
    initialValue = 0.25f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(450, delayMillis = 150), RepeatMode.Reverse),
    label = "dot2",
  )
  val a3 by transition.animateFloat(
    initialValue = 0.25f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(450, delayMillis = 300), RepeatMode.Reverse),
    label = "dot3",
  )

  Row(
    modifier = modifier.padding(vertical = 4.dp),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    listOf(a1, a2, a3).forEach { alphaVal ->
      Box(
        modifier = Modifier
          .size(8.dp)
          .alpha(alphaVal)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.primary),
      )
    }
    Spacer(modifier = Modifier.width(6.dp))
    Text(
      text = "Gemini is thinking...",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

private sealed interface MarkdownSegment {
  data class Prose(val text: String) : MarkdownSegment
  data class CodeBlock(val language: String, val code: String) : MarkdownSegment
}

private fun splitMarkdownSegments(raw: String): List<MarkdownSegment> {
  val segments = mutableListOf<MarkdownSegment>()
  val regex = Regex("```([a-zA-Z0-9_+#.-]*)\\n([\\s\\S]*?)```")
  var lastIndex = 0
  for (match in regex.findAll(raw)) {
    if (match.range.first > lastIndex) {
      val prose = raw.substring(lastIndex, match.range.first).trim()
      if (prose.isNotEmpty()) segments.add(MarkdownSegment.Prose(prose))
    }
    val lang = match.groupValues[1].ifBlank { "code" }
    val code = match.groupValues[2].trimEnd()
    segments.add(MarkdownSegment.CodeBlock(lang, code))
    lastIndex = match.range.last + 1
  }
  if (lastIndex < raw.length) {
    val tail = raw.substring(lastIndex).trim()
    if (tail.isNotEmpty()) segments.add(MarkdownSegment.Prose(tail))
  }
  if (segments.isEmpty() && raw.isNotBlank()) {
    segments.add(MarkdownSegment.Prose(raw))
  }
  return segments
}

private fun formatInlineMarkdown(text: String, boldColor: Color): AnnotatedString {
  return buildAnnotatedString {
    val boldRegex = Regex("\\*\\*(.+?)\\*\\*")
    var cursor = 0
    for (match in boldRegex.findAll(text)) {
      if (match.range.first > cursor) {
        append(text.substring(cursor, match.range.first))
      }
      withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = boldColor)) {
        append(match.groupValues[1])
      }
      cursor = match.range.last + 1
    }
    if (cursor < text.length) {
      append(text.substring(cursor))
    }
  }
}

@Composable
fun FormattedAiResponseText(
  text: String,
  modifier: Modifier = Modifier,
) {
  val clipboard = LocalClipboardManager.current
  val segments = splitMarkdownSegments(text)
  val textColor = MaterialTheme.colorScheme.onSurface

  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    segments.forEach { segment ->
      when (segment) {
        is MarkdownSegment.Prose -> {
          Text(
            text = formatInlineMarkdown(segment.text, textColor),
            style = MaterialTheme.typography.bodyMedium,
            color = textColor,
          )
        }
        is MarkdownSegment.CodeBlock -> {
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(14.dp),
              ),
          ) {
            Column {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                  .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = segment.language.uppercase(),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                )
                IconButton(
                  onClick = { clipboard.setText(AnnotatedString(segment.code)) },
                  modifier = Modifier.size(32.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.ContentCopy,
                    contentDescription = "Copy code",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
              Text(
                text = segment.code,
                fontFamily = MonoFontFamily,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                  .horizontalScroll(rememberScrollState())
                  .padding(12.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun ComingSoonDialog(
  result: FutureEngineResult.ComingSoon,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = Icons.Filled.Schedule,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.secondary,
      )
    },
    title = {
      Text(text = "${result.engineName} — Coming Soon")
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = result.message,
          style = MaterialTheme.typography.bodyMedium,
        )
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Configured Preset",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = result.configurationSummary,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }
    },
    confirmButton = {
      Button(onClick = onDismiss) {
        Text("Got it")
      }
    },
  )
}
