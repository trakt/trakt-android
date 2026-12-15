package tv.trakt.trakt.common.analytics.experiments

import tv.trakt.trakt.common.model.TraktId

private const val FNV_OFFSET = 0x811C9DC5.toInt()
private const val FNV_PRIME = 16777619

private fun fnv1a(input: String): Int {
    return input.encodeToByteArray().fold(FNV_OFFSET) { hash, byte ->
        (hash xor (byte.toInt() and 0xFF)) * FNV_PRIME
    }
}

private fun fmix32(hash: Int): Int {
    val first = (hash xor (hash ushr 16)) * 0x85EBCA6B.toInt()
    val second = (first xor (first ushr 13)) * 0xC2B2AE35.toInt()
    return second xor (second ushr 16)
}

/**
 * Buckets a user 50/50 with the same hash as web, so one account lands in the same variant on
 * every platform.
 */
fun toExperimentVariant(
    experiment: Experiment,
    userId: TraktId,
): ExperimentVariant {
    val isTest = fmix32(fnv1a("${experiment.value}:${userId.value}")) ushr 31 == 1
    return when {
        isTest -> ExperimentVariant.Test
        else -> ExperimentVariant.Control
    }
}
