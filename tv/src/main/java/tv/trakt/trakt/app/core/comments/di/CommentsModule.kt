package tv.trakt.trakt.app.core.comments.di

import androidx.lifecycle.SavedStateHandle
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import tv.trakt.trakt.app.core.details.comments.CommentDetailsViewModel
import tv.trakt.trakt.common.core.comments.usecases.GetCommentRepliesUseCase

internal val commentsModule = module {
    factoryOf(::GetCommentRepliesUseCase)

    viewModel { (_: SavedStateHandle) ->
        CommentDetailsViewModel(
            getCommentRepliesUseCase = get(),
        )
    }
}
