package com.ljyh.mei.ui.screen.comment

import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import io.github.neoruaa.glasmio.glass.render.backdrops.layerBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberLayerBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberCanvasBackdrop
import com.kyant.shapes.Capsule
import com.kyant.capsule.ContinuousRoundedRectangle
import com.ljyh.mei.R
import com.ljyh.mei.data.network.Resource
import com.ljyh.mei.data.model.api.CommentResourceType
import com.ljyh.mei.source.api.TrackRef
import com.ljyh.mei.ui.component.sheet.MeiloXBottomSheet
import com.ljyh.mei.ui.component.sheet.rememberMeiloXSheetDismissal
import com.ljyh.mei.ui.navigation.MeiNavEntryViewModelStoreOwner
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.GlassSurfaceStyle
import io.github.neoruaa.glasmio.glass.rememberSharedGlassBackdrop
import io.github.neoruaa.glasmio.glass.trackBackdropPosition
import com.ljyh.mei.ui.component.MeiloXProgressIndicator
import com.ljyh.mei.ui.navigation.MeiloXPinnedPage
import io.github.neoruaa.glasmio.scaffold.glasmioAdaptiveContent
import io.github.neoruaa.glasmio.scaffold.glasmioHorizontalContentPadding
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.core.LocalGlassDimensions
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.icons.SfSymbol
import com.ljyh.mei.ui.local.LocalNavController
import com.ljyh.mei.ui.local.LocalPlayerAwareWindowInsets
import com.ljyh.mei.ui.screen.Screen
import com.ljyh.mei.ui.screen.comment.component.CommentItem
import com.ljyh.mei.ui.screen.comment.component.CommentSortAction
import com.ljyh.mei.ui.screen.comment.component.CommentSheetSortButton
import io.github.neoruaa.glasmio.ui.GlasmioSheetTopToolbar
import io.github.neoruaa.glasmio.ui.GlasmioSheetToolbarButton
import io.github.neoruaa.glasmio.ui.LocalGlasmioSheetContentPadding

internal val LocalOpenSongComments = staticCompositionLocalOf<(TrackRef) -> Unit> {
    error("No song comment sheet host provided")
}

@Composable
internal fun SongCommentSheet(
    track: TrackRef,
    visible: Boolean,
    onDismiss: () -> Unit,
    onSignIn: () -> Unit,
) {
    val activity = LocalActivity.current as ComponentActivity
    val owner = remember(activity, track) {
        MeiNavEntryViewModelStoreOwner(activity, "?providerId=${android.net.Uri.encode(track.providerId)}")
    }
    DisposableEffect(owner) { onDispose(owner::clear) }
    CommentScreen(
        target = CommentTarget(track.trackId, CommentResourceType.SONG),
        viewModel = hiltViewModel(viewModelStoreOwner = owner),
        sheetVisible = visible,
        onDismissSheet = onDismiss,
        onSheetSignIn = onSignIn,
    )
}

