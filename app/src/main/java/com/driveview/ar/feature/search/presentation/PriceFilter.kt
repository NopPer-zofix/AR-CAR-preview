package com.driveview.ar.feature.search.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.driveview.ar.R
import com.driveview.ar.feature.search.domain.PriceHistogram
import java.text.NumberFormat

private const val BAR_FILL = 0.8f

@Composable
internal fun PriceFilter(state: SearchUiState, onPriceChange: (ClosedFloatingPointRange<Float>) -> Unit) {
    val histogram = state.histogram
    if (histogram == null) {
        val text = if (state.hasNoMatch) R.string.search_no_cars else R.string.search_price_unknown
        Text(stringResource(text), color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    // The limits may come from other filters, so they can lie outside the prices shown now.
    val low = (state.filters.priceMin ?: histogram.min).coerceIn(histogram.min, histogram.max)
    val high = (state.filters.priceMax ?: histogram.max).coerceIn(low, histogram.max)

    Column {
        Text(stringResource(R.string.search_price_range, formatNumber(low), formatNumber(high)))
        // With a single price there is nothing to choose.
        if (histogram.min < histogram.max) {
            HistogramBars(histogram, low..high)
            RangeSlider(
                value = low.toFloat()..high.toFloat(),
                onValueChange = onPriceChange,
                valueRange = histogram.min.toFloat()..histogram.max.toFloat()
            )
        }
    }
}

/** Decoration for sighted users: the price range above it and the slider below it say the same in words. */
@Composable
private fun HistogramBars(histogram: PriceHistogram, selected: IntRange) {
    val selectedColor = MaterialTheme.colorScheme.primary
    val otherColor = MaterialTheme.colorScheme.outlineVariant
    Canvas(Modifier.fillMaxWidth().height(72.dp).padding(horizontal = 10.dp)) {
        val tallest = histogram.buckets.max().coerceAtLeast(1)
        val step = size.width / histogram.buckets.size
        histogram.buckets.forEachIndexed { index, cars ->
            val barHeight = size.height * cars / tallest
            drawRect(
                color = if (histogram.isSelected(index, selected)) selectedColor else otherColor,
                topLeft = Offset(step * index, size.height - barHeight),
                size = Size(step * BAR_FILL, barHeight)
            )
        }
    }
}

internal fun PriceHistogram.isSelected(bucket: Int, prices: IntRange): Boolean {
    val width = (max - min).toFloat() / buckets.size
    val middle = min + width * (bucket + 1 / 2f)
    return middle >= prices.first && middle <= prices.last
}

private fun formatNumber(number: Int): String = NumberFormat.getIntegerInstance().format(number)
