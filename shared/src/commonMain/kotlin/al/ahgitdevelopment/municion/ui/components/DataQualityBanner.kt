package al.ahgitdevelopment.municion.ui.components

import al.ahgitdevelopment.municion.resources.Res
import al.ahgitdevelopment.municion.resources.data_quality_compras
import al.ahgitdevelopment.municion.resources.data_quality_licencias
import al.ahgitdevelopment.municion.ui.theme.MunicionTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.pluralStringResource

/**
 * Compact warning banner shown by list screens when some rows have `dataQuality != "ok"`.
 * [message] is the entity's plural, filled with [count]. Renders nothing when [count] is zero.
 */
@Composable
fun DataQualityBanner(
    count: Int,
    message: PluralStringResource,
    modifier: Modifier = Modifier,
) {
    if (count <= 0) return

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.errorContainer)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = Icons.Default.WarningAmber,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onErrorContainer,
        )
        Text(
            text = pluralStringResource(message, count, count),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
        )
    }
}

@Preview
@Composable
private fun PreviewDataQualityBannerOne() {
    MunicionTheme {
        DataQualityBanner(count = 1, message = Res.plurals.data_quality_licencias)
    }
}

@Preview
@Composable
private fun PreviewDataQualityBannerSeveral() {
    MunicionTheme {
        DataQualityBanner(count = 3, message = Res.plurals.data_quality_compras)
    }
}
