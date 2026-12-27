package tv.trakt.trakt.common.helpers.extensions

import android.icu.text.RelativeDateTimeFormatter
import android.text.format.DateFormat
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import tv.trakt.trakt.resources.R
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZoneOffset.UTC
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale

private const val TRAKT_UNKNOWN_DATE = "1970-01-01T00:00:00Z"

@Composable
fun rememberAppLocale(): Locale {
    val configuration = LocalConfiguration.current
    return remember(configuration) {
        AppCompatDelegate.getApplicationLocales().get(0) ?: Locale.getDefault()
    }
}

@Composable
fun mediumDateFormat(): DateTimeFormatter {
    val configuration = LocalConfiguration.current
    val appLocale = remember(configuration) {
        AppCompatDelegate.getApplicationLocales().get(0) ?: Locale.getDefault()
    }

    return remember(appLocale) {
        DateTimeFormatter
            .ofLocalizedDate(FormatStyle.MEDIUM)
            .withLocale(appLocale)
    }
}

@Composable
fun longDateFormat(): DateTimeFormatter {
    val configuration = LocalConfiguration.current
    val appLocale = remember(configuration) {
        AppCompatDelegate.getApplicationLocales().get(0) ?: Locale.getDefault()
    }

    return remember(appLocale) {
        DateTimeFormatter
            .ofLocalizedDate(FormatStyle.LONG)
            .withLocale(appLocale)
    }
}

@Composable
fun fullDayFormat(): DateTimeFormatter {
    val configuration = LocalConfiguration.current
    val appLocale = remember(configuration) {
        AppCompatDelegate.getApplicationLocales().get(0) ?: Locale.getDefault()
    }

    return remember(appLocale) {
        DateTimeFormatter
            .ofPattern("EEEE,  d MMM")
            .withLocale(appLocale)
    }
}

fun dayDateFormat(locale: Locale): DateTimeFormatter {
    return DateTimeFormatter
        .ofPattern("EEEE, d MMM")
        .withLocale(locale)
}

@Composable
fun dayMonthFormat(): DateTimeFormatter {
    val appLocale = rememberAppLocale()

    return remember(appLocale) {
        DateTimeFormatter.ofPattern(
            DateFormat.getBestDateTimePattern(appLocale, "dMMM"),
            appLocale,
        )
    }
}

@Composable
fun longDateTimeFormat(): DateTimeFormatter {
    val configuration = LocalConfiguration.current
    val appLocale = remember(configuration) {
        AppCompatDelegate.getApplicationLocales().get(0) ?: Locale.getDefault()
    }

    return remember(appLocale) {
        DateTimeFormatter
            .ofLocalizedDateTime(FormatStyle.LONG, FormatStyle.SHORT)
            .withLocale(appLocale)
    }
}

@Composable
fun mediumDateTimeFormat(): DateTimeFormatter {
    val configuration = LocalConfiguration.current
    val appLocale = remember(configuration) {
        AppCompatDelegate.getApplicationLocales().get(0) ?: Locale.getDefault()
    }

    return remember(appLocale) {
        DateTimeFormatter
            .ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
            .withLocale(appLocale)
    }
}

@Composable
fun yearMonthFormat(): DateTimeFormatter {
    val configuration = LocalConfiguration.current
    val appLocale = remember(configuration) {
        AppCompatDelegate.getApplicationLocales().get(0) ?: Locale.getDefault()
    }

    return remember(appLocale) {
        DateTimeFormatter
            .ofPattern("LLLL yyyy")
            .withLocale(appLocale)
    }
}

@Composable
fun timeFormat(): DateTimeFormatter {
    val configuration = LocalConfiguration.current
    val appLocale = remember(configuration) {
        AppCompatDelegate.getApplicationLocales().get(0) ?: Locale.getDefault()
    }

    return remember(appLocale) {
        DateTimeFormatter
            .ofLocalizedTime(FormatStyle.SHORT)
            .withLocale(appLocale)
    }
}

// UTC time functions

fun nowUtc(): ZonedDateTime = ZonedDateTime.now(UTC)

fun nowUtcInstant(): Instant = Instant.now()

fun ZonedDateTime.isNowOrBefore(zone: ZoneOffset = UTC): Boolean {
    val today = ZonedDateTime.now(zone)
    return this.isEqual(today) || this.isBefore(today)
}

fun LocalDate.isTraktUnknown(): Boolean {
    return this.year == 1970 && this.monthValue == 1 && this.dayOfMonth == 1
}

fun Instant.isTraktUnknown(): Boolean {
    val utc = this.atZone(UTC)
    return utc.year == 1970 && utc.monthValue == 1 && utc.dayOfMonth == 1
}

// Local time functions

fun nowLocal(): ZonedDateTime = ZonedDateTime.now()

fun nowLocalDay(): LocalDate = LocalDate.now()

fun popularYear(): Int {
    val today = nowLocalDay()
    return if (today.monthValue <= 3) today.year - 1 else today.year
}

