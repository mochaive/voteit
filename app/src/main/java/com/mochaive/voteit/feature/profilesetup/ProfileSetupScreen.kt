package com.mochaive.voteit.feature.profilesetup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mochaive.voteit.R
import com.mochaive.voteit.core.designsystem.component.ErrorView
import com.mochaive.voteit.core.designsystem.component.InterestSelector
import com.mochaive.voteit.core.designsystem.component.LoadingView
import com.mochaive.voteit.core.designsystem.component.LocalShowSnackbar
import com.mochaive.voteit.core.designsystem.component.VoteitButton
import com.mochaive.voteit.core.designsystem.component.VoteitTonalButton
import com.mochaive.voteit.core.designsystem.component.VoteitTopBar
import com.mochaive.voteit.core.designsystem.component.VoteitTextField
import com.mochaive.voteit.core.designsystem.theme.Spacing
import com.mochaive.voteit.core.designsystem.theme.VoteitTheme
import com.mochaive.voteit.core.model.Gender
import java.text.Collator
import java.util.Locale

@Composable
fun ProfileSetupScreen(
    onSaved: () -> Unit,
    viewModel: ProfileSetupViewModel = viewModel(factory = ProfileSetupViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val showSnackbar = LocalShowSnackbar.current
    val saveFailed = stringResource(R.string.profilesetup_save_failed)
    if (state.isSaved) {
        LaunchedEffect(Unit) { onSaved() }
    }
    when {
        state.isLoading -> LoadingView()
        state.isError -> ErrorView(onRetry = viewModel::load)
        else -> ProfileSetupContent(
            state = state,
            onNicknameChange = viewModel::onNicknameChange,
            onInterestsChange = viewModel::onInterestsChange,
            onBirthYearChange = viewModel::onBirthYearChange,
            onGenderChange = viewModel::onGenderChange,
            onCountryChange = viewModel::onCountryChange,
            onStart = { viewModel.start(onError = { showSnackbar(saveFailed) }) },
        )
    }
}

@Composable
private fun ProfileSetupContent(
    state: ProfileSetupUiState,
    onNicknameChange: (String) -> Unit,
    onInterestsChange: (List<String>) -> Unit,
    onBirthYearChange: (String) -> Unit,
    onGenderChange: (Gender) -> Unit,
    onCountryChange: (String) -> Unit,
    onStart: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(Spacing.large),
    ) {
        VoteitTopBar(title = stringResource(R.string.profilesetup_title))
        VoteitTextField(
            value = state.nickname,
            onValueChange = onNicknameChange,
            label = stringResource(R.string.profilesetup_nickname),
            modifier = Modifier.padding(horizontal = Spacing.medium),
            enabled = !state.isSaving,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        )
        Column(
            modifier = Modifier.padding(horizontal = Spacing.medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.small),
        ) {
            Text(stringResource(R.string.profilesetup_interests), style = MaterialTheme.typography.titleSmall)
            InterestSelector(
                selected = state.interests,
                onSelectedChange = onInterestsChange,
            )
        }
        VoteitTextField(
            value = state.birthYear,
            onValueChange = onBirthYearChange,
            label = stringResource(R.string.profilesetup_birth_year),
            modifier = Modifier.padding(horizontal = Spacing.medium),
            errorText = if (state.birthYear.isNotEmpty() && state.validBirthYear == null) {
                stringResource(R.string.profilesetup_birth_year_error)
            } else {
                null
            },
            enabled = !state.isSaving,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        )
        Column(Modifier.padding(horizontal = Spacing.medium)) {
            Text(stringResource(R.string.profilesetup_gender), style = MaterialTheme.typography.titleSmall)
            FlowRow(
                modifier = Modifier.selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.small),
            ) {
                Gender.entries.forEach { gender ->
                    val label = when (gender) {
                        Gender.MALE -> R.string.profilesetup_gender_male
                        Gender.FEMALE -> R.string.profilesetup_gender_female
                        Gender.UNDISCLOSED -> R.string.profilesetup_gender_undisclosed
                    }
                    FilterChip(
                        selected = state.gender == gender,
                        onClick = { onGenderChange(gender) },
                        label = { Text(stringResource(label)) },
                        enabled = !state.isSaving,
                        shape = MaterialTheme.shapes.small,
                        // InterestChip과 같은 채움 스타일 (PRD 2.1: 칩은 테두리 없음)
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            labelColor = MaterialTheme.colorScheme.onSurface,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        border = null,
                    )
                }
            }
        }
        CountrySelector(
            country = state.country,
            onCountryChange = onCountryChange,
            enabled = !state.isSaving,
            modifier = Modifier.padding(horizontal = Spacing.medium),
        )
        VoteitButton(
            text = stringResource(R.string.profilesetup_start),
            onClick = onStart,
            modifier = Modifier.padding(horizontal = Spacing.medium),
            enabled = state.canStart,
            loading = state.isSaving,
        )
    }
}

private fun countryName(code: String): String =
    Locale.Builder().setRegion(code).build().getDisplayCountry(Locale.KOREAN)

private val countries by lazy {
    val collator = Collator.getInstance(Locale.KOREAN)
    Locale.getISOCountries()
        .map { it to countryName(it) }
        .sortedWith(compareBy(collator) { it.second })
}

@Composable
private fun CountrySelector(
    country: String,
    onCountryChange: (String) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val label = stringResource(R.string.profilesetup_country)
    val selectedName = remember(country) { countryName(country) }
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        VoteitTonalButton(text = selectedName, onClick = { expanded = true }, enabled = enabled)
    }
    if (expanded) {
        AlertDialog(
            onDismissRequest = { expanded = false },
            title = { Text(label) },
            text = {
                LazyColumn(Modifier.selectableGroup()) {
                    items(countries, key = { it.first }) { (code, name) ->
                        val selected = country == code
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .selectable(
                                    selected = selected,
                                    role = Role.RadioButton,
                                    onClick = {
                                        onCountryChange(code)
                                        expanded = false
                                    },
                                )
                                .minimumInteractiveComponentSize()
                                .padding(Spacing.small),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.small),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = selected, onClick = null)
                            Text(name)
                        }
                    }
                }
            },
            confirmButton = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ProfileSetupPreview() {
    VoteitTheme {
        ProfileSetupContent(
            state = ProfileSetupUiState(nickname = "새내기", interests = listOf("음식", "게임")),
            onNicknameChange = {},
            onInterestsChange = {},
            onBirthYearChange = {},
            onGenderChange = {},
            onCountryChange = {},
            onStart = {},
        )
    }
}