@Composable
internal fun CommentScreen(
    target: CommentTarget,
    viewModel: CommentViewModel = hiltViewModel(),
    sheetVisible: Boolean = true,
    onDismissSheet: (() -> Unit)? = null,
    onSheetSignIn: (() -> Unit)? = null,
) {
    val navController = LocalNavController.current
    val resources = LocalResources.current
    val density = LocalDensity.current
    val signedInUserId by viewModel.signedInUserId.collectAsState()
    val providerId by viewModel.providerId.collectAsState()
    val sortType by viewModel.sortType.collectAsState()
    val total by viewModel.total.collectAsState()
    val composer by viewModel.composer.collectAsState()
    val likes by viewModel.likes.collectAsState()
    val pendingLikes by viewModel.pendingLikes.collectAsState()
    val expandedCommentId by viewModel.expandedCommentId.collectAsState()
    val floorComments by viewModel.floorComments.collectAsState()
    val pagingItems = viewModel.pagingData.collectAsLazyPagingItems()
    val listState = key(target, sortType) { rememberLazyListState() }
    val focusRequester = remember { FocusRequester() }
    val snackbar = remember { SnackbarHostState() }
    val backdrop = rememberLayerBackdrop()
    val background = LocalGlassColors.current.groupedBackground
    // Match floating search: composite the untouched page canvas with the live foreground.
    // The input and send button stay outside their own optical source.
    val baseBackdrop = rememberCanvasBackdrop { drawRect(background) }
    val composerBackdrop = rememberSharedGlassBackdrop(baseBackdrop, backdrop)
    val defaultComposerHeight = LocalGlassDimensions.current.controlHeight
    var composerHeight by remember(defaultComposerHeight) { mutableStateOf(defaultComposerHeight) }
    val blurDistancePx = with(density) { 56.dp.toPx() }
    val topBarBlurProgress by remember(listState, blurDistancePx) {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset / blurDistancePx).coerceIn(0f, 1f)
        }
    }
    LaunchedEffect(target, sheetVisible) {
        if (sheetVisible) viewModel.openContext(target)
    }
    val signIn: () -> Unit = {
        val source = providerId
        if (source != null) onSheetSignIn?.invoke()
        if (source == com.ljyh.mei.source.api.ProviderIds.NETEASE) {
            Screen.NeteaseLogin.navigate(navController) { addQuery("providerId", android.net.Uri.encode(source)) }
        } else if (source != null) {
            Screen.SourceAccount.navigate(navController) { addPath(android.net.Uri.encode(source)) }
        }
    }

    val title = if (total > 0) stringResource(R.string.comment_title_count, total)
        else stringResource(R.string.comment_title)
    val scrollBlur = if (pagingItems.itemCount > 0) topBarBlurProgress else 0f
    val commentList: @Composable (PaddingValues) -> Unit = { paddingValues ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().layerBackdrop(backdrop).trackBackdropPosition(backdrop),
            contentPadding = PaddingValues(
                top = paddingValues.calculateTopPadding() + 8.dp,
                bottom = paddingValues.calculateBottomPadding(),
            ),
        ) {
            items(count = pagingItems.itemCount, key = { index -> pagingItems.peek(index)?.commentId ?: index }) { index ->
                val comment = pagingItems[index] ?: return@items
                val isExpanded = expandedCommentId == comment.commentId
                CommentItem(
                    comment = comment,
                    isExpanded = isExpanded,
                    floorComments = if (isExpanded) floorComments else Resource.Loading,
                    likes = likes,
                    pendingLikes = pendingLikes,
                    onToggleFloor = viewModel::toggleFloorComments,
                    onRetryFloor = viewModel::retryFloorComments,
                    onReply = { target -> if (signedInUserId == null) signIn() else viewModel.replyTo(target) },
                    onLike = { id, liked, count ->
                        if (signedInUserId == null) signIn() else viewModel.toggleLike(id, liked, count)
                    },
                )
            }
            if (pagingItems.loadState.refresh is LoadState.Loading || pagingItems.loadState.append is LoadState.Loading) {
                item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        MeiloXProgressIndicator(size = 24.dp)
                    }
                }
            }
            if (pagingItems.loadState.refresh is LoadState.Error || pagingItems.loadState.append is LoadState.Error) {
                item {
                    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(R.string.load_failed), color = MaterialTheme.colorScheme.error)
                        GlasmioButton(
                            onClick = pagingItems::retry,
                            modifier = Modifier.padding(top = 8.dp),
                            size = GlasmioButtonSize.Medium,
                        ) { Text(stringResource(R.string.comment_retry)) }
                    }
                }
            } else if (pagingItems.loadState.refresh is LoadState.NotLoading && pagingItems.itemCount == 0) {
                item {
                    Text(
                        stringResource(R.string.comment_empty),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                    )
                }
            }
        }
    }
    val commentComposer: @Composable (Modifier) -> Unit = { modifier ->
        val keyboard = LocalSoftwareKeyboardController.current
        val focusManager = LocalFocusManager.current
        LaunchedEffect(viewModel, resources) {
            viewModel.events.collect { event ->
                when (event) {
                    CommentEvent.Published -> {
                        focusManager.clearFocus()
                        keyboard?.hide()
                        snackbar.showSnackbar(resources.getString(R.string.comment_published))
                    }
                    is CommentEvent.LikeFailed -> snackbar.showSnackbar(resources.getString(R.string.comment_action_failed, event.message))
                }
            }
        }
        LaunchedEffect(composer.replyTarget, signedInUserId, sheetVisible) {
            if (sheetVisible && signedInUserId != null && composer.replyTarget != null) {
                focusRequester.requestFocus()
                keyboard?.show()
            }
        }
        Column(
            modifier.fillMaxWidth()
                .padding(glasmioHorizontalContentPadding(PaddingValues(horizontal = 20.dp)))
                .onSizeChanged { composerHeight = with(density) { it.height.toDp() } },
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                if (signedInUserId == null) {
                    GlassSurface(
                        modifier = Modifier.weight(1f),
                        shape = Capsule(),
                        style = GlassSurfaceStyle.Navigation,
                        backdrop = composerBackdrop,
                    ) {
                        Text(
                            stringResource(R.string.comment_login_hint),
                            style = IosTypography.body,
                            color = LocalGlassColors.current.secondaryContent,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                        )
                    }
                    GlasmioButton(
                        onClick = signIn,
                        emphasis = GlassEmphasis.Prominent,
                        style = GlassSurfaceStyle.Navigation,
                        backdrop = composerBackdrop,
                    ) {
                        Text(stringResource(R.string.comment_sign_in))
                    }
                } else {
                    GlassSurface(
                        modifier = Modifier.weight(1f),
                        shape = ContinuousRoundedRectangle(24.dp),
                        style = GlassSurfaceStyle.Navigation,
                        backdrop = composerBackdrop,
                    ) {
                        Column(Modifier.fillMaxWidth()) {
                            composer.replyTarget?.let { target ->
                                Row(
                                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        stringResource(R.string.comment_replying_to, target.nickname) + " · " + target.content,
                                        modifier = Modifier.weight(1f),
                                        style = IosTypography.caption,
                                        color = LocalGlassColors.current.accent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Box(
                                        Modifier.size(44.dp).clickable(enabled = !composer.isSending, role = Role.Button, onClick = viewModel::cancelReply),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        SfIcon(SfSymbol.Close, stringResource(R.string.comment_cancel_reply), size = 16.dp, tint = LocalGlassColors.current.secondaryContent)
                                    }
                                }
                            }
                            val placeholder = stringResource(R.string.comment_placeholder)
                            BasicTextField(
                                value = composer.draft,
                                onValueChange = viewModel::updateDraft,
                                readOnly = composer.isSending,
                                minLines = 1,
                                maxLines = 4,
                                textStyle = IosTypography.body.copy(color = LocalGlassColors.current.content),
                                cursorBrush = SolidColor(LocalGlassColors.current.accent),
                                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester)
                                    .padding(horizontal = 16.dp, vertical = 13.dp)
                                    .semantics { contentDescription = placeholder },
                                decorationBox = { inner ->
                                    if (composer.draft.isEmpty()) Text(placeholder, style = IosTypography.body, color = LocalGlassColors.current.secondaryContent)
                                    inner()
                                },
                            )
                        }
                    }
                    GlasmioButton(
                        onClick = viewModel::publish,
                        enabled = composer.canSend,
                        emphasis = GlassEmphasis.Prominent,
                        style = GlassSurfaceStyle.Navigation,
                        backdrop = composerBackdrop,
                    ) {
                        if (composer.isSending) MeiloXProgressIndicator(size = 18.dp)
                        else Text(stringResource(R.string.send))
                    }
                }
            }
            composer.error?.let { message ->
                Text(stringResource(R.string.comment_send_failed, message), color = MaterialTheme.colorScheme.error, style = IosTypography.caption, modifier = Modifier.padding(horizontal = 16.dp))
            }
        }
    }

    if (onDismissSheet != null) {
        val dismissal = rememberMeiloXSheetDismissal(
            onDismiss = onDismissSheet,
            skipPartiallyExpanded = true,
            visible = sheetVisible,
        )
        MeiloXBottomSheet(
            onDismissRequest = dismissal::onDismissed,
            sheetState = dismissal.state,
            visible = sheetVisible,
            title = title,
            topBarBlurProgress = scrollBlur,
            topBar = {
                GlasmioSheetTopToolbar(
                    title = title,
                    navigation = {
                        GlasmioSheetToolbarButton(onClick = { dismissal.requestDismiss() }) {
                            SfIcon(SfSymbol.Close, stringResource(R.string.cancel))
                        }
                    },
                    actions = { CommentSheetSortButton(sortType, viewModel::setSortType) },
                )
            },
        ) {
            val padding = LocalGlasmioSheetContentPadding.current
            val bottomPadding = padding.calculateBottomPadding()
            Box(Modifier.fillMaxSize()) {
                commentList(PaddingValues(
                    top = padding.calculateTopPadding(),
                    bottom = bottomPadding + composerHeight + 16.dp,
                ))
                commentComposer(Modifier.align(Alignment.BottomCenter).padding(bottom = bottomPadding + 8.dp))
                SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = bottomPadding + composerHeight + 16.dp))
            }
        }
    } else {
        val insets = LocalPlayerAwareWindowInsets.current.asPaddingValues()
        val keyboardBottom = with(density) { WindowInsets.ime.getBottom(this).toDp() }
        val bottomPadding = maxOf(insets.calculateBottomPadding(), keyboardBottom)
        val sortAction = CommentSortAction(sortType, viewModel::setSortType)
        Box(Modifier.fillMaxSize()) {
            MeiloXPinnedPage(
                title = title,
                bottomPadding = bottomPadding + composerHeight + 16.dp,
                scrollBarState = listState,
                topBarBlurProgress = scrollBlur,
                onNavigateBack = { navController.popBackStack() },
                actions = { listOf(sortAction) },
                backgroundColor = background,
            ) { padding -> commentList(padding) }
            commentComposer(Modifier.align(Alignment.BottomCenter).padding(bottom = bottomPadding + 8.dp))
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).glasmioAdaptiveContent()
                .padding(bottom = bottomPadding + composerHeight + 16.dp))
        }
    }
}
