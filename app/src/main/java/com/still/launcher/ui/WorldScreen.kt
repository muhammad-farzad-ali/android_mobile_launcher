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
import com.still.launcher.data.WeatherCities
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
    weather: Map<String, WeatherSnapshot>,
    isRefreshing: Boolean,
    weatherError: String?,
    onRefresh: () -> Unit,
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

    val latestFetch = weather.values.maxOfOrNull { it.fetchedAtMillis }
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
            SectionLabel("Time zones")
            GroupCard {
                WorldClockRules.CITIES.forEachIndexed { index, city ->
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
                    )
                    if (index < WorldClockRules.CITIES.lastIndex) {
                        Hairline(startIndent = 18.dp)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 0.dp, top = 10.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "WEATHER",
                    modifier = Modifier.weight(1f),
                    color = colors.muted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.4.sp,
                )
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

            WeatherCard(
                city = WeatherCities.SIALKOT,
                snapshot = weather[WeatherCities.SIALKOT.id],
                isRefreshing = isRefreshing,
                stacked = stacked,
            )
            Spacer(Modifier.height(12.dp))
            WeatherCard(
                city = WeatherCities.WEIMAR,
                snapshot = weather[WeatherCities.WEIMAR.id],
                isRefreshing = isRefreshing,
                stacked = stacked,
            )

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
) {
    val colors = LocalStillColors.current

    if (stacked) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
        ) {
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
            Spacer(Modifier.height(8.dp))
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
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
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
        Spacer(Modifier.width(10.dp))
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
    }
}

@Composable
private fun WeatherCard(
    city: WeatherCity,
    snapshot: WeatherSnapshot?,
    isRefreshing: Boolean,
    stacked: Boolean,
) {
    val colors = LocalStillColors.current
    val condition = snapshot?.let { WeatherRules.condition(it.weatherCode) }
    val glyph = condition?.let { weatherGlyph(it.kind) } ?: Glyph.CLOUD
    val placeholder = when {
        snapshot != null -> null
        isRefreshing -> "Loading weather…"
        else -> "Not loaded"
    }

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
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = city.country,
                            color = colors.subtle,
                            fontSize = 12.sp,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (snapshot != null) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${WeatherRules.roundCelsius(snapshot.temperatureC)}°",
                            color = colors.text,
                            fontSize = 32.sp,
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
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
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
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = city.country,
                                color = colors.subtle,
                                fontSize = 12.sp,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        if (snapshot != null) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "${WeatherRules.roundCelsius(snapshot.temperatureC)}°",
                                    color = colors.text,
                                    fontSize = 32.sp,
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
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = condition?.label ?: placeholder.orEmpty(),
                            modifier = Modifier.weight(1f),
                            color = colors.muted,
                            fontSize = 13.sp,
                            lineHeight = 17.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        snapshot?.let { highLowLabel(it) }?.let { label ->
                            Text(
                                text = label,
                                modifier = Modifier.padding(start = 8.dp),
                                color = colors.subtle,
                                fontSize = 12.sp,
                                maxLines = 1,
                            )
                        }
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
