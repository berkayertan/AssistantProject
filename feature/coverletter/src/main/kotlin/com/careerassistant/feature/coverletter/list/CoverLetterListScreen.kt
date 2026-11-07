package com.careerassistant.feature.coverletter.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.careerassistant.core.designsystem.component.CareerCard
import com.careerassistant.core.designsystem.component.CareerTopAppBar
import com.careerassistant.core.designsystem.component.IconBadge
import com.careerassistant.core.designsystem.component.LoadingState
import com.careerassistant.core.designsystem.component.Pill
import com.careerassistant.core.designsystem.component.PrimaryButton
import com.careerassistant.core.designsystem.component.SectionHeader
import com.careerassistant.core.designsystem.icon.CareerIcons
import com.careerassistant.core.designsystem.theme.CareerTheme
import com.careerassistant.core.designsystem.theme.Spacing
import com.careerassistant.core.designsystem.util.formatMediumDate
import com.careerassistant.core.domain.model.CoverLetter
import com.careerassistant.core.domain.usecase.ObserveCoverLettersUseCase
import com.careerassistant.feature.coverletter.R
import com.careerassistant.feature.coverletter.labelRes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.ZoneId
import javax.inject.Inject

@HiltViewModel
class CoverLetterListViewModel @Inject constructor(observeLetters: ObserveCoverLettersUseCase) : ViewModel() {
    /** Null while loading. */
    val letters: StateFlow<List<CoverLetter>?> = observeLetters()
        .map<List<CoverLetter>, List<CoverLetter>?> { it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable
fun CoverLetterListScreen(
    onNavigateBack: () -> Unit,
    onNewLetter: () -> Unit,
    onOpenLetter: (Long) -> Unit,
    viewModel: CoverLetterListViewModel = hiltViewModel(),
) {
    val letters by viewModel.letters.collectAsStateWithLifecycle()
    Scaffold(
        modifier = Modifier.testTag(CoverLetterListTestTags.SCREEN),
        topBar = { CareerTopAppBar(title = stringResource(R.string.feature_coverletter_title), onNavigateBack = onNavigateBack) },
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            val list = letters
            if (list == null) {
                LoadingState()
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(Spacing.screenHorizontal, Spacing.sm, Spacing.screenHorizontal, Spacing.xxxl),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    item(key = "new") { NewLetterCard(onNewLetter) }
                    item(key = "header") {
                        SectionHeader(
                            title = stringResource(R.string.feature_coverletter_saved, list.size),
                            modifier = Modifier.padding(top = Spacing.md),
                        )
                    }
                    if (list.isEmpty()) {
                        item(key = "empty") {
                            Text(
                                stringResource(R.string.feature_coverletter_none_saved),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    items(list, key = { it.id }) { letter ->
                        LetterCard(letter, onClick = { onOpenLetter(letter.id) }, modifier = Modifier.animateItem())
                    }
                }
            }
        }
    }
}

@Composable
private fun NewLetterCard(onNewLetter: () -> Unit) {
    CareerCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon = CareerIcons.CoverLetter, tint = CareerTheme.extendedColors.info)
            Spacer(Modifier.width(Spacing.md))
            Text(stringResource(R.string.feature_coverletter_new_title), style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(Spacing.md))
        Text(
            stringResource(R.string.feature_coverletter_new_message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Spacing.lg))
        PrimaryButton(
            text = stringResource(R.string.feature_coverletter_new),
            onClick = onNewLetter,
            leadingIcon = CareerIcons.Add,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(CoverLetterListTestTags.NEW),
        )
    }
}

@Composable
private fun LetterCard(letter: CoverLetter, onClick: () -> Unit, modifier: Modifier = Modifier) {
    CareerCard(modifier = modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.feature_coverletter_position_at, letter.positionTitle, letter.companyName),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    stringResource(
                        R.string.feature_coverletter_updated,
                        formatMediumDate(letter.updatedAt.atZone(ZoneId.systemDefault()).toLocalDate()),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Pill(text = stringResource(letter.tone.labelRes), color = CareerTheme.extendedColors.info)
        }
        Spacer(Modifier.height(Spacing.sm))
        Text(
            letter.content.lineSequence().filter { it.isNotBlank() }.drop(1).joinToString(" "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

object CoverLetterListTestTags {
    const val SCREEN = "coverletter-list:screen"
    const val NEW = "coverletter-list:new"
}
