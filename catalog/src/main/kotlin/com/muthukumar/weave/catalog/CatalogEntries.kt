package com.muthukumar.weave.catalog

import androidx.compose.runtime.Composable
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.catalog.demos.WeaveAccordionDemo
import com.muthukumar.weave.catalog.demos.WeaveAmountTextDemo
import com.muthukumar.weave.catalog.demos.WeaveAvatarDemo
import com.muthukumar.weave.catalog.demos.WeaveAvatarStackDemo
import com.muthukumar.weave.catalog.demos.WeaveBadgeDemo
import com.muthukumar.weave.catalog.demos.WeaveBadgedBoxDemo
import com.muthukumar.weave.catalog.demos.WeaveBannerDemo
import com.muthukumar.weave.catalog.demos.WeaveBarChartDemo
import com.muthukumar.weave.catalog.demos.WeaveButtonDemo
import com.muthukumar.weave.catalog.demos.WeaveCalendarMonthDemo
import com.muthukumar.weave.catalog.demos.WeaveCanvasDemo
import com.muthukumar.weave.catalog.demos.WeaveCardDemo
import com.muthukumar.weave.catalog.demos.WeaveCarouselDemo
import com.muthukumar.weave.catalog.demos.WeaveCheckboxDemo
import com.muthukumar.weave.catalog.demos.WeaveChipDemo
import com.muthukumar.weave.catalog.demos.WeaveChipRowDemo
import com.muthukumar.weave.catalog.demos.WeaveCodeBlockDemo
import com.muthukumar.weave.catalog.demos.WeaveCodeFieldDemo
import com.muthukumar.weave.catalog.demos.WeaveComposerDemo
import com.muthukumar.weave.catalog.demos.WeaveConnectionRowDemo
import com.muthukumar.weave.catalog.demos.WeaveCopyButtonDemo
import com.muthukumar.weave.catalog.demos.WeaveDatePickerDemo
import com.muthukumar.weave.catalog.demos.WeaveDayPickerDemo
import com.muthukumar.weave.catalog.demos.WeaveDetailGroupDemo
import com.muthukumar.weave.catalog.demos.WeaveDetailRowDemo
import com.muthukumar.weave.catalog.demos.WeaveDialogDemo
import com.muthukumar.weave.catalog.demos.WeaveDisclosureRowDemo
import com.muthukumar.weave.catalog.demos.WeaveDividerDemo
import com.muthukumar.weave.catalog.demos.WeaveDrawerDemo
import com.muthukumar.weave.catalog.demos.WeaveDropdownFieldDemo
import com.muthukumar.weave.catalog.demos.WeaveEmptyStateDemo
import com.muthukumar.weave.catalog.demos.WeaveErrorStateDemo
import com.muthukumar.weave.catalog.demos.WeaveFabDemo
import com.muthukumar.weave.catalog.demos.WeaveFootnoteDemo
import com.muthukumar.weave.catalog.demos.WeaveFullScreenSheetDemo
import com.muthukumar.weave.catalog.demos.WeaveGroupDemo
import com.muthukumar.weave.catalog.demos.WeaveHeatmapDemo
import com.muthukumar.weave.catalog.demos.WeaveHeroHeaderDemo
import com.muthukumar.weave.catalog.demos.WeaveIconButtonDemo
import com.muthukumar.weave.catalog.demos.WeaveIconButtonPairDemo
import com.muthukumar.weave.catalog.demos.WeaveIconToggleButtonDemo
import com.muthukumar.weave.catalog.demos.WeaveIconDemo
import com.muthukumar.weave.catalog.demos.WeaveIconTileDemo
import com.muthukumar.weave.catalog.demos.WeaveImageDemo
import com.muthukumar.weave.catalog.demos.WeaveInlineCodeDemo
import com.muthukumar.weave.catalog.demos.WeaveInlineTextFieldDemo
import com.muthukumar.weave.catalog.demos.WeaveKeypadDemo
import com.muthukumar.weave.catalog.demos.WeaveLineChartDemo
import com.muthukumar.weave.catalog.demos.WeaveLinkDemo
import com.muthukumar.weave.catalog.demos.WeaveListRowDemo
import com.muthukumar.weave.catalog.demos.WeaveLoadStateDemo
import com.muthukumar.weave.catalog.demos.WeaveMarkdownDemo
import com.muthukumar.weave.catalog.demos.WeaveContextMenuDemo
import com.muthukumar.weave.catalog.demos.WeaveMenuDemo
import com.muthukumar.weave.catalog.demos.WeaveMenuItemDemo
import com.muthukumar.weave.catalog.demos.WeaveMenuDividerDemo
import com.muthukumar.weave.catalog.demos.WeaveMenuSectionDemo
import com.muthukumar.weave.catalog.demos.WeaveSubmenuItemDemo
import com.muthukumar.weave.catalog.demos.WeaveSuccessStateDemo
import com.muthukumar.weave.catalog.demos.WeaveMetaChipDemo
import com.muthukumar.weave.catalog.demos.WeaveNavBarDemo
import com.muthukumar.weave.catalog.demos.WeaveNavRailDemo
import com.muthukumar.weave.catalog.demos.WeaveNotificationRowDemo
import com.muthukumar.weave.catalog.demos.WeaveOnboardingPageDemo
import com.muthukumar.weave.catalog.demos.WeaveOptionSheetDemo
import com.muthukumar.weave.catalog.demos.WeavePageDotsDemo
import com.muthukumar.weave.catalog.demos.WeavePinDotsDemo
import com.muthukumar.weave.catalog.demos.WeaveProgressBarDemo
import com.muthukumar.weave.catalog.demos.WeaveProgressRingDemo
import com.muthukumar.weave.catalog.demos.WeavePullToRefreshDemo
import com.muthukumar.weave.catalog.demos.WeaveRadioDemo
import com.muthukumar.weave.catalog.demos.WeaveRadioListDemo
import com.muthukumar.weave.catalog.demos.WeaveReorderableListDemo
import com.muthukumar.weave.catalog.demos.WeaveRollingNumberDemo
import com.muthukumar.weave.catalog.demos.WeaveScaffoldDemo
import com.muthukumar.weave.catalog.demos.WeaveScreensDemo
import com.muthukumar.weave.catalog.demos.WeaveSearchBarDemo
import com.muthukumar.weave.catalog.demos.WeaveSearchEntryDemo
import com.muthukumar.weave.catalog.demos.WeaveSearchFieldDemo
import com.muthukumar.weave.catalog.demos.WeaveSearchScopesDemo
import com.muthukumar.weave.catalog.demos.WeaveSearchSuggestionsDemo
import com.muthukumar.weave.catalog.demos.WeaveSavedViewsDemo
import com.muthukumar.weave.catalog.demos.WeaveSectionHeaderDemo
import com.muthukumar.weave.catalog.demos.WeaveSegmentedDemo
import com.muthukumar.weave.catalog.demos.WeaveSheetDemo
import com.muthukumar.weave.catalog.demos.WeaveSheetPagesDemo
import com.muthukumar.weave.catalog.demos.WeaveSkeletonDemo
import com.muthukumar.weave.catalog.demos.WeaveSliderDemo
import com.muthukumar.weave.catalog.demos.WeaveSnackbarDemo
import com.muthukumar.weave.catalog.demos.WeaveSnackbarHostDemo
import com.muthukumar.weave.catalog.demos.WeaveSparklineDemo
import com.muthukumar.weave.catalog.demos.WeaveSpinnerDemo
import com.muthukumar.weave.catalog.demos.WeaveStackedBarDemo
import com.muthukumar.weave.catalog.demos.WeaveStatRowDemo
import com.muthukumar.weave.catalog.demos.WeaveStatusDotDemo
import com.muthukumar.weave.catalog.demos.WeaveStepperDemo
import com.muthukumar.weave.catalog.demos.WeaveSwatchPickerDemo
import com.muthukumar.weave.catalog.demos.WeaveSwipeActionsDemo
import com.muthukumar.weave.catalog.demos.WeaveSwitchDemo
import com.muthukumar.weave.catalog.demos.WeaveSyncIndicatorDemo
import com.muthukumar.weave.catalog.demos.WeaveTabPagerDemo
import com.muthukumar.weave.catalog.demos.WeaveTabScreensDemo
import com.muthukumar.weave.catalog.demos.WeaveTabsDemo
import com.muthukumar.weave.catalog.demos.WeaveTextDemo
import com.muthukumar.weave.catalog.demos.WeavePasswordFieldDemo
import com.muthukumar.weave.catalog.demos.WeaveTextFieldDemo
import com.muthukumar.weave.catalog.demos.WeaveToggleButtonDemo
import com.muthukumar.weave.catalog.demos.WeaveThemeRevealDemo
import com.muthukumar.weave.catalog.demos.WeaveThinkingDemo
import com.muthukumar.weave.catalog.demos.WeaveThumbnailCardDemo
import com.muthukumar.weave.catalog.demos.WeaveTimePickerDemo
import com.muthukumar.weave.catalog.demos.WeaveTooltipDemo
import com.muthukumar.weave.catalog.demos.WeaveTopBarDemo
import com.muthukumar.weave.catalog.demos.WeaveTrendDemo
import com.muthukumar.weave.catalog.demos.WeaveVisibleDemo
import com.muthukumar.weave.catalog.demos.WeaveDateHeaderDemo
import com.muthukumar.weave.catalog.demos.WeaveHighlightedTextDemo
import com.muthukumar.weave.catalog.demos.WeaveLazyGroupDemo
import com.muthukumar.weave.catalog.demos.WeaveLinkifiedTextDemo
import com.muthukumar.weave.catalog.demos.WeaveFilterSummaryDemo
import com.muthukumar.weave.catalog.demos.WeaveSortControlDemo
import com.muthukumar.weave.catalog.demos.WeaveBottomActionBarDemo
import com.muthukumar.weave.catalog.demos.WeaveSelectionBarDemo
import com.muthukumar.weave.catalog.demos.WeaveFormDemo
import com.muthukumar.weave.catalog.demos.WeaveErrorSummaryDemo
import com.muthukumar.weave.catalog.demos.WeavePasswordStrengthDemo
import com.muthukumar.weave.catalog.demos.WeaveCountdownTextDemo
// weave:catalog-imports (newComponent adds imports above this line)

