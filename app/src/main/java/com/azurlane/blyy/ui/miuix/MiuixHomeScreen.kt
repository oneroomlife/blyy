package com.azurlane.blyy.ui.miuix

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.azurlane.blyy.data.model.Ship
import com.azurlane.blyy.ui.components.BlyyTopBar
import com.azurlane.blyy.ui.components.ShipCard
import com.azurlane.blyy.ui.theme.AppSpacing
import com.azurlane.blyy.viewmodel.HomeIntent
import com.azurlane.blyy.viewmodel.HomeViewState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.FavoritesFill
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Miuix 主题首页：复用 HomeViewModel/HomeIntent/ShipCard，仅重排页面壳层与状态呈现。
 * 与旧 Home 相比去掉 AGSL 流体 + 粒子背景，使用 Miuix 纯色背景、分组间距与下拉刷新。
 */
@Composable
internal fun MiuixHomeScreen(
    state: HomeViewState,
    onIntent: (HomeIntent) -> Unit,
    onShipClick: (Ship) -> Unit,
    onNavigateToGallery: () -> Unit,
    onShowGallery: (Ship) -> Unit,
    onOpenMenu: () -> Unit
) {
    val context = LocalContext.current
    val c = MiuixTheme.colorScheme
    val cardMinWidth = if (LocalDensity.current.fontScale >= 1.25f) 172.dp else 148.dp
    val bottomClearance = LocalMiuixBottomClearance.current
    val emptyIcon = remember { MiuixIcons.Symbol.FavoritesFill.toImageVector() }
    MiuixGlassScreenScaffold(
        topBar = {
            BlyyTopBar(title = "我的后宅", onMenuClick = onOpenMenu)
        }
    ) { padding ->
        // 顶栏是覆盖层；水平安全边距放外层，顶部留给列表 contentPadding，内容才能滚进模糊带下方。
        Box(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
            when {
                state.isLoading && state.favoriteShips.isEmpty() -> {
                    MiuixLoadingState(
                        message = "正在准备后宅…",
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(top = padding.calculateTopPadding(), bottom = bottomClearance)
                    )
                }
                state.favoriteShips.isEmpty() && state.error != null -> {
                    MiuixErrorState(
                        message = state.error,
                        onRetry = { onIntent(HomeIntent.Refresh) },
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .padding(top = padding.calculateTopPadding())
                            .padding(bottom = bottomClearance)
                    )
                }
                state.favoriteShips.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp)
                            .padding(top = padding.calculateTopPadding(), bottom = bottomClearance),
                        contentAlignment = Alignment.Center
                    ) {
                        MiuixEmptyState(
                            icon = emptyIcon,
                            title = "后宅空荡荡的…",
                            description = "在船坞中长按舰娘头像可以与其誓约\n构建属于你们的专属避风港",
                            actionLabel = "去挑选舰娘",
                            onAction = onNavigateToGallery
                        )
                    }
                }
                else -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        state.error?.let { err ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = padding.calculateTopPadding())
                                    .padding(bottom = 8.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = c.errorContainer,
                                contentColor = c.onErrorContainer
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = err,
                                        modifier = Modifier.weight(1f),
                                        style = MiuixTheme.textStyles.body2,
                                        color = c.onErrorContainer,
                                        maxLines = 2
                                    )
                                    top.yukonga.miuix.kmp.basic.Button(
                                        onClick = { onIntent(HomeIntent.Refresh) },
                                        minHeight = 48.dp,
                                        colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(
                                            color = c.error,
                                            contentColor = c.onError
                                        ),
                                        insideMargin = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                    ) {
                                        Text("重试", style = MiuixTheme.textStyles.footnote1, color = c.onError)
                                    }
                                }
                            }
                        }
                        PullToRefresh(
                            isRefreshing = state.isLoading,
                            onRefresh = { onIntent(HomeIntent.Refresh) },
                            modifier = Modifier.fillMaxSize(),
                            // 顶栏是覆盖层：让刷新头从顶栏下方展开，而不是藏在状态栏/顶栏后面。
                            // 有错误横幅时 Column 已把它排在顶栏下方，此时不再重复偏移。
                            contentPadding = PaddingValues(
                                top = if (state.error != null) 0.dp else padding.calculateTopPadding()
                            )
                        ) {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = cardMinWidth),
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 4.dp,
                                    top = if (state.error != null) 8.dp else padding.calculateTopPadding() + 8.dp,
                                    end = 4.dp,
                                    bottom = bottomClearance + 8.dp
                                ),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(items = state.favoriteShips, key = { it.name }) { ship ->
                                    val toggleFavoriteAndToast = remember(ship.name, ship.isFavorite) {
                                        {
                                            onIntent(HomeIntent.ToggleFavorite(ship))
                                            Toast.makeText(
                                                context,
                                                if (ship.isFavorite) "已解除与${ship.name}的誓约" else "已与${ship.name}誓约",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                    ShipCard(
                                        ship = ship,
                                        decorativeAnimation = false,
                                        onClick = remember(ship.name) { { onShipClick(ship) } },
                                        onLongClick = toggleFavoriteAndToast,
                                        onWikiClick = null,
                                        onOathClick = toggleFavoriteAndToast,
                                        onGalleryClick = remember(ship.name) { { onShowGallery(ship) } },
                                        modifier = Modifier
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