fun ZonedDateTime.toLocal(): ZonedDateTime = this.withZoneSameInstant(ZoneId.systemDefault())

fun Instant.toLocal(): ZonedDateTime = this.atZone(ZoneId.systemDefault())

fun Instant.toLocalDay(): LocalDate = this.atZone(ZoneId.systemDefault()).toLocalDate()

fun Instant.toLocalTime(): LocalTime = this.atZone(ZoneId.systemDefault()).toLocalTime()

fun LocalDateTime.toLocal(): ZonedDateTime = this.atZone(ZoneId.systemDefault())

fun LocalDate.atStartOfLocalDay(): ZonedDateTime = this.atStartOfDay(ZoneId.systemDefault())

fun LocalDate.isTodayOrBefore(): Boolean {
    val today = LocalDate.now()
    return this.isEqual(today) || this.isBefore(today)
}

// Strings functions

// Older accounts may contain plays dated "0000-00-00T00:00:00Z", which cannot be parsed.
// They are real plays, so they get the date Trakt uses for an unknown watch date.
fun String.orTraktUnknownDate(): String {
    return if (startsWith("0000")) TRAKT_UNKNOWN_DATE else this
}

fun String.toInstant(): Instant {
    return Instant.parse(this)
}

fun String.toZonedDateTime(): ZonedDateTime {
    // Current Nitro endpoints pattern is "2025-06-23 03:24:23.000000"
    val nitroFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSSSSS").withZone(UTC)
    return when {
        else -> {
            runCatching {
                ZonedDateTime.parse(this)
            }.getOrElse {
                ZonedDateTime.parse(this, nitroFormatter).withFixedOffsetZone()
            }
        }
    }
}

// Alternate API pattern with a zone name: "2017-01-05 17:06:25 UTC"
fun String.toZonedDateTimeWithZoneName(): ZonedDateTime {
    return ZonedDateTime.parse(this, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z"))
}

@Composable
fun LocalDate.relativeDateString(): String {
    val configuration = LocalConfiguration.current

    val appLocale = remember(configuration) {
        AppCompatDelegate.getApplicationLocales().get(0) ?: Locale.getDefault()
    }

    return remember(appLocale) {
        val today = nowLocal().toLocalDate()
        val formatter = RelativeDateTimeFormatter.getInstance(appLocale)

        val monthsBetween = ChronoUnit.MONTHS.between(
            today.withDayOfMonth(1),
            this.withDayOfMonth(1),
        )

        val weeksBetween = ChronoUnit.WEEKS.between(
            today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)),
            this.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)),
        )

        val daysBetween = ChronoUnit.DAYS.between(today, this)

        when {
            daysBetween == 0L -> {
                formatter.format(
                    RelativeDateTimeFormatter.Direction.THIS,
                    RelativeDateTimeFormatter.AbsoluteUnit.DAY,
                )
            }

            daysBetween == 1L -> {
                formatter.format(
                    RelativeDateTimeFormatter.Direction.NEXT,
                    RelativeDateTimeFormatter.AbsoluteUnit.DAY,
                )
            }

            daysBetween <= 6L -> {
                formatter.format(
                    daysBetween.toDouble(),
                    RelativeDateTimeFormatter.Direction.NEXT,
                    RelativeDateTimeFormatter.RelativeUnit.DAYS,
                )
            }

            weeksBetween == 1L -> {
                formatter.format(
                    RelativeDateTimeFormatter.Direction.NEXT,
                    RelativeDateTimeFormatter.AbsoluteUnit.WEEK,
                )
            }

            weeksBetween <= 4L -> {
                formatter.format(
                    weeksBetween.toDouble(),
                    RelativeDateTimeFormatter.Direction.NEXT,
                    RelativeDateTimeFormatter.RelativeUnit.WEEKS,
                )
            }

            monthsBetween == 1L -> {
                formatter.format(
                    RelativeDateTimeFormatter.Direction.NEXT,
                    RelativeDateTimeFormatter.AbsoluteUnit.MONTH,
                )
            }

            monthsBetween <= 6L -> {
                formatter.format(
                    monthsBetween.toDouble(),
                    RelativeDateTimeFormatter.Direction.NEXT,
                    RelativeDateTimeFormatter.RelativeUnit.MONTHS,
                )
            }

            else -> {
                this.year.toString()
            }
        }.capitalize()
    }
}