/** One component in the catalog app. */
internal class CatalogEntry(val name: String, val category: WeaveCategory, val content: @Composable () -> Unit)

/** Every Weave component. `./gradlew newComponent` adds entries; the component browser is built on this list. */
internal val catalogEntries: List<CatalogEntry> = listOf(
    CatalogEntry("WeaveText", WeaveCategory.Text) { WeaveTextDemo() },
    CatalogEntry("WeaveRollingNumber", WeaveCategory.Text) { WeaveRollingNumberDemo() },
    CatalogEntry("WeaveIcon", WeaveCategory.Display) { WeaveIconDemo() },
    CatalogEntry("WeaveDivider", WeaveCategory.Layout) { WeaveDividerDemo() },
    CatalogEntry("WeaveImage", WeaveCategory.Display) { WeaveImageDemo() },
    CatalogEntry("WeaveVisible", WeaveCategory.Layout) { WeaveVisibleDemo() },
    CatalogEntry("WeaveButton", WeaveCategory.Actions) { WeaveButtonDemo() },
    CatalogEntry("WeaveToggleButton", WeaveCategory.Actions) { WeaveToggleButtonDemo() },
    CatalogEntry("WeaveIconButton", WeaveCategory.Actions) { WeaveIconButtonDemo() },
    CatalogEntry("WeaveIconButtonPair", WeaveCategory.Actions) { WeaveIconButtonPairDemo() },
    CatalogEntry("WeaveIconToggleButton", WeaveCategory.Actions) { WeaveIconToggleButtonDemo() },
    CatalogEntry("WeaveFab", WeaveCategory.Actions) { WeaveFabDemo() },
    CatalogEntry("WeaveCopyButton", WeaveCategory.Actions) { WeaveCopyButtonDemo() },
    CatalogEntry("WeaveProgressBar", WeaveCategory.Feedback) { WeaveProgressBarDemo() },
    CatalogEntry("WeaveProgressRing", WeaveCategory.Feedback) { WeaveProgressRingDemo() },
    CatalogEntry("WeaveSpinner", WeaveCategory.Feedback) { WeaveSpinnerDemo() },
    CatalogEntry("WeaveSkeleton", WeaveCategory.Feedback) { WeaveSkeletonDemo() },
    CatalogEntry("WeaveSkeletonGroup", WeaveCategory.Feedback) { WeaveSkeletonDemo() },
    CatalogEntry("WeaveSkeletonRow", WeaveCategory.Feedback) { WeaveSkeletonDemo() },
    CatalogEntry("WeaveSkeletonSectionHeader", WeaveCategory.Feedback) { WeaveSkeletonDemo() },
    CatalogEntry("WeaveSkeletonText", WeaveCategory.Feedback) { WeaveSkeletonDemo() },
    CatalogEntry("WeaveSkeletonHeader", WeaveCategory.Feedback) { WeaveSkeletonDemo() },
    CatalogEntry("WeaveThinking", WeaveCategory.Feedback) { WeaveThinkingDemo() },
    CatalogEntry("WeaveEmptyState", WeaveCategory.Feedback) { WeaveEmptyStateDemo() },
    CatalogEntry("WeaveErrorState", WeaveCategory.Feedback) { WeaveErrorStateDemo() },
    CatalogEntry("WeaveLoadState", WeaveCategory.Feedback) { WeaveLoadStateDemo() },
    CatalogEntry("WeaveSuccessState", WeaveCategory.Feedback) { WeaveSuccessStateDemo() },
    CatalogEntry("WeaveBanner", WeaveCategory.Feedback) { WeaveBannerDemo() },
    CatalogEntry("WeaveSnackbar", WeaveCategory.Feedback) { WeaveSnackbarDemo() },
    CatalogEntry("WeaveSnackbarHost", WeaveCategory.Feedback) { WeaveSnackbarHostDemo() },
    CatalogEntry("WeaveTooltip", WeaveCategory.Feedback) { WeaveTooltipDemo() },
    CatalogEntry("WeaveSyncIndicator", WeaveCategory.Feedback) { WeaveSyncIndicatorDemo() },
    CatalogEntry("WeaveListRow", WeaveCategory.Layout) { WeaveListRowDemo() },
    CatalogEntry("WeaveGroup", WeaveCategory.Layout) { WeaveGroupDemo() },
    CatalogEntry("WeaveLazyGroup", WeaveCategory.Layout) { WeaveLazyGroupDemo() },
    CatalogEntry("WeaveDetailGroup", WeaveCategory.Layout) { WeaveDetailGroupDemo() },
    CatalogEntry("WeaveDetailRow", WeaveCategory.Layout) { WeaveDetailRowDemo() },
    CatalogEntry("WeaveSectionHeader", WeaveCategory.Layout) { WeaveSectionHeaderDemo() },
    CatalogEntry("WeaveFootnote", WeaveCategory.Layout) { WeaveFootnoteDemo() },
    CatalogEntry("WeaveCard", WeaveCategory.Layout) { WeaveCardDemo() },
    CatalogEntry("WeaveHeroHeader", WeaveCategory.Layout) { WeaveHeroHeaderDemo() },
    CatalogEntry("WeaveThumbnailCard", WeaveCategory.Layout) { WeaveThumbnailCardDemo() },
    CatalogEntry("WeaveAccordion", WeaveCategory.Layout) { WeaveAccordionDemo() },
    CatalogEntry("WeaveDisclosureRow", WeaveCategory.Layout) { WeaveDisclosureRowDemo() },
    CatalogEntry("WeaveStatRow", WeaveCategory.Display) { WeaveStatRowDemo() },
    CatalogEntry("WeaveMetaChip", WeaveCategory.Display) { WeaveMetaChipDemo() },
    CatalogEntry("WeaveCanvas", WeaveCategory.Layout) { WeaveCanvasDemo() },
    CatalogEntry("WeaveSwipeActions", WeaveCategory.Layout) { WeaveSwipeActionsDemo() },
    CatalogEntry("WeaveReorderableList", WeaveCategory.Layout) { WeaveReorderableListDemo() },
    CatalogEntry("WeavePullToRefresh", WeaveCategory.Layout) { WeavePullToRefreshDemo() },
    CatalogEntry("WeaveBadge", WeaveCategory.Display) { WeaveBadgeDemo() },
    CatalogEntry("WeaveBadgedBox", WeaveCategory.Display) { WeaveBadgedBoxDemo() },
    CatalogEntry("WeaveAvatar", WeaveCategory.Display) { WeaveAvatarDemo() },
    CatalogEntry("WeaveAvatarStack", WeaveCategory.Display) { WeaveAvatarStackDemo() },
    CatalogEntry("WeaveIconTile", WeaveCategory.Display) { WeaveIconTileDemo() },
    CatalogEntry("WeaveInlineCode", WeaveCategory.Text) { WeaveInlineCodeDemo() },
    CatalogEntry("WeaveLink", WeaveCategory.Text) { WeaveLinkDemo() },
    CatalogEntry("WeaveCodeBlock", WeaveCategory.Text) { WeaveCodeBlockDemo() },
    CatalogEntry("WeaveMarkdown", WeaveCategory.Text) { WeaveMarkdownDemo() },
    CatalogEntry("WeaveCarousel", WeaveCategory.Display) { WeaveCarouselDemo() },
    CatalogEntry("WeavePageDots", WeaveCategory.Display) { WeavePageDotsDemo() },
    CatalogEntry("WeaveStatusDot", WeaveCategory.Display) { WeaveStatusDotDemo() },
    CatalogEntry("WeaveAmountText", WeaveCategory.Display) { WeaveAmountTextDemo() },
    CatalogEntry("WeaveTrend", WeaveCategory.Display) { WeaveTrendDemo() },
    CatalogEntry("WeaveTextField", WeaveCategory.Inputs) { WeaveTextFieldDemo() },
    CatalogEntry("WeavePasswordField", WeaveCategory.Inputs) { WeavePasswordFieldDemo() },
    CatalogEntry("WeaveInlineTextField", WeaveCategory.Inputs) { WeaveInlineTextFieldDemo() },
    CatalogEntry("WeaveSearchField", WeaveCategory.Inputs) { WeaveSearchFieldDemo() },
    CatalogEntry("WeaveSearchEntry", WeaveCategory.Inputs) { WeaveSearchEntryDemo() },
    CatalogEntry("WeaveSwitch", WeaveCategory.Inputs) { WeaveSwitchDemo() },
    CatalogEntry("WeaveCheckbox", WeaveCategory.Inputs) { WeaveCheckboxDemo() },
    CatalogEntry("WeaveRadioList", WeaveCategory.Inputs) { WeaveRadioListDemo() },
    CatalogEntry("WeaveRadio", WeaveCategory.Inputs) { WeaveRadioDemo() },
    CatalogEntry("WeaveChip", WeaveCategory.Inputs) { WeaveChipDemo() },
    CatalogEntry("WeaveChipRow", WeaveCategory.Inputs) { WeaveChipRowDemo() },
    CatalogEntry("WeaveSegmented", WeaveCategory.Inputs) { WeaveSegmentedDemo() },
    CatalogEntry("WeaveSlider", WeaveCategory.Inputs) { WeaveSliderDemo() },
    CatalogEntry("WeaveStepper", WeaveCategory.Inputs) { WeaveStepperDemo() },
    CatalogEntry("WeaveDropdownField", WeaveCategory.Inputs) { WeaveDropdownFieldDemo() },
    CatalogEntry("WeaveDayPicker", WeaveCategory.Inputs) { WeaveDayPickerDemo() },
    CatalogEntry("WeaveSwatchPicker", WeaveCategory.Inputs) { WeaveSwatchPickerDemo() },
    CatalogEntry("WeaveDatePicker", WeaveCategory.Inputs) { WeaveDatePickerDemo() },
    CatalogEntry("WeaveTimePicker", WeaveCategory.Inputs) { WeaveTimePickerDemo() },
    CatalogEntry("WeaveComposer", WeaveCategory.Inputs) { WeaveComposerDemo() },
    CatalogEntry("WeaveCodeField", WeaveCategory.Inputs) { WeaveCodeFieldDemo() },
    CatalogEntry("WeaveKeypad", WeaveCategory.Inputs) { WeaveKeypadDemo() },
    CatalogEntry("WeavePinDots", WeaveCategory.Inputs) { WeavePinDotsDemo() },
    CatalogEntry("WeaveSheet", WeaveCategory.Overlays) { WeaveSheetDemo() },
    CatalogEntry("WeaveSheetPages", WeaveCategory.Overlays) { WeaveSheetPagesDemo() },
    CatalogEntry("WeaveFullScreenSheet", WeaveCategory.Overlays) { WeaveFullScreenSheetDemo() },
    CatalogEntry("WeaveOptionSheet", WeaveCategory.Overlays) { WeaveOptionSheetDemo() },
    CatalogEntry("WeaveDialog", WeaveCategory.Overlays) { WeaveDialogDemo() },
    CatalogEntry("WeaveMenu", WeaveCategory.Overlays) { WeaveMenuDemo() },
    CatalogEntry("WeaveMenuItem", WeaveCategory.Overlays) { WeaveMenuItemDemo() },
    CatalogEntry("WeaveMenuSection", WeaveCategory.Overlays) { WeaveMenuSectionDemo() },
    CatalogEntry("WeaveMenuDivider", WeaveCategory.Overlays) { WeaveMenuDividerDemo() },
    CatalogEntry("WeaveSubmenuItem", WeaveCategory.Overlays) { WeaveSubmenuItemDemo() },
    CatalogEntry("WeaveContextMenu", WeaveCategory.Overlays) { WeaveContextMenuDemo() },
    CatalogEntry("WeaveTopBar", WeaveCategory.Navigation) { WeaveTopBarDemo() },
    CatalogEntry("WeaveNavBar", WeaveCategory.Navigation) { WeaveNavBarDemo() },
    CatalogEntry("WeaveNavRail", WeaveCategory.Navigation) { WeaveNavRailDemo() },
    CatalogEntry("WeaveTabs", WeaveCategory.Navigation) { WeaveTabsDemo() },
    CatalogEntry("WeaveTabPager", WeaveCategory.Navigation) { WeaveTabPagerDemo() },
    CatalogEntry("WeaveTabScreens", WeaveCategory.Navigation) { WeaveTabScreensDemo() },
    CatalogEntry("WeaveDrawer", WeaveCategory.Navigation) { WeaveDrawerDemo() },
    CatalogEntry("WeaveScaffold", WeaveCategory.Navigation) { WeaveScaffoldDemo() },
    CatalogEntry("WeaveScreens", WeaveCategory.Navigation) { WeaveScreensDemo() },
    CatalogEntry("WeaveLineChart", WeaveCategory.Display) { WeaveLineChartDemo() },
    CatalogEntry("WeaveBarChart", WeaveCategory.Display) { WeaveBarChartDemo() },
    CatalogEntry("WeaveStackedBar", WeaveCategory.Display) { WeaveStackedBarDemo() },
    CatalogEntry("WeaveSparkline", WeaveCategory.Display) { WeaveSparklineDemo() },
    CatalogEntry("WeaveHeatmap", WeaveCategory.Display) { WeaveHeatmapDemo() },
    CatalogEntry("WeaveCalendarMonth", WeaveCategory.Display) { WeaveCalendarMonthDemo() },
    CatalogEntry("WeaveOnboardingPage", WeaveCategory.Layout) { WeaveOnboardingPageDemo() },
    CatalogEntry("WeaveThemeReveal", WeaveCategory.Layout) { WeaveThemeRevealDemo() },
    CatalogEntry("WeaveDateHeader", WeaveCategory.Layout) { WeaveDateHeaderDemo() },
    CatalogEntry("WeaveHighlightedText", WeaveCategory.Text) { WeaveHighlightedTextDemo() },
    CatalogEntry("WeaveLinkifiedText", WeaveCategory.Text) { WeaveLinkifiedTextDemo() },
    CatalogEntry("WeaveFilterSummary", WeaveCategory.Inputs) { WeaveFilterSummaryDemo() },
    CatalogEntry("WeaveSortControl", WeaveCategory.Inputs) { WeaveSortControlDemo() },
    CatalogEntry("WeaveConnectionRow", WeaveCategory.Content) { WeaveConnectionRowDemo() },
    CatalogEntry("WeaveNotificationRow", WeaveCategory.Content) { WeaveNotificationRowDemo() },
    CatalogEntry("WeaveBottomActionBar", WeaveCategory.Navigation) { WeaveBottomActionBarDemo() },
    CatalogEntry("WeaveSelectionBar", WeaveCategory.Navigation) { WeaveSelectionBarDemo() },
    CatalogEntry("WeaveForm", WeaveCategory.Inputs) { WeaveFormDemo() },
    CatalogEntry("WeaveErrorSummary", WeaveCategory.Feedback) { WeaveErrorSummaryDemo() },
    CatalogEntry("WeaveSearchSuggestions", WeaveCategory.Inputs) { WeaveSearchSuggestionsDemo() },
    CatalogEntry("WeaveSearchScopes", WeaveCategory.Inputs) { WeaveSearchScopesDemo() },
    CatalogEntry("WeaveSavedViews", WeaveCategory.Inputs) { WeaveSavedViewsDemo() },
    CatalogEntry("WeavePasswordStrength", WeaveCategory.Feedback) { WeavePasswordStrengthDemo() },
    CatalogEntry("WeaveCountdownText", WeaveCategory.Feedback) { WeaveCountdownTextDemo() },
    CatalogEntry("WeaveSearchBar", WeaveCategory.Navigation) { WeaveSearchBarDemo() },
    // weave:catalog-entries (newComponent adds entries above this line)
)
