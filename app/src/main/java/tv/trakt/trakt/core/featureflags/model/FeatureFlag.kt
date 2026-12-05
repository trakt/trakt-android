package tv.trakt.trakt.core.featureflags.model

import androidx.annotation.StringRes
import tv.trakt.trakt.common.firebase.FirebaseConfig.RemoteKey.PREVIEW_FEATURE_PREFIX
import tv.trakt.trakt.resources.R

internal enum class FeatureFlag(
    val id: String,
    @param:StringRes val title: Int,
    @param:StringRes val description: Int,
) {
    CharacterPortraits(
        id = "character-portraits",
        title = R.string.preview_feature_title_character_portraits,
        description = R.string.preview_feature_description_character_portraits,
    ),
    LivingPoster(
        id = "living-poster",
        title = R.string.preview_feature_title_living_poster,
        description = R.string.preview_feature_description_living_poster,
    ),
    VipVeteran(
        id = "vip-veteran",
        title = R.string.preview_feature_title_vip_veteran,
        description = R.string.preview_feature_description_vip_veteran,
    ),
    MovieLore(
        id = "movie-lore",
        title = R.string.preview_feature_title_movie_lore,
        description = R.string.preview_feature_description_movie_lore,
    ),
    SeasonRecap(
        id = "season-recap",
        title = R.string.preview_feature_title_season_recap,
        description = R.string.preview_feature_description_season_recap,
    ),
    Awards(
        id = "awards",
        title = R.string.preview_feature_title_awards,
        description = R.string.preview_feature_description_awards,
    ),
    PersonalizedRelated(
        id = "personalized-related",
        title = R.string.preview_feature_title_personalized_related,
        description = R.string.preview_feature_description_personalized_related,
    ),
    AnticipatedRecommendations(
        id = "anticipated-recommendations",
        title = R.string.preview_feature_title_anticipated_recommendations,
        description = R.string.preview_feature_description_anticipated_recommendations,
    ),
    ;

    val remoteKey: String
        get() = PREVIEW_FEATURE_PREFIX + id.replace('-', '_')
}
