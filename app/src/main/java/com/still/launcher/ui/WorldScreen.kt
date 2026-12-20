package com.still.launcher.ui

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.still.launcher.data.WeatherCity
import com.still.launcher.data.WeatherKind
import com.still.launcher.data.WeatherSnapshot
import com.still.launcher.model.ClockFormatter
import com.still.launcher.model.WeatherRules
import com.still.launcher.model.WorldCity
import com.still.launcher.model.WorldClockRules
import com.still.launcher.model.WorldClockText
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

@Composable
fun WorldScreen(
    clocks: List<WorldCity>,
    weatherCities: List<WeatherCity>,
    weather: Map<String, WeatherSnapshot>,
    isRefreshing: Boolean,
    weatherError: String?,
    onRefresh: () -> Unit,
    onAddClock: () -> Unit,
    onRemoveClock: (WorldCity) -> Unit,
    onAddWeatherCity: () -> Unit,
    onRemoveWeatherCity: (WeatherCity) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalStillColors.current
    val now = rememberCurrentTime()
    val context = LocalContext.current
    val locale = Locale.getDefault()
    val is24Hour = DateFormat.is24HourFormat(context)
    val deviceZone = ZoneId.systemDefault()
    val uriHandler = LocalUriHandler.current
    val stacked = LocalDensity.current.fontScale >= 1.5f

    val latestFetch = weatherCities.mapNotNull { weather[it.id]?.fetchedAtMillis }.maxOrNull()
    val updatedText = latestFetch?.let { stamp ->
        val clock = ClockFormatter.clock(
            now = Instant.ofEpochMilli(stamp).atZone(deviceZone),
            locale = locale,
            is24Hour = is24Hour,
        )
        listOfNotNull(clock.time, clock.period).joinToString(" ")
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 24.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                StillGlyph(glyph = Glyph.BACK, contentDescription = "Back")
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = "World",
                modifier = Modifier.weight(1f),
                color = colors.text,
                fontSize = 28.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.4).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 28.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 0.dp, top = 10.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WorldSectionTitle(text = "Time zones", modifier = Modifier.weight(1f))
                IconButton(onClick = onAddClock) {
                    StillGlyph(
                        glyph = Glyph.PLUS,
                        color = colors.text,
                        contentDescription = "Add time zone",
                    )
                }
            }
            GroupCard {
                if (clocks.isEmpty()) {
                    HintRow("No time zones yet. Tap + to add one.")
                } else {
                    clocks.forEachIndexed { index, city ->
                        WorldClockRow(
                            city = city,
                            clock = WorldClockRules.format(
                                instant = now.toInstant(),
                                cityZone = city.zoneId,
                                deviceZone = deviceZone,
                                locale = locale,
                                is24Hour = is24Hour,
                            ),
                            stacked = stacked,
                            onRemove = { onRemoveClock(city) },
                        )
                        if (index < clocks.lastIndex) Hairline(startIndent = 18.dp)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 0.dp, top = 10.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WorldSectionTitle(text = "Weather", modifier = Modifier.weight(1f))
                IconButton(onClick = onAddWeatherCity) {
                    StillGlyph(
                        glyph = Glyph.PLUS,
                        color = colors.text,
                        contentDescription = "Add weather city",
                    )
                }
                if (weatherCities.isNotEmpty()) {
                    if (isRefreshing) {
                        Text(
                            text = "Refreshing…",
                            modifier = Modifier.padding(end = 8.dp),
                            color = colors.subtle,
                            fontSize = 12.sp,
                        )
                    } else {
                        QuietAction(
                            text = "Refresh",
                            onClick = onRefresh,
                            color = colors.accent,
                        )
                    }
                }
            }

            if (weatherCities.isEmpty()) {
                GroupCard {
                    HintRow("No weather cities yet. Tap + to search for a city.")
                }
            } else {
                weatherCities.forEachIndexed { index, city ->
                    if (index > 0) Spacer(Modifier.height(12.dp))
                    WeatherCard(
                        city = city,
                        snapshot = weather[city.id],
                        isRefreshing = isRefreshing,
                        stacked = stacked,
                        onRemove = { onRemoveWeatherCity(city) },
                    )
                }

                if (weatherError != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = weatherError,
                        modifier = Modifier.padding(horizontal = 4.dp),
                        color = colors.muted,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                    )
                }

                Spacer(Modifier.height(14.dp))
                val attribution = buildString {
                    append("Weather data by Open-Meteo.com")
                    if (updatedText != null) append(" · Updated $updatedText")
                }
                Text(
                    text = attribution,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button) {
                            runCatching { uriHandler.openUri("https://open-meteo.com/") }
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    color = colors.subtle,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun WorldSectionTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text.uppercase(),
        modifier = modifier,
        color = LocalStillColors.current.muted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 1.4.sp,
    )
}

@Composable
private fun HintRow(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
        color = LocalStillColors.current.muted,
        fontSize = 13.sp,
        lineHeight = 19.sp,
    )
}

@Composable
private fun GroupCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = LocalStillColors.current
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.line, shape),
    ) {
        content()
    }
}

