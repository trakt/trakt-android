package tv.trakt.trakt.core.main.ui.playstore

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.google.android.play.core.review.ReviewManagerFactory
import com.google.android.play.core.review.testing.FakeReviewManager
import timber.log.Timber
import tv.trakt.trakt.app.BuildConfig

@Composable
internal fun LaunchedAppReview(
    review: Boolean?,
    onDismiss: () -> Unit,
) {
    val localActivity = LocalActivity.current

    LaunchedEffect(review) {
        if (review == true) {
            onDismiss()
            localActivity?.let { activity ->
                val manager = when {
                    BuildConfig.DEBUG -> FakeReviewManager(activity)
                    else -> ReviewManagerFactory.create(activity)
                }

                manager
                    .requestReviewFlow()
                    .addOnCompleteListener { request ->
                        if (request.isSuccessful) {
                            val reviewInfo = request.result
                            manager.launchReviewFlow(activity, reviewInfo)
                            Timber.d("Review flow launched")
                        } else {
                            Timber.e("Review flow error: %s", request.exception)
                        }
                    }

                Timber.d("Launching in-app review")
            }
        }
    }
}