@Composable
fun ZonedDateTime.relativeDateTimeString(): String {
    val configuration = LocalConfiguration.current

    val appLocale = remember(configuration) {
        AppCompatDelegate.getApplicationLocales().get(0) ?: Locale.getDefault()
    }

    return remember(appLocale) {
        val formatter = RelativeDateTimeFormatter.getInstance(appLocale)
        val now = ZonedDateTime.now()

        val minutesBetween = ChronoUnit.MINUTES.between(now, this)
        val hoursBetween = ChronoUnit.HOURS.between(now, this)
        val daysBetween = ChronoUnit.DAYS.between(now.toLocalDate(), this.toLocalDate())

        val weeksBetween = ChronoUnit.WEEKS.between(
            now.toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)),
            this.toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)),
        )

        val monthsBetween = ChronoUnit.MONTHS.between(
            now.toLocalDate().withDayOfMonth(1),
            this.toLocalDate().withDayOfMonth(1),
        )

        when {
            minutesBetween < 0 && daysBetween == 0L -> {
                formatter.format(
                    RelativeDateTimeFormatter.Direction.THIS,
                    RelativeDateTimeFormatter.AbsoluteUnit.DAY,
                )
            }

            minutesBetween <= 1 -> {
                formatter.format(
                    RelativeDateTimeFormatter.Direction.PLAIN,
                    RelativeDateTimeFormatter.AbsoluteUnit.NOW,
                )
            }

            minutesBetween <= 59 -> {
                formatter.format(
                    minutesBetween.toDouble(),
                    RelativeDateTimeFormatter.Direction.NEXT,
                    RelativeDateTimeFormatter.RelativeUnit.MINUTES,
                )
            }

            hoursBetween <= 11 -> {
                formatter.format(
                    hoursBetween.toDouble(),
                    RelativeDateTimeFormatter.Direction.NEXT,
                    RelativeDateTimeFormatter.RelativeUnit.HOURS,
                )
            }

            daysBetween == 0L -> {
                formatter.format(
                    RelativeDateTimeFormatter.Direction.THIS,
                    RelativeDateTimeFormatter.AbsoluteUnit.DAY,
                )
            }

            daysBetween == 1L -> {
                formatter.format(
                    RelativeDateTimeFormatter.Direction.NEXT,
                    RelativeDateTimeFormatter.AbsoluteUnit.DAY,
                )
            }

            daysBetween <= 6L -> {
                formatter.format(
                    daysBetween.toDouble(),
                    RelativeDateTimeFormatter.Direction.NEXT,
                    RelativeDateTimeFormatter.RelativeUnit.DAYS,
                )
            }

            weeksBetween == 1L -> {
                formatter.format(
                    RelativeDateTimeFormatter.Direction.NEXT,
                    RelativeDateTimeFormatter.AbsoluteUnit.WEEK,
                )
            }

            weeksBetween <= 4L -> {
                formatter.format(
                    weeksBetween.toDouble(),
                    RelativeDateTimeFormatter.Direction.NEXT,
                    RelativeDateTimeFormatter.RelativeUnit.WEEKS,
                )
            }

            monthsBetween == 1L -> {
                formatter.format(
                    RelativeDateTimeFormatter.Direction.NEXT,
                    RelativeDateTimeFormatter.AbsoluteUnit.MONTH,
                )
            }

            monthsBetween <= 6 -> {
                formatter.format(
                    monthsBetween.toDouble(),
                    RelativeDateTimeFormatter.Direction.NEXT,
                    RelativeDateTimeFormatter.RelativeUnit.MONTHS,
                )
            }

            else -> {
                this.year.toString()
            }
        }.capitalize()
    }
}

@Composable
fun ZonedDateTime.relativePastDateString(): String {
    val configuration = LocalConfiguration.current
    val resources = LocalResources.current

    val appLocale = remember(configuration) {
        AppCompatDelegate.getApplicationLocales().get(0) ?: Locale.getDefault()
    }

    return remember(appLocale) {
        val utcDate = this.withZoneSameInstant(UTC)
        if (utcDate.year == 1970 && utcDate.monthValue == 1 && utcDate.dayOfMonth == 1) {
            return@remember resources.getString(R.string.button_text_mark_as_watched_unknown_date)
        }

        val formatter = RelativeDateTimeFormatter.getInstance(appLocale)
        val defaultFormat = DateTimeFormatter
            .ofLocalizedDate(FormatStyle.LONG)
            .withLocale(Locale.getDefault())

        val now = ZonedDateTime.now()
        val daysBetween = ChronoUnit.DAYS.between(
            this.toLocalDate(),
            now.toLocalDate(),
        )

        when {
            daysBetween == 0L -> {
                formatter.format(
                    RelativeDateTimeFormatter.Direction.THIS,
                    RelativeDateTimeFormatter.AbsoluteUnit.DAY,
                )
            }

            daysBetween == 1L -> {
                formatter.format(
                    RelativeDateTimeFormatter.Direction.LAST,
                    RelativeDateTimeFormatter.AbsoluteUnit.DAY,
                )
            }

            daysBetween <= 3L -> {
                formatter.format(
                    daysBetween.toDouble(),
                    RelativeDateTimeFormatter.Direction.LAST,
                    RelativeDateTimeFormatter.RelativeUnit.DAYS,
                )
            }

            else -> {
                this.format(defaultFormat)
            }
        }.capitalize()
    }
}