@Composable
private fun WorldClockRow(
    city: WorldCity,
    clock: WorldClockText,
    stacked: Boolean,
    onRemove: () -> Unit,
) {
    val colors = LocalStillColors.current

    if (stacked) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 4.dp, top = 4.dp, bottom = 10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = city.name,
                        color = colors.text,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = city.country,
                        color = colors.subtle,
                        fontSize = 12.sp,
                    )
                }
                IconButton(onClick = onRemove) {
                    StillGlyph(
                        glyph = Glyph.CLOSE,
                        modifier = Modifier.size(15.dp),
                        color = colors.subtle,
                        contentDescription = "Remove ${city.name}",
                    )
                }
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = clock.time,
                    modifier = Modifier.alignByBaseline(),
                    color = colors.text,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
                clock.period?.let { period ->
                    Text(
                        text = period,
                        modifier = Modifier.alignByBaseline().padding(start = 4.dp),
                        color = colors.muted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.8.sp,
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = clock.dayLabel,
                color = colors.subtle,
                fontSize = 12.sp,
            )
        }
        return
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = city.name,
                color = colors.text,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = city.country,
                color = colors.subtle,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = clock.time,
                    modifier = Modifier.alignByBaseline(),
                    color = colors.text,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
                clock.period?.let { period ->
                    Text(
                        text = period,
                        modifier = Modifier.alignByBaseline().padding(start = 4.dp),
                        color = colors.muted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.8.sp,
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = clock.dayLabel,
                color = colors.subtle,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onRemove) {
            StillGlyph(
                glyph = Glyph.CLOSE,
                modifier = Modifier.size(15.dp),
                color = colors.subtle,
                contentDescription = "Remove ${city.name}",
            )
        }
    }
}

@Composable
private fun WeatherCard(
    city: WeatherCity,
    snapshot: WeatherSnapshot?,
    isRefreshing: Boolean,
    stacked: Boolean,
    onRemove: () -> Unit,
) {
    val colors = LocalStillColors.current
    val condition = snapshot?.let { WeatherRules.condition(it.weatherCode) }
    val glyph = condition?.let { weatherGlyph(it.kind) } ?: Glyph.CLOUD
    val placeholder = when {
        snapshot != null -> null
        isRefreshing -> "Loading weather…"
        else -> "Not loaded"
    }
    val subtitle = citySubtitle(city)

    GroupCard {
        if (stacked) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    WeatherIconBox(glyph = glyph, active = snapshot != null)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = city.name,
                            color = colors.text,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            color = colors.subtle,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = onRemove) {
                        StillGlyph(
                            glyph = Glyph.CLOSE,
                            modifier = Modifier.size(15.dp),
                            color = colors.subtle,
                            contentDescription = "Remove ${city.name}",
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (snapshot != null) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${WeatherRules.roundCelsius(snapshot.temperatureC)}°",
                            color = colors.text,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Light,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                        )
                        Text(
                            text = "C",
                            modifier = Modifier.padding(start = 3.dp, bottom = 4.dp),
                            color = colors.muted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = condition?.label.orEmpty(),
                        color = colors.muted,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                    )
                    highLowLabel(snapshot)?.let { label ->
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = label,
                            color = colors.subtle,
                            fontSize = 12.sp,
                        )
                    }
                } else {
                    Text(
                        text = placeholder.orEmpty(),
                        color = colors.muted,
                        fontSize = 13.sp,
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                WeatherIconBox(glyph = glyph, active = snapshot != null)
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = city.name,
                                color = colors.text,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = subtitle,
                                color = colors.subtle,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(onClick = onRemove) {
                            StillGlyph(
                                glyph = Glyph.CLOSE,
                                modifier = Modifier.size(15.dp),
                                color = colors.subtle,
                                contentDescription = "Remove ${city.name}",
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    if (snapshot != null) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "${WeatherRules.roundCelsius(snapshot.temperatureC)}°",
                                    color = colors.text,
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.Light,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                )
                                Text(
                                    text = "C",
                                    modifier = Modifier.padding(start = 3.dp, bottom = 4.dp),
                                    color = colors.muted,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = condition?.label.orEmpty(),
                                    color = colors.muted,
                                    fontSize = 13.sp,
                                    lineHeight = 17.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                highLowLabel(snapshot)?.let { label ->
                                    Text(
                                        text = label,
                                        color = colors.subtle,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = placeholder.orEmpty(),
                            color = colors.muted,
                            fontSize = 13.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeatherIconBox(glyph: Glyph, active: Boolean) {
    val colors = LocalStillColors.current
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(shape)
            .background(colors.background)
            .border(1.dp, colors.line, shape),
        contentAlignment = Alignment.Center,
    ) {
        StillGlyph(
            glyph = glyph,
            modifier = Modifier.size(27.dp),
            color = if (active) colors.text else colors.subtle,
        )
    }
}

private fun citySubtitle(city: WeatherCity): String = listOfNotNull(
    city.country.takeIf { it.isNotBlank() },
    city.region?.takeIf { it.isNotBlank() },
).joinToString(" · ")

private fun highLowLabel(snapshot: WeatherSnapshot): String? {
    val high = snapshot.highC ?: return null
    val low = snapshot.lowC ?: return null
    return "H ${WeatherRules.roundCelsius(high)}°  L ${WeatherRules.roundCelsius(low)}°"
}

private fun weatherGlyph(kind: WeatherKind): Glyph = when (kind) {
    WeatherKind.CLEAR -> Glyph.SUN
    WeatherKind.PARTLY_CLOUDY -> Glyph.PARTLY_CLOUDY
    WeatherKind.CLOUDY -> Glyph.CLOUD
    WeatherKind.FOG -> Glyph.FOG
    WeatherKind.DRIZZLE, WeatherKind.RAIN, WeatherKind.SHOWERS -> Glyph.RAIN
    WeatherKind.SNOW -> Glyph.SNOW
    WeatherKind.THUNDERSTORM -> Glyph.STORM
    WeatherKind.UNKNOWN -> Glyph.CLOUD
}
