package com.example.mymenuapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.PureWhite
import com.example.mymenuapp.ui.theme.SteelBlue
import java.util.Locale

@Composable
fun CompactIndustrialTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    // #4 (audit): default = primary preserves every existing call-site (Log/Analytics/etc.).
    // Builder passes neutral for its status subtitle. K27-compatible, not an SSOT rewrite.
    subtitleColor: Color = MaterialTheme.colorScheme.primary,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Surface(color = MaterialTheme.colorScheme.surface, modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else {
                    // The mark is a logo, so it keeps ONE blue in both themes rather than
                    // following colorScheme.primary. Light primary #2563EB carries white at
                    // 5.17:1; dark primary #3B82F6 carries it at only 3.68:1, and the label is
                    // 11sp — below the 4.5:1 floor. Same reasoning as the chip border in
                    // ChipColors.kt: one value, not a per-theme pair.
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .padding(start = 12.dp, end = 4.dp)
                            .size(28.dp)
                            .background(SteelBlue, RoundedCornerShape(8.dp))
                            .clearAndSetSemantics { contentDescription = "IronLog" }
                    ) {
                        Text(
                            text = "IL",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = DataFontFamily,
                                fontWeight = FontWeight.Black
                            ),
                            color = PureWhite
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(24.dp)
                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(1.5.dp))
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title.uppercase(Locale.ENGLISH),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.2.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        // #4 (audit): subtitleColor-parameteren (default primary) bevarer alle
                        // eksisterende call-sites; builder sender onSurfaceVariant.
                        if (subtitle != null) {
                            Text(
                                text = subtitle,          // ✓ smart-cast: String (non-null)
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = DataFontFamily,
                                    fontFeatureSettings = "tnum",
                                    lineHeight = 12.sp
                                ),
                                color = subtitleColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, content = actions)
            }
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
        }
    }
}