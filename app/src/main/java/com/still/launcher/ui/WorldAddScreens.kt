package com.still.launcher.ui

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.still.launcher.data.WeatherCities
import com.still.launcher.data.WeatherCity
import com.still.launcher.model.WorldCity
import com.still.launcher.model.WorldClockCatalog
import com.still.launcher.model.WorldClockRules
import java.time.ZoneId
import java.util.Locale

@Composable
fun AddClockScreen(
    existingZoneIds: Set<String>,
    onBack: () -> Unit,
    onAdd: (WorldCity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalStillColors.current
    val now = rememberCurrentTime()
    val context = LocalContext.current
    val locale = Locale.getDefault()
    val is24Hour = DateFormat.is24HourFormat(context)
    val deviceZone = ZoneId.systemDefault()
    var query by rememberSaveable { mutableStateOf("") }
    val results = remember(existingZoneIds, query) {
        WorldClockCatalog.search(query, existingZoneIds)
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
                text = "Add time zone",
                modifier = Modifier.weight(1f),
                color = colors.text,
                fontSize = 28.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.4).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
            QuietTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = "Search city, country or zone",
                modifier = Modifier.fillMaxWidth(),
                maxLines = 1,
                maxLength = 60,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (query.isBlank()) {
                    "Pick a city, or search a zone name like Europe/Paris. Zones already on World are hidden."
                } else if (results.size == 1) {
                    "1 matching zone"
                } else {
                    "${results.size} matching zones"
                },
                modifier = Modifier.padding(horizontal = 4.dp),
                color = colors.subtle,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
        }

        Spacer(Modifier.height(8.dp))

        if (results.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (query.isBlank()) {
                            "Every time zone is already added"
                        } else {
                            "No matching time zones"
                        },
                        color = colors.text,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (query.isBlank()) {
                            "Remove one from World to add it again."
                        } else {
                            "Try a city, country or IANA zone name."
                        },
                        color = colors.muted,
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f).imePadding(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
            ) {
                items(items = results, key = { it.id }) { city ->
                    val clock = WorldClockRules.format(
                        instant = now.toInstant(),
                        cityZone = city.zoneId,
                        deviceZone = deviceZone,
                        locale = locale,
                        is24Hour = is24Hour,
                    )
                    val timeLabel = listOfNotNull(clock.time, clock.period).joinToString(" ")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(role = Role.Button, onClick = { onAdd(city) })
                            .padding(horizontal = 10.dp, vertical = 8.dp),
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
                                text = city.country.ifBlank { city.zoneId.id },
                                color = colors.subtle,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = timeLabel,
                            color = colors.text,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AddWeatherCityScreen(
    existingCities: List<WeatherCity>,
    results: List<WeatherCity>?,
    isSearching: Boolean,
    error: String?,
    onBack: () -> Unit,
    onSearch: (String) -> Unit,
    onAdd: (WeatherCity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalStillColors.current
    val focusManager = LocalFocusManager.current
    var query by rememberSaveable { mutableStateOf("") }

    fun submitSearch() {
        if (query.isNotBlank() && !isSearching) onSearch(query)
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
                text = "Add weather city",
                modifier = Modifier.weight(1f),
                color = colors.text,
                fontSize = 28.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.4).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
            Text(
                text = "Search by city name, then pick the matching place. Region and country help " +
                    "when names repeat.",
                color = colors.muted,
                fontSize = 14.sp,
                lineHeight = 21.sp,
            )
            Spacer(Modifier.height(14.dp))
            QuietTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = "e.g. Lahore, Lahore Division",
                modifier = Modifier.fillMaxWidth(),
                maxLines = 1,
                maxLength = 60,
                autoFocus = true,
                imeAction = ImeAction.Search,
                onImeAction = { submitSearch() },
            )
            Spacer(Modifier.height(10.dp))
            PrimaryButton(
                text = if (isSearching) "Searching…" else "Search",
                onClick = {
                    focusManager.clearFocus()
                    submitSearch()
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = query.isNotBlank() && !isSearching,
            )
            if (error != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = error,
                    color = colors.muted,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        when {
            isSearching -> Box(
                modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Searching…",
                    color = colors.muted,
                    fontSize = 14.sp,
                )
            }

            results == null -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .imePadding()
                    .padding(horizontal = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Results will appear here. Nothing is saved until you pick a place.",
                    color = colors.muted,
                    fontSize = 14.sp,
                    lineHeight = 21.sp,
                    textAlign = TextAlign.Center,
                )
            }

            results.isEmpty() -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .imePadding()
                    .padding(horizontal = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "No cities found",
                        color = colors.text,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Try a different spelling or a nearby larger town.",
                        color = colors.muted,
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            else -> LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f).imePadding(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
            ) {
                items(
                    items = results,
                    key = { "${it.id}:${it.latitude}:${it.longitude}" },
                ) { city ->
                    val alreadyAdded = existingCities.any { WeatherCities.isSamePlace(it, city) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(
                                enabled = !alreadyAdded,
                                role = Role.Button,
                                onClick = { onAdd(city) },
                            )
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = city.name,
                                color = if (alreadyAdded) colors.subtle else colors.text,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = resultSubtitle(city),
                                color = colors.subtle,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        if (alreadyAdded) {
                            Text(
                                text = "Added",
                                color = colors.subtle,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        } else {
                            StillGlyph(
                                glyph = Glyph.PLUS,
                                modifier = Modifier.size(18.dp),
                                color = colors.accent,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun resultSubtitle(city: WeatherCity): String = listOfNotNull(
    city.region?.takeIf { it.isNotBlank() },
    city.country.takeIf { it.isNotBlank() },
).joinToString(", ").ifBlank { " " }
